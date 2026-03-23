package net.alnv.javareforged.LocalPLayerAPI.context.terrain;

import java.util.List;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;

public record SharedTerrainCompiledData(
    long revision,
    int renderLayerMask,
    int blockEntityCount,
    boolean hasTransparencyState,
    boolean hasRenderableLayers
) {
    public static SharedTerrainCompiledData from(long revision, SectionRenderDispatcher.CompiledSection compiledSection) {
        int mask = 0;
        List<RenderType> layers = RenderType.chunkBufferLayers();
        for (int index = 0; index < layers.size(); index++) {
            if (!compiledSection.isEmpty(layers.get(index))) {
                mask |= 1 << index;
            }
        }

        return new SharedTerrainCompiledData(
            revision,
            mask,
            compiledSection.getRenderableBlockEntities().size(),
            !compiledSection.isEmpty(RenderType.translucent()),
            !compiledSection.hasNoRenderableLayers()
        );
    }

    public boolean hasLayer(RenderType renderType) {
        List<RenderType> layers = RenderType.chunkBufferLayers();
        int index = layers.indexOf(renderType);
        return index >= 0 && (this.renderLayerMask & (1 << index)) != 0;
    }
}
