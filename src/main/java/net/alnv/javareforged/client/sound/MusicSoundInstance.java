package net.alnv.javareforged.client.sound;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public class MusicSoundInstance extends FadeableSoundInstance {

   // Constructor original para música de bioma
   public MusicSoundInstance(SoundEvent soundEvent) {
      super(soundEvent, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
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

      this.relative = true; // Para que se escuche global si no tiene coordenadas

      if (fadeIn > 0.0F) {
         this.setFadeIn(fadeIn);
         this.volume = 0.0F;
      }
   }

   public float getDirectVolume() {
      return this.volume;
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
