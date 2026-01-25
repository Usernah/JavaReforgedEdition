package net.alnv.javareforged.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.neoforged.neoforge.client.loading.NeoForgeLoadingOverlay;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class MixinNeoForgeOverlay {

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderEnd(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();

        // Verificamos si el overlay actual es el de NeoForge
        if (mc.getOverlay() instanceof NeoForgeLoadingOverlay) {

            int fbWidth = mc.getWindow().getWidth();
            int fbHeight = mc.getWindow().getHeight();

            // Tu lógica de dibujo profesional
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

            // Matriz ortográfica de píxeles reales
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, (float)fbWidth, (float)fbHeight, 0.0F, 0.1F, -0.1F), VertexSorting.ORTHOGRAPHIC_Z);

            Tesselator tesselator = Tesselator.getInstance();
            BufferBuilder bufferbuilder = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

            // Cuadrado blanco de prueba
            bufferbuilder.addVertex(10.0F, 110.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);
            bufferbuilder.addVertex(110.0F, 110.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);
            bufferbuilder.addVertex(110.0F, 10.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);
            bufferbuilder.addVertex(10.0F, 10.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);

            BufferUploader.drawWithShader(bufferbuilder.buildOrThrow());

            RenderSystem.disableBlend();
        }
    }
}
