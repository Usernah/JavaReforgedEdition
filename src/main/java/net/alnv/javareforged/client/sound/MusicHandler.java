package net.alnv.javareforged.client.sound;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.NotNull;

public interface MusicHandler {

   boolean moods$intrudeMusic(@NotNull Music var1);

   boolean moods$isCurrentlyPlaying(SoundEvent var1);

   Component moods$getCurrentMusicName();

   void moods$setStopGraceTicks(int ticks);

   void moods$setLoadingMode(boolean loading);


}
