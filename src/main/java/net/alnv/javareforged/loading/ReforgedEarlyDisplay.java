package net.alnv.javareforged.loading;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.neoforged.fml.earlydisplay.DisplayWindow;
import net.neoforged.neoforge.client.loading.NeoForgeLoadingOverlay;
import net.neoforged.neoforgespi.earlywindow.ImmediateWindowProvider;
import org.joml.Matrix4f;
// Importa LWJGL para dibujo directo
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

public class ReforgedEarlyDisplay extends DisplayWindow implements ImmediateWindowProvider {
    public static final String PROVIDER_NAME = "JavaReforgedDisplay";

    public ReforgedEarlyDisplay() {
        // Inicialización de tu lógica de carga (ej. cargar texturas de logo)
    }

    @Override
    public void render(int alpha) {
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
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0.0F, (float) fbWidth, (float) fbHeight, 0.0F, 0.1F, -0.1F), VertexSorting.ORTHOGRAPHIC_Z);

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
