package net.alnv.javareforged.LocalPLayerAPI.split;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.mojang.blaze3d.vertex.VertexBuffer;

public final class SharedSectionBackendStore {
    private static final Map<BackendKey, SharedSectionBackend> BACKENDS = new ConcurrentHashMap<>();

    private SharedSectionBackendStore() {
    }

    public static SharedSectionBackend bind(Object levelToken, int originX, int originY, int originZ, SharedSectionAttachment attachment) {
        Objects.requireNonNull(levelToken, "levelToken");
        Objects.requireNonNull(attachment, "attachment");

        long sectionKey = SectionPos.asLong(
            SectionPos.blockToSectionCoord(originX),
            SectionPos.blockToSectionCoord(originY),
            SectionPos.blockToSectionCoord(originZ)
        );
        BackendKey key = new BackendKey(levelToken, sectionKey);

        SharedSectionBackend backend = BACKENDS.compute(key, (ignored, existing) -> {
            if (existing == null) {
                existing = new SharedSectionBackend(key);
            }
            existing.retain();
            return existing;
        });
        backend.attach(attachment);
        return backend;
    }

    public static void unbind(SharedSectionBackend backend, SharedSectionAttachment attachment) {
        if (backend == null || attachment == null) {
            return;
        }

        backend.detach(attachment);
        backend.release();
        tryDispose(backend);
    }

    public static void clearForLevel(Object levelToken) {
        if (levelToken == null) {
            clearAll();
            return;
        }

        BACKENDS.entrySet().removeIf(entry -> {
            if (!entry.getKey().levelToken().equals(levelToken)) {
                return false;
            }

            entry.getValue().close();
            return true;
        });
    }

    private static void clearAll() {
        BACKENDS.values().forEach(SharedSectionBackend::close);
        BACKENDS.clear();
    }

    private static void tryDispose(SharedSectionBackend backend) {
        if (backend == null || !backend.canDispose()) {
            return;
        }

        if (BACKENDS.remove(backend.backendKey(), backend)) {
            backend.close();
        }
    }

    public static final class SharedSectionBackend {
        private final BackendKey backendKey;
        private final AtomicInteger retainCount = new AtomicInteger();
        private final AtomicInteger activeCompileCount = new AtomicInteger();
        private final AtomicReference<SectionRenderDispatcher.CompiledSection> compiled = new AtomicReference<>(SectionRenderDispatcher.CompiledSection.UNCOMPILED);
        private final AtomicBoolean dirty = new AtomicBoolean(true);
        private final AtomicBoolean playerChanged = new AtomicBoolean(false);
        private final AtomicBoolean compiling = new AtomicBoolean(false);
        private final Set<BlockEntity> globalBlockEntities = ConcurrentHashMap.newKeySet();
        private final Set<SharedSectionAttachment> attachments = Collections.newSetFromMap(new ConcurrentHashMap<>());
        private final Map<RenderType, VertexBuffer> buffers = RenderType.chunkBufferLayers()
            .stream()
            .collect(Collectors.toConcurrentMap(renderType -> renderType, renderType -> new VertexBuffer(VertexBuffer.Usage.STATIC)));

        private SharedSectionBackend(BackendKey backendKey) {
            this.backendKey = backendKey;
        }

        public BackendKey backendKey() {
            return this.backendKey;
        }

        public void retain() {
            this.retainCount.incrementAndGet();
        }

        public int release() {
            return this.retainCount.decrementAndGet();
        }

        public void attach(SharedSectionAttachment attachment) {
            this.attachments.add(attachment);
            attachment.tsw$applySharedCompiled(this.compiled.get(), false);
            attachment.tsw$applySharedGlobalBlockEntities(Set.copyOf(this.globalBlockEntities));
        }

        public void detach(SharedSectionAttachment attachment) {
            this.attachments.remove(attachment);
        }

        public VertexBuffer buffer(RenderType renderType) {
            return this.buffers.get(renderType);
        }

        public SectionRenderDispatcher.CompiledSection compiled() {
            return this.compiled.get();
        }

        public boolean beginCompile() {
            if (!this.compiling.compareAndSet(false, true)) {
                return false;
            }

            this.activeCompileCount.incrementAndGet();
            return true;
        }

        public void completeCompile(SectionRenderDispatcher.CompiledSection compiledSection) {
            if (!this.compiling.compareAndSet(true, false)) {
                return;
            }

            try {
                this.compiled.set(compiledSection);
                for (SharedSectionAttachment attachment : this.attachments) {
                    attachment.tsw$applySharedCompiled(compiledSection, true);
                }
            } finally {
                this.finishCompileCycle();
            }
        }

        public void cancelCompile() {
            if (!this.compiling.compareAndSet(true, false)) {
                return;
            }

            try {
                for (SharedSectionAttachment attachment : this.attachments) {
                    attachment.tsw$onSharedCompileCancelled();
                }
            } finally {
                this.finishCompileCycle();
            }
        }

        public void markDirty(boolean playerChanged) {
            this.dirty.set(true);
            if (playerChanged) {
                this.playerChanged.set(true);
            }
        }

        public void markClean() {
            this.dirty.set(false);
            this.playerChanged.set(false);
        }

        public boolean isDirty() {
            return this.dirty.get();
        }

        public boolean isDirtyFromPlayer() {
            return this.dirty.get() && this.playerChanged.get();
        }

        public void publishGlobalBlockEntities(Collection<BlockEntity> blockEntities) {
            Set<BlockEntity> snapshot = Set.copyOf(blockEntities);
            this.globalBlockEntities.clear();
            this.globalBlockEntities.addAll(snapshot);
            for (SharedSectionAttachment attachment : this.attachments) {
                attachment.tsw$applySharedGlobalBlockEntities(snapshot);
            }
        }

        public void close() {
            this.buffers.values().forEach(VertexBuffer::close);
            this.globalBlockEntities.clear();
            this.attachments.clear();
            this.compiled.set(SectionRenderDispatcher.CompiledSection.UNCOMPILED);
            this.dirty.set(true);
            this.playerChanged.set(false);
            this.compiling.set(false);
        }

        private boolean canDispose() {
            return this.retainCount.get() <= 0 && this.activeCompileCount.get() <= 0;
        }

        private void finishCompileCycle() {
            this.activeCompileCount.updateAndGet(current -> Math.max(0, current - 1));
            SharedSectionBackendStore.tryDispose(this);
        }
    }

    private record BackendKey(Object levelToken, long sectionKey) {
    }
}
