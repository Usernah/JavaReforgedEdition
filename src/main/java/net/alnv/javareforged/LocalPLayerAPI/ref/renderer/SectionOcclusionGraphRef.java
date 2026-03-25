package net.alnv.javareforged.LocalPLayerAPI.ref.renderer;

import com.google.common.collect.Lists;
import com.google.common.collect.Queues;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.alnv.javareforged.LocalPLayerAPI.ref.renderer.chunk.SectionRenderDispatcherRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.util.Mth;
import net.minecraft.util.VisibleForDebug;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.slf4j.Logger;

@OnlyIn(Dist.CLIENT)
public class SectionOcclusionGraphRef {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final int MINIMUM_ADVANCED_CULLING_DISTANCE = 60;
    private static final double CEILED_SECTION_DIAGONAL = Math.ceil(Math.sqrt(3.0) * 16.0);
    private boolean needsFullUpdate = true;
    @Nullable
    private Future<?> fullUpdateTask;
    @Nullable
    private ViewAreaRef viewArea;
    private final AtomicReference<SectionOcclusionGraphRef.GraphState> currentGraph = new AtomicReference<>();
    private final AtomicReference<SectionOcclusionGraphRef.GraphEvents> nextGraphEvents = new AtomicReference<>();
    private final AtomicBoolean needsFrustumUpdate = new AtomicBoolean(false);

    public void waitAndReset(@Nullable ViewAreaRef viewArea) {
        if (this.fullUpdateTask != null) {
            try {
                this.fullUpdateTask.get();
                this.fullUpdateTask = null;
            } catch (Exception exception) {
                LOGGER.warn("Full update failed", (Throwable)exception);
            }
        }

        this.viewArea = viewArea;
        if (viewArea != null) {
            this.currentGraph.set(new SectionOcclusionGraphRef.GraphState(viewArea.sections.length));
            this.invalidate();
        } else {
            this.currentGraph.set(null);
        }
    }

    public void invalidate() {
        this.needsFullUpdate = true;
    }

    public void addSectionsInFrustum(Frustum frustum, List<SectionRenderDispatcherRef.RenderSection> visibleSections) {
        for (SectionOcclusionGraphRef.Node sectionocclusiongraph$node : this.currentGraph.get().storage().renderSections) {
            if (frustum.isVisible(sectionocclusiongraph$node.section.getBoundingBox())) {
                visibleSections.add(sectionocclusiongraph$node.section);
            }
        }
    }

    public boolean consumeFrustumUpdate() {
        return this.needsFrustumUpdate.compareAndSet(true, false);
    }

    public void onChunkLoaded(ChunkPos chunkPos) {
        SectionOcclusionGraphRef.GraphEvents sectionocclusiongraph$graphevents = this.nextGraphEvents.get();
        if (sectionocclusiongraph$graphevents != null) {
            this.addNeighbors(sectionocclusiongraph$graphevents, chunkPos);
        }

        SectionOcclusionGraphRef.GraphEvents sectionocclusiongraph$graphevents1 = this.currentGraph.get().events;
        if (sectionocclusiongraph$graphevents1 != sectionocclusiongraph$graphevents) {
            this.addNeighbors(sectionocclusiongraph$graphevents1, chunkPos);
        }
    }

    public void onSectionCompiled(SectionRenderDispatcherRef.RenderSection section) {
        SectionOcclusionGraphRef.GraphEvents sectionocclusiongraph$graphevents = this.nextGraphEvents.get();
        if (sectionocclusiongraph$graphevents != null) {
            sectionocclusiongraph$graphevents.sectionsToPropagateFrom.add(section);
        }

        SectionOcclusionGraphRef.GraphEvents sectionocclusiongraph$graphevents1 = this.currentGraph.get().events;
        if (sectionocclusiongraph$graphevents1 != sectionocclusiongraph$graphevents) {
            sectionocclusiongraph$graphevents1.sectionsToPropagateFrom.add(section);
        }
    }

    public void update(boolean useAdvancedCulling, Camera camera, Frustum frustum, List<SectionRenderDispatcherRef.RenderSection> visibleSections) {
        Vec3 vec3 = camera.getPosition();
        if (this.needsFullUpdate && (this.fullUpdateTask == null || this.fullUpdateTask.isDone())) {
            this.scheduleFullUpdate(useAdvancedCulling, camera, vec3);
        }

        this.runPartialUpdate(useAdvancedCulling, frustum, visibleSections, vec3);
    }

