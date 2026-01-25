package net.alnv.javareforged.components.RenderLayers;

import net.alnv.javareforged.components.SamplesLayers.Button_Layer;
import net.alnv.reforgedapi.API.components.widgets.JavaBaseWidget;
import net.alnv.reforgedapi.API.render.Draw;
import net.alnv.reforgedapi.API.render.Render;
import net.alnv.reforgedapi.API.utils.ResLoader;
import net.alnv.reforgedapi.API.utils.WidgetAnimator;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.opencv.dnn.Layer;

public class Button_Renders {

    // Estado Global de Transición
    private static AbstractWidget selectedWidget = null;
    private static long selectionTime = 0;

    public static void startSelection(AbstractWidget widget) {
        selectedWidget = widget;
        selectionTime = Util.getMillis();
    }

    public static void resetSelection() {
        selectedWidget = null;
        selectionTime = 0;
    }

    public static boolean isTransitioning() {
        return selectedWidget != null;
    }

    public static float getGlobalAlpha() {
        if (selectedWidget == null) return 1.0f;
        float fadeProgress = (float)(Util.getMillis() - selectionTime) / 350.0f; // 500ms fade out
        return Mth.clamp(1.0f - fadeProgress, 0.0f, 1.0f);
    }

    public static void MiniSquareButton(GuiGraphics gui, JavaBaseWidget widget, ResLoader img) {
        Button_Layer layer = new Button_Layer(gui, widget);

        // 1. Definir objetivo: 1.0 si hover/focus, 0.0 si no
        float target = widget.isHoveredOrFocused() ? 1.0f : 0.0f;

        // 2. Calcular progreso (100ms para una transición rápida y suave)
        float progress = WidgetAnimator.animate(widget, target, 0);

        // 3. Calcular expansión visual (sin modificar el widget real)
        float expansion = 1.0f * progress; // 2px de expansión por lado (4px total)

        float newX = widget.getX() - expansion;
        float newY = widget.getY() - expansion;
        float newW = widget.getWidth() + (expansion * 2);
        float newH = widget.getHeight() + (expansion * 2);

        layer.DefaulButton(newX, newY, newW, newH);
        layer.DefaulIcon(img,newX + (newW / 2) - (24/4), newY + (newH / 2) - (24/4), 24/2, 24/2);

    }

    public static void CardRenderBase(GuiGraphics gui, JavaBaseWidget widget) {
        Button_Layer layer = new Button_Layer(gui, widget);
        layer.CardDefault(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight());
    }

    public static void CardHoverEffect(GuiGraphics gui, JavaBaseWidget widget, int size, int time) {
        // 1. Definir objetivo: 1.0 si hover, 0.0 si no
        float target = widget.isHovered() ? 1.0f : 0.0f;
        
        // 2. Calcular progreso
        float progress = WidgetAnimator.animate(widget, target, time);

        // Calculamos las nuevas dimensiones usando floats
        float expansion = size * progress;
        float halfExpansion = expansion / 2.0f;

        float newX = widget.getX() - halfExpansion;
        float newY = widget.getY() - halfExpansion;
        float newW = widget.getWidth() + expansion;
        float newH = widget.getHeight() + expansion;

        // Renderizamos usando la capa
        Button_Layer layer = new Button_Layer(gui, widget);
        // Casteamos a int al final para el sistema de renderizado
        layer.CardDefault(newX, newY, newW, newH);
    }

    public static void CardBaseButton(GuiGraphics gui, JavaBaseWidget widget, ResLoader icon, Component Text, ResLoader icon2, int size, int time) {
        // Renderizamos usando la capa
        Button_Layer layer = new Button_Layer(gui, widget);

        // Lógica de expansión: Si es el seleccionado, se expande más. Si hay transición pero no es este, se encoge.
        boolean isSelected = (widget == selectedWidget);
        boolean isTransitioning = (selectedWidget != null);
        boolean shouldExpand = isSelected || (!isTransitioning && widget.isHovered());

        // Definimos el objetivo numérico: 1.5 (Click), 1.0 (Hover), 0.0 (Nada)
        float targetValue = 0.0f;
        if (shouldExpand) {
            targetValue = isSelected ? 1.5f : 1.0f;
        }
        
        // Calculamos el progreso usando el animador universal
        float progress = WidgetAnimator.animate(widget, targetValue, time);

        // Calculamos las nuevas dimensiones usando floats
        float expansion = size * progress;
        
        float halfExpansion = expansion / 2.0f;

        float newX = widget.getX() - halfExpansion;
        float newY = widget.getY() - halfExpansion;
        float newW = widget.getWidth() + expansion;
        float newH = widget.getHeight() + expansion;
        float newIcoW = 113 + expansion;
        float newIcoH = 113 + expansion;
        float TextSize = 1.0F + (expansion * 0.015F );

        // 1. Fondo
        layer.CardDefault(newX, newY, newW, newH);

        if (shouldExpand) {
            layer.CardIcon(icon, newX, newY, newW, newH, newIcoW, newIcoH);
        } else {
            layer.CardIcon(icon2, newX, newY, newW, newH, newIcoW, newIcoH);
        }

        layer.CardText(Text, newX + (newIcoW / 2) - 4, (newIcoH / 2) + 40, TextSize, 255, 255, 255);
    }

