package net.alnv.javareforged.LocalPLayerAPI.context.terrain;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SharedTerrainCompileScheduler {
    private final Map<Long, Long> pendingRevisions = new ConcurrentHashMap<>();
    private final Map<Long, Long> compilingRevisions = new ConcurrentHashMap<>();

    public void markDirty(long sectionKey, long dirtyRevision) {
        this.pendingRevisions.merge(sectionKey, dirtyRevision, Math::max);
    }

    public void markCompiled(long sectionKey, long compiledRevision) {
        this.pendingRevisions.compute(sectionKey, (key, pendingRevision) -> pendingRevision != null && pendingRevision > compiledRevision ? pendingRevision : null);
        this.compilingRevisions.compute(sectionKey, (key, compilingRevision) -> compilingRevision != null && compilingRevision > compiledRevision ? compilingRevision : null);
    }

    public boolean beginCompile(long sectionKey, long dirtyRevision) {
        return this.compilingRevisions.compute(sectionKey, (key, compilingRevision) -> {
            long pendingRevision = this.pendingRevisions.getOrDefault(sectionKey, Long.MIN_VALUE);
            if (pendingRevision != dirtyRevision) {
                return compilingRevision;
            }
            if (compilingRevision != null && compilingRevision >= dirtyRevision) {
                return compilingRevision;
            }
            return dirtyRevision;
        }) == dirtyRevision;
    }

    public boolean isPending(long sectionKey, long dirtyRevision) {
        return this.pendingRevisions.getOrDefault(sectionKey, Long.MIN_VALUE) == dirtyRevision;
    }

    public boolean shouldAcceptPayload(long sectionKey, long dirtyRevision) {
        return this.pendingRevisions.getOrDefault(sectionKey, Long.MIN_VALUE) == dirtyRevision
            && this.compilingRevisions.getOrDefault(sectionKey, Long.MIN_VALUE) == dirtyRevision;
    }

    public void abortCompile(long sectionKey, long dirtyRevision) {
        this.compilingRevisions.compute(
            sectionKey,
            (key, compilingRevision) -> compilingRevision != null && compilingRevision == dirtyRevision ? null : compilingRevision
        );
    }

    public int pendingCount() {
        return this.pendingRevisions.size();
    }

    public void reset() {
        this.pendingRevisions.clear();
        this.compilingRevisions.clear();
    }
}