    private void scheduleFullUpdate(boolean useAdvancedCulling, Camera camera, Vec3 cameraPosition) {
        this.needsFullUpdate = false;
        this.fullUpdateTask = Util.backgroundExecutor().submit(() -> {
            SectionOcclusionGraphRef.GraphState sectionocclusiongraph$graphstate = new SectionOcclusionGraphRef.GraphState(this.viewArea.sections.length);
            this.nextGraphEvents.set(sectionocclusiongraph$graphstate.events);
            Queue<SectionOcclusionGraphRef.Node> queue = Queues.newArrayDeque();
            this.initializeQueueForFullUpdate(camera, queue);
            queue.forEach(node -> sectionocclusiongraph$graphstate.storage.sectionToNodeMap.put(node.section, node));
            this.runUpdates(sectionocclusiongraph$graphstate.storage, cameraPosition, queue, useAdvancedCulling, renderSection -> {
            });
            this.currentGraph.set(sectionocclusiongraph$graphstate);
            this.nextGraphEvents.set(null);
            this.needsFrustumUpdate.set(true);
        });
    }

    private void runPartialUpdate(
        boolean useAdvancedCulling,
        Frustum frustum,
        List<SectionRenderDispatcherRef.RenderSection> visibleSections,
        Vec3 cameraPosition
    ) {
        SectionOcclusionGraphRef.GraphState sectionocclusiongraph$graphstate = this.currentGraph.get();
        this.queueSectionsWithNewNeighbors(sectionocclusiongraph$graphstate);
        if (!sectionocclusiongraph$graphstate.events.sectionsToPropagateFrom.isEmpty()) {
            Queue<SectionOcclusionGraphRef.Node> queue = Queues.newArrayDeque();

            while (!sectionocclusiongraph$graphstate.events.sectionsToPropagateFrom.isEmpty()) {
                SectionRenderDispatcherRef.RenderSection sectionrenderdispatcher$rendersection = sectionocclusiongraph$graphstate.events
                    .sectionsToPropagateFrom
                    .poll();
                SectionOcclusionGraphRef.Node sectionocclusiongraph$node = sectionocclusiongraph$graphstate.storage
                    .sectionToNodeMap
                    .get(sectionrenderdispatcher$rendersection);
                if (sectionocclusiongraph$node != null && sectionocclusiongraph$node.section == sectionrenderdispatcher$rendersection) {
                    queue.add(sectionocclusiongraph$node);
                }
            }

            Frustum offsetFrustum = LevelRendererRef.offsetFrustum(frustum);
            Consumer<SectionRenderDispatcherRef.RenderSection> consumer = renderSection -> {
                if (offsetFrustum.isVisible(renderSection.getBoundingBox())) {
                    visibleSections.add(renderSection);
                }
            };
            this.runUpdates(sectionocclusiongraph$graphstate.storage, cameraPosition, queue, useAdvancedCulling, consumer);
        }
    }

    private void queueSectionsWithNewNeighbors(SectionOcclusionGraphRef.GraphState graphState) {
        LongIterator longiterator = graphState.events.chunksWhichReceivedNeighbors.iterator();

        while (longiterator.hasNext()) {
            long i = longiterator.nextLong();
            List<SectionRenderDispatcherRef.RenderSection> list = graphState.storage.chunksWaitingForNeighbors.get(i);
            if (list != null && list.get(0).hasAllNeighbors()) {
                graphState.events.sectionsToPropagateFrom.addAll(list);
                graphState.storage.chunksWaitingForNeighbors.remove(i);
            }
        }

        graphState.events.chunksWhichReceivedNeighbors.clear();
    }

    private void addNeighbors(SectionOcclusionGraphRef.GraphEvents graphEvents, ChunkPos chunkPos) {
        graphEvents.chunksWhichReceivedNeighbors.add(ChunkPos.asLong(chunkPos.x - 1, chunkPos.z));
        graphEvents.chunksWhichReceivedNeighbors.add(ChunkPos.asLong(chunkPos.x, chunkPos.z - 1));
        graphEvents.chunksWhichReceivedNeighbors.add(ChunkPos.asLong(chunkPos.x + 1, chunkPos.z));
        graphEvents.chunksWhichReceivedNeighbors.add(ChunkPos.asLong(chunkPos.x, chunkPos.z + 1));
    }

