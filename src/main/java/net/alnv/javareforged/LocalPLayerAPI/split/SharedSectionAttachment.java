package net.alnv.javareforged.LocalPLayerAPI.split;

import java.util.Collection;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;

public interface SharedSectionAttachment {
    void tsw$applySharedCompiled(SectionRenderDispatcher.CompiledSection compiledSection, boolean notifyRenderer);

    void tsw$applySharedGlobalBlockEntities(Collection<BlockEntity> blockEntities);

    void tsw$onSharedCompileCancelled();
}
