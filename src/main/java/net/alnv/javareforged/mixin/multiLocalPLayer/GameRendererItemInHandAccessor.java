package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameRenderer.class)
public interface GameRendererItemInHandAccessor {
    @Accessor("itemInHandRenderer")
    ItemInHandRenderer tsw$getItemInHandRenderer();
}