    private void initializeQueueForFullUpdate(Camera camera, Queue<SectionOcclusionGraphRef.Node> nodeQueue) {
        int i = 16;
        Vec3 vec3 = camera.getPosition();
        BlockPos blockpos = camera.getBlockPosition();
        SectionRenderDispatcherRef.RenderSection sectionrenderdispatcher$rendersection = this.viewArea.getRenderSectionAt(blockpos);
        if (sectionrenderdispatcher$rendersection == null) {
            LevelHeightAccessor levelheightaccessor = this.viewArea.getLevelHeightAccessor();
            boolean flag = blockpos.getY() > levelheightaccessor.getMinBuildHeight();
            int j = flag ? levelheightaccessor.getMaxBuildHeight() - 8 : levelheightaccessor.getMinBuildHeight() + 8;
            int k = Mth.floor(vec3.x / 16.0) * 16;
            int l = Mth.floor(vec3.z / 16.0) * 16;
            int i1 = this.viewArea.getViewDistance();
            List<SectionOcclusionGraphRef.Node> list = Lists.newArrayList();

            for (int j1 = -i1; j1 <= i1; j1++) {
                for (int k1 = -i1; k1 <= i1; k1++) {
                    SectionRenderDispatcherRef.RenderSection sectionrenderdispatcher$rendersection1 = this.viewArea
                        .getRenderSectionAt(new BlockPos(k + SectionPos.sectionToBlockCoord(j1, 8), j, l + SectionPos.sectionToBlockCoord(k1, 8)));
                    if (sectionrenderdispatcher$rendersection1 != null && this.isInViewDistance(blockpos, sectionrenderdispatcher$rendersection1.getOrigin())) {
                        Direction direction = flag ? Direction.DOWN : Direction.UP;
                        SectionOcclusionGraphRef.Node sectionocclusiongraph$node = new SectionOcclusionGraphRef.Node(
                            sectionrenderdispatcher$rendersection1, direction, 0
                        );
                        sectionocclusiongraph$node.setDirections(sectionocclusiongraph$node.directions, direction);
                        if (j1 > 0) {
                            sectionocclusiongraph$node.setDirections(sectionocclusiongraph$node.directions, Direction.EAST);
                        } else if (j1 < 0) {
                            sectionocclusiongraph$node.setDirections(sectionocclusiongraph$node.directions, Direction.WEST);
                        }

                        if (k1 > 0) {
                            sectionocclusiongraph$node.setDirections(sectionocclusiongraph$node.directions, Direction.SOUTH);
                        } else if (k1 < 0) {
                            sectionocclusiongraph$node.setDirections(sectionocclusiongraph$node.directions, Direction.NORTH);
                        }

                        list.add(sectionocclusiongraph$node);
                    }
                }
            }

            list.sort(Comparator.comparingDouble(node -> blockpos.distSqr(node.section.getOrigin().offset(8, 8, 8))));
            nodeQueue.addAll(list);
        } else {
            nodeQueue.add(new SectionOcclusionGraphRef.Node(sectionrenderdispatcher$rendersection, null, 0));
        }
    }

