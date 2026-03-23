package net.alnv.javareforged.mixin.multiLocalPLayer;

import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection")
public interface RenderSectionStateAccessor {
    @Accessor("this$0")
    SectionRenderDispatcher tsw$getDispatcher();

    @Accessor("buffers")
    Map<RenderType, VertexBuffer> tsw$getBuffers();

    @Mutable
    @Accessor("buffers")
    void tsw$setBuffers(Map<RenderType, VertexBuffer> buffers);

    @Accessor("dirty")
    void tsw$setDirtyFlag(boolean dirty);

    @Accessor("playerChanged")
    void tsw$setPlayerChanged(boolean playerChanged);
}
