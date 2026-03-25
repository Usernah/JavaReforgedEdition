package net.alnv.javareforged.mixin.multiLocalPLayer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.split.ClientContextFlags;
import net.alnv.javareforged.LocalPLayerAPI.split.ViewportRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.PostChain;
import org.spongepowered.asm.mixin.Final;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererViewportMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    public abstract void allChanged();

    @Shadow
    public abstract void resize(int width, int height);

    @Shadow
    @Nullable
    private PostChain entityEffect;

    @Shadow
    @Nullable
    private PostChain transparencyChain;

    @Shadow
    @Nullable
    private RenderTarget entityTarget;

    @Shadow
    @Nullable
    private RenderTarget translucentTarget;

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void tsw$resizePostChainsForPass(
        DeltaTracker deltaTracker,
        boolean renderBlockOutline,
        Camera camera,
        GameRenderer gameRenderer,
        LightTexture lightTexture,
        Matrix4f frustumMatrix,
        Matrix4f projectionMatrix,
        CallbackInfo ci
    ) {
        this.tsw$restoreFullscreenPostChainsIfNeeded();
        if (!ViewportRenderContext.isActive() || this.entityEffect == null || this.entityTarget == null) {
            this.tsw$resizeTransparencyChainForPass();
            return;
        }

        int width = ViewportRenderContext.logicalWidth();
        int height = ViewportRenderContext.logicalHeight();
        if (this.entityTarget.width != width || this.entityTarget.height != height) {
            this.entityEffect.resize(width, height);
        }

        this.tsw$resizeTransparencyChainForPass();
    }

    @Inject(method = "resize", at = @At("TAIL"))
    private void tsw$resetPostChainTargetsAfterWindowResize(int width, int height, CallbackInfo ci) {
        if (ClientContextFlags.VISIBLE_CONTEXT_COUNT > 1) {
            this.allChanged();
        }
        this.tsw$resizeTransparencyChainForPass();
    }

    private void tsw$resizeTransparencyChainForPass() {
        if (!ViewportRenderContext.isActive() || this.transparencyChain == null || this.translucentTarget == null) {
            return;
        }

        int width = ViewportRenderContext.logicalWidth();
        int height = ViewportRenderContext.logicalHeight();
        if (this.translucentTarget.width != width || this.translucentTarget.height != height) {
            this.transparencyChain.resize(width, height);
        }
    }

    @Unique
    private void tsw$restoreFullscreenPostChainsIfNeeded() {
        if (ViewportRenderContext.isActive() || ClientContextFlags.VISIBLE_CONTEXT_COUNT > 1) {
            return;
        }

        int width = this.minecraft.getMainRenderTarget().viewWidth > 0
            ? this.minecraft.getMainRenderTarget().viewWidth
            : this.minecraft.getWindow().getWidth();
        int height = this.minecraft.getMainRenderTarget().viewHeight > 0
            ? this.minecraft.getMainRenderTarget().viewHeight
            : this.minecraft.getWindow().getHeight();
        boolean entitySizedToViewport = this.entityTarget != null && (this.entityTarget.width != width || this.entityTarget.height != height);
        boolean transparencySizedToViewport = this.translucentTarget != null
            && (this.translucentTarget.width != width || this.translucentTarget.height != height);
        if (entitySizedToViewport || transparencySizedToViewport) {
            this.resize(width, height);
        }
    }
}
