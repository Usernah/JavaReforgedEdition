package net.alnv.javareforged.LocalPLayerAPI.ref.renderer.chunk;

import net.alnv.javareforged.LocalPLayerAPI.ref.vertex.BufferBuilderRef;
import net.alnv.javareforged.LocalPLayerAPI.ref.vertex.ByteBufferBuilderRef;
import net.alnv.javareforged.LocalPLayerAPI.ref.vertex.DefaultVertexFormatRef;
import net.alnv.javareforged.LocalPLayerAPI.ref.vertex.MeshDataRef;
import com.mojang.blaze3d.vertex.PoseStack;
import net.alnv.javareforged.LocalPLayerAPI.ref.vertex.VertexFormatRef;
import com.mojang.blaze3d.vertex.VertexSorting;
import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.ref.renderer.SectionBufferBuilderPackRef;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.*;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class SectionCompilerRef {
    private final BlockRenderDispatcher blockRenderer;
    private final BlockEntityRenderDispatcher blockEntityRenderer;

    public SectionCompilerRef(BlockRenderDispatcher blockRenderer, BlockEntityRenderDispatcher blockEntityRenderer) {
        this.blockRenderer = blockRenderer;
        this.blockEntityRenderer = blockEntityRenderer;
    }

    public SectionCompilerRef.Results compile(SectionPos sectionPos, RenderChunkRegion renderChunkRegion, VertexSorting vertexSorting, SectionBufferBuilderPackRef sectionBufferBuilderPack) {
        return compile(sectionPos, renderChunkRegion, vertexSorting, sectionBufferBuilderPack, List.of());
    }

    public SectionCompilerRef.Results compile(
        SectionPos sectionPos,
        RenderChunkRegion renderChunkRegion,
        VertexSorting vertexSorting,
        SectionBufferBuilderPackRef sectionBufferBuilderPack,
        List<net.neoforged.neoforge.client.event.AddSectionGeometryEvent.AdditionalSectionRenderer> additionalRenderers
    ) {
        SectionCompilerRef.Results sectioncompiler$results = new SectionCompilerRef.Results();
        BlockPos blockpos = sectionPos.origin();
        BlockPos blockpos1 = blockpos.offset(15, 15, 15);
        VisGraph visgraph = new VisGraph();
        PoseStack posestack = new PoseStack();
        ModelBlockRenderer.enableCaching();
        Map<RenderType, BufferBuilderRef> map = new Reference2ObjectArrayMap<>(RenderType.chunkBufferLayers().size());
        RandomSource randomsource = RandomSource.create();

        for (BlockPos blockpos2 : BlockPos.betweenClosed(blockpos, blockpos1)) {
            BlockState blockstate = renderChunkRegion.getBlockState(blockpos2);
            if (blockstate.isSolidRender(renderChunkRegion, blockpos2)) {
                visgraph.setOpaque(blockpos2);
            }

            if (blockstate.hasBlockEntity()) {
                BlockEntity blockentity = renderChunkRegion.getBlockEntity(blockpos2);
                if (blockentity != null) {
                    this.handleBlockEntity(sectioncompiler$results, blockentity);
                }
            }

            FluidState fluidstate = blockstate.getFluidState();
            if (!fluidstate.isEmpty()) {
                RenderType rendertype = ItemBlockRenderTypes.getRenderLayer(fluidstate);
                BufferBuilderRef bufferbuilder = this.getOrBeginLayer(map, sectionBufferBuilderPack, rendertype);
                this.blockRenderer.renderLiquid(blockpos2, renderChunkRegion, bufferbuilder, blockstate, fluidstate);
            }

            if (blockstate.getRenderShape() == RenderShape.MODEL) {
                var model = this.blockRenderer.getBlockModel(blockstate);
                var modelData = renderChunkRegion.getModelData(blockpos2);
                modelData = model.getModelData(renderChunkRegion, blockpos2, blockstate, modelData);
                randomsource.setSeed(blockstate.getSeed(blockpos2));
                for (RenderType rendertype2 : model.getRenderTypes(blockstate, randomsource, modelData)) {
                    BufferBuilderRef bufferbuilder1 = this.getOrBeginLayer(map, sectionBufferBuilderPack, rendertype2);
                    posestack.pushPose();
                    posestack.translate(
                        (float)SectionPos.sectionRelative(blockpos2.getX()),
                        (float)SectionPos.sectionRelative(blockpos2.getY()),
                        (float)SectionPos.sectionRelative(blockpos2.getZ())
                    );
                    this.blockRenderer.renderBatched(blockstate, blockpos2, renderChunkRegion, posestack, bufferbuilder1, true, randomsource, modelData, rendertype2);
                    posestack.popPose();
                }
            }
        }

        net.neoforged.neoforge.client.ClientHooks.addAdditionalGeometry(
            additionalRenderers,
            type -> this.getOrBeginLayer(map, sectionBufferBuilderPack, type),
            renderChunkRegion,
            posestack
        );

        for (Entry<RenderType, BufferBuilderRef> entry : map.entrySet()) {
            RenderType rendertype1 = entry.getKey();
            MeshDataRef meshdata = entry.getValue().build();
            if (meshdata != null) {
                if (rendertype1 == RenderType.translucent()) {
                    sectioncompiler$results.transparencyState = meshdata.sortQuads(sectionBufferBuilderPack.buffer(RenderType.translucent()), vertexSorting);
                }

                sectioncompiler$results.renderedLayers.put(rendertype1, meshdata);
            }
        }

        ModelBlockRenderer.clearCache();
        sectioncompiler$results.visibilitySet = visgraph.resolve();
        return sectioncompiler$results;
    }

    private BufferBuilderRef getOrBeginLayer(
        Map<RenderType, BufferBuilderRef> buffers,
        SectionBufferBuilderPackRef sectionBufferBuilderPack,
        RenderType renderType
    ) {
        BufferBuilderRef bufferbuilder = buffers.get(renderType);
        if (bufferbuilder == null) {
            ByteBufferBuilderRef bytebufferbuilder = sectionBufferBuilderPack.buffer(renderType);
            bufferbuilder = new BufferBuilderRef(bytebufferbuilder, VertexFormatRef.Mode.QUADS, DefaultVertexFormatRef.BLOCK);
            buffers.put(renderType, bufferbuilder);
        }

        return bufferbuilder;
    }

    private <E extends BlockEntity> void handleBlockEntity(SectionCompilerRef.Results results, E blockEntity) {
        BlockEntityRenderer<E> blockentityrenderer = this.blockEntityRenderer.getRenderer(blockEntity);
        if (blockentityrenderer != null) {
            if (blockentityrenderer.shouldRenderOffScreen(blockEntity)) {
                results.globalBlockEntities.add(blockEntity);
            } else {
                results.blockEntities.add(blockEntity);
            }
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static final class Results {
        public final List<BlockEntity> globalBlockEntities = new ArrayList<>();
        public final List<BlockEntity> blockEntities = new ArrayList<>();
        public final Map<RenderType, MeshDataRef> renderedLayers = new Reference2ObjectArrayMap<>();
        public VisibilitySet visibilitySet = new VisibilitySet();
        @Nullable
        public MeshDataRef.SortState transparencyState;

        public void release() {
            this.renderedLayers.values().forEach(MeshDataRef::close);
        }
    }
}






