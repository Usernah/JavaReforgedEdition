package net.alnv.javareforged.API.components.widgets;

import net.alnv.javareforged.API.render.Draw;
import net.alnv.javareforged.API.utils.ResLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class TextureWidget extends JavaBaseWidget {

    private final ResLoader texture;
    private final int color;

    // Atlas
    private final int u, v;
    private final float uWidth, vHeight, atlasWidth, atlasHeight;

    // NineSlice
    private final boolean isNineSlice;
    private final int nsTop, nsBottom, nsLeft, nsRight;
    private final Draw.CenterMode nsCenterMode;

    private TextureWidget(Builder builder) {
        super(builder.x, builder.y, builder.width, builder.height, Component.empty());
        this.texture = builder.texture;
        this.color = builder.color;

        this.u = builder.u; this.v = builder.v;
        this.uWidth = builder.uWidth; this.vHeight = builder.vHeight;
        this.atlasWidth = builder.atlasWidth; this.atlasHeight = builder.atlasHeight;

        this.isNineSlice = builder.isNineSlice;
        this.nsTop = builder.nsTop; this.nsBottom = builder.nsBottom;
        this.nsLeft = builder.nsLeft; this.nsRight = builder.nsRight;
        this.nsCenterMode = builder.nsCenterMode;
    }

    @Override
    protected void renderWidget(@NotNull GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        if (!this.visible) return;

        // Inyectamos las coordenadas ACTUALES del widget (¡animables!) a la API de Draw
        Draw.ImageBuilder imgDraw = Draw.image(this.texture, this.getX(), this.getY(), this.getWidth(), this.getHeight())
                .color(this.color); // El builder aplica el color

        if (this.uWidth != -1 && this.vHeight != -1) {
            imgDraw.uvCord(this.u, this.v)
                    .uvSize(this.uWidth, this.vHeight)
                    .atlasSize(this.atlasWidth, this.atlasHeight);
        }

        if (this.isNineSlice) {
            imgDraw.nineSlice(this.nsTop, this.nsBottom, this.nsLeft, this.nsRight, this.nsCenterMode);
        }

        imgDraw.draw(gui);
    }

    // --- EL BUILDER ---
    public static class Builder {
        private final ResLoader texture;
        private final int x, y, width, height;

        private int color = 0xFFFFFFFF;

        private int u = 0, v = 0;
        private float uWidth = -1, vHeight = -1, atlasWidth = -1, atlasHeight = -1;

        private boolean isNineSlice = false;
        private int nsTop = 0, nsBottom = 0, nsLeft = 0, nsRight = 0;
        private Draw.CenterMode nsCenterMode = Draw.CenterMode.STRETCH;

        public Builder(ResLoader texture, int x, int y, int width, int height) {
            this.texture = texture;
            this.x = x; this.y = y;
            this.width = width; this.height = height;
        }

        public Builder color(int color) { this.color = color; return this; }

        public Builder atlas(int u, int v, float uW, float vH, float aW, float aH) {
            this.u = u; this.v = v;
            this.uWidth = uW; this.vHeight = vH;
            this.atlasWidth = aW; this.atlasHeight = aH;
            return this;
        }

        public Builder nineSlice(int top, int bottom, int left, int right, Draw.CenterMode mode) {
            this.isNineSlice = true;
            this.nsTop = top; this.nsBottom = bottom;
            this.nsLeft = left; this.nsRight = right;
            this.nsCenterMode = mode;
            return this;
        }

        public TextureWidget build() {
            return new TextureWidget(this);
        }
    }
}