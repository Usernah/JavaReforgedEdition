package net.alnv.javareforged.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.alnv.javareforged.client.MusicHandler;
import net.alnv.javareforged.util.MusicTransitionHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.client.sounds.SoundManager;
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

@Mixin({Minecraft.class})
public abstract class MixinMinecraft {
   @Shadow
   public @Nullable LocalPlayer player;
   @Shadow @Final private MusicManager musicManager;

   @Shadow
   @Final
   private SoundManager soundManager;
   @Unique
   private boolean shouldFadeMusicOnLoad = false;

   @Inject(method = "doWorldLoad", at = @At("HEAD"))
   private void onWorldLoadStart(CallbackInfo ci) {
      if (this.musicManager instanceof MusicHandler musicHandler) {
         musicHandler.moods$setStopGraceTicks(-500);
      }
      // Usamos tu clase de utilidad que es accesible desde TODOS lados
      MusicTransitionHandler.isTransitioning = true;
   }


   @Redirect(
      method = {"getSituationalMusic()Lnet/minecraft/sounds/Music;"},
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
      return this.player.isUnderWater() && self.isPlayingMusic(music);
   }

   @WrapWithCondition(
           method = {
                   "updateScreenAndTick(Lnet/minecraft/client/gui/screens/Screen;)V",
                   "updateLevelInEngines(Lnet/minecraft/client/multiplayer/ClientLevel;)V",
                   "disconnect()V" // Agregamos disconnect por si las moscas
           },
           at = @At(
                   value = "INVOKE",
                   target = "Lnet/minecraft/client/sounds/SoundManager;stop()V"
           )
   )
   private boolean musicmoods$preventGlobalStop(SoundManager instance) {
      // Si devolvemos FALSE, bloqueamos el stop() de Minecraft.
      // Solo permitimos el stop si NO estamos cargando ni en transición.
      return !MusicTransitionHandler.isTransitioning && !this.shouldFadeMusicOnLoad;
   }


}
