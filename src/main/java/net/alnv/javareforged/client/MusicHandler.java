package net.alnv.javareforged.client;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.JukeboxSong;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface MusicHandler {

   boolean moods$intrudeMusic(@NotNull Music var1);

   boolean moods$isCurrentlyPlaying(SoundEvent var1);

   Component moods$getCurrentMusicName();

   void moods$setStopGraceTicks(int ticks);

   void moods$setLoadingMode(boolean loading);


}
