package net.alnv.javareforged.LocalPLayerAPI.context.terrain;

import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.IdentityHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;

public final class SharedTerrainSection {
    private final long sectionKey;
    private final Map<RenderType, VertexBuffer> buffers = new IdentityHashMap<>();
    private volatile long dirtyRevision;
    private volatile long compiledRevision;
    private volatile long pendingUploadRevision;
    private volatile boolean dirty;
    private volatile boolean playerChanged;
    @Nullable
    private volatile SharedTerrainCompiledData compiledData;
    private volatile SectionRenderDispatcher.CompiledSection compiledSection = SectionRenderDispatcher.CompiledSection.UNCOMPILED;

    SharedTerrainSection(long sectionKey) {
        this.sectionKey = sectionKey;
        this.dirty = true;
        for (RenderType renderType : RenderType.chunkBufferLayers()) {
            this.buffers.put(renderType, new VertexBuffer(VertexBuffer.Usage.STATIC));
        }
    }

    public long sectionKey() {
        return this.sectionKey;
    }

    public long dirtyRevision() {
        return this.dirtyRevision;
    }

    public long compiledRevision() {
        return this.compiledRevision;
    }

    public long pendingUploadRevision() {
        return this.pendingUploadRevision;
    }

    public boolean isDirty() {
        return this.dirty;
    }

    public boolean isDirtyFromPlayer() {
        return this.dirty && this.playerChanged;
    }

    @Nullable
    public SharedTerrainCompiledData compiledData() {
        return this.compiledData;
    }

    public SectionRenderDispatcher.CompiledSection compiledSection() {
        return this.compiledSection;
    }

    public VertexBuffer buffer(RenderType renderType) {
        VertexBuffer vertexBuffer = this.buffers.get(renderType);
        if (vertexBuffer == null) {
            throw new IllegalArgumentException("Unknown terrain render layer: " + renderType);
        }
        return vertexBuffer;
    }

    synchronized void markDirty(long revision, boolean playerChanged) {
        this.dirty = true;
        this.playerChanged = this.playerChanged || playerChanged;
        this.dirtyRevision = revision;
        if (this.pendingUploadRevision < revision) {
            this.pendingUploadRevision = 0L;
        }
    }

    synchronized void markPendingUpload(long revision) {
        this.pendingUploadRevision = revision;
        if (this.dirtyRevision <= revision) {
            this.dirty = false;
            this.playerChanged = false;
        }
    }

    synchronized void markCompiled(
        long revision,
        SharedTerrainCompiledData compiledData,
        SectionRenderDispatcher.CompiledSection compiledSection
    ) {
        this.compiledData = compiledData;
        this.compiledSection = compiledSection;
        this.compiledRevision = revision;
        if (this.pendingUploadRevision <= revision) {
            this.pendingUploadRevision = 0L;
        }
        if (this.dirtyRevision <= revision) {
            this.dirty = false;
            this.playerChanged = false;
        }
    }

    void dispose() {
        for (VertexBuffer vertexBuffer : this.buffers.values()) {
            vertexBuffer.close();
        }
        this.buffers.clear();
    }
}
