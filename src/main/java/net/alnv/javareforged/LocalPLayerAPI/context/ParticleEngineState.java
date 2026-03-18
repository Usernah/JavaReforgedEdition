package net.alnv.javareforged.LocalPLayerAPI.context;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Map;
import java.util.Queue;
import java.util.SortedMap;
import java.util.TreeMap;
import javax.annotation.Nullable;
import net.alnv.javareforged.mixin.multiLocalPLayer.ParticleEngineAccessor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.particles.ParticleGroup;

public final class ParticleEngineState {
    @Nullable
    private final ClientLevel level;
    private final Map<ParticleRenderType, Queue<Particle>> particles;
    private final Queue<?> trackingEmitters;
    private final Queue<Particle> particlesToAdd;
    private final Object2IntOpenHashMap<ParticleGroup> trackedParticleCounts;

    private ParticleEngineState(
        @Nullable ClientLevel level,
        Map<ParticleRenderType, Queue<Particle>> particles,
        Queue<?> trackingEmitters,
        Queue<Particle> particlesToAdd,
        Object2IntOpenHashMap<ParticleGroup> trackedParticleCounts
    ) {
        this.level = level;
        this.particles = particles;
        this.trackingEmitters = trackingEmitters;
        this.particlesToAdd = particlesToAdd;
        this.trackedParticleCounts = trackedParticleCounts;
    }

    public static ParticleEngineState capture(ParticleEngine particleEngine) {
        ParticleEngineAccessor accessor = (ParticleEngineAccessor)particleEngine;
        return new ParticleEngineState(
            accessor.tsw$getLevel(),
            accessor.tsw$getParticles(),
            accessor.tsw$getTrackingEmitters(),
            accessor.tsw$getParticlesToAdd(),
            accessor.tsw$getTrackedParticleCounts()
        );
    }

    public static ParticleEngineState createEmptyLike(ParticleEngine particleEngine, @Nullable ClientLevel level) {
        Comparator<? super ParticleRenderType> comparator = comparatorOf((ParticleEngineAccessor)particleEngine);
        return new ParticleEngineState(
            level,
            new TreeMap<>(comparator),
            new ArrayDeque<>(),
            new ArrayDeque<>(),
            new Object2IntOpenHashMap<>()
        );
    }

    public ParticleEngineState withLevel(@Nullable ClientLevel level) {
        return new ParticleEngineState(level, this.particles, this.trackingEmitters, this.particlesToAdd, this.trackedParticleCounts);
    }

    public void apply(ParticleEngine particleEngine) {
        ParticleEngineAccessor accessor = (ParticleEngineAccessor)particleEngine;
        accessor.tsw$setLevel(this.level);
        accessor.tsw$setParticles(this.particles);
        accessor.tsw$setTrackingEmitters(this.trackingEmitters);
        accessor.tsw$setParticlesToAdd(this.particlesToAdd);
        accessor.tsw$setTrackedParticleCounts(this.trackedParticleCounts);
    }

    @SuppressWarnings("unchecked")
    private static Comparator<? super ParticleRenderType> comparatorOf(ParticleEngineAccessor accessor) {
        Map<ParticleRenderType, Queue<Particle>> particles = accessor.tsw$getParticles();
        if (particles instanceof SortedMap<ParticleRenderType, Queue<Particle>> sortedMap) {
            return sortedMap.comparator();
        }

        return (left, right) -> 0;
    }
}
