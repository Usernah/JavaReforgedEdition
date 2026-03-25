package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MouseHandler.class)
public interface MouseHandlerPositionAccessor {
    @Accessor("xpos")
    double tsw$getXpos();

    @Accessor("ypos")
    double tsw$getYpos();
}
