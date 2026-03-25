package net.alnv.javareforged.LocalPLayerAPI.split;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL30C;

public final class ViewportRenderContext {
    private static final Map<Integer, TargetInfo> TARGETS = new HashMap<>();
    private static boolean active;
    @Nullable
    private static Integer clientContextId;
    @Nullable
    private static Viewport viewport;
    private static boolean guiPassActive;
    private static int mainFramebufferId = -1;
    private static int mainTargetWidth;
    private static int mainTargetHeight;
    private static int mainViewWidth;
    private static int mainViewHeight;
    private static int drawFramebufferId = -1;
    private static int readFramebufferId = -1;
    private static int guiWidth;
    private static int guiHeight;
    private static int guiScale = 1;
    private static double effectiveGuiScale = 1.0D;

    private ViewportRenderContext() {
    }

    public static void begin(Minecraft minecraft, int nextClientContextId, Viewport nextViewport) {
        if (nextViewport.isEmpty()) {
            end();
            return;
        }

        RenderTarget mainTarget = minecraft.getMainRenderTarget();
        active = true;
        clientContextId = nextClientContextId;
        viewport = nextViewport;
        mainFramebufferId = mainTarget.frameBufferId;
        mainTargetWidth = mainTarget.width;
        mainTargetHeight = mainTarget.height;
        mainViewWidth = mainTarget.viewWidth;
        mainViewHeight = mainTarget.viewHeight;
        registerTarget(mainTarget.frameBufferId, mainTarget.width, mainTarget.height, mainTarget.viewWidth, mainTarget.viewHeight);
        drawFramebufferId = GL30C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING);
        readFramebufferId = GL30C.glGetInteger(GL30C.GL_READ_FRAMEBUFFER_BINDING);
    }

    public static void end() {
        active = false;
        clientContextId = null;
        viewport = null;
        guiPassActive = false;
        mainFramebufferId = -1;
        mainTargetWidth = 0;
        mainTargetHeight = 0;
        mainViewWidth = 0;
        mainViewHeight = 0;
        drawFramebufferId = -1;
        readFramebufferId = -1;
        guiWidth = 0;
        guiHeight = 0;
        guiScale = 1;
        effectiveGuiScale = 1.0D;
    }

    public static void beginGuiPass(Minecraft minecraft, int nextClientContextId, Viewport nextViewport) {
        if (nextViewport.isEmpty()) {
            endGuiPass();
            return;
        }

        RenderTarget mainTarget = minecraft.getMainRenderTarget();
        clientContextId = nextClientContextId;
        viewport = nextViewport;
        guiPassActive = true;
        mainFramebufferId = mainTarget.frameBufferId;
        mainTargetWidth = mainTarget.width;
        mainTargetHeight = mainTarget.height;
        mainViewWidth = mainTarget.viewWidth;
        mainViewHeight = mainTarget.viewHeight;
        registerTarget(mainTarget.frameBufferId, mainTarget.width, mainTarget.height, mainTarget.viewWidth, mainTarget.viewHeight);
        drawFramebufferId = GL30C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING);
        readFramebufferId = GL30C.glGetInteger(GL30C.GL_READ_FRAMEBUFFER_BINDING);
        GuiMetrics metrics = computeGuiMetrics(minecraft, nextViewport);
        guiWidth = metrics.width();
        guiHeight = metrics.height();
        guiScale = metrics.scale();
        effectiveGuiScale = metrics.effectiveScale();
    }

    public static void endGuiPass() {
        guiPassActive = false;
        guiWidth = 0;
        guiHeight = 0;
        guiScale = 1;
        effectiveGuiScale = 1.0D;
        if (!active) {
            clientContextId = null;
            viewport = null;
            mainFramebufferId = -1;
            mainTargetWidth = 0;
            mainTargetHeight = 0;
            mainViewWidth = 0;
            mainViewHeight = 0;
            drawFramebufferId = -1;
            readFramebufferId = -1;
        }
    }

    public static boolean isActive() {
        return active && viewport != null && !viewport.isEmpty() && ClientContextFlags.VISIBLE_CONTEXT_COUNT > 1;
    }

    public static boolean isGuiPassActive() {
        return guiPassActive && viewport != null && !viewport.isEmpty() && ClientContextFlags.VISIBLE_CONTEXT_COUNT > 1;
    }

    public static boolean isAnyPassActive() {
        return isActive() || isGuiPassActive();
    }

    @Nullable
    public static Integer clientContextId() {
        return clientContextId;
    }

    public static int logicalWidth() {
        return viewport != null ? viewport.width() : baseViewportWidth();
    }

    public static int logicalHeight() {
        return viewport != null ? viewport.height() : baseViewportHeight();
    }

    public static int viewportWidth() {
        return viewport != null ? viewport.width() : baseViewportWidth();
    }

    public static int viewportHeight() {
        return viewport != null ? viewport.height() : baseViewportHeight();
    }

    public static int guiWidth() {
        return guiWidth > 0 ? guiWidth : logicalWidth();
    }

    public static int guiHeight() {
        return guiHeight > 0 ? guiHeight : logicalHeight();
    }

    public static int guiScale() {
        return Math.max(1, guiScale);
    }

    public static double effectiveGuiScale() {
        return effectiveGuiScale > 0.0D ? effectiveGuiScale : Math.max(1, guiScale);
    }

    public static GuiMetrics computeGuiMetrics(Minecraft minecraft, Viewport viewport) {
        int viewportWidth = Math.max(1, viewport.width());
        int viewportHeight = Math.max(1, viewport.height());
        int requestedScale = minecraft.options.guiScale().get();
        int scale = calculateScale(viewportWidth, viewportHeight, requestedScale, minecraft.isEnforceUnicode());
        double effectiveScale = Math.max(1, scale);
        int width = (int)Math.ceil((double)viewportWidth / effectiveScale);
        int height = (int)Math.ceil((double)viewportHeight / effectiveScale);
        return new GuiMetrics(width, height, scale, effectiveScale);
    }

    public static int toLocalGuiX(Minecraft minecraft, Viewport viewport, int globalGuiX) {
        return Mth.floor((float)toLocalGuiXDouble(minecraft, viewport, globalGuiX));
    }

    public static double toLocalGuiXDouble(Minecraft minecraft, Viewport viewport, double globalGuiX) {
        if (viewport == null || viewport.isEmpty()) {
            return globalGuiX;
        }

        GuiMetrics metrics = computeGuiMetrics(minecraft, viewport);
        int framebufferWidth = Math.max(
            1,
            minecraft.getMainRenderTarget().viewWidth > 0 ? minecraft.getMainRenderTarget().viewWidth : minecraft.getWindow().getWidth()
        );
        double viewportWidth = Math.max(1.0D, (double)viewport.width() * (double)minecraft.getWindow().getGuiScaledWidth() / (double)framebufferWidth);
        double viewportX = (double)viewport.x() * (double)minecraft.getWindow().getGuiScaledWidth() / (double)framebufferWidth;
        return (globalGuiX - viewportX) * (double)metrics.width() / viewportWidth;
    }

    public static int toLocalGuiY(Minecraft minecraft, Viewport viewport, int globalGuiY) {
        return Mth.floor((float)toLocalGuiYDouble(minecraft, viewport, globalGuiY));
    }

    public static double toLocalGuiYDouble(Minecraft minecraft, Viewport viewport, double globalGuiY) {
        if (viewport == null || viewport.isEmpty()) {
            return globalGuiY;
        }

        GuiMetrics metrics = computeGuiMetrics(minecraft, viewport);
        int framebufferHeight = Math.max(
            1,
            minecraft.getMainRenderTarget().viewHeight > 0 ? minecraft.getMainRenderTarget().viewHeight : minecraft.getWindow().getHeight()
        );
        double viewportHeight = Math.max(1.0D, (double)viewport.height() * (double)minecraft.getWindow().getGuiScaledHeight() / (double)framebufferHeight);
        double viewportY = (double)viewport.y() * (double)minecraft.getWindow().getGuiScaledHeight() / (double)framebufferHeight;
        return (globalGuiY - viewportY) * (double)metrics.height() / viewportHeight;
    }

    public static double rawMouseToGlobalGuiX(Minecraft minecraft, double rawMouseX) {
        return rawMouseX * (double)minecraft.getWindow().getGuiScaledWidth() / (double)minecraft.getWindow().getScreenWidth();
    }

    public static double rawMouseToGlobalGuiY(Minecraft minecraft, double rawMouseY) {
        return rawMouseY * (double)minecraft.getWindow().getGuiScaledHeight() / (double)minecraft.getWindow().getScreenHeight();
    }

    public static int rawMouseToLocalGuiX(Minecraft minecraft, Viewport viewport, double rawMouseX) {
        return Mth.floor((float)rawMouseToLocalGuiXDouble(minecraft, viewport, rawMouseX));
    }

    public static double rawMouseToLocalGuiXDouble(Minecraft minecraft, Viewport viewport, double rawMouseX) {
        if (viewport == null || viewport.isEmpty()) {
            return rawMouseToGlobalGuiX(minecraft, rawMouseX);
        }

        GuiMetrics metrics = computeGuiMetrics(minecraft, viewport);
        int screenWidth = Math.max(1, minecraft.getWindow().getScreenWidth());
        int framebufferWidth = Math.max(
            1,
            minecraft.getMainRenderTarget().viewWidth > 0 ? minecraft.getMainRenderTarget().viewWidth : minecraft.getWindow().getWidth()
        );
        double viewportRawWidth = Math.max(1.0D, (double)viewport.width() * (double)screenWidth / (double)framebufferWidth);
        double viewportRawX = (double)viewport.x() * (double)screenWidth / (double)framebufferWidth;
        return (rawMouseX - viewportRawX) * (double)metrics.width() / viewportRawWidth;
    }

    public static int rawMouseToLocalGuiY(Minecraft minecraft, Viewport viewport, double rawMouseY) {
        return Mth.floor((float)rawMouseToLocalGuiYDouble(minecraft, viewport, rawMouseY));
    }

    public static double rawMouseToLocalGuiYDouble(Minecraft minecraft, Viewport viewport, double rawMouseY) {
        if (viewport == null || viewport.isEmpty()) {
            return rawMouseToGlobalGuiY(minecraft, rawMouseY);
        }

        GuiMetrics metrics = computeGuiMetrics(minecraft, viewport);
        int screenHeight = Math.max(1, minecraft.getWindow().getScreenHeight());
        int framebufferHeight = Math.max(
            1,
            minecraft.getMainRenderTarget().viewHeight > 0 ? minecraft.getMainRenderTarget().viewHeight : minecraft.getWindow().getHeight()
        );
        double viewportRawHeight = Math.max(1.0D, (double)viewport.height() * (double)screenHeight / (double)framebufferHeight);
        double viewportRawY = (double)viewport.y() * (double)screenHeight / (double)framebufferHeight;
        return (rawMouseY - viewportRawY) * (double)metrics.height() / viewportRawHeight;
    }

    public static double rawMouseToLocalViewportXDouble(Minecraft minecraft, Viewport viewport, double rawMouseX) {
        if (viewport == null || viewport.isEmpty()) {
            return rawMouseX;
        }

        int screenWidth = Math.max(1, minecraft.getWindow().getScreenWidth());
        int framebufferWidth = Math.max(
            1,
            minecraft.getMainRenderTarget().viewWidth > 0 ? minecraft.getMainRenderTarget().viewWidth : minecraft.getWindow().getWidth()
        );
        double viewportRawWidth = Math.max(1.0D, (double)viewport.width() * (double)screenWidth / (double)framebufferWidth);
        double viewportRawX = (double)viewport.x() * (double)screenWidth / (double)framebufferWidth;
        return rawMouseX - viewportRawX;
    }

    public static double rawMouseToLocalViewportYDouble(Minecraft minecraft, Viewport viewport, double rawMouseY) {
        if (viewport == null || viewport.isEmpty()) {
            return rawMouseY;
        }

        int screenHeight = Math.max(1, minecraft.getWindow().getScreenHeight());
        int framebufferHeight = Math.max(
            1,
            minecraft.getMainRenderTarget().viewHeight > 0 ? minecraft.getMainRenderTarget().viewHeight : minecraft.getWindow().getHeight()
        );
        double viewportRawHeight = Math.max(1.0D, (double)viewport.height() * (double)screenHeight / (double)framebufferHeight);
        double viewportRawY = (double)viewport.y() * (double)screenHeight / (double)framebufferHeight;
        return rawMouseY - viewportRawY;
    }

    public static double viewportMouseScaleX(Minecraft minecraft, Viewport viewport) {
        if (viewport == null || viewport.isEmpty()) {
            return 1.0D;
        }

        int framebufferWidth = Math.max(
            1,
            minecraft.getMainRenderTarget().viewWidth > 0 ? minecraft.getMainRenderTarget().viewWidth : minecraft.getWindow().getWidth()
        );
        return (double)framebufferWidth / (double)Math.max(1, viewport.width());
    }

    public static double viewportMouseScaleY(Minecraft minecraft, Viewport viewport) {
        if (viewport == null || viewport.isEmpty()) {
            return 1.0D;
        }

        int framebufferHeight = Math.max(
            1,
            minecraft.getMainRenderTarget().viewHeight > 0 ? minecraft.getMainRenderTarget().viewHeight : minecraft.getWindow().getHeight()
        );
        return (double)framebufferHeight / (double)Math.max(1, viewport.height());
    }

    public static Matrix4f createOrthoMatrix() {
        return new Matrix4f().setOrtho(0.0F, (float)logicalWidth(), 0.0F, (float)logicalHeight(), 0.1F, 1000.0F);
    }

    public static void registerTarget(int framebufferId, int width, int height, int viewWidth, int viewHeight) {
        if (framebufferId >= 0) {
            TARGETS.put(framebufferId, new TargetInfo(width, height, viewWidth, viewHeight));
        }
    }

    public static void unregisterTarget(int framebufferId) {
        if (framebufferId >= 0) {
            TARGETS.remove(framebufferId);
            if (drawFramebufferId == framebufferId) {
                drawFramebufferId = -1;
            }
            if (readFramebufferId == framebufferId) {
                readFramebufferId = -1;
            }
        }
    }

    public static void onBindFramebuffer(int target, int framebufferId) {
        if (target == GL30C.GL_FRAMEBUFFER) {
            drawFramebufferId = framebufferId;
            readFramebufferId = framebufferId;
        } else if (target == GL30C.GL_DRAW_FRAMEBUFFER) {
            drawFramebufferId = framebufferId;
        } else if (target == GL30C.GL_READ_FRAMEBUFFER) {
            readFramebufferId = framebufferId;
        }
    }

    public static boolean shouldApplyViewport(int framebufferId) {
        return isAnyPassActive() && framebufferId >= 0 && (framebufferId == mainFramebufferId || TARGETS.containsKey(framebufferId));
    }

    public static boolean shouldRouteViewport(int x, int y, int width, int height) {
        if (!isAnyPassActive() || isFullMainViewport()) {
            return false;
        }

        if (isMainDrawFramebufferBound() && isFullMainTargetRequest(x, y, width, height)) {
            return true;
        }

        TargetInfo drawTarget = drawTarget();
        return drawTarget != null
            && drawTarget.isScreenSizedLike(baseViewportWidth(), baseViewportHeight(), mainTargetWidth, mainTargetHeight)
            && drawTarget.isFullRectRequest(x, y, width, height);
    }

    public static boolean shouldClipClear() {
        if (!isAnyPassActive() || isFullMainViewport()) {
            return false;
        }

        if (isMainDrawFramebufferBound()) {
            return true;
        }

        TargetInfo drawTarget = drawTarget();
        return drawTarget != null && drawTarget.isScreenSizedLike(baseViewportWidth(), baseViewportHeight(), mainTargetWidth, mainTargetHeight);
    }

    public static int glX() {
        return isMainDrawFramebufferBound() && viewport != null ? viewport.x() : 0;
    }

    public static int glY() {
        if (!isMainDrawFramebufferBound() || viewport == null) {
            return 0;
        }
        return currentTargetHeight() - (viewport.y() + viewport.height());
    }

    public static int glWidth() {
        return viewport != null ? viewport.width() : baseViewportWidth();
    }

    public static int glHeight() {
        return viewport != null ? viewport.height() : baseViewportHeight();
    }

    public static int calculateScale(int requestedScale, boolean forceUnicode) {
        return calculateScale(viewportWidth(), viewportHeight(), requestedScale, forceUnicode);
    }

    public static int calculateScale(int framebufferWidth, int framebufferHeight, int requestedScale, boolean forceUnicode) {
        int scale = 1;
        while (
            scale != requestedScale
                && scale < framebufferWidth
                && scale < framebufferHeight
                && framebufferWidth / (scale + 1) >= 320
                && framebufferHeight / (scale + 1) >= 240
        ) {
            scale++;
        }

        if (forceUnicode && scale % 2 != 0) {
            scale++;
        }

        return Math.max(1, scale);
    }

    private static boolean isMainDrawFramebufferBound() {
        return isAnyPassActive() && drawFramebufferId == mainFramebufferId;
    }

    private static boolean isFullMainTargetRequest(int x, int y, int width, int height) {
        return x == 0
            && y == 0
            && (
                matches(width, height, baseViewportWidth(), baseViewportHeight())
                    || matches(width, height, mainTargetWidth, mainTargetHeight)
            );
    }

    private static int currentTargetHeight() {
        TargetInfo drawTarget = drawTarget();
        if (drawTarget != null && drawTarget.isScreenSizedLike(baseViewportWidth(), baseViewportHeight(), mainTargetWidth, mainTargetHeight)) {
            return drawTarget.viewportHeight();
        }
        return baseViewportHeight();
    }

    private static boolean isFullMainViewport() {
        return viewport != null
            && viewport.x() == 0
            && viewport.y() == 0
            && viewport.width() == baseViewportWidth()
            && viewport.height() == baseViewportHeight();
    }

    private static int baseViewportWidth() {
        return mainViewWidth > 0 ? mainViewWidth : mainTargetWidth;
    }

    private static int baseViewportHeight() {
        return mainViewHeight > 0 ? mainViewHeight : mainTargetHeight;
    }

    @Nullable
    private static TargetInfo drawTarget() {
        return TARGETS.get(drawFramebufferId);
    }

    private static boolean matches(int leftWidth, int leftHeight, int rightWidth, int rightHeight) {
        return leftWidth > 0 && leftHeight > 0 && leftWidth == rightWidth && leftHeight == rightHeight;
    }

    private record TargetInfo(int width, int height, int viewWidth, int viewHeight) {
        private int viewportWidth() {
            return this.viewWidth > 0 ? this.viewWidth : this.width;
        }

        private int viewportHeight() {
            return this.viewHeight > 0 ? this.viewHeight : this.height;
        }

        private boolean isScreenSizedLike(int logicalWidth, int logicalHeight, int framebufferWidth, int framebufferHeight) {
            return matches(this.viewportWidth(), this.viewportHeight(), logicalWidth, logicalHeight)
                || matches(this.width, this.height, logicalWidth, logicalHeight)
                || matches(this.viewportWidth(), this.viewportHeight(), framebufferWidth, framebufferHeight)
                || matches(this.width, this.height, framebufferWidth, framebufferHeight);
        }

        private boolean isFullRectRequest(int x, int y, int width, int height) {
            return x == 0
                && y == 0
                && (ViewportRenderContext.matches(width, height, this.viewportWidth(), this.viewportHeight())
                    || ViewportRenderContext.matches(width, height, this.width, this.height));
        }
    }

    public record GuiMetrics(int width, int height, int scale, double effectiveScale) {
    }
}
