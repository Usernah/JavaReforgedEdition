package net.alnv.javareforged.API.components.widgets;

import net.alnv.javareforged.API.components.interfaces.IEffectControl;
import net.alnv.javareforged.API.components.interfaces.IWidgetRenderer;
import net.alnv.javareforged.API.render.Render;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

public class TextBox extends EditBox implements IEffectControl {

    // --- Propiedades de Estilo (usadas por los renderizadores por defecto) ---
    private Render.TextAlign customAlignment = Render.TextAlign.LEFT;
    private boolean customShadow = true;
    private int customTextColor = 0xFFFFFFFF;
    private int placeholderColor = 0xFFAAAAAA;
    private int padding = 4;
    private Component customSuggestion;

    private boolean hasEffect = false;
    private IWidgetRenderer renderer;

    public TextBox(int x, int y, int width, int height, Component message) {
        super(Minecraft.getInstance().font, x, y, width, height, message);
        this.setBordered(false);
        this.renderer = this::defaultRender;
    }

    @Override
    public boolean hasEffect() {
        return this.hasEffect;
    }

    @Override
    public void setEffect(boolean active) {
        this.hasEffect = active;
    }

    @Override
    public void renderWidget(@NotNull GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        if (this.renderer != null) {
            this.renderer.render(gui, this, mouseX, mouseY, partialTick);
        }
    }

    public void defaultRender(GuiGraphics gui, AbstractWidget widget, int mouseX, int mouseY, float partialTick) {
        if (!this.isVisible()) return;
        // Render por defecto: Comportamiento Vanilla de EditBox
        super.renderWidget(gui, mouseX, mouseY, partialTick);
    }

    // Getters para el Renderer Externo
    public Render.TextAlign getCustomAlignment() { return customAlignment; }
    public boolean isCustomShadow() { return customShadow; }
    public int getCustomTextColor() { return customTextColor; }
    public int getPlaceholderColor() { return placeholderColor; }
    public int getPadding() { return padding; }
    public Component getCustomSuggestion() { return customSuggestion; }

    public void setRenderer(IWidgetRenderer renderer) { this.renderer = renderer; }

    // --- BUILDER ---
    public static class Builder {
        private final TextBox instance;

        public Builder(int x, int y, int width, int height) {
            this.instance = new TextBox(x, y, width, height, Component.empty());
        }

        public Builder withPlaceholder(Component placeholder) {
            instance.customSuggestion = placeholder;
            instance.setSuggestion("");
            return this;
        }

        public Builder withInitialValue(String text) { instance.setValue(text); return this; }
        public Builder withTextColor(int color) { instance.customTextColor = color; return this; }
        public Builder withPlaceholderColor(int color) { instance.placeholderColor = color; return this; }
        public Builder withShadow(boolean shadow) { instance.customShadow = shadow; return this; }
        public Builder withPadding(int padding) { instance.padding = padding; return this; }
        public Builder withAlignment(Render.TextAlign align) { instance.customAlignment = align; return this; }
        public Builder onValueChange(Consumer<String> action) { instance.setResponder(action); return this; }
        public Builder withEffect(boolean effect) { instance.setEffect(effect); return this; }
        public Builder withRenderer(IWidgetRenderer renderer) { instance.setRenderer(renderer); return this; }

        public TextBox build() {
            return instance;
        }
    }
}
