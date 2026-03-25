package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SectionRenderDispatcher.class)
public interface SectionRenderDispatcherStateAccessor {
    @Accessor("level")
    ClientLevel tsw$getLevel();

    @Accessor("renderer")
    LevelRenderer tsw$getRenderer();
}
