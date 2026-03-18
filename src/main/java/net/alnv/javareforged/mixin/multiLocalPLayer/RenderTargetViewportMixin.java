package net.alnv.javareforged.mixin.multiLocalPLayer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import net.alnv.javareforged.LocalPLayerAPI.split.ViewportRenderContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderTarget.class)
public abstract class RenderTargetViewportMixin {
    @Inject(method = "createBuffers", at = @At("TAIL"))
    private void tsw$registerFramebuffer(int width, int height, boolean clearError, CallbackInfo ci) {
        RenderTarget target = (RenderTarget)(Object)this;
        ViewportRenderContext.registerTarget(target.frameBufferId, target.width, target.height, target.viewWidth, target.viewHeight);
    }

    @Inject(method = "destroyBuffers", at = @At("HEAD"))
    private void tsw$unregisterFramebuffer(CallbackInfo ci) {
        RenderTarget target = (RenderTarget)(Object)this;
        ViewportRenderContext.unregisterTarget(target.frameBufferId);
    }

    @Inject(method = "_bindWrite", at = @At("TAIL"))
    private void tsw$applyPassViewport(boolean setViewport, CallbackInfo ci) {
        RenderTarget target = (RenderTarget)(Object)this;
        if (!ViewportRenderContext.shouldApplyViewport(target.frameBufferId)) {
            return;
        }

        GlStateManager._viewport(ViewportRenderContext.glX(), ViewportRenderContext.glY(), ViewportRenderContext.glWidth(), ViewportRenderContext.glHeight());
    }
}
