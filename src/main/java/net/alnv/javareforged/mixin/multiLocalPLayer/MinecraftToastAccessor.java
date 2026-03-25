package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface MinecraftToastAccessor {
    @Accessor("toast")
    ToastComponent tsw$getToast();
}
