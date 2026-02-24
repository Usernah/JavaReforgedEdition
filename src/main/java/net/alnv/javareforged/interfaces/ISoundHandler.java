package net.alnv.javareforged.interfaces;

import net.alnv.javareforged.client.sound.ConfigSoundsLogic;

public interface ISoundHandler {
   void moods$stopMusic();

   void moods$stopSounds();

   void moods$fadeSounds(float var1);

   void moods$clearQueued();

   default boolean moods$onInterceptStop() {
      if (!ConfigSoundsLogic.seamlessTransitions && ConfigSoundsLogic.seamlessSoundTransitions == 0) {
         return true;
      } else {
         this.moods$clearQueued();
         if (ConfigSoundsLogic.seamlessSoundTransitions == 0) {
            this.moods$stopSounds();
         } else {
            this.moods$fadeSounds((float)ConfigSoundsLogic.seamlessSoundTransitions);
         }

         if (!ConfigSoundsLogic.seamlessTransitions) {
            this.moods$stopMusic();
         }

         return false;
      }
   }
}
