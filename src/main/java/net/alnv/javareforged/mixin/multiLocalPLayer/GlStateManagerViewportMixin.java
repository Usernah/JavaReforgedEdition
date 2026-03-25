package net.alnv.javareforged.mixin.multiLocalPLayer;

import com.mojang.blaze3d.platform.GlStateManager;
import net.alnv.javareforged.LocalPLayerAPI.split.ViewportRenderContext;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlStateManager.class)
public abstract class GlStateManagerViewportMixin {
    @Unique
    private static boolean tsw$routingViewport;

    @Unique
    private static boolean tsw$routingClear;

    @Inject(method = "_glBindFramebuffer", at = @At("TAIL"))
    private static void tsw$trackFramebufferBinding(int target, int frameBufferId, CallbackInfo ci) {
        ViewportRenderContext.onBindFramebuffer(target, frameBufferId);
    }

    @Inject(method = "_viewport", at = @At("HEAD"), cancellable = true)
    private static void tsw$routeMainViewport(int x, int y, int width, int height, CallbackInfo ci) {
        if (tsw$routingViewport || !ViewportRenderContext.shouldRouteViewport(x, y, width, height)) {
            return;
        }

        tsw$routingViewport = true;
        try {
            GlStateManager._viewport(ViewportRenderContext.glX(), ViewportRenderContext.glY(), ViewportRenderContext.glWidth(), ViewportRenderContext.glHeight());
        } finally {
            tsw$routingViewport = false;
        }
        ci.cancel();
    }

    @Inject(method = "_clear", at = @At("HEAD"), cancellable = true)
    private static void tsw$clipMainClear(int mask, boolean checkError, CallbackInfo ci) {
        if (tsw$routingClear || !ViewportRenderContext.shouldClipClear()) {
            return;
        }

        boolean wasScissorEnabled = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        int[] scissorBox = new int[4];
        GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, scissorBox);

        tsw$routingClear = true;
        try {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(ViewportRenderContext.glX(), ViewportRenderContext.glY(), ViewportRenderContext.glWidth(), ViewportRenderContext.glHeight());
            GlStateManager._clear(mask, checkError);
        } finally {
            if (wasScissorEnabled) {
                GL11.glEnable(GL11.GL_SCISSOR_TEST);
                GL11.glScissor(scissorBox[0], scissorBox[1], scissorBox[2], scissorBox[3]);
            } else {
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
            }
            tsw$routingClear = false;
        }
        ci.cancel();
    }
}
