package net.alnv.javareforged.API.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.alnv.javareforged.ui.TransitionType;
import net.minecraft.client.gui.GuiGraphics;

public class RenderAnimator {

    // 🎬 Ahora aceptamos 'slideDistance' para que cada screen decida cuánto moverse
    public static void applyGlobalTransition(GuiGraphics gui, TransitionType type, float progress, int width, int height, int slideDistance) {
        if (progress >= 1.0f || type == TransitionType.NONE) return;

        float t = progress;

        // Solo FADE lineal; los slide mantienen easing cúbico.
        float smoothProgress = (type == TransitionType.FADE)
                ? t
                : 1.0f - (float) Math.pow(1.0f - t, 3);

        float invProgress = 1.0f - smoothProgress;
        float dist = (float) slideDistance;

        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, smoothProgress);

        switch (type) {
            case SLIDE_LEFT:
                gui.pose().translate(dist * invProgress, 0, 0);
                break;
            case SLIDE_RIGHT:
                gui.pose().translate(-dist * invProgress, 0, 0);
                break;
            case SLIDE_UP:
                gui.pose().translate(0, dist * invProgress, 0);
                break;
            case SLIDE_DOWN:
                gui.pose().translate(0, -dist * invProgress, 0);
                break;
            case FADE:
                break;
        }
    }

    public static void clearTransition(TransitionType type) {
        // Siempre restaurar el color
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }
}