package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameRenderer.class)
public interface GameRendererHostAccessor {
    @Accessor("minecraft")
    Minecraft tsw$getMinecraft();
}
