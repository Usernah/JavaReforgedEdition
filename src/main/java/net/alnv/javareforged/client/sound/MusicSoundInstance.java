package net.alnv.javareforged.client.sound;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.concurrent.CompletableFuture;

public class MusicSoundInstance extends FadeableSoundInstance {
   private SoundInstance delegate;
   private boolean delegateInitialized;

   // Constructor original para música de bioma
   public MusicSoundInstance(SoundEvent soundEvent) {
      super(soundEvent, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
      this.delegate = null;
      this.delegateInitialized = true;
      this.relative = true;
   }

   // Constructor original con Fade
   public MusicSoundInstance(SoundEvent soundEvent, float fadeIn) {
      this(soundEvent);
      if (fadeIn > 0.0F) {
         this.setFadeIn(fadeIn);
         this.volume = 0.0F;
      }
   }

   // NUEVO CONSTRUCTOR: Para Comandos y Ambiente
   // Este es el que resuelve el error "Cannot resolve constructor"
   public MusicSoundInstance(ResourceLocation location, SoundSource source, float fadeIn) {
      // Creamos un evento de sonido a partir de la ubicación (ResourceLocation)
      super(SoundEvent.createVariableRangeEvent(location), source, SoundInstance.createUnseededRandom());
      this.delegate = null;
      this.delegateInitialized = true;

      this.relative = source == SoundSource.MUSIC;

      if (fadeIn > 0.0F) {
         this.setFadeIn(fadeIn);
         this.volume = 0.0F;
      }
   }

   public MusicSoundInstance(SoundInstance original, float fadeIn) {
      this(original.getLocation(), original.getSource(), fadeIn);
      this.delegate = original;
      this.delegateInitialized = false;
      this.x = original.getX();
      this.y = original.getY();
      this.z = original.getZ();
      this.looping = original.isLooping();
      this.delay = original.getDelay();
      this.attenuation = original.getAttenuation();
      this.relative = original.isRelative();
   }

   public float getDirectVolume() {
      return this.volume;
   }

   @Override
   public WeighedSoundEvents resolve(SoundManager handler) {
      if (this.delegate != null) {
         WeighedSoundEvents resolved = this.delegate.resolve(handler);
         this.sound = this.delegate.getSound();
         if (!this.delegateInitialized) {
            this.maxVolume = this.delegate.getVolume();
            this.volume = this.fadeIn > 0.0F ? 0.0F : this.maxVolume;
            this.pitch = this.delegate.getPitch();
            this.delegateInitialized = true;
         }
         return resolved;
      }

      return super.resolve(handler);
   }

   @Override
   public float getVolume() {
      return this.volume;
   }

   @Override
   public float getPitch() {
      return this.pitch;
   }

   @Override
   public boolean canStartSilent() {
      return this.delegate != null ? this.delegate.canStartSilent() || super.canStartSilent() : super.canStartSilent();
   }

   @Override
   public boolean canPlaySound() {
      return this.delegate == null || this.delegate.canPlaySound();
   }

   @Override
   public CompletableFuture<net.minecraft.client.sounds.AudioStream> getStream(SoundBufferLibrary soundBuffers, net.minecraft.client.resources.sounds.Sound sound, boolean looping) {
      return this.delegate != null ? this.delegate.getStream(soundBuffers, sound, looping) : super.getStream(soundBuffers, sound, looping);
   }

   @Override
   public String toString() {
      return "MusicSoundInstance{fadeOut=" + this.fadeOut +
              ", fadeIn=" + this.fadeIn +
              ", source=" + this.source +
              ", location=" + this.location +
              ", volume=" + this.volume + "}";
   }
}
