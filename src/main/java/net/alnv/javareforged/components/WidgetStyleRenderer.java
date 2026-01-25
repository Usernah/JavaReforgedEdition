package net.alnv.javareforged.components;

import net.alnv.reforgedapi.API.components.widgets.Button;
import net.alnv.reforgedapi.API.components.widgets.LoadBar;
import net.alnv.reforgedapi.API.render.Render;
import net.alnv.reforgedapi.API.utils.Anchor;
import net.alnv.reforgedapi.API.utils.ResLoader;
import net.alnv.reforgedapi.API.utils.Scale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.alnv.javareforged.components.WidgetsLayersSamples.BackgroundColor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class WidgetStyleRenderer {

    private WidgetStyleRenderer() {}

    public static void PressEf(AbstractWidget widget) {
        if (!(widget instanceof Button button)) {
            return;
        }

        if (button.isPressed()) {
            // Si el botón está presionado Y el efecto AÚN NO se ha aplicado...
            if (!button.isPressEffectApplied()) {
                // ...aplicamos el efecto visual.
            button.setHeight(button.getHeight() - 2);
            button.setY(button.getY() + 2);

                // Y levantamos el indicador para no volver a aplicarlo en el siguiente fotograma.
                button.setPressEffectApplied(true);
                // Volvemos a calcular los bounds con los valores de diseño modificados.
            }
        } else {
            // Si el botón NO está presionado Y el efecto SÍ estaba aplicado...
            if (button.isPressEffectApplied()) {
                // ...lo revertimos, restaurando el botón a su estado original.
                // ¡Usamos los valores ORIGINALES que guardamos!
                button.setHeight(button.getHeight() + 2);
                button.setY(button.getY() - 2);

                // Y bajamos el indicador.
                button.setPressEffectApplied(false);
            }
        }
    }

    public static void DefaultButton(GuiGraphics gui, AbstractWidget widget, BackgroundColor baseColor) {
        if (!(widget instanceof Button button)) {
            return;
        }
        WidgetsLayersSamples render = new WidgetsLayersSamples(gui, widget);
        render.renderBackground(baseColor);
        render.BaseButton();
        PressEf(widget);
    }

    public static void HoverColorButton(GuiGraphics gui, AbstractWidget widget, BackgroundColor baseColor, BackgroundColor hoverColor) {
        if (!(widget instanceof Button)) {
            return;
        }
        WidgetsLayersSamples render = new WidgetsLayersSamples(gui, widget);
        render.renderBackground(baseColor);
        if (widget.isHovered()) {
            render.renderBackground(hoverColor);
        }
        render.BaseButton();
        PressEf(widget);
    }

    public static void TextDefaultButton(GuiGraphics gui, AbstractWidget widget, Component Text, int color) {
        if (!(widget instanceof Button button)) {
            return;
        }
        WidgetsLayersSamples render = new WidgetsLayersSamples(gui, widget);
        render.TextBaseBtn(Text,(button.getWidth() / 2),(button.getHeight() / 2), color, 2.0f, false, Render.TextAlign.CENTER);
    }

    public static void TextCustomButton(GuiGraphics gui, AbstractWidget widget, Component Text, int x, int y, int color, float scale, boolean shadow, Render.TextAlign align) {
        if (!(widget instanceof Button button)) {
            return;
        }
        WidgetsLayersSamples render = new WidgetsLayersSamples(gui, widget);
        render.TextBaseBtn(Text, button.getX() + x, button.getY() + y, color, scale, shadow, align);
    }

    public static void TextScrollButton(GuiGraphics gui, AbstractWidget widget, Component Text, int x, int y, int color, float scale, boolean shadow, Render.TextAlign align, int padding) {
        if (!(widget instanceof Button button)) {
            return;
        }

        // 1. Obtenemos la fuente y calculamos anchos
        var font = Minecraft.getInstance().font;
        int textWidth = font.width(Text);
        int boxWidth = button.getWidth() - (padding * 2);

        int finalX;

        if (textWidth > boxWidth) {
            // --- LÓGICA DE SCROLL ---
            int overflow = textWidth - boxWidth;
            double scrollDuration = Math.max((double)overflow * 0.5, 3.0);
            double time = (double) Util.getMillis() / 1000.0;
            double progress = Math.sin((Math.PI / 2.0) * Math.cos((Math.PI * 2.0) * time / scrollDuration)) / 2.0 + 0.5;
            double scrollOffset = Mth.lerp(progress, 0.0, (double)overflow);

            // La posición X final empieza en el borde izquierdo del botón más el padding,
            // y se le resta el desplazamiento del scroll.
            finalX = button.getX() + padding - (int)scrollOffset;

            // --- ¡LA SOLUCIÓN! ---
            // Tu método Render.TEXT con alineación central espera el punto medio del texto.
            // Le sumamos la mitad del ancho del texto a nuestra coordenada de inicio.
            finalX += textWidth / 2;

            // El Scissor solo debe activarse cuando el texto realmente se desborda.
            Render.Scissor(gui, button.getX() + padding, button.getY(), boxWidth, button.getHeight());
            WidgetsLayersSamples render = new WidgetsLayersSamples(gui, widget);
            render.TextBaseBtn(Text, finalX, button.getY() + y, color, scale, shadow, align);
            Render.ScissorClose(gui);

        } else {
            // --- LÓGICA DE CENTRADO (si el texto cabe) ---
            // Si el texto cabe, no necesitamos Scissor.
            finalX = button.getX() + x; // Usamos la 'x' que nos pasan para centrar.
            WidgetsLayersSamples render = new WidgetsLayersSamples(gui, widget);
            render.TextBaseBtn(Text, finalX, button.getY() + y, color, scale, shadow, align);
        }
    }

    public static void IconButton(GuiGraphics gui, AbstractWidget widget, ResLoader Texture, int x, int y, int w, int h) {
        if (!(widget instanceof Button button)) {
            return;
        }
        WidgetsLayersSamples render = new WidgetsLayersSamples(gui, widget);
        render.IconButonBase(Texture, x, y, w, h);
    }

    /**
     * Estilo para una barra de carga plana simple (Fondo + Relleno de color).
     */
    public static void FlatLoadBar(GuiGraphics gui, AbstractWidget widget, int backgroundColor, int fillColor) {
        if (!(widget instanceof LoadBar bar)) {
            return;
        }

        // 1. Dibujar Fondo
        Render.Fill(gui, bar.getX(), bar.getY(), bar.getWidth(), bar.getHeight(), backgroundColor);

        // 2. Calcular y Dibujar Relleno
        double progress = bar.getProgress();
        if (progress > 0) {
            int fillW = bar.getWidth();
            int fillH = bar.getHeight();

            if (bar.getOrientation() == LoadBar.Orientation.HORIZONTAL) {
                fillW = (int) (bar.getWidth() * progress);
            } else {
                fillH = (int) (bar.getHeight() * progress);
                // Nota: Para vertical, normalmente se quiere llenar de abajo hacia arriba.
                // Si quisieras eso: int yOffset = bar.getHeight() - fillH;
                // Render.Fill(gui, bar.getX(), bar.getY() + yOffset, fillW, fillH, fillColor);
                // Por ahora lo dejamos simple (top-down):
            }
            
            Render.Fill(gui, bar.getX(), bar.getY(), fillW, fillH, fillColor);
        }
    }
}