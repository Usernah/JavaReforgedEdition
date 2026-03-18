package net.alnv.javareforged.API.components.widgets;

import net.alnv.javareforged.API.components.interfaces.IWidgetRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

public class LoadBar extends JavaBaseWidget {

    public enum Orientation {
        VERTICAL,
        HORIZONTAL
    }

    private double progress = 0.0;
    private Orientation orientation = Orientation.HORIZONTAL;

    private IWidgetRenderer renderer;

    private LoadBar(int x, int y, int width, int height) {
        super(x, y, width, height, Component.empty());
        this.renderer = this::defaultRender;
    }

    @Override
    protected void renderWidget(@NotNull GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(gui, mouseX, mouseY, partialTick);
        if (this.renderer != null) {
            this.renderer.render(gui, this, mouseX, mouseY, partialTick);
        }
    }


    @Override
    public void onClick(double mouseX, double mouseY) {
    }

    public void defaultRender(GuiGraphics gui, AbstractWidget widget, int mouseX, int mouseY, float partialTick) {
        if (!this.visible) return;
        // Render por defecto vacío o básico (debug)
        // Si quieres ver algo por defecto, podrías dibujar un cuadro negro aquí,
        // pero lo ideal es obligar a usar un renderer o un estilo.
    }

    // --- API Pública ---
    public double getProgress() {
        return this.progress;
    }

    public void setProgress(double progress) {
        this.progress = Mth.clamp(progress, 0.0, 1.0);
    }
    
    public Orientation getOrientation() {
        return this.orientation;
    }

    public void setRenderer(IWidgetRenderer renderer) { this.renderer = renderer; }

    // --- BUILDER ---
    public static class Builder {
        private final LoadBar instance;

        public Builder(int x, int y, int width, int height) {
            this.instance = new LoadBar(x, y, width, height);
        }

        public Builder withOrientation(Orientation orientation) {
            instance.orientation = orientation;
            return this;
        }

        public Builder withInitialProgress(double progress) {
            instance.setProgress(progress);
            return this;
        }

        public Builder withEffect(boolean effect) {
            instance.setEffect(effect);
            return this;
        }

        public Builder withRenderer(IWidgetRenderer renderer) {
            instance.setRenderer(renderer);
            return this;
        }

        public LoadBar build() {
            return instance;
        }
    }
}
