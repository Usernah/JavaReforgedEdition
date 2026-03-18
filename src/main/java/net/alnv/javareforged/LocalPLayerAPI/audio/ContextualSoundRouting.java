package net.alnv.javareforged.LocalPLayerAPI.audio;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContext;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextExecution;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextManager;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextSession;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.alnv.javareforged.mixin.multiLocalPLayer.SoundEngineActiveSoundsAccessor;
import net.alnv.javareforged.mixin.multiLocalPLayer.SoundManagerEngineAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class ContextualSoundRouting {
    private static final Set<SoundSource> SPATIAL_SOURCES = EnumSet.of(
        SoundSource.AMBIENT,
        SoundSource.BLOCKS,
        SoundSource.HOSTILE,
        SoundSource.NEUTRAL,
        SoundSource.PLAYERS,
        SoundSource.RECORDS,
        SoundSource.WEATHER
    );

    private ContextualSoundRouting() {
    }

    @Nullable
    public static SoundInstance route(Minecraft minecraft, @Nullable SoundInstance sound) {
        if (sound == null || sound instanceof ContextualWrappedSoundInstance) {
            return sound;
        }

        Integer clientContextId = secondaryContextId(minecraft);
        if (clientContextId == null) {
            return sound;
        }

        boolean transformSpatially = SPATIAL_SOURCES.contains(sound.getSource()) && !sound.isRelative();
        if (sound instanceof TickableSoundInstance tickableSound) {
            return new RoutedTickableSoundInstance(minecraft, clientContextId, tickableSound, transformSpatially);
        }
        return new RoutedSoundInstance(minecraft, clientContextId, sound, transformSpatially);
    }

    public static void stopExact(SoundManager soundManager, Minecraft minecraft, SoundInstance sound) {
        SoundEngine soundEngine = ((SoundManagerEngineAccessor)soundManager).tsw$getSoundEngine();
        Integer clientContextId = currentContextId(minecraft);
        if (clientContextId == null || !splitActive(minecraft)) {
            soundEngine.stop(sound);
            return;
        }

        boolean stopped = false;
        for (SoundInstance activeSound : activeSounds(soundEngine)) {
            if (!belongsToContext(activeSound, clientContextId)) {
                continue;
            }
            if (activeSound == sound || delegateOf(activeSound) == sound) {
                soundEngine.stop(activeSound);
                stopped = true;
            }
        }
        stopped |= removeQueuedExact(soundEngine, clientContextId, sound);
        if (!stopped && clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            soundEngine.stop(sound);
        }
    }

    public static void stopMatching(
        SoundManager soundManager,
        Minecraft minecraft,
        @Nullable ResourceLocation soundName,
        @Nullable SoundSource source
    ) {
        SoundEngine soundEngine = ((SoundManagerEngineAccessor)soundManager).tsw$getSoundEngine();
        Integer clientContextId = currentContextId(minecraft);
        if (clientContextId == null || !splitActive(minecraft)) {
            soundEngine.stop(soundName, source);
            return;
        }

        for (SoundInstance activeSound : activeSounds(soundEngine)) {
            if (!belongsToContext(activeSound, clientContextId)) {
                continue;
            }
            if (source != null && activeSound.getSource() != source) {
                continue;
            }
            if (soundName != null && !activeSound.getLocation().equals(soundName)) {
                continue;
            }
            soundEngine.stop(activeSound);
        }
        removeQueuedMatching(soundEngine, clientContextId, soundName, source);
    }

    public static void stopContextSounds(Minecraft minecraft, int clientContextId) {
        if (!splitActive(minecraft)) {
            return;
        }

        SoundManager soundManager = minecraft.getSoundManager();
        SoundEngine soundEngine = ((SoundManagerEngineAccessor)soundManager).tsw$getSoundEngine();
        for (SoundInstance activeSound : activeSounds(soundEngine)) {
            if (belongsToContext(activeSound, clientContextId)) {
                soundEngine.stop(activeSound);
            }
        }
        removeQueuedMatching(soundEngine, clientContextId, null, null);
    }

    @Nullable
    private static Integer currentContextId(Minecraft minecraft) {
        if (!(minecraft instanceof MinecraftHostBridge hostBridge)) {
            return null;
        }
        ClientHostRuntime runtime = hostBridge.tsw$getClientHostRuntime();
        if (runtime == null) {
            return null;
        }
        Integer currentContextId = ClientContextExecution.currentContextId();
        if (currentContextId != null) {
            return currentContextId;
        }
        if (runtime.visibleContextIds().size() > 1) {
            return ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
        }
        return null;
    }

    @Nullable
    private static Integer secondaryContextId(Minecraft minecraft) {
        Integer clientContextId = currentContextId(minecraft);
        if (clientContextId == null || clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            return null;
        }
        if (!(minecraft instanceof MinecraftHostBridge hostBridge)) {
            return null;
        }
        ClientHostRuntime runtime = hostBridge.tsw$getClientHostRuntime();
        if (runtime == null || runtime.visibleContextIds().size() <= 1) {
            return null;
        }
        ClientContextSession session = runtime.sessionForContext(clientContextId);
        return session != null && session.isSecondary() ? clientContextId : null;
    }

    private static boolean splitActive(Minecraft minecraft) {
        if (!(minecraft instanceof MinecraftHostBridge hostBridge)) {
            return false;
        }
        ClientHostRuntime runtime = hostBridge.tsw$getClientHostRuntime();
        return runtime != null && runtime.visibleContextIds().size() > 1;
    }

    private static boolean belongsToContext(SoundInstance sound, int clientContextId) {
        if (sound instanceof ContextualWrappedSoundInstance wrappedSound) {
            return wrappedSound.tsw$contextId() == clientContextId;
        }
        return clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
    }

    @Nullable
    private static SoundInstance delegateOf(SoundInstance sound) {
        if (sound instanceof ContextualWrappedSoundInstance wrappedSound) {
            return wrappedSound.tsw$delegate();
        }
        return null;
    }

    private static List<SoundInstance> activeSounds(SoundEngine soundEngine) {
        return new ArrayList<>(((SoundEngineActiveSoundsAccessor)soundEngine).tsw$getInstanceToChannel().keySet());
    }

    private static boolean removeQueuedExact(SoundEngine soundEngine, int clientContextId, SoundInstance sound) {
        boolean removed = false;
        SoundEngineActiveSoundsAccessor accessor = (SoundEngineActiveSoundsAccessor)soundEngine;
        Iterator<SoundInstance> queuedSounds = accessor.tsw$getQueuedSounds().keySet().iterator();
        while (queuedSounds.hasNext()) {
            SoundInstance queuedSound = queuedSounds.next();
            if (belongsToContext(queuedSound, clientContextId) && (queuedSound == sound || delegateOf(queuedSound) == sound)) {
                queuedSounds.remove();
                removed = true;
            }
        }

        Iterator<TickableSoundInstance> queuedTickableSounds = accessor.tsw$getQueuedTickableSounds().iterator();
        while (queuedTickableSounds.hasNext()) {
            TickableSoundInstance queuedSound = queuedTickableSounds.next();
            if (belongsToContext(queuedSound, clientContextId) && (queuedSound == sound || delegateOf(queuedSound) == sound)) {
                queuedTickableSounds.remove();
                removed = true;
            }
        }
        return removed;
    }

    private static void removeQueuedMatching(
        SoundEngine soundEngine,
        int clientContextId,
        @Nullable ResourceLocation soundName,
        @Nullable SoundSource source
    ) {
        SoundEngineActiveSoundsAccessor accessor = (SoundEngineActiveSoundsAccessor)soundEngine;
        Iterator<SoundInstance> queuedSounds = accessor.tsw$getQueuedSounds().keySet().iterator();
        while (queuedSounds.hasNext()) {
            SoundInstance queuedSound = queuedSounds.next();
            if (matches(queuedSound, clientContextId, soundName, source)) {
                queuedSounds.remove();
            }
        }

        Iterator<TickableSoundInstance> queuedTickableSounds = accessor.tsw$getQueuedTickableSounds().iterator();
        while (queuedTickableSounds.hasNext()) {
            TickableSoundInstance queuedSound = queuedTickableSounds.next();
            if (matches(queuedSound, clientContextId, soundName, source)) {
                queuedTickableSounds.remove();
            }
        }
    }

    private static boolean matches(
        SoundInstance sound,
        int clientContextId,
        @Nullable ResourceLocation soundName,
        @Nullable SoundSource source
    ) {
        if (!belongsToContext(sound, clientContextId)) {
            return false;
        }
        if (source != null && sound.getSource() != source) {
            return false;
        }
        return soundName == null || sound.getLocation().equals(soundName);
    }

    private static boolean isContextAlive(Minecraft minecraft, int clientContextId) {
        if (!(minecraft instanceof MinecraftHostBridge hostBridge)) {
            return false;
        }
        ClientHostRuntime runtime = hostBridge.tsw$getClientHostRuntime();
        if (runtime == null) {
            return false;
        }
        ClientContextSession session = runtime.sessionForContext(clientContextId);
        if (session == null || !session.isConnected()) {
            return false;
        }
        return resolveCamera(runtime, clientContextId) != null;
    }

    @Nullable
    private static Entity resolveCamera(ClientHostRuntime runtime, int clientContextId) {
        ClientContext context = runtime.contextManager().getOrCreateContext(clientContextId);
        Entity camera = context.cameraEntity();
        if (camera != null && !camera.isRemoved()) {
            return camera;
        }
        if (context.player() != null && !context.player().isRemoved()) {
            return context.player();
        }
        return null;
    }

    private static Vec3 relativePosition(Minecraft minecraft, int clientContextId, SoundInstance sound) {
        if (!(minecraft instanceof MinecraftHostBridge hostBridge)) {
            return new Vec3(sound.getX(), sound.getY(), sound.getZ());
        }
        ClientHostRuntime runtime = hostBridge.tsw$getClientHostRuntime();
        if (runtime == null) {
            return new Vec3(sound.getX(), sound.getY(), sound.getZ());
        }

        Entity camera = resolveCamera(runtime, clientContextId);
        if (camera == null) {
            return Vec3.ZERO;
        }

        Vec3 cameraPos = camera.getEyePosition();
        Vec3 look = camera.getViewVector(1.0F).normalize();
        Vec3 up = camera.getUpVector(1.0F).normalize();
        Vec3 right = up.cross(look).normalize();
        Vec3 delta = new Vec3(sound.getX(), sound.getY(), sound.getZ()).subtract(cameraPos);
        if (look.lengthSqr() < 1.0E-6 || up.lengthSqr() < 1.0E-6 || right.lengthSqr() < 1.0E-6) {
            return delta;
        }
        return new Vec3(delta.dot(right), delta.dot(up), -delta.dot(look));
    }

    private interface ContextualWrappedSoundInstance {
        int tsw$contextId();

        SoundInstance tsw$delegate();
    }

    private abstract static class RoutedSoundBase implements SoundInstance, ContextualWrappedSoundInstance {
        protected final Minecraft minecraft;
        protected final int clientContextId;
        protected final SoundInstance delegate;
        private final boolean transformSpatially;

        private RoutedSoundBase(Minecraft minecraft, int clientContextId, SoundInstance delegate, boolean transformSpatially) {
            this.minecraft = minecraft;
            this.clientContextId = clientContextId;
            this.delegate = delegate;
            this.transformSpatially = transformSpatially;
        }

        @Override
        public int tsw$contextId() {
            return this.clientContextId;
        }

        @Override
        public SoundInstance tsw$delegate() {
            return this.delegate;
        }

        @Override
        public ResourceLocation getLocation() {
            return this.delegate.getLocation();
        }

        @Override
        public net.minecraft.client.sounds.WeighedSoundEvents resolve(SoundManager soundManager) {
            return this.delegate.resolve(soundManager);
        }

        @Override
        public Sound getSound() {
            return this.delegate.getSound();
        }

        @Override
        public SoundSource getSource() {
            return this.delegate.getSource();
        }

        @Override
        public boolean isLooping() {
            return this.delegate.isLooping();
        }

        @Override
        public boolean isRelative() {
            return this.transformSpatially || this.delegate.isRelative();
        }

        @Override
        public int getDelay() {
            return this.delegate.getDelay();
        }

        @Override
        public float getVolume() {
            return this.delegate.getVolume();
        }

        @Override
        public float getPitch() {
            return this.delegate.getPitch();
        }

        @Override
        public double getX() {
            return this.transformSpatially ? relativePosition(this.minecraft, this.clientContextId, this.delegate).x : this.delegate.getX();
        }

        @Override
        public double getY() {
            return this.transformSpatially ? relativePosition(this.minecraft, this.clientContextId, this.delegate).y : this.delegate.getY();
        }

        @Override
        public double getZ() {
            return this.transformSpatially ? relativePosition(this.minecraft, this.clientContextId, this.delegate).z : this.delegate.getZ();
        }

        @Override
        public Attenuation getAttenuation() {
            return this.delegate.getAttenuation();
        }

        @Override
        public boolean canStartSilent() {
            return isContextAlive(this.minecraft, this.clientContextId) && this.delegate.canStartSilent();
        }

        @Override
        public boolean canPlaySound() {
            return isContextAlive(this.minecraft, this.clientContextId) && this.delegate.canPlaySound();
        }

        @Override
        public CompletableFuture<AudioStream> getStream(SoundBufferLibrary soundBuffers, Sound sound, boolean looping) {
            return this.delegate.getStream(soundBuffers, sound, looping);
        }
    }

    private static final class RoutedSoundInstance extends RoutedSoundBase {
        private RoutedSoundInstance(Minecraft minecraft, int clientContextId, SoundInstance delegate, boolean transformSpatially) {
            super(minecraft, clientContextId, delegate, transformSpatially);
        }
    }

    private static final class RoutedTickableSoundInstance extends RoutedSoundBase implements TickableSoundInstance {
        private final TickableSoundInstance delegate;

        private RoutedTickableSoundInstance(Minecraft minecraft, int clientContextId, TickableSoundInstance delegate, boolean transformSpatially) {
            super(minecraft, clientContextId, delegate, transformSpatially);
            this.delegate = delegate;
        }

        @Override
        public boolean isStopped() {
            return !isContextAlive(this.minecraft, this.clientContextId) || this.delegate.isStopped();
        }

        @Override
        public void tick() {
            this.delegate.tick();
        }
    }
}
