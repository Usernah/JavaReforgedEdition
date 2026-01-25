package net.alnv.javareforged.mixin;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
public class MixinLoadingOverlay {

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderCustom(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        int fbWidth = mc.getWindow().getWidth();
        int fbHeight = mc.getWindow().getHeight();

        // 1. Configuramos el estado igual que NeoForge para asegurar visibilidad
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        // 2. Usamos la misma matriz ortográfica de píxeles reales que usa NeoForge
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, (float)fbWidth, (float)fbHeight, 0.0F, 0.1F, -0.1F), VertexSorting.ORTHOGRAPHIC_Z);

        // 3. Dibujamos un cuadrado de prueba (un cuadrado blanco de 100px en la esquina)
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferbuilder = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        // Coordenadas en píxeles reales (0 a 100)
        bufferbuilder.addVertex(10.0F, 110.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);
        bufferbuilder.addVertex(110.0F, 110.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);
        bufferbuilder.addVertex(110.0F, 10.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);
        bufferbuilder.addVertex(10.0F, 10.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);

        BufferUploader.drawWithShader(bufferbuilder.buildOrThrow());

        RenderSystem.disableBlend();
    }
}