    // --- NUEVOS RENDERIZADORES PARA CONFIGURACIÓN ---

    // Helper para la expansión base (sin icono)
    private static Button_Layer prepareTranslucentBase(GuiGraphics gui, JavaBaseWidget widget) {
        Button_Layer layer = new Button_Layer(gui, widget);
        // Aplicar transparencia global si hay transición
        // layer.setAlpha(getGlobalAlpha()); // ELIMINADO: HomeLayout ya maneja la transparencia globalmente

        float target = widget.isHoveredOrFocused() ? 1.0f : 0.0f;
        float progress = WidgetAnimator.animate(widget, target, 0);
        float expansion = 1.0f * progress;

        float newX = widget.getX() - expansion;
        float newY = widget.getY() - expansion;
        float newW = widget.getWidth() + (expansion * 2);
        float newH = (36 / 2) + (expansion * 2);
        float consH = widget.getHeight() + (expansion * 2);

        layer.BaseTrans(widget.getX(), widget.getY(), widget.getWidth(), (36 / 2));
        layer.BaseInfoTrans(widget.getX(), widget.getY() + (36 / 2), widget.getWidth(), widget.getHeight() - (36 / 2));
        if (widget.isHoveredOrFocused()) {
            layer.BaseHover(newX, newY, newW, consH);
        }
        return layer; // Devolvemos el layer por si queremos dibujar más cosas con el alpha configurado
    }

    public static void RenderVideoSettings(GuiGraphics gui, JavaBaseWidget widget) {
        prepareTranslucentBase(gui, widget);

        // Coordenadas relativas al widget (ignorando la pequeña expansión para el texto para que no tiemble)
        int x = widget.getX();
        int y = widget.getY();
        int w = widget.getWidth();

        // 1. Título Superior (Alto 18px)
        int titleH = 36 / 2;
        net.alnv.reforgedapi.API.render.Draw.text(Component.literal("Video y Graficos"), x + w / 2, y + (titleH / 2) - 4)
                .align(net.alnv.reforgedapi.API.render.Render.TextAlign.CENTER)
                .color(0xFFFFFFFF)
                .shadow(false)
                .draw(gui);

        // 2. Tabla de Información (Alto 45px)
        // Dividimos el ancho en dos columnas imaginarias
        int centerY = y + titleH + (45 / 2); // Centro vertical de la zona de info
        int centerX = x;
        int gap = 5;
        float scale = 0.6f;
        int lineHeight = 8;
        int startY = y + titleH + 4;

        Options opts = Minecraft.getInstance().options;
        String[] keys = {"Render D.", "Graficos", "Resolucion", "Brillo", "Shaders"};
        String[] values = {
                opts.renderDistance().get() + " Chunks",
                opts.graphicsMode().get().toString(),
                Minecraft.getInstance().getWindow().getWidth() + "x" + Minecraft.getInstance().getWindow().getHeight(),
                (int)(opts.gamma().get() * 100) + "%",
                "No Compat."
        };

        for (int i = 0; i < 5; i++) {
            int rowY = startY + (i * lineHeight);

            // Columna Derecha (Claves) -> Alineadas a la Izquierda (pegadas al centro + gap)
            // "la segunda fila que esta pegada a la derecha tiene 5 textos que van de derecha a izquierda"
            // Interpretación: Claves a la izquierda del centro, Valores a la derecha del centro.
            
            // Clave (Derecha a Izquierda -> Align RIGHT)
            Draw.text(Component.literal(keys[i]), centerX + gap, rowY)
                    .align(Render.TextAlign.LEFT)
                    .scale(scale)
                    .shadow(false)
                    .color(0xFFAAAAAA) // Grisáceo
                    .draw(gui);

            // Valor (Izquierda a Derecha -> Align LEFT)
           Draw.text(Component.literal(values[i]), centerX - gap + w, rowY)
                    .align(Render.TextAlign.RIGHT)
                    .scale(scale)
                   .shadow(false)
                    .color(0xFFAAAAAA) // Blanco
                    .draw(gui);
        }
    }

    public static void RenderResourcePacks(GuiGraphics gui, JavaBaseWidget widget) {
        prepareTranslucentBase(gui, widget);

        int x = widget.getX();
        int y = widget.getY();
        int w = widget.getWidth();

        // 1. Título Superior
        int titleH = 36 / 2;
        Draw.text(Component.literal("Paquetes de Recursos"), x + w / 2, y + (titleH / 2) - 4)
                .align(Render.TextAlign.CENTER)
                .color(0xFFFFFFFF)
                .shadow(false)
                .draw(gui);

        // 2. Iconos Rotativos
        // Usamos el icono por defecto de Minecraft como placeholder rotativo
        // (Implementar la carga real de iconos de resource packs requiere manejo de texturas dinámicas complejo)
        ResLoader defaultPack = ResLoader.NameSpaceAndPatch("minecraft", "textures/misc/unknown_pack.png");
        
        // Dibujamos centrado en la parte inferior (Alto 45px)
        // Icono de 32x32
        int iconSize = 32;
        int iconY = y + titleH + (45 - iconSize) / 2;
        
        Draw.image(defaultPack, x + (w - iconSize) / 2f, iconY, iconSize, iconSize)
                .draw(gui);
    }
}
