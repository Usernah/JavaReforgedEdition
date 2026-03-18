package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.alnv.javareforged.LocalPLayerAPI.split.ViewportRenderContext;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.PostPass;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PostPass.class)
public abstract class PostPassViewportMixin {
    @Shadow
    @Final
    private EffectInstance effect;

    @Inject(method = "process", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/EffectInstance;apply()V"))
    private void tsw$overridePassUniforms(float time, CallbackInfo ci) {
        if (!ViewportRenderContext.isActive()) {
            return;
        }

        float width = (float)ViewportRenderContext.logicalWidth();
        float height = (float)ViewportRenderContext.logicalHeight();
        this.effect.safeGetUniform("ProjMat").set(ViewportRenderContext.createOrthoMatrix());
        this.effect.safeGetUniform("InSize").set(width, height);
        this.effect.safeGetUniform("OutSize").set(width, height);
        this.effect.safeGetUniform("ScreenSize").set(width, height);
    }
}
