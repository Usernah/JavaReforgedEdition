package net.alnv.javareforged.client.loading;

import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Mth;
import net.neoforged.fml.loading.progress.ProgressMeter;
import net.neoforged.fml.loading.progress.StartupNotificationManager;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL30C;

public final class JavaReforgedLoadingOverlay extends LoadingOverlay {
    private static final long FADE_DURATION_MS = 1000L;
    private static final long SCREEN_READY_TIMEOUT_MS = 15000L;

    private final Minecraft minecraft;
    private final ReloadInstance reload;
    private final Consumer<Optional<Throwable>> onFinish;
    private final Bridge bridge;
    private final ProgressMeter progressMeter;
    private float currentProgress;
    private boolean reloadFinished;
    private boolean finishHandled;
    private long reloadFinishedAt = -1L;
    private long fadeOutStart = -1L;

    private JavaReforgedLoadingOverlay(Minecraft minecraft, ReloadInstance reload, Consumer<Optional<Throwable>> onFinish, Object providerBridge) {
        super(minecraft, reload, onFinish, false);
        this.minecraft = minecraft;
        this.reload = reload;
        this.onFinish = onFinish;
        this.bridge = new Bridge(providerBridge);
        this.progressMeter = StartupNotificationManager.prependProgressBar("Minecraft Progress", 1000);
    }

    public static Supplier<LoadingOverlay> newInstance(Supplier<Minecraft> mc, Supplier<ReloadInstance> ri, Consumer<Optional<Throwable>> handler, Object bridge) {
        return () -> new JavaReforgedLoadingOverlay(mc.get(), ri.get(), handler, bridge);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        this.currentProgress = Mth.clamp(this.currentProgress * 0.95F + this.reload.getActualProgress() * 0.05F, 0.0F, 1.0F);
        this.progressMeter.setAbsolute(Mth.ceil(this.currentProgress * 1000.0F));

        if (!this.reloadFinished && this.reload.isDone()) {
            this.reloadFinished = true;
            this.reloadFinishedAt = now;
        }

        if (this.reloadFinished && !this.finishHandled) {
            this.finishHandled = true;
            try {
                this.reload.checkExceptions();
                this.onFinish.accept(Optional.empty());
            } catch (Throwable throwable) {
                this.onFinish.accept(Optional.of(throwable));
            }
            if (this.minecraft.screen != null) {
                this.minecraft.screen.init(this.minecraft, this.minecraft.getWindow().getGuiScaledWidth(), this.minecraft.getWindow().getGuiScaledHeight());
            }
        }

        if (this.fadeOutStart == -1L && this.finishHandled && shouldBeginFade(now)) {
            this.fadeOutStart = now;
        }

        float fadeOutTimer = this.fadeOutStart > -1L ? (float) (now - this.fadeOutStart) / FADE_DURATION_MS : -1.0F;
        float fade = 1.0F - Mth.clamp(fadeOutTimer, 0.0F, 1.0F);

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, fade);
        if (this.fadeOutStart > -1L) {
            if (this.minecraft.screen != null) {
                this.minecraft.screen.render(graphics, 0, 0, partialTick);
            }
            this.bridge.render(0);
        } else {
            GlStateManager._clearColor(this.bridge.backgroundRed(), this.bridge.backgroundGreen(), this.bridge.backgroundBlue(), 1.0F);
            GlStateManager._clear(GlConst.GL_COLOR_BUFFER_BIT, Minecraft.ON_OSX);
            this.bridge.render(255);
        }

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlConst.GL_SRC_ALPHA, GlConst.GL_ONE_MINUS_SRC_ALPHA);
        int fbWidth = this.minecraft.getWindow().getWidth();
        int fbHeight = this.minecraft.getWindow().getHeight();
        GL30C.glViewport(0, 0, fbWidth, fbHeight);

        int logicalWidth = this.bridge.logicalWidth();
        int logicalHeight = this.bridge.logicalHeight();
        float wScale = fbWidth / (float) logicalWidth;
        float hScale = fbHeight / (float) logicalHeight;
        float scale = this.bridge.framebufferScale() * Math.min(wScale, hScale) / 2.0F;
        float left = Mth.clamp(fbWidth * 0.5F - scale * logicalWidth, 0.0F, fbWidth);
        float top = Mth.clamp(fbHeight * 0.5F - scale * logicalHeight, 0.0F, fbHeight);
        float right = Mth.clamp(fbWidth * 0.5F + scale * logicalWidth, 0.0F, fbWidth);
        float bottom = Mth.clamp(fbHeight * 0.5F + scale * logicalHeight, 0.0F, fbHeight);

        RenderSystem.disableCull();
        RenderSystem.getModelViewMatrix().identity();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, fbWidth, 0.0F, fbHeight, 0.1F, -0.1F), VertexSorting.ORTHOGRAPHIC_Z);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        addQuad(builder, 0, fbWidth, top, fbHeight, this.bridge.backgroundRed(), this.bridge.backgroundGreen(), this.bridge.backgroundBlue(), fade);
        addQuad(builder, 0, fbWidth, 0, top, this.bridge.backgroundRed(), this.bridge.backgroundGreen(), this.bridge.backgroundBlue(), fade);
        addQuad(builder, 0, left, top, bottom, this.bridge.backgroundRed(), this.bridge.backgroundGreen(), this.bridge.backgroundBlue(), fade);
        addQuad(builder, right, fbWidth, top, bottom, this.bridge.backgroundRed(), this.bridge.backgroundGreen(), this.bridge.backgroundBlue(), fade);
        BufferUploader.drawWithShader(builder.buildOrThrow());

        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, this.bridge.framebufferTextureId());
        builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        builder.addVertex(left, bottom, 0.0F).setUv(0, 0).setColor(1.0F, 1.0F, 1.0F, fade);
        builder.addVertex(right, bottom, 0.0F).setUv(1, 0).setColor(1.0F, 1.0F, 1.0F, fade);
        builder.addVertex(right, top, 0.0F).setUv(1, 1).setColor(1.0F, 1.0F, 1.0F, fade);
        builder.addVertex(left, top, 0.0F).setUv(0, 1).setColor(1.0F, 1.0F, 1.0F, fade);
        GL30C.glTexParameterIi(GlConst.GL_TEXTURE_2D, GlConst.GL_TEXTURE_MIN_FILTER, GlConst.GL_NEAREST);
        GL30C.glTexParameterIi(GlConst.GL_TEXTURE_2D, GlConst.GL_TEXTURE_MAG_FILTER, GlConst.GL_NEAREST);
        BufferUploader.drawWithShader(builder.buildOrThrow());
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        if (fadeOutTimer >= 1.0F) {
            this.progressMeter.complete();
            this.minecraft.setOverlay(null);
            this.bridge.close();
        }
    }

    private boolean shouldBeginFade(long now) {
        if (this.minecraft.screen instanceof LoadingOverlayReady ready && ready.isReadyForLoadingOverlayFade()) {
            return true;
        }
        return this.reloadFinishedAt > -1L && now - this.reloadFinishedAt >= SCREEN_READY_TIMEOUT_MS;
    }

    private static void addQuad(VertexConsumer builder, float x0, float x1, float y0, float y1, float red, float green, float blue, float alpha) {
        builder.addVertex(x0, y0, 0.0F).setColor(red, green, blue, alpha);
        builder.addVertex(x0, y1, 0.0F).setColor(red, green, blue, alpha);
        builder.addVertex(x1, y1, 0.0F).setColor(red, green, blue, alpha);
        builder.addVertex(x1, y0, 0.0F).setColor(red, green, blue, alpha);
    }

    private static final class Bridge {
        private final Object instance;
        private final Method render;
        private final Method framebufferTextureId;
        private final Method logicalWidth;
        private final Method logicalHeight;
        private final Method framebufferScale;
        private final Method backgroundRed;
        private final Method backgroundGreen;
        private final Method backgroundBlue;
        private final Method close;

        private Bridge(Object instance) {
            this.instance = instance;
            Class<?> type = instance.getClass();
            try {
                this.render = type.getMethod("render", int.class);
                this.framebufferTextureId = type.getMethod("framebufferTextureId");
                this.logicalWidth = type.getMethod("logicalWidth");
                this.logicalHeight = type.getMethod("logicalHeight");
                this.framebufferScale = type.getMethod("framebufferScale");
                this.backgroundRed = type.getMethod("backgroundRed");
                this.backgroundGreen = type.getMethod("backgroundGreen");
                this.backgroundBlue = type.getMethod("backgroundBlue");
                this.close = type.getMethod("close");
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("JavaReforged loading overlay bridge is missing required methods", exception);
            }
        }

        private void render(int alpha) {
            invokeVoid(this.render, alpha);
        }

        private int framebufferTextureId() {
            return ((Number) invoke(this.framebufferTextureId)).intValue();
        }

        private int logicalWidth() {
            return ((Number) invoke(this.logicalWidth)).intValue();
        }

        private int logicalHeight() {
            return ((Number) invoke(this.logicalHeight)).intValue();
        }

        private int framebufferScale() {
            return ((Number) invoke(this.framebufferScale)).intValue();
        }

        private float backgroundRed() {
            return ((Number) invoke(this.backgroundRed)).floatValue();
        }

        private float backgroundGreen() {
            return ((Number) invoke(this.backgroundGreen)).floatValue();
        }

        private float backgroundBlue() {
            return ((Number) invoke(this.backgroundBlue)).floatValue();
        }

        private void close() {
            invokeVoid(this.close);
        }

        private Object invoke(Method method, Object... args) {
            try {
                return method.invoke(this.instance, args);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("Failed to call provider bridge method " + method.getName(), exception);
            }
        }

        private void invokeVoid(Method method, Object... args) {
            invoke(method, args);
        }
    }
}
