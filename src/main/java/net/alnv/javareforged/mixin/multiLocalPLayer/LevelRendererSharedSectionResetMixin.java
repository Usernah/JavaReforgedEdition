package net.alnv.javareforged.mixin.multiLocalPLayer;

import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.split.SharedSectionBackendStore;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererSharedSectionResetMixin {
    @Inject(method = "setLevel", at = @At("HEAD"))
    private void tsw$resetSharedSectionBackend(@Nullable ClientLevel level, CallbackInfo ci) {
        if (level == null) {
            SharedSectionBackendStore.clearForLevel(null);
        }
    }
}
