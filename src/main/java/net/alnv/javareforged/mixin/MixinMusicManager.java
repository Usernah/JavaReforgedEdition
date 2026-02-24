package net.alnv.javareforged.mixin;

import net.alnv.javareforged.client.MusicHandler;
import net.alnv.javareforged.client.sound.ConfigSoundsLogic;
import net.alnv.javareforged.client.sound.MusicSoundInstance;
import net.alnv.javareforged.util.MusicTransitionHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MusicManager.class)
public abstract class MixinMusicManager implements MusicHandler {

   @Shadow private @Nullable SoundInstance currentMusic;
   @Shadow private int nextSongDelay;
   @Shadow private @Nullable Minecraft minecraft;
   @Shadow private RandomSource random;

   @Unique private MusicSoundInstance fadingOutMusic;
   @Unique private int stopGraceTicks = 0;

   @Override
   public void moods$setStopGraceTicks(int ticks) {
      this.stopGraceTicks = ticks;
   }

   @Overwrite
   public void tick() {
      if (this.minecraft == null) return;

      // ESCUDO DE CARGA: Si es negativo, avanzamos pero NO bloqueamos eternamente
      if (this.stopGraceTicks < 0) {
         this.stopGraceTicks++;
         // Si llegamos a 0 o estamos en el menú, salimos del modo carga
         if (this.minecraft.level == null) this.stopGraceTicks = 0;
         return;
      }

      Music musicInfo = this.minecraft.getSituationalMusic();
      SoundManager soundManager = this.minecraft.getSoundManager();

      // ... lógica de fadingOutMusic ...

      if (this.currentMusic != null) {
         if (!soundManager.isActive(this.currentMusic)) {
            this.stopGraceTicks++;
            if (this.stopGraceTicks > 15) {
               this.clearCurrent();
               this.nextSongDelay = this.deriveNextSongDelay();
               this.stopGraceTicks = 0;
            }
         } else {
            this.stopGraceTicks = 0;
         }
      }

      // --- EL FIX DEL MENÚ ---
      if (musicInfo != null && this.currentMusic == null) {
         // Si estamos en el MENÚ y el delay es infinito, lo bajamos a 1 segundo (20 ticks)
         if (this.minecraft.level == null && this.nextSongDelay > 100) {
            this.nextSongDelay = 20;
         }

         if (this.nextSongDelay > 0) {
            this.nextSongDelay--;
            return;
         }

         this.startPlaying(musicInfo);
         this.nextSongDelay = this.deriveNextSongDelay();
      }
   }


   @Unique
   private int deriveNextSongDelay() {
      if (this.currentMusic == null) {
         return ConfigSoundsLogic.minStartTicks + this.random.nextInt(Math.max(1, ConfigSoundsLogic.maxStartTicks - ConfigSoundsLogic.minStartTicks + 1));
      } else {
         return ConfigSoundsLogic.minDelayTicks + this.random.nextInt(Math.max(1, ConfigSoundsLogic.maxDelayTicks - ConfigSoundsLogic.minDelayTicks + 1));
      }
   }

   @Overwrite
   public void startPlaying(Music music) {
      if (music != null) {
         this.startPlayingCommon(music.getEvent(), 0.0F);
      }
   }

   @Unique
   private void startPlayingFadeIn(Music music) {
      if (music != null) {
         this.startPlayingCommon(music.getEvent(), (float) ConfigSoundsLogic.fadeInTicks);
      }
   }

   @Unique
   private void startPlayingCommon(net.minecraft.core.Holder<SoundEvent> soundEvent, float fadeInTicks) {
      // Al crear un MusicSoundInstance aquí, el Mixin de SoundEngine lo reconocerá automáticamente
      this.currentMusic = new MusicSoundInstance(soundEvent.value(), fadeInTicks);
      this.nextSongDelay = Integer.MAX_VALUE;

      if (this.currentMusic.getSound() != SoundManager.EMPTY_SOUND) {
         this.minecraft.getSoundManager().play(this.currentMusic);
      }
      this.stopGraceTicks = 0;
   }

   @Unique
   private void clearCurrent() {
      this.currentMusic = null;
      this.fadingOutMusic = null;
      this.stopGraceTicks = 0;
   }

   @Inject(method = "stopPlaying()V", at = @At("HEAD"), cancellable = true)
   private void protectStopPlaying(CallbackInfo ci) {
      // Si estamos en el periodo de gracia (-200 ticks),
      // PROHIBIMOS que se ejecute el stopPlaying().
      if (this.stopGraceTicks < 0) {
         ci.cancel();
         System.out.println("[MusicSystem] stopPlaying() BLOCKED during world load.");
      }
   }


}
