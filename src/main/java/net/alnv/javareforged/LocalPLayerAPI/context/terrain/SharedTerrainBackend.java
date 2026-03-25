package net.alnv.javareforged.LocalPLayerAPI.context.terrain;

import com.mojang.blaze3d.vertex.MeshData;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.SectionBufferBuilderPool;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;

public final class SharedTerrainBackend {
    private final Map<Long, SharedTerrainSection> sections = new ConcurrentHashMap<>();
    private final Map<Long, StagedCompiledSection> stagedCompiles = new ConcurrentHashMap<>();
    private final Map<Long, PendingUploadPayload> pendingUploadPayloads = new ConcurrentHashMap<>();
    private final AtomicLong revisionCounter = new AtomicLong();

    public SharedTerrainSection markDirty(long sectionKey, boolean playerChanged) {
        long revision = this.revisionCounter.incrementAndGet();
        SharedTerrainSection section = this.section(sectionKey);
        section.markDirty(revision, playerChanged);
        return section;
    }

    public StagedCompiledSection stageCompiled(long sectionKey, long revision, SectionRenderDispatcher.CompiledSection compiledSection) {
        StagedCompiledSection stagedCompiledSection = new StagedCompiledSection(
            sectionKey,
            revision,
            SharedTerrainCompiledData.from(revision, compiledSection),
            compiledSection
        );
        this.stagedCompiles.put(sectionKey, stagedCompiledSection);
        return stagedCompiledSection;
    }

    @Nullable
    public PendingUploadPayload stagePendingUploadPayload(PendingUploadPayload payload) {
        SharedTerrainSection section = this.section(payload.sectionKey());
        section.markPendingUpload(payload.dirtyRevision());
        return this.pendingUploadPayloads.put(payload.sectionKey(), payload);
    }

    public List<PendingUploadPayload> drainPendingUploadPayloads() {
        if (this.pendingUploadPayloads.isEmpty()) {
            return List.of();
        }

        List<PendingUploadPayload> drained = new ArrayList<>(this.pendingUploadPayloads.values());
        this.pendingUploadPayloads.clear();
        return drained;
    }

    public void discardPendingUploadPayloads(Consumer<PendingUploadPayload> discardAction) {
        for (PendingUploadPayload payload : this.pendingUploadPayloads.values()) {
            discardAction.accept(payload);
        }
        this.pendingUploadPayloads.clear();
    }

    public List<StagedCompiledSection> publishStagedCompiles() {
        if (this.stagedCompiles.isEmpty()) {
            return List.of();
        }

        List<StagedCompiledSection> published = new ArrayList<>(this.stagedCompiles.values());
        this.stagedCompiles.clear();
        for (StagedCompiledSection stagedCompiledSection : published) {
            this.section(stagedCompiledSection.sectionKey())
                .markCompiled(
                    stagedCompiledSection.revision(),
                    stagedCompiledSection.compiledData(),
                    stagedCompiledSection.compiledSection()
                );
        }
        return published;
    }

    public SharedTerrainSection section(long sectionKey) {
        return this.sections.computeIfAbsent(sectionKey, SharedTerrainSection::new);
    }

    @Nullable
    public SharedTerrainSection find(long sectionKey) {
        return this.sections.get(sectionKey);
    }

    public int size() {
        return this.sections.size();
    }

    public long revision() {
        return this.revisionCounter.get();
    }

    public void reset() {
        this.sections.values().forEach(SharedTerrainSection::dispose);
        this.sections.clear();
        this.stagedCompiles.clear();
        this.pendingUploadPayloads.clear();
        this.revisionCounter.set(0L);
    }

    public record StagedCompiledSection(
        long sectionKey,
        long revision,
        SharedTerrainCompiledData compiledData,
        SectionRenderDispatcher.CompiledSection compiledSection
    ) {
    }

    public record PendingUploadPayload(
        long generation,
        SectionRenderDispatcher dispatcher,
        SectionBufferBuilderPool bufferPool,
        long sectionKey,
        long dirtyRevision,
        SectionRenderDispatcher.CompiledSection compiledSection,
        SectionCompiler.Results results,
        @Nullable SectionBufferBuilderPack bufferPack
    ) {
        public static PendingUploadPayload empty(
            long generation,
            SectionRenderDispatcher dispatcher,
            SectionBufferBuilderPool bufferPool,
            long sectionKey,
            long dirtyRevision
        ) {
            return new PendingUploadPayload(
                generation,
                dispatcher,
                bufferPool,
                sectionKey,
                dirtyRevision,
                SectionRenderDispatcher.CompiledSection.EMPTY,
                new SectionCompiler.Results(),
                null
            );
        }
    }
}
