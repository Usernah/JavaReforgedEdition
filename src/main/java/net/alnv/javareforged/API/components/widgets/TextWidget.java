package net.alnv.javareforged.API.components.widgets;

import net.alnv.javareforged.API.render.Draw;
import net.alnv.javareforged.API.render.Render;
import net.alnv.javareforged.API.utils.ResLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class TextWidget extends JavaBaseWidget {

    private boolean shadow;
    private Render.TextAlign align;
    private float scale;
    private int color;
    private ResLoader customFont;
    // Futuras propiedades como scrollWidth, scrollSpeed, etc. irían aquí

    private TextWidget(Builder builder) {
        // En los textos, el ancho y alto a menudo son 0 porque dependen de la escala y fuente,
        // pero podemos pasarle los valores si queremos una "caja" de colisión.
        super(builder.x, builder.y, builder.width, builder.height, builder.text);
        this.scale = builder.scale;
        this.color = builder.color;
        this.shadow = builder.shadow;
        this.align = builder.align;
        this.customFont = builder.customFont;
    }

    @Override
    protected void renderWidget(@NotNull GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        if (!this.visible) return;

        // La magia: Tomamos los datos del widget (que pueden estar siendo modificados por
        // el WidgetAnimator) y se los inyectamos a nuestra API de dibujado.
        Draw.TextBuilder textDraw = Draw.text(this.getMessage(), this.getX(), this.getY())
                .color(this.color)
                .scale(this.scale)
                .shadow(this.shadow)
                .align(this.align);

        if (this.customFont != null) {
            textDraw.font(this.customFont);
        }

        // Si tuviéramos .scrollable() en Draw, lo llamaríamos aquí.

        textDraw.draw(gui);
    }

    // --- EL BUILDER ---
    public static class Builder {
        private final Component text;
        private final int x, y;
        private int width = 0, height = 0;

        private float scale = 1.0f;
        private int color = 0xFFFFFFFF;
        private boolean shadow = false;
        private Render.TextAlign align = Render.TextAlign.LEFT;
        private ResLoader customFont = null;

        public Builder(Component text, int x, int y) {
            this.text = text;
            this.x = x;
            this.y = y;
        }

        public Builder bounds(int width, int height) { this.width = width; this.height = height; return this; }
        public Builder scale(float scale) { this.scale = scale; return this; }
        public Builder color(int color) { this.color = color; return this; }
        public Builder shadow(boolean shadow) { this.shadow = shadow; return this; }
        public Builder align(Render.TextAlign align) { this.align = align; return this; }
        public Builder font(ResLoader font) { this.customFont = font; return this; }

        public TextWidget build() {
            return new TextWidget(this);
        }
    }
}