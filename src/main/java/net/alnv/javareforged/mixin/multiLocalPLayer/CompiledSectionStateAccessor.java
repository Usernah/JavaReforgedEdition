package net.alnv.javareforged.mixin.multiLocalPLayer;

import com.mojang.blaze3d.vertex.MeshData;
import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.chunk.VisibilitySet;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$CompiledSection")
public interface CompiledSectionStateAccessor {
    @Accessor("visibilitySet")
    void tsw$setVisibilitySet(VisibilitySet visibilitySet);

    @Accessor("renderableBlockEntities")
    List<BlockEntity> tsw$getRenderableBlockEntities();

    @Accessor("hasBlocks")
    Set<RenderType> tsw$getHasBlocks();

    @Accessor("transparencyState")
    void tsw$setTransparencyState(MeshData.SortState transparencyState);
}
