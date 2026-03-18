package net.alnv.javareforged.mixin.multiLocalPLayer;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.Map;
import java.util.Queue;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.particles.ParticleGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ParticleEngine.class)
public interface ParticleEngineAccessor {
    @Accessor("level")
    @Nullable
    ClientLevel tsw$getLevel();

    @Accessor("level")
    void tsw$setLevel(@Nullable ClientLevel level);

    @Accessor("particles")
    Map<ParticleRenderType, Queue<Particle>> tsw$getParticles();

    @Accessor("particles")
    @Mutable
    void tsw$setParticles(Map<ParticleRenderType, Queue<Particle>> particles);

    @Accessor("trackingEmitters")
    Queue<?> tsw$getTrackingEmitters();

    @Accessor("trackingEmitters")
    @Mutable
    void tsw$setTrackingEmitters(Queue<?> trackingEmitters);

    @Accessor("particlesToAdd")
    Queue<Particle> tsw$getParticlesToAdd();

    @Accessor("particlesToAdd")
    @Mutable
    void tsw$setParticlesToAdd(Queue<Particle> particlesToAdd);

    @Accessor("trackedParticleCounts")
    Object2IntOpenHashMap<ParticleGroup> tsw$getTrackedParticleCounts();

    @Accessor("trackedParticleCounts")
    @Mutable
    void tsw$setTrackedParticleCounts(Object2IntOpenHashMap<ParticleGroup> trackedParticleCounts);
}
