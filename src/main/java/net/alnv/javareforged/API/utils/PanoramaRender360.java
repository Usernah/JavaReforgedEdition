package net.alnv.javareforged.API.utils;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;


public class PanoramaRender360 {

    private static final ResLoader PANORAMA =
                ResLoader.NameSpaceAndPatch("javareforged", "textures/panorama/stars.png");

    private static final int IMAGE_WIDTH = 1560;
    private static final int IMAGE_HEIGHT = 810;

    private static final float SPEED_PIXELS_PER_SECOND = 60f;

    private static long lastTimeNs = System.nanoTime();
    private static float offset = 0f;

    public static void reset() {
        offset = 0f;
        lastTimeNs = System.nanoTime();
    }

    public static void render(GuiGraphics guiGraphics, int screenWidth, int screenHeight) {
        float panoramaScale = Math.max((float) screenWidth / IMAGE_WIDTH, (float) screenHeight / IMAGE_HEIGHT);
        int renderWidth = (int) (IMAGE_WIDTH * panoramaScale);
        int renderHeight = (int) (IMAGE_HEIGHT * panoramaScale);

        int offsetX = (screenWidth - renderWidth) / 2;
        int offsetY = (screenHeight - renderHeight) / 2;

        long currentTimeNs = System.nanoTime();
        float deltaTime = (currentTimeNs - lastTimeNs) / 1_000_000_000f;
        lastTimeNs = currentTimeNs;

        offset = (offset + SPEED_PIXELS_PER_SECOND * deltaTime) % IMAGE_WIDTH;

        float scrollOffset = offset * panoramaScale;

        for (float x = offsetX - scrollOffset; x < screenWidth; x += renderWidth) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(x, offsetY, 0);
            guiGraphics.blit(PANORAMA.res(), 0, 0, 0, 0, renderWidth, renderHeight, renderWidth, renderHeight);
            guiGraphics.pose().popPose();
        }

        RenderSystem.disableBlend();
    }
}
