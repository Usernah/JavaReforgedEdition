package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.minecraft.client.Camera;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface GameRendererEffectsInvoker {
    @Invoker("getFov")
    double tsw$invokeGetFov(Camera camera, float partialTick, boolean useFovSetting);

    @Invoker("renderConfusionOverlay")
    void tsw$invokeRenderConfusionOverlay(GuiGraphics guiGraphics, float intensity);

    @Invoker("renderItemActivationAnimation")
    void tsw$invokeRenderItemActivationAnimation(GuiGraphics guiGraphics, float partialTick);
}
