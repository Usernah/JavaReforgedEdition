package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.alnv.javareforged.LocalPLayerAPI.split.ViewportRenderContext;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenViewportMixin {
    @Inject(method = "renderBlurredBackground", at = @At("HEAD"), cancellable = true)
    private void tsw$skipViewportBlur(float partialTick, CallbackInfo ci) {
        if (ViewportRenderContext.isAnyPassActive()) {
            ci.cancel();
        }
    }
}
