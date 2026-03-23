package net.alnv.javareforged.LocalPLayerAPI.context.terrain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;

public final class SharedTerrainBackend {
    private final Map<Long, SharedTerrainSection> sections = new ConcurrentHashMap<>();
    private final Map<Long, StagedCompiledSection> stagedCompiles = new ConcurrentHashMap<>();
    private final AtomicLong revisionCounter = new AtomicLong();

    public SharedTerrainSection markDirty(long sectionKey, boolean playerChanged) {
        long revision = this.revisionCounter.incrementAndGet();
        SharedTerrainSection section = this.section(sectionKey);
        section.markDirty(revision, playerChanged);
        return section;
    }

    public StagedCompiledSection stageCompiled(long sectionKey, SectionRenderDispatcher.CompiledSection compiledSection) {
        long revision = this.revisionCounter.incrementAndGet();
        SharedTerrainSection section = this.section(sectionKey);
        section.markStagedCompiled(revision);
        StagedCompiledSection stagedCompiledSection = new StagedCompiledSection(
            sectionKey,
            revision,
            SharedTerrainCompiledData.from(revision, compiledSection),
            compiledSection
        );
        this.stagedCompiles.put(sectionKey, stagedCompiledSection);
        return stagedCompiledSection;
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
        this.revisionCounter.set(0L);
    }

    public record StagedCompiledSection(
        long sectionKey,
        long revision,
        SharedTerrainCompiledData compiledData,
        SectionRenderDispatcher.CompiledSection compiledSection
    ) {
    }
}
