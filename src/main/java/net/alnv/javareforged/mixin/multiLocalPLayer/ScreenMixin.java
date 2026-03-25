package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.alnv.javareforged.LocalPLayerAPI.context.ContextOwnedScreen;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public abstract class ScreenMixin implements ContextOwnedScreen {
    @Unique
    private int tsw$clientContextId = ContextOwnedScreen.HOST_CONTEXT_ID;

    @Override
    public int tsw$getClientContextId() {
        return this.tsw$clientContextId;
    }

    @Override
    public void tsw$setClientContextId(int clientContextId) {
        this.tsw$clientContextId = clientContextId;
    }

    @Inject(method = "isPauseScreen", at = @At("HEAD"), cancellable = true)
    private void tsw$disablePauseWhileSplit(CallbackInfoReturnable<Boolean> cir) {
        if (this.tsw$clientContextId == ContextOwnedScreen.HOST_CONTEXT_ID) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return;
        }

        if (((MinecraftHostBridge)minecraft).tsw$getClientHostRuntime() != null
            && ((MinecraftHostBridge)minecraft).tsw$getClientHostRuntime().isSplitActive()) {
            cir.setReturnValue(false);
        }
    }
}
