package net.alnv.javareforged.API.components.widgets;

import net.minecraft.client.gui.GuiGraphics;
import java.util.function.BiConsumer;

public class Scrollbar {

    public enum Orientation {
        VERTICAL,
        HORIZONTAL
    }

    private final Orientation orientation;
    private int trackX, trackY, trackLength;
    private BiConsumer<GuiGraphics, Scrollbar> renderer;

    // Estos valores los actualizará el ScrollablePanel
    public double handlePosition = 0.0; // 0.0 a 1.0
    public double handleLength = 1.0;   // 0.0 a 1.0

    private Scrollbar(Orientation orientation) {
        this.orientation = orientation;
    }

    public void render(GuiGraphics gui) {
        if (renderer != null) {
            renderer.accept(gui, this);
        }
    }

    // --- Métodos de cálculo del Handle (Mango) ---

    /**
     * Calcula el tamaño (altura o anchura) del mango de la barra de scroll.
     * @return El tamaño en píxeles, con un mínimo de 10.
     */
    public int getHandleSize() {
        int size = (int) (trackLength * handleLength);
        return Math.max(10, size);
    }

    /**
     * Calcula la coordenada X absoluta donde debe dibujarse el mango.
     * Solo útil para barras horizontales.
     */
    public int getHandleX() {
        if (orientation == Orientation.VERTICAL) return trackX;
        
        int handleW = getHandleSize();
        int availableSpace = trackLength - handleW;
        return trackX + (int) (availableSpace * handlePosition);
    }

    /**
     * Calcula la coordenada Y absoluta donde debe dibujarse el mango.
     * Solo útil para barras verticales.
     */
    public int getHandleY() {
        if (orientation == Orientation.HORIZONTAL) return trackY;

        int handleH = getHandleSize();
        int availableSpace = trackLength - handleH;
        return trackY + (int) (availableSpace * handlePosition);
    }

    // --- Getters para los renderizadores ---
    public Orientation getOrientation() { return orientation; }
    public int getTrackX() { return trackX; }
    public int getTrackY() { return trackY; }
    public int getTrackLength() { return trackLength; }

    public void setTrackX(int x) { this.trackX = x; }
    public void setTrackY(int y) { this.trackY = y; }

    public void setRenderer(BiConsumer<GuiGraphics, Scrollbar> renderer) { this.renderer = renderer; }

    // --- BUILDER ---
    public static class Builder {
        private final Scrollbar instance;

        public Builder(Orientation orientation) {
            this.instance = new Scrollbar(orientation);
        }

        public Builder withTrack(int x, int y, int length) {
            instance.trackX = x;
            instance.trackY = y;
            instance.trackLength = length;
            return this;
        }

        public Builder withRenderer(BiConsumer<GuiGraphics, Scrollbar> renderer) {
            instance.renderer = renderer;
            return this;
        }

        public Scrollbar build() {
            return instance;
        }
    }
}