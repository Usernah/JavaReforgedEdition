package net.alnv.javareforged.mixin;

import net.alnv.javareforged.layouts.overlays.ThreadOverlay;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ProgressScreen.class)
public abstract class MixinProgressScreen {
    @Shadow
    private Component header;

    @Shadow
    private Component stage;

    @Shadow
    private int progress;

    @Inject(method = "progressStartNoAbort", at = @At("TAIL"))
    private void javareforged$onProgressStartNoAbort(Component title, CallbackInfo ci) {
        javareforged$updateSharedMessage();
    }

    @Inject(method = "progressStart", at = @At("TAIL"))
    private void javareforged$onProgressStart(Component title, CallbackInfo ci) {
        javareforged$updateSharedMessage();
    }

    @Inject(method = "progressStage", at = @At("TAIL"))
    private void javareforged$onProgressStage(Component stage, CallbackInfo ci) {
        javareforged$updateSharedMessage();
    }

    @Inject(method = "progressStagePercentage", at = @At("TAIL"))
    private void javareforged$onProgressPercent(int progress, CallbackInfo ci) {
        javareforged$updateSharedMessage();
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void javareforged$onStop(CallbackInfo ci) {
        ThreadOverlay.setSharedMessage(Component.literal("Volviendo al menu..."));
    }

    @Unique
    private void javareforged$updateSharedMessage() {
        String stageText = this.stage != null ? this.stage.getString() : "";
        if (!stageText.isEmpty()) {
            if (this.progress >= 0) {
                ThreadOverlay.setSharedMessage(Component.literal(stageText + " " + this.progress + "%"));
            } else {
                ThreadOverlay.setSharedMessage(Component.literal(stageText));
            }
            return;
        }

        if (this.header != null && !this.header.getString().isEmpty()) {
            ThreadOverlay.setSharedMessage(this.header);
            return;
        }

        ThreadOverlay.setSharedMessage(Component.literal("Saliendo del mundo..."));
    }
}
