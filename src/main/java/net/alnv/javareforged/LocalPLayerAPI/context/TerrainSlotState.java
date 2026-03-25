package net.alnv.javareforged.LocalPLayerAPI.context;

import com.mojang.blaze3d.vertex.VertexBuffer;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import javax.annotation.Nullable;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

final class TerrainSlotState {
    final ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections = new ObjectArrayList<>(10000);
    final ObjectArrayList<SharedTerrainCompileCandidate> preparedCompileCandidates = new ObjectArrayList<>();
    SectionOcclusionGraph sectionOcclusionGraph = new SectionOcclusionGraph();
    @Nullable
    ViewArea viewArea;
    @Nullable
    private ClientLevel viewAreaLevel;
    @Nullable
    private SectionRenderDispatcher viewAreaDispatcher;
    private int viewDistance = -1;
    int lastCameraSectionX = Integer.MIN_VALUE;
    int lastCameraSectionY = Integer.MIN_VALUE;
    int lastCameraSectionZ = Integer.MIN_VALUE;
    double prevCamX = Double.MIN_VALUE;
    double prevCamY = Double.MIN_VALUE;
    double prevCamZ = Double.MIN_VALUE;
    double prevCamRotX = Double.MIN_VALUE;
    double prevCamRotY = Double.MIN_VALUE;
    double xTransparentOld;
    double yTransparentOld;
    double zTransparentOld;
    boolean generateClouds = true;
    int prevCloudX = Integer.MIN_VALUE;
    int prevCloudY = Integer.MIN_VALUE;
    int prevCloudZ = Integer.MIN_VALUE;
    Vec3 prevCloudColor = Vec3.ZERO;
    @Nullable
    CloudStatus prevCloudsType;
    @Nullable
    VertexBuffer cloudBuffer;

    boolean ensureViewArea(
        LevelRenderer levelRenderer,
        SectionRenderDispatcher dispatcher,
        @Nullable ClientLevel level,
        int viewDistance
    ) {
        if (level == null) {
            return false;
        }

        boolean recreated = false;
        if (this.viewArea == null || this.viewAreaLevel != level || this.viewAreaDispatcher != dispatcher || this.viewDistance != viewDistance) {
            if (this.viewArea != null) {
                this.viewArea.releaseAllBuffers();
            }
            this.viewArea = new ViewArea(dispatcher, level, viewDistance, levelRenderer);
            this.viewAreaLevel = level;
            this.viewAreaDispatcher = dispatcher;
            this.viewDistance = viewDistance;
            this.resetTerrainFrontendState();
            recreated = true;
        }

        return recreated;
    }

    @Nullable
    ViewArea viewArea() {
        return this.viewArea;
    }

    boolean hasAttachedTerrainFrontend() {
        return this.viewArea != null;
    }

    void clearPreparedTerrainPrepass() {
        this.preparedCompileCandidates.clear();
    }

    private void resetTerrainFrontendAttachment() {
        if (this.viewArea == null) {
            return;
        }

        this.sectionOcclusionGraph.waitAndReset(this.viewArea);
        this.visibleSections.clear();
        this.clearPreparedTerrainPrepass();
        this.lastCameraSectionX = Integer.MIN_VALUE;
        this.lastCameraSectionY = Integer.MIN_VALUE;
        this.lastCameraSectionZ = Integer.MIN_VALUE;
        this.prevCamX = Double.MIN_VALUE;
        this.prevCamY = Double.MIN_VALUE;
        this.prevCamZ = Double.MIN_VALUE;
        this.prevCamRotX = Double.MIN_VALUE;
        this.prevCamRotY = Double.MIN_VALUE;
        this.xTransparentOld = 0.0;
        this.yTransparentOld = 0.0;
        this.zTransparentOld = 0.0;
    }

    private void resetTerrainFrontendState() {
        this.sectionOcclusionGraph = new SectionOcclusionGraph();
        this.resetTerrainFrontendAttachment();
    }

    void dispose() {
        if (this.viewArea != null) {
            this.viewArea.releaseAllBuffers();
            this.viewArea = null;
        }
        if (this.cloudBuffer != null) {
            this.cloudBuffer.close();
            this.cloudBuffer = null;
        }
        this.visibleSections.clear();
        this.clearPreparedTerrainPrepass();
        this.viewAreaLevel = null;
        this.viewAreaDispatcher = null;
        this.viewDistance = -1;
        this.sectionOcclusionGraph = new SectionOcclusionGraph();
    }

    static record SharedTerrainCompileCandidate(
        SectionRenderDispatcher.RenderSection renderSection,
        BlockPos origin,
        long sectionKey,
        long dirtyRevision,
        double nearestDistanceSqr,
        boolean prioritize
    ) {
    }
}
