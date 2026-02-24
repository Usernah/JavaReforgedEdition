package net.alnv.javareforged.mixin;

import net.alnv.javareforged.interfaces.ISoundHandler;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin({SoundManager.class})
public class MixinSoundManager implements ISoundHandler {
   @Shadow
   @Final
   private SoundEngine soundEngine;

   public void moods$stopMusic() {
      ((ISoundHandler)this.soundEngine).moods$stopMusic();
   }

   public void moods$stopSounds() {
      ((ISoundHandler)this.soundEngine).moods$stopSounds();
   }

   public void moods$fadeSounds(float ticks) {
      ((ISoundHandler)this.soundEngine).moods$fadeSounds(ticks);
   }

   public void moods$clearQueued() {
      ((ISoundHandler)this.soundEngine).moods$clearQueued();
   }
}
