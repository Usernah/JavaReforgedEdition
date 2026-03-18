package net.alnv.javareforged.API.components.widgets;

import net.alnv.javareforged.API.components.interfaces.IWidgetRenderer;
import net.alnv.javareforged.API.render.Render;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class TextLabel extends JavaBaseWidget {

    private List<FormattedCharSequence> lines = new ArrayList<>();
    private int padding = 0;
    private int textColor = 0xFFFFFFFF;
    private boolean shadow = false;
    private Render.TextAlign alignment = Render.TextAlign.LEFT;
    private boolean scrollEnabled = false;
    private double scrollY = 0.0;
    private int totalTextHeight = 0;
    private Component originalText = Component.empty();
    private IWidgetRenderer renderer;

    private TextLabel(int x, int y, int width, int height) {
        super(x, y, width, height, Component.empty());
        this.renderer = this::defaultRender;
    }

    private void setText(Component text) {
        this.originalText = text;
        this.lines.clear();
        Font font = Minecraft.getInstance().font;
        
        this.lines.addAll(font.split(text, this.width - (this.padding * 2)));
        
        this.totalTextHeight = this.lines.size() * font.lineHeight;
        this.scrollY = 0;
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

        Font font = Minecraft.getInstance().font;
        Render.Scissor(gui, getX(), getY(), getWidth(), getHeight());

        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence line = lines.get(i);
            int lineY = getY() + padding + (i * font.lineHeight) - (int)scrollY;

            int lineX = getX() + padding;
            if (alignment == Render.TextAlign.CENTER) {
                lineX = getX() + getWidth() / 2;
            } else if (alignment == Render.TextAlign.RIGHT) {
                lineX = getX() + getWidth() - padding;
            }

            if (lineY >= getY() - font.lineHeight && lineY <= getY() + getHeight()) {
                Render.TEXT(gui, line, lineX, lineY, 1.0f, textColor, shadow, alignment);
            }
        }

        Render.ScissorClose(gui);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.scrollEnabled && isHovered) {
            int maxScroll = Math.max(0, this.totalTextHeight - (this.height - this.padding * 2));
            this.scrollY = Mth.clamp(this.scrollY - (scrollY * 10), 0, maxScroll);
            return true;
        }
        return false;
    }

    public int getCurrentScrollLine() {
        return (int) (this.scrollY / Minecraft.getInstance().font.lineHeight);
    }

    // Getters para el Renderer Externo
    public List<FormattedCharSequence> getLines() { return lines; }
    public int getPadding() { return padding; }
    public int getTextColor() { return textColor; }
    public boolean isShadow() { return shadow; }
    public Render.TextAlign getAlignment() { return alignment; }
    public boolean isScrollEnabled() { return scrollEnabled; }
    public double getScrollY() { return scrollY; }
    public int getTotalTextHeight() { return totalTextHeight; }

    public void setRenderer(IWidgetRenderer renderer) { this.renderer = renderer; }

    // --- BUILDER ---
    public static class Builder {
        private final TextLabel instance;

        public Builder(int x, int y, int width, int height) {
            this.instance = new TextLabel(x, y, width, height);
        }

        public Builder withText(Component text) {
            instance.setText(text);
            return this;
        }

        public Builder withPadding(int padding) {
            instance.padding = padding;
            if (instance.originalText != null) {
                instance.setText(instance.originalText);
            }
            return this;
        }

        public Builder withTextColor(int color) {
            instance.textColor = color;
            return this;
        }

        public Builder withShadow(boolean shadow) {
            instance.shadow = shadow;
            return this;
        }

        public Builder withAlignment(Render.TextAlign alignment) {
            instance.alignment = alignment;
            return this;
        }

        public Builder enableScroll(boolean scroll) {
            instance.scrollEnabled = scroll;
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

        public TextLabel build() {
            return instance;
        }
    }
}