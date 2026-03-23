package net.alnv.javareforged.LocalPLayerAPI.context.terrain;

import java.util.HashMap;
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
        Long compilingRevision = this.compilingRevisions.compute(sectionKey, (key, currentCompilingRevision) -> {
            long pendingRevision = this.pendingRevisions.getOrDefault(sectionKey, Long.MIN_VALUE);
            if (pendingRevision != dirtyRevision) {
                return currentCompilingRevision;
            }
            if (currentCompilingRevision != null && currentCompilingRevision >= dirtyRevision) {
                return currentCompilingRevision;
            }
            return dirtyRevision;
        });
        return compilingRevision != null && compilingRevision.longValue() == dirtyRevision;
    }

    public boolean isPending(long sectionKey, long dirtyRevision) {
        return this.pendingRevisions.getOrDefault(sectionKey, Long.MIN_VALUE) == dirtyRevision;
    }

    public int pendingCount() {
        return this.pendingRevisions.size();
    }

    public Map<Long, Long> snapshotPendingRevisions() {
        return new HashMap<>(this.pendingRevisions);
    }

    public void reset() {
        this.pendingRevisions.clear();
        this.compilingRevisions.clear();
    }
}
