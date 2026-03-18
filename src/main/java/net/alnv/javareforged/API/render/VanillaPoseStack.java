package net.alnv.javareforged.API.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.alnv.javareforged.API.utils.Anchor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.entity.vehicle.Minecart;

public class VanillaPoseStack {

    public static void beginPose(GuiGraphics gui, int designX, int designY, int designW, int designH, int factor, Anchor anchor) {
        PoseStack poseStack = gui.pose();

        // --- 1. OBTENER DATOS Y PREPARAR VARIABLES ---
        float screenW = gui.guiWidth();
        float screenH = gui.guiHeight();
        float div = Math.max(1.0f, factor); // Evitar división por cero, el factor mínimo es 1.

        // --- 2. CALCULAR POSICIÓN Y TAMAÑO FINALES EN EL LIENZO VIRTUAL ---
        // Se divide todo por el factor para "alejar el zoom" y trabajar en un lienzo conceptualmente más grande.
        float finalW = designW / div;
        float finalH = designH / div;
        float finalOffsetX = designX;
        float finalOffsetY = designY;

        float finalX; // La coordenada X final (esquina superior izquierda) donde se dibujará el widget
        float finalY; // La coordenada Y final

        // --- 3. LÓGICA DE ANCLAJE ---
        // Calcula la esquina superior izquierda (finalX, finalY) basándose en el anclaje.
        switch (anchor) {
            case TOP_LEFT:
                finalX = finalOffsetX;
                finalY = finalOffsetY;
                break;
            case TOP:
                finalX = (screenW / 2f) - (finalW / 2f) + finalOffsetX;
                finalY = finalOffsetY;
                break;
            case TOP_RIGHT:
                finalX = screenW - finalW - finalOffsetX;
                finalY = finalOffsetY;
                break;
            case LEFT:
                finalX = finalOffsetX;
                finalY = (screenH / 2f) - (finalH / 2f) + finalOffsetY;
                break;
            case RIGHT:
                finalX = screenW - finalW - finalOffsetX;
                finalY = (screenH / 2f) - (finalH / 2f) + finalOffsetY;
                break;
            case BOTTOM_LEFT:
                finalX = finalOffsetX;
                finalY = screenH - finalH - finalOffsetY;
                break;
            case BOTTOM:
                finalX = (screenW / 2f) - (finalW / 2f) + finalOffsetX;
                finalY = screenH - finalH - finalOffsetY;
                break;
            case BOTTOM_RIGHT:
                finalX = screenW - finalW - finalOffsetX;
                finalY = screenH - finalH - finalOffsetY;
                break;
            case CENTER:
            default:
                finalX = (screenW / 2f) - (finalW / 2f) + finalOffsetX;
                finalY = (screenH / 2f) - (finalH / 2f) + finalOffsetY;
                break;
        }

        // --- 4. APLICAR TRANSFORMACIÓN AL POSESTACK ---
        poseStack.pushPose();

    }

    /**
     * Finaliza el bloque de renderizado transformado, restaurando el PoseStack.
     */
    public static void endPose(GuiGraphics gui) {
        gui.pose().popPose();
    }

    public static void Widget (AbstractWidget widget, int designX, int designY, int designW, int designH, int factor, Anchor anchor) {

        // --- 1. OBTENER DATOS Y PREPARAR VARIABLES ---
        float screenW = Minecraft.getInstance().getWindow().getWidth();
        float screenH = Minecraft.getInstance().getWindow().getHeight();
        float div = Math.max(1.0f, factor); // Evitar división por cero, el factor mínimo es 1.

        // --- 2. CALCULAR POSICIÓN Y TAMAÑO FINALES EN EL LIENZO VIRTUAL ---
        // Se divide todo por el factor para "alejar el zoom" y trabajar en un lienzo conceptualmente más grande.
        float finalW = designW / div;
        float finalH = designH / div;
        float finalOffsetX = designX;
        float finalOffsetY = designY;

        float finalX;
        float finalY;

        // --- 3. LÓGICA DE ANCLAJE ---
        // Calcula la esquina superior izquierda (finalX, finalY) basándose en el anclaje.
        switch (anchor) {
            case TOP_LEFT:
                finalX = finalOffsetX;
                finalY = finalOffsetY;
                break;
            case TOP:
                finalX = (screenW / 2f) - (finalW / 2f) + finalOffsetX;
                finalY = finalOffsetY;
                break;
            case TOP_RIGHT:
                finalX = screenW - finalW - finalOffsetX;
                finalY = finalOffsetY;
                break;
            case LEFT:
                finalX = finalOffsetX;
                finalY = (screenH / 2f) - (finalH / 2f) + finalOffsetY;
                break;
            case RIGHT:
                finalX = screenW - finalW - finalOffsetX;
                finalY = (screenH / 2f) - (finalH / 2f) + finalOffsetY;
                break;
            case BOTTOM_LEFT:
                finalX = finalOffsetX;
                finalY = screenH - finalH - finalOffsetY;
                break;
            case BOTTOM:
                finalX = (screenW / 2f) - (finalW / 2f) + finalOffsetX;
                finalY = screenH - finalH - finalOffsetY;
                break;
            case BOTTOM_RIGHT:
                finalX = screenW - finalW - finalOffsetX;
                finalY = screenH - finalH - finalOffsetY;
                break;
            case CENTER:
            default:
                finalX = (screenW / 2f) - (finalW / 2f) + finalOffsetX;
                finalY = (screenH / 2f) - (finalH / 2f) + finalOffsetY;
                break;
        }
        widget.setHeight(Math.round(finalH));
        widget.setWidth(Math.round(finalW));
        widget.setY(Math.round(finalX));
        widget.setX(Math.round(finalY));
    }

    public static void WidgetPanel (AbstractWidget widget, int designW, int designH, int factor) {
        float div = Math.max(1.0f, factor); // Evitar división por cero, el factor mínimo es 1.

        // --- 2. CALCULAR POSICIÓN Y TAMAÑO FINALES EN EL LIENZO VIRTUAL ---
        // Se divide todo por el factor para "alejar el zoom" y trabajar en un lienzo conceptualmente más grande.
        float finalW = designW / div;
        float finalH = designH / div;
        widget.setHeight(Math.round(finalH));
        widget.setWidth(Math.round(finalW));
    }
}
