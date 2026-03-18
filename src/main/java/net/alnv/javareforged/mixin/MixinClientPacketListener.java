package net.alnv.javareforged.mixin;

import net.alnv.javareforged.layouts.overlays.ThreadOverlay;
import net.alnv.javareforged.screens.MainScreen;
import net.alnv.javareforged.util.LocalPlayerRuntimeCompat;
import net.alnv.javareforged.util.WorldLoadScreenBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ClientPacketListener.class)
public abstract class MixinClientPacketListener {

    @Redirect(
            method = "startWaitingForNewLevel(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/gui/screens/ReceivingLevelScreen$Reason;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/resources/ResourceKey;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private void nfml$stopReceivingLevelScreenInStartWaitingForNewLevel(Minecraft mc, Screen screen) {
        if (LocalPlayerRuntimeCompat.isActive(mc)) {
            WorldLoadScreenBridge.clear();
            mc.setScreen(screen);
            return;
        }

        if (screen instanceof ReceivingLevelScreen) {
            // startWaitingForNewLevel abre ReceivingLevelScreen durante login/respawn.
            if (mc.screen instanceof MainScreen mainScreen) {
                ThreadOverlay.setSharedMessage(Component.literal("Preparando Terreno..."));
                WorldLoadScreenBridge.retain(mainScreen);
            } else {
                WorldLoadScreenBridge.clear();
            }
        }

        mc.setScreen(screen);
    }
}
