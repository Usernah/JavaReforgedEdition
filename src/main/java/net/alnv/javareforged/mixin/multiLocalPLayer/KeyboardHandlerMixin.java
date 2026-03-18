package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextExecution;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"))
    private void tsw$enterControlledInputContextForKeyPress(long windowPointer, int key, int scanCode, int action, int modifiers, CallbackInfo ci) {
        if (windowPointer != this.minecraft.getWindow().getWindow()) {
            return;
        }
        this.tsw$beginControlledInputContext();
    }

    @Inject(method = "keyPress", at = @At("RETURN"))
    private void tsw$exitControlledInputContextForKeyPress(long windowPointer, int key, int scanCode, int action, int modifiers, CallbackInfo ci) {
        if (windowPointer != this.minecraft.getWindow().getWindow()) {
            return;
        }
        this.tsw$endControlledInputContext();
    }

    @Inject(method = "charTyped", at = @At("HEAD"))
    private void tsw$enterControlledInputContextForCharTyped(long windowPointer, int codePoint, int modifiers, CallbackInfo ci) {
        if (windowPointer != this.minecraft.getWindow().getWindow()) {
            return;
        }
        this.tsw$beginControlledInputContext();
    }

    @Inject(method = "charTyped", at = @At("RETURN"))
    private void tsw$exitControlledInputContextForCharTyped(long windowPointer, int codePoint, int modifiers, CallbackInfo ci) {
        if (windowPointer != this.minecraft.getWindow().getWindow()) {
            return;
        }
        this.tsw$endControlledInputContext();
    }

    private void tsw$beginControlledInputContext() {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        if (runtime != null) {
            ClientContextExecution.beginInput(this.minecraft, runtime.controlledContextId());
        }
    }

    private void tsw$endControlledInputContext() {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        if (runtime != null) {
            ClientContextExecution.endInput();
        }
    }
}
