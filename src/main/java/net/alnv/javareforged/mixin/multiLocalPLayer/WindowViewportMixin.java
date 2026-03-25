package net.alnv.javareforged.mixin.multiLocalPLayer;

import com.mojang.blaze3d.platform.Window;
import net.alnv.javareforged.LocalPLayerAPI.split.ViewportRenderContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Window.class)
public abstract class WindowViewportMixin {
    @Inject(method = "calculateScale", at = @At("HEAD"), cancellable = true)
    private void tsw$useViewportScale(int guiScale, boolean forceUnicode, CallbackInfoReturnable<Integer> cir) {
        if (ViewportRenderContext.isGuiPassActive()) {
            cir.setReturnValue(ViewportRenderContext.calculateScale(guiScale, forceUnicode));
        }
    }

    @Inject(method = "getWidth", at = @At("HEAD"), cancellable = true)
    private void tsw$useViewportWidth(CallbackInfoReturnable<Integer> cir) {
        if (ViewportRenderContext.isGuiPassActive()) {
            cir.setReturnValue(ViewportRenderContext.viewportWidth());
        }
    }

    @Inject(method = "getHeight", at = @At("HEAD"), cancellable = true)
    private void tsw$useViewportHeight(CallbackInfoReturnable<Integer> cir) {
        if (ViewportRenderContext.isGuiPassActive()) {
            cir.setReturnValue(ViewportRenderContext.viewportHeight());
        }
    }

    @Inject(method = "getScreenWidth", at = @At("HEAD"), cancellable = true)
    private void tsw$useViewportScreenWidth(CallbackInfoReturnable<Integer> cir) {
        if (ViewportRenderContext.isGuiPassActive()) {
            cir.setReturnValue(ViewportRenderContext.viewportWidth());
        }
    }

    @Inject(method = "getScreenHeight", at = @At("HEAD"), cancellable = true)
    private void tsw$useViewportScreenHeight(CallbackInfoReturnable<Integer> cir) {
        if (ViewportRenderContext.isGuiPassActive()) {
            cir.setReturnValue(ViewportRenderContext.viewportHeight());
        }
    }

    @Inject(method = "getGuiScaledWidth", at = @At("HEAD"), cancellable = true)
    private void tsw$useViewportGuiWidth(CallbackInfoReturnable<Integer> cir) {
        if (ViewportRenderContext.isGuiPassActive()) {
            cir.setReturnValue(ViewportRenderContext.guiWidth());
        }
    }

    @Inject(method = "getGuiScaledHeight", at = @At("HEAD"), cancellable = true)
    private void tsw$useViewportGuiHeight(CallbackInfoReturnable<Integer> cir) {
        if (ViewportRenderContext.isGuiPassActive()) {
            cir.setReturnValue(ViewportRenderContext.guiHeight());
        }
    }

    @Inject(method = "getGuiScale", at = @At("HEAD"), cancellable = true)
    private void tsw$useViewportGuiScale(CallbackInfoReturnable<Double> cir) {
        if (ViewportRenderContext.isGuiPassActive()) {
            cir.setReturnValue(ViewportRenderContext.effectiveGuiScale());
        }
    }
}
