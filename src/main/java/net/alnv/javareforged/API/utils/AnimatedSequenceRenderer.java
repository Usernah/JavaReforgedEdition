package net.alnv.javareforged.API.utils;

import com.mojang.blaze3d.systems.RenderSystem;
import net.alnv.javareforged.API.render.Render;
import net.alnv.javareforged.Javareforged;
import net.minecraft.client.gui.GuiGraphics;

public class AnimatedSequenceRenderer {

    private final ResLoader[] frames;
    private final int frameCount;
    private final float durationMs;
    
    // Dimensiones originales de las imágenes (necesario para el cálculo de escala)
    private final int imageWidth;
    private final int imageHeight;

    /**
     * @param basePath Ruta base dentro de texturas (ej: "textures/background/firstversion")
     * @param frameCount Cantidad total de frames (ej: 75)
     * @param imageWidth Ancho original de la imagen (ej: 1920)
     * @param imageHeight Alto original de la imagen (ej: 1080)
     */
    public AnimatedSequenceRenderer(String basePath, int frameCount, int imageWidth, int imageHeight) {
        this.frameCount = frameCount;
        this.imageWidth = imageWidth;
        this.imageHeight = imageHeight;
        this.durationMs = 5000.0f; // 5 segundos

        this.frames = new ResLoader[frameCount];
        
        // Precargar ResLoaders: frame_001, frame_002, ...
        for (int i = 0; i < frameCount; i++) {
            // Formato %03d genera 001, 002, 010, 075, etc.
            String fileName = String.format("frame_%03d.png", i + 1);
            String fullPath = basePath + "/" + fileName;
            
            // Usar ResLoader.NameSpaceAndPatch para cargar la textura
            this.frames[i] = ResLoader.NameSpaceAndPatch(Javareforged.MODID, fullPath);
        }
    }

    public void render(GuiGraphics gui, int screenWidth, int screenHeight) {
        long currentTime = System.currentTimeMillis();
        
        // 1. Calcular posición en el ciclo de tiempo (0.0 a 1.0)
        float timeInCycle = (currentTime % (long)durationMs) / durationMs;
        
        // 2. Determinar frame actual y siguiente
        float totalFramesPos = timeInCycle * frameCount;
        int currentFrameIndex = (int) totalFramesPos;
        int nextFrameIndex = (currentFrameIndex + 1) % frameCount;
        
        // 3. Calcular interpolación (alpha) para el cross-fade
        float alpha = totalFramesPos - currentFrameIndex;

        // 4. Calcular Escala y Posición (Lógica Cover / Aspect Fill)
        float scale = Math.max((float)screenWidth / imageWidth, (float)screenHeight / imageHeight);
        
        int renderWidth = (int)(imageWidth * scale);
        int renderHeight = (int)(imageHeight * scale);
        
        // Centrar la imagen
        int x = (screenWidth - renderWidth) / 2;
        int y = (screenHeight - renderHeight) / 2;

        // 5. Renderizar
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // Dibujar Frame Actual (Base)
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        Render.Texture(gui, frames[currentFrameIndex], x, y, renderWidth, renderHeight);

        // Dibujar Siguiente Frame (Interpolado encima)
        if (alpha > 0.01f) {
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);
            Render.Texture(gui, frames[nextFrameIndex], x, y, renderWidth, renderHeight);
        }

        // Restaurar color
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.disableBlend();
    }
}