package net.alnv.javareforged.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.alnv.javareforged.client.sound.ConfigSoundsLogic;
import net.alnv.javareforged.client.sound.MusicHandler;
import net.alnv.javareforged.interfaces.ISoundHandler;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientRuntimeStateAccess;
import net.alnv.javareforged.layouts.overlays.ThreadOverlay;
import net.alnv.javareforged.screens.MainScreen;
import net.alnv.javareforged.util.LocalPlayerRuntimeCompat;
import net.alnv.javareforged.util.MusicTransitionHandler;
import net.alnv.javareforged.util.WorldLoadScreenBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.Music;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MixinMinecraft {
    @Shadow
    public @Nullable LocalPlayer player;

    @Shadow
    public @Nullable ClientLevel level;

    @Shadow
    @Final
    private MusicManager musicManager;

    @Shadow
    @Final
    private SoundManager soundManager;

    @Unique
    private boolean shouldFadeMusicOnLoad = false;

    @Inject(method = "doWorldLoad", at = @At("HEAD"))
    private void onWorldLoadStart(CallbackInfo ci) {
        if (this.musicManager instanceof MusicHandler musicHandler) {
            musicHandler.moods$setLoadingMode(true);
            musicHandler.moods$setStopGraceTicks(Math.max(20, ConfigSoundsLogic.fadeOutTicks));
        }
        this.shouldFadeMusicOnLoad = false;
        MusicTransitionHandler.beginWorldLoad();
    }

    @Inject(method = "setLevel", at = @At("TAIL"))
    private void onWorldLoadFinished(ClientLevel level, ReceivingLevelScreen.Reason reason, CallbackInfo ci) {
        if (this.musicManager instanceof MusicHandler musicHandler) {
            musicHandler.moods$setLoadingMode(false);
            musicHandler.moods$setStopGraceTicks(0);
        }

        this.shouldFadeMusicOnLoad = false;
        MusicTransitionHandler.finishWorldLoad();
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", at = @At("HEAD"))
    private void onDisconnectStart(Screen nextScreen, boolean keepResourcePacks, CallbackInfo ci) {
        ClientLevel activeLevel = ClientRuntimeStateAccess.level((Minecraft)(Object)this);
        if (activeLevel != null && this.soundManager instanceof ISoundHandler soundHandler) {
            this.shouldFadeMusicOnLoad = true;
            soundHandler.moods$clearQueued();
            soundHandler.moods$fadeSounds((float) ConfigSoundsLogic.fadeOutTicks);
        } else {
            this.shouldFadeMusicOnLoad = false;
        }

        if (this.musicManager instanceof MusicHandler musicHandler) {
            musicHandler.moods$setLoadingMode(false);
            musicHandler.moods$setStopGraceTicks(0);
        }

        MusicTransitionHandler.clear();
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", at = @At("TAIL"))
    private void onDisconnectFinished(Screen nextScreen, boolean keepResourcePacks, CallbackInfo ci) {
        this.shouldFadeMusicOnLoad = false;
    }

    @Redirect(
            method = "getSituationalMusic()Lnet/minecraft/sounds/Music;",
            at = @At(
                    value = "INVOKE",
                    ordinal = 0,
                    slice = "underWaterMusicManager",
                    target = "Lnet/minecraft/client/sounds/MusicManager;isPlayingMusic(Lnet/minecraft/sounds/Music;)Z"
            ),
            slice = @Slice(
                    id = "underWaterMusicManager",
                    from = @At(
                            value = "FIELD",
                            target = "Lnet/minecraft/sounds/Musics;UNDER_WATER:Lnet/minecraft/sounds/Music;"
                    )
            )
    )
    private boolean musicmoods$checkPlayer(MusicManager self, Music music) {
        LocalPlayer activePlayer = ClientRuntimeStateAccess.player((Minecraft)(Object)this);
        return activePlayer != null && activePlayer.isUnderWater() && self.isPlayingMusic(music);
    }

    @WrapWithCondition(
            method = {
                    "updateScreenAndTick(Lnet/minecraft/client/gui/screens/Screen;)V",
                    "updateLevelInEngines(Lnet/minecraft/client/multiplayer/ClientLevel;)V",
                    "disconnect()V"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/sounds/SoundManager;stop()V"
            )
    )
    private boolean musicmoods$preventGlobalStop(SoundManager instance) {
        return !MusicTransitionHandler.shouldProtectWorldLoadAudio() && !this.shouldFadeMusicOnLoad;
    }

    @Redirect(
            method = "doWorldLoad",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;disconnect()V"
            )
    )
    private void nfml$preserveMenuScreenOnWorldLoadDisconnect(Minecraft mc) {
        if (LocalPlayerRuntimeCompat.isActive(mc)) {
            ClientLevel activeLevel = ClientRuntimeStateAccess.level(mc);
            LocalPlayer activePlayer = ClientRuntimeStateAccess.player(mc);
            if (activeLevel == null && activePlayer == null) {
                return;
            }
            mc.disconnect();
            return;
        }

        // Solo desconectamos si realmente estamos saliendo de un mundo activo.
        if (mc.level == null && mc.player == null) {
            return;
        }
        mc.disconnect();
    }

    @Redirect(
            method = "doWorldLoad",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V",
                    ordinal = 0
            )
    )
    private void nfml$stopVanillaSetScreen(Minecraft mc, Screen screen) {
        if (LocalPlayerRuntimeCompat.isActive(mc)) {
            WorldLoadScreenBridge.clear();
            mc.setScreen(screen);
            return;
        }

        if (screen instanceof LevelLoadingScreen) {
            if (mc.screen instanceof MainScreen) {
                ThreadOverlay.setSharedMessage(Component.literal("Cargando Mundo"));
            }
            return;
        }

        mc.setScreen(screen);
    }

    @Redirect(
            method = "updateScreenAndTick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private void nfml$stopReceivingLevelScreenInUpdateScreenAndTick(Minecraft mc, Screen screen) {
        if (LocalPlayerRuntimeCompat.isActive(mc)) {
            WorldLoadScreenBridge.clear();
            mc.setScreen(screen);
            return;
        }

        if (screen instanceof ReceivingLevelScreen) {
            // updateScreenAndTick recibe ReceivingLevelScreen desde Minecraft#setLevel.
            if (mc.screen instanceof MainScreen) {
                ThreadOverlay.setSharedMessage(Component.literal("Entrando al Mundo..."));
                return;
            }
        }

        mc.setScreen(screen);
    }
}
