package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.alnv.javareforged.LocalPLayerAPI.split.ViewportRenderContext;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsViewportMixin {
    @Inject(method = "guiWidth", at = @At("HEAD"), cancellable = true)
    private void tsw$useViewportGuiWidth(CallbackInfoReturnable<Integer> cir) {
        if (ViewportRenderContext.isGuiPassActive()) {
            cir.setReturnValue(ViewportRenderContext.guiWidth());
        }
    }

    @Inject(method = "guiHeight", at = @At("HEAD"), cancellable = true)
    private void tsw$useViewportGuiHeight(CallbackInfoReturnable<Integer> cir) {
        if (ViewportRenderContext.isGuiPassActive()) {
            cir.setReturnValue(ViewportRenderContext.guiHeight());
        }
    }

    @Inject(method = "applyScissor", at = @At("HEAD"), cancellable = true)
    private void tsw$applyViewportAwareScissor(ScreenRectangle rectangle, CallbackInfo ci) {
        if (!ViewportRenderContext.isGuiPassActive()) {
            return;
        }

        if (rectangle != null) {
            double scale = ViewportRenderContext.effectiveGuiScale();
            int x = ViewportRenderContext.glX() + (int)((double)rectangle.left() * scale);
            int y = ViewportRenderContext.glY() + (int)((double)ViewportRenderContext.viewportHeight() - (double)rectangle.bottom() * scale);
            int width = Math.max(0, (int)((double)rectangle.width() * scale));
            int height = Math.max(0, (int)((double)rectangle.height() * scale));
            RenderSystem.enableScissor(x, y, width, height);
        } else {
            RenderSystem.disableScissor();
        }
        ci.cancel();
    }
}
