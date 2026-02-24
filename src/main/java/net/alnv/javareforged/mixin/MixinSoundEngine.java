package net.alnv.javareforged.mixin;

import com.mojang.blaze3d.audio.Channel;
import net.alnv.javareforged.interfaces.ISoundHandler;
import net.alnv.javareforged.client.sound.ConfigSoundsLogic;
import net.alnv.javareforged.client.sound.MusicSoundInstance;
import java.util.*;

import net.alnv.javareforged.util.MusicTransitionHandler;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundEngine.class)
public abstract class MixinSoundEngine implements ISoundHandler {

   @Shadow @Final private Map<SoundInstance, ChannelAccess.ChannelHandle> instanceToChannel;
   @Shadow @Final private Map<SoundInstance, Integer> queuedSounds;
   @Shadow @Final private List<TickableSoundInstance> queuedTickableSounds;
   @Shadow private boolean loaded;

   @Unique private final List<TickableSoundInstance> tickingWhilePaused = new ArrayList<>();

   @Shadow public abstract void stop(SoundInstance sound);
   @Shadow protected abstract float calculateVolume(SoundInstance sound);
   @Shadow protected abstract float calculatePitch(SoundInstance sound);
   @Shadow public abstract void play(SoundInstance sound);

   @Inject(method = "stopAll()V", at = @At("HEAD"), cancellable = true)
   private void protectMusicOnLoad(CallbackInfo ci) {
      // Si estamos en transición (cargando mundo), cancelamos la limpieza total
      if (MusicTransitionHandler.isTransitioning) {
         ci.cancel();
         System.out.println("[SoundEngine] stopAll CANCELLED during world load.");
      }
   }

   @Inject(method = "reload()V", at = @At("HEAD"), cancellable = true)
   private void protectMusicOnReload(CallbackInfo ci) {
      // Si estamos cargando el mundo (isTransitioning), prohibimos el reinicio del motor
      if (MusicTransitionHandler.isTransitioning) {
         ci.cancel();
         System.out.println("[SoundEngine] RELOAD BLOCKED: Sobreviviendo a la carga inicial.");
      }
   }



   // ============================================================
   // INTERCEPTOR DE COMANDOS Y AMBIENTE
   // ============================================================
   @Inject(method = "play", at = @At("HEAD"), cancellable = true)
   private void onPlayInterceptor(SoundInstance sound, CallbackInfo ci) {
      // Si ya es nuestra clase, no hacemos nada (evita bucle infinito)
      if (sound instanceof MusicSoundInstance || !this.loaded) return;

      // Si el sonido es de tipo MUSIC (comandos), AMBIENT o RECORDS (discos)
      if (sound.getSource() == SoundSource.MUSIC ||
              sound.getSource() == SoundSource.AMBIENT ||
              sound.getSource() == SoundSource.RECORDS) {

         ci.cancel(); // Cancelamos el sonido original

         // Lo convertimos a tu clase con soporte para FADE
         MusicSoundInstance custom = new MusicSoundInstance(sound.getLocation(), sound.getSource(), (float) ConfigSoundsLogic.fadeInTicks);

         // Copiamos propiedades básicas para que no se rompa la posición
         // (Asegúrate de que MusicSoundInstance pueda manejar esto)
         this.play(custom);
      }
   }

   @Inject(method = "tick(Z)V", at = @At("TAIL"))
   private void tickHook(boolean paused, CallbackInfo ci) {
      if (paused) {
         Iterator<TickableSoundInstance> iterator = this.tickingWhilePaused.iterator();
         while (iterator.hasNext()) {
            TickableSoundInstance sound = iterator.next();
            if (!sound.canPlaySound()) {
               this.stop(sound);
               iterator.remove();
            } else {
               sound.tick();
               if (sound.isStopped()) {
                  this.stop(sound);
                  iterator.remove();
               } else {
                  ChannelAccess.ChannelHandle handle = this.instanceToChannel.get(sound);
                  if (handle != null) this.tickSound(sound, handle);
               }
            }
         }
      }
   }

   @Inject(method = "pause()V", at = @At("HEAD"), cancellable = true)
   private void onPause(CallbackInfo ci) {
      if (!ConfigSoundsLogic.allowPausingMusic) {
         ci.cancel();
         for (Map.Entry<SoundInstance, ChannelAccess.ChannelHandle> entry : this.instanceToChannel.entrySet()) {
            if (entry.getKey() instanceof MusicSoundInstance) {
               this.tickingWhilePaused.add((TickableSoundInstance) entry.getKey());
            } else {
               entry.getValue().execute(Channel::pause);
            }
         }
      }
   }

   @Inject(method = "resume()V", at = @At("HEAD"))
   private void onResume(CallbackInfo ci) { this.tickingWhilePaused.clear(); }

   @Unique
   private void tickSound(SoundInstance sound, ChannelAccess.ChannelHandle handle) {
      if (sound instanceof MusicSoundInstance music) {
         float v = this.calculateVolume(music);
         float p = this.calculatePitch(music);
         handle.execute(channel -> {
            channel.setVolume(v);
            channel.setPitch(p);
         });
      }
   }

   // --- Implementación de ISoundHandler ---
   @Override
   public void moods$stopMusic() {
      if (this.loaded) {
         instanceToChannel.forEach((s, h) -> {
            if (s instanceof MusicSoundInstance) h.execute(Channel::stop);
         });
      }
   }

   @Override
   public void moods$fadeSounds(float ticks) {
      if (this.loaded) {
         instanceToChannel.forEach((s, h) -> {
            if (s instanceof MusicSoundInstance m) m.setFadeOut(ticks);
         });
      }
   }

   @Override public void moods$stopSounds() { /* Lógica de stop no-música */ }
   @Override public void moods$clearQueued() { this.queuedSounds.clear(); this.queuedTickableSounds.clear(); }
}
