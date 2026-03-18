package net.alnv.javareforged.mixin;

import net.alnv.javareforged.LocalPLayerAPI.context.ClientRuntimeStateAccess;
import net.alnv.javareforged.client.sound.ConfigSoundsLogic;
import net.alnv.javareforged.client.sound.MusicHandler;
import net.alnv.javareforged.client.sound.MusicSoundInstance;
import net.alnv.javareforged.util.MusicTransitionHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Overwrite;
import org.jetbrains.annotations.NotNull;

import net.minecraft.util.RandomSource;

@Mixin(MusicManager.class)
public abstract class MixinMusicManager implements MusicHandler {

   @Shadow private @Nullable SoundInstance currentMusic;
   @Shadow private int nextSongDelay;
   @Shadow private Minecraft minecraft;
   @Shadow private RandomSource random;

   @Unique private int stopGraceTicks = 0;
   @Unique private boolean loadingMode = false;
   @Unique private boolean fadeInNextTrack = false;

   @Override
   public void moods$setStopGraceTicks(int ticks) {
      this.stopGraceTicks = Math.max(0, ticks);
   }

   @Override
   public void moods$setLoadingMode(boolean loading) {
      if (this.loadingMode && !loading) {
         this.fadeInNextTrack = true;
      }

      this.loadingMode = loading;
   }

   @Override
   public boolean moods$intrudeMusic(@NotNull Music music) {
      if (this.currentMusic != null) {
         this.fadeOutCurrentMusic(this.minecraft.getSoundManager(), music);
      }

      this.nextSongDelay = 0;
      return true;
   }

   @Override
   public boolean moods$isCurrentlyPlaying(SoundEvent soundEvent) {
      return this.currentMusic != null && this.currentMusic.getLocation().equals(soundEvent.getLocation());
   }

   @Override
   public Component moods$getCurrentMusicName() {
      return this.currentMusic == null ? Component.empty() : Component.literal(this.currentMusic.getLocation().toString());
   }

   @Overwrite
   public void tick() {
      if (this.minecraft == null) return;

      Music musicInfo = net.neoforged.neoforge.client.ClientHooks.selectMusic(this.minecraft.getSituationalMusic(), this.currentMusic);
      SoundManager soundManager = this.minecraft.getSoundManager();
      boolean protectDuringLoad = this.loadingMode || MusicTransitionHandler.shouldProtectWorldLoadAudio();

      if (musicInfo == null) {
         if (!protectDuringLoad && this.currentMusic != null && this.stopGraceTicks <= 0) {
            soundManager.stop(this.currentMusic);
            this.currentMusic = null;
         }
         this.nextSongDelay = 0;
         return;
      }

      if (this.currentMusic != null) {
         if (!this.isCurrentTrackStillValid(musicInfo) && musicInfo.replaceCurrentMusic() && !protectDuringLoad && this.stopGraceTicks <= 0) {
            this.fadeOutCurrentMusic(soundManager, musicInfo);
         }

         if (!soundManager.isActive(this.currentMusic)) {
            this.clearCurrent();
            this.nextSongDelay = Math.min(this.nextSongDelay, this.deriveNextSongDelay(true));
         }
      }

      if (protectDuringLoad) {
         return;
      }

      if (this.stopGraceTicks > 0) {
         this.stopGraceTicks--;
      }

      this.nextSongDelay = Math.min(this.nextSongDelay, this.resolveMaxDelay(musicInfo));
      if (this.currentMusic == null) {
         if (this.nextSongDelay > 0) {
            this.nextSongDelay--;
            return;
         }

         this.startPlaying(musicInfo);
         this.nextSongDelay = this.deriveNextSongDelay(false);
      }
   }


   @Unique
   private int deriveNextSongDelay(boolean afterTrackEnded) {
      int minTicks = afterTrackEnded ? this.getConfiguredMinDelayTicks() : this.getConfiguredMinStartTicks();
      int maxTicks = afterTrackEnded ? this.getConfiguredMaxDelayTicks() : this.getConfiguredMaxStartTicks();

      return minTicks + this.random.nextInt(Math.max(1, maxTicks - minTicks + 1));
   }

   @Unique
   private int getConfiguredMinStartTicks() {
      return ClientRuntimeStateAccess.level(this.minecraft) == null ? ConfigSoundsLogic.menuMinStartTicks : ConfigSoundsLogic.minStartTicks;
   }

   @Unique
   private int getConfiguredMaxStartTicks() {
      return ClientRuntimeStateAccess.level(this.minecraft) == null ? ConfigSoundsLogic.menuMaxStartTicks : ConfigSoundsLogic.maxStartTicks;
   }

   @Unique
   private int getConfiguredMinDelayTicks() {
      return ClientRuntimeStateAccess.level(this.minecraft) == null ? ConfigSoundsLogic.menuMinDelayTicks : ConfigSoundsLogic.minDelayTicks;
   }

   @Unique
   private int getConfiguredMaxDelayTicks() {
      return ClientRuntimeStateAccess.level(this.minecraft) == null ? ConfigSoundsLogic.menuMaxDelayTicks : ConfigSoundsLogic.maxDelayTicks;
   }

   @Unique
   private int clampConfiguredMax(int configuredMax, int vanillaMax) {
      return Math.max(1, Math.min(configuredMax, Math.max(1, vanillaMax)));
   }

   @Unique
   private int getMinimumGapBeforeReplacement(Music nextMusic) {
      return Math.max(20, Mth.nextInt(this.random, 0, Math.max(1, nextMusic.getMinDelay() / 2)));
   }

   @Unique
   private int getConfiguredDelayAfterReplacement(Music nextMusic) {
      return Math.min(this.deriveNextSongDelay(true), this.getMinimumGapBeforeReplacement(nextMusic));
   }

   @Unique
   private int resolveConfiguredMaxDelay() {
      return this.currentMusic == null ? this.getConfiguredMaxStartTicks() : this.getConfiguredMaxDelayTicks();
   }

   @Unique
   private int resolveMaxDelay(Music music) {
      return this.clampConfiguredMax(this.resolveConfiguredMaxDelay(), music.getMaxDelay());
   }

   @Unique
   private boolean isCurrentTrackStillValid(Music music) {
      return this.currentMusic != null && music.getEvent().value().getLocation().equals(this.currentMusic.getLocation());
   }

   @Unique
   private void fadeOutCurrentMusic(SoundManager soundManager, Music nextMusic) {
      if (this.currentMusic instanceof MusicSoundInstance musicSound) {
         musicSound.setFadeOut((float) ConfigSoundsLogic.fadeOutTicks);
      } else {
         soundManager.stop(this.currentMusic);
      }

      this.nextSongDelay = this.getConfiguredDelayAfterReplacement(nextMusic);
      this.stopGraceTicks = Math.max(this.stopGraceTicks, ConfigSoundsLogic.fadeOutTicks);
   }

   @Overwrite
   public void startPlaying(Music music) {
      if (music != null) {
         float fadeInTicks = this.fadeInNextTrack ? (float) ConfigSoundsLogic.fadeInTicks : 0.0F;
         this.fadeInNextTrack = false;
         this.startPlayingCommon(music.getEvent(), fadeInTicks);
      }
   }

   @Unique
   private void startPlayingCommon(net.minecraft.core.Holder<SoundEvent> soundEvent, float fadeInTicks) {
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
      this.stopGraceTicks = 0;
   }
}