    private void runUpdates(
        SectionOcclusionGraphRef.GraphStorage graphStorage,
        Vec3 cameraPosition,
        Queue<SectionOcclusionGraphRef.Node> nodeQueue,
        boolean useAdvancedCulling,
        Consumer<SectionRenderDispatcherRef.RenderSection> sectionConsumer
    ) {
        int i = 16;
        BlockPos blockpos = new BlockPos(Mth.floor(cameraPosition.x / 16.0) * 16, Mth.floor(cameraPosition.y / 16.0) * 16, Mth.floor(cameraPosition.z / 16.0) * 16);
        BlockPos blockpos1 = blockpos.offset(8, 8, 8);

        while (!nodeQueue.isEmpty()) {
            SectionOcclusionGraphRef.Node sectionocclusiongraph$node = nodeQueue.poll();
            SectionRenderDispatcherRef.RenderSection sectionrenderdispatcher$rendersection = sectionocclusiongraph$node.section;
            if (graphStorage.renderSections.add(sectionocclusiongraph$node)) {
                sectionConsumer.accept(sectionocclusiongraph$node.section);
            }

            boolean flag = Math.abs(sectionrenderdispatcher$rendersection.getOrigin().getX() - blockpos.getX()) > 60
                || Math.abs(sectionrenderdispatcher$rendersection.getOrigin().getY() - blockpos.getY()) > 60
                || Math.abs(sectionrenderdispatcher$rendersection.getOrigin().getZ() - blockpos.getZ()) > 60;

            for (Direction direction : DIRECTIONS) {
                SectionRenderDispatcherRef.RenderSection sectionrenderdispatcher$rendersection1 = this.getRelativeFrom(
                    blockpos, sectionrenderdispatcher$rendersection, direction
                );
                if (sectionrenderdispatcher$rendersection1 != null && (!useAdvancedCulling || !sectionocclusiongraph$node.hasDirection(direction.getOpposite()))) {
                    if (useAdvancedCulling && sectionocclusiongraph$node.hasSourceDirections()) {
                        SectionRenderDispatcherRef.CompiledSection sectionrenderdispatcher$compiledsection = sectionrenderdispatcher$rendersection.getCompiled();
                        boolean flag1 = false;

                        for (int j = 0; j < DIRECTIONS.length; j++) {
                            if (sectionocclusiongraph$node.hasSourceDirection(j)
                                && sectionrenderdispatcher$compiledsection.facesCanSeeEachother(DIRECTIONS[j].getOpposite(), direction)) {
                                flag1 = true;
                                break;
                            }
                        }

                        if (!flag1) {
                            continue;
                        }
                    }

                    if (useAdvancedCulling && flag) {
                        BlockPos blockpos2 = sectionrenderdispatcher$rendersection1.getOrigin();
                        BlockPos blockpos3 = blockpos2.offset(
                            (direction.getAxis() == Direction.Axis.X ? blockpos1.getX() <= blockpos2.getX() : blockpos1.getX() >= blockpos2.getX()) ? 0 : 16,
                            (direction.getAxis() == Direction.Axis.Y ? blockpos1.getY() <= blockpos2.getY() : blockpos1.getY() >= blockpos2.getY()) ? 0 : 16,
                            (direction.getAxis() == Direction.Axis.Z ? blockpos1.getZ() <= blockpos2.getZ() : blockpos1.getZ() >= blockpos2.getZ()) ? 0 : 16
                        );
                        Vec3 vec31 = new Vec3((double)blockpos3.getX(), (double)blockpos3.getY(), (double)blockpos3.getZ());
                        Vec3 vec3 = cameraPosition.subtract(vec31).normalize().scale(CEILED_SECTION_DIAGONAL);
                        boolean flag2 = true;

                        while (cameraPosition.subtract(vec31).lengthSqr() > 3600.0) {
                            vec31 = vec31.add(vec3);
                            LevelHeightAccessor levelheightaccessor = this.viewArea.getLevelHeightAccessor();
                            if (vec31.y > (double)levelheightaccessor.getMaxBuildHeight() || vec31.y < (double)levelheightaccessor.getMinBuildHeight()) {
                                break;
                            }

                            SectionRenderDispatcherRef.RenderSection sectionrenderdispatcher$rendersection2 = this.viewArea
                                .getRenderSectionAt(BlockPos.containing(vec31.x, vec31.y, vec31.z));
                            if (sectionrenderdispatcher$rendersection2 == null
                                || graphStorage.sectionToNodeMap.get(sectionrenderdispatcher$rendersection2) == null) {
                                flag2 = false;
                                break;
                            }
                        }

                        if (!flag2) {
                            continue;
                        }
                    }

                    SectionOcclusionGraphRef.Node sectionocclusiongraph$node1 = graphStorage.sectionToNodeMap.get(sectionrenderdispatcher$rendersection1);
                    if (sectionocclusiongraph$node1 != null) {
                        sectionocclusiongraph$node1.addSourceDirection(direction);
                    } else {
                        SectionOcclusionGraphRef.Node sectionocclusiongraph$node2 = new SectionOcclusionGraphRef.Node(
                            sectionrenderdispatcher$rendersection1, direction, sectionocclusiongraph$node.step + 1
                        );
                        sectionocclusiongraph$node2.setDirections(sectionocclusiongraph$node.directions, direction);
                        if (sectionrenderdispatcher$rendersection1.hasAllNeighbors()) {
                            nodeQueue.add(sectionocclusiongraph$node2);
                            graphStorage.sectionToNodeMap.put(sectionrenderdispatcher$rendersection1, sectionocclusiongraph$node2);
                        } else if (this.isInViewDistance(blockpos, sectionrenderdispatcher$rendersection1.getOrigin())) {
                            graphStorage.sectionToNodeMap.put(sectionrenderdispatcher$rendersection1, sectionocclusiongraph$node2);
                            graphStorage.chunksWaitingForNeighbors
                                .computeIfAbsent(ChunkPos.asLong(sectionrenderdispatcher$rendersection1.getOrigin()), chunkPos -> new ArrayList<>())
                                .add(sectionrenderdispatcher$rendersection1);
                        }
                    }
                }
            }
        }
    }

    private boolean isInViewDistance(BlockPos cameraOrigin, BlockPos sectionOrigin) {
        int i = SectionPos.blockToSectionCoord(cameraOrigin.getX());
        int j = SectionPos.blockToSectionCoord(cameraOrigin.getZ());
        int k = SectionPos.blockToSectionCoord(sectionOrigin.getX());
        int l = SectionPos.blockToSectionCoord(sectionOrigin.getZ());
        return ChunkTrackingView.isInViewDistance(i, j, this.viewArea.getViewDistance(), k, l);
    }

