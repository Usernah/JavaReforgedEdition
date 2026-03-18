package net.alnv.javareforged.mixin;

import net.alnv.javareforged.screens.MainScreen;
import net.alnv.javareforged.util.LocalPlayerRuntimeCompat;
import net.alnv.javareforged.util.WorldLoadScreenBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ReceivingLevelScreen.class)
public abstract class MixinReceivingLevelScreen {

    @Inject(method = "render", at = @At("TAIL"))
    private void nfml$renderMainScreenAbove(GuiGraphics gui, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (LocalPlayerRuntimeCompat.isActive(Minecraft.getInstance())) {
            WorldLoadScreenBridge.clear();
            return;
        }

        MainScreen retainedMainScreen = WorldLoadScreenBridge.getRetained();
        if (retainedMainScreen != null) {
            retainedMainScreen.render(gui, mouseX, mouseY, partialTick);
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void nfml$tickRetainedMainScreen(CallbackInfo ci) {
        if (LocalPlayerRuntimeCompat.isActive(Minecraft.getInstance())) {
            WorldLoadScreenBridge.clear();
            return;
        }

        MainScreen retainedMainScreen = WorldLoadScreenBridge.getRetained();
        if (retainedMainScreen != null) {
            retainedMainScreen.tick();
        }
    }

    @Inject(method = "onClose", at = @At("TAIL"))
    private void nfml$clearRetainedOnClose(CallbackInfo ci) {
        WorldLoadScreenBridge.clear();
    }
}
