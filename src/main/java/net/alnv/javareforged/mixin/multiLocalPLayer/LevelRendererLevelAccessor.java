package net.alnv.javareforged.mixin.multiLocalPLayer;

import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelRenderer.class)
public interface LevelRendererLevelAccessor {
    @Accessor("level")
    @Nullable
    ClientLevel tsw$getLevelReference();

    @Accessor("level")
    void tsw$setLevelReference(@Nullable ClientLevel level);
}
