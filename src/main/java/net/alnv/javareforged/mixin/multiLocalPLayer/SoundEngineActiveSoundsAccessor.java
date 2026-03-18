package net.alnv.javareforged.mixin.multiLocalPLayer;

import java.util.List;
import java.util.Map;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SoundEngine.class)
public interface SoundEngineActiveSoundsAccessor {
    @Accessor("instanceToChannel")
    Map<SoundInstance, ChannelAccess.ChannelHandle> tsw$getInstanceToChannel();

    @Accessor("queuedSounds")
    Map<SoundInstance, Integer> tsw$getQueuedSounds();

    @Accessor("queuedTickableSounds")
    List<TickableSoundInstance> tsw$getQueuedTickableSounds();
}