    @Nullable
    private SectionRenderDispatcherRef.RenderSection getRelativeFrom(
        BlockPos cameraOrigin,
        SectionRenderDispatcherRef.RenderSection section,
        Direction direction
    ) {
        BlockPos blockpos = section.getRelativeOrigin(direction);
        if (!this.isInViewDistance(cameraOrigin, blockpos)) {
            return null;
        } else {
            return Mth.abs(cameraOrigin.getY() - blockpos.getY()) > this.viewArea.getViewDistance() * 16 ? null : this.viewArea.getRenderSectionAt(blockpos);
        }
    }

    @Nullable
    @VisibleForDebug
    protected SectionOcclusionGraphRef.Node getNode(SectionRenderDispatcherRef.RenderSection section) {
        return this.currentGraph.get().storage.sectionToNodeMap.get(section);
    }

    @OnlyIn(Dist.CLIENT)
    static record GraphEvents(LongSet chunksWhichReceivedNeighbors, BlockingQueue<SectionRenderDispatcherRef.RenderSection> sectionsToPropagateFrom) {
        public GraphEvents() {
            this(new LongOpenHashSet(), new LinkedBlockingQueue<>());
        }
    }

    @OnlyIn(Dist.CLIENT)
    static record GraphState(SectionOcclusionGraphRef.GraphStorage storage, SectionOcclusionGraphRef.GraphEvents events) {
        public GraphState(int size) {
            this(new SectionOcclusionGraphRef.GraphStorage(size), new SectionOcclusionGraphRef.GraphEvents());
        }
    }

    @OnlyIn(Dist.CLIENT)
    static class GraphStorage {
        public final SectionOcclusionGraphRef.SectionToNodeMap sectionToNodeMap;
        public final LinkedHashSet<SectionOcclusionGraphRef.Node> renderSections;
        public final Long2ObjectMap<List<SectionRenderDispatcherRef.RenderSection>> chunksWaitingForNeighbors;

        public GraphStorage(int size) {
            this.sectionToNodeMap = new SectionOcclusionGraphRef.SectionToNodeMap(size);
            this.renderSections = new LinkedHashSet<>(size);
            this.chunksWaitingForNeighbors = new Long2ObjectOpenHashMap<>();
        }
    }

    @OnlyIn(Dist.CLIENT)
    @VisibleForDebug
    protected static class Node {
        @VisibleForDebug
        protected final SectionRenderDispatcherRef.RenderSection section;
        private byte sourceDirections;
        byte directions;
        @VisibleForDebug
        protected final int step;

        Node(SectionRenderDispatcherRef.RenderSection section, @Nullable Direction sourceDirection, int step) {
            this.section = section;
            if (sourceDirection != null) {
                this.addSourceDirection(sourceDirection);
            }

            this.step = step;
        }

        void setDirections(byte currentValue, Direction direction) {
            this.directions = (byte)(this.directions | currentValue | 1 << direction.ordinal());
        }

        boolean hasDirection(Direction direction) {
            return (this.directions & 1 << direction.ordinal()) > 0;
        }

        void addSourceDirection(Direction sourceDirection) {
            this.sourceDirections = (byte)(this.sourceDirections | this.sourceDirections | 1 << sourceDirection.ordinal());
        }

        @VisibleForDebug
        protected boolean hasSourceDirection(int direction) {
            return (this.sourceDirections & 1 << direction) > 0;
        }

        boolean hasSourceDirections() {
            return this.sourceDirections != 0;
        }

        @Override
        public int hashCode() {
            return this.section.getOrigin().hashCode();
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof SectionOcclusionGraphRef.Node sectionocclusiongraph$node
                && this.section.getOrigin().equals(sectionocclusiongraph$node.section.getOrigin());
        }
    }

    @OnlyIn(Dist.CLIENT)
    static class SectionToNodeMap {
        private final SectionOcclusionGraphRef.Node[] nodes;

        SectionToNodeMap(int size) {
            this.nodes = new SectionOcclusionGraphRef.Node[size];
        }

        public void put(SectionRenderDispatcherRef.RenderSection section, SectionOcclusionGraphRef.Node node) {
            this.nodes[section.index] = node;
        }

        @Nullable
        public SectionOcclusionGraphRef.Node get(SectionRenderDispatcherRef.RenderSection section) {
            int i = section.index;
            return i >= 0 && i < this.nodes.length ? this.nodes[i] : null;
        }
    }
}



