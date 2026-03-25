package net.alnv.javareforged.LocalPLayerAPI.ref.renderer.chunk;

import javax.annotation.Nullable;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class RenderRegionCacheRef {
    private final RenderRegionCache delegate = new RenderRegionCache();

    @Nullable
    public RenderChunkRegion createRegion(Level level, SectionPos sectionPos) {
        return this.delegate.createRegion(level, sectionPos);
    }

    @Nullable
    public RenderChunkRegion createRegion(Level level, SectionPos sectionPos, boolean nullForEmpty) {
        return this.delegate.createRegion(level, sectionPos, nullForEmpty);
    }
}




