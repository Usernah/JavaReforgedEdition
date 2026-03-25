package net.alnv.javareforged.mixin.multiLocalPLayer;

import java.util.Collection;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection")
public interface RenderSectionCompileInvoker {
    @Invoker("updateGlobalBlockEntities")
    void tsw$invokeUpdateGlobalBlockEntities(Collection<BlockEntity> blockEntities);
}
