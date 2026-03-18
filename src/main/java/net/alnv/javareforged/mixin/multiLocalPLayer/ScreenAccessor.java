package net.alnv.javareforged.mixin.multiLocalPLayer;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Screen.class)
public interface ScreenAccessor {
    @Accessor("minecraft")
    @Nullable
    Minecraft tsw$getMinecraft();

    @Accessor("width")
    int tsw$getWidth();

    @Accessor("height")
    int tsw$getHeight();
}
