package net.alnv.javareforged.mixin.multiLocalPLayer;

import java.util.concurrent.Executor;
import net.minecraft.client.renderer.SectionBufferBuilderPool;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SectionRenderDispatcher.class)
public interface SectionRenderDispatcherCompileAccessor {
    @Accessor("bufferPool")
    SectionBufferBuilderPool tsw$getBufferPool();

    @Accessor("sectionCompiler")
    SectionCompiler tsw$getSectionCompiler();

    @Accessor("executor")
    Executor tsw$getExecutor();
}
