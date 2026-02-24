package net.alnv.javareforged.components;

import net.alnv.javareforged.components.RenderLayers.Button_Renders;
import net.alnv.javareforged.components.SoundLayers.Button_Sounds;
import net.alnv.javareforged.data.WorldDataManager;
import net.alnv.reforgedapi.API.components.widgets.Button;
import net.alnv.reforgedapi.API.components.widgets.ContainerWidget;
import net.alnv.reforgedapi.API.components.widgets.JavaBaseWidget;
import net.alnv.reforgedapi.API.components.widgets.ScrollablePanel;
import net.alnv.reforgedapi.API.components.widgets.Scrollbar;
import net.alnv.reforgedapi.API.render.Render;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.level.storage.LevelSummary;

import java.util.List;

public class WorldList {

    private final ContainerWidget container;
    private final ScrollablePanel panel;

    public WorldList(int x, int y) {
        // Calculamos la altura dinámica
        int screenHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        int bottomMargin = 70 / 2; // Espacio para botones inferiores
        int dynamicHeight = screenHeight - y - bottomMargin;

        // 1. Creamos el contenedor principal con altura dinámica
        this.container = new ContainerWidget.Builder(x, y, 525 / 2, dynamicHeight)
                .withRenderer((gui, widget, mx, my, pt) -> {
                    // Render del fondo del contenedor
                    gui.fill(widget.getX(), widget.getY(), widget.getX() + widget.getWidth(), widget.getY() + widget.getHeight() + (8/2), 0x4C000000);
                    // Render por defecto de los hijos
                    ((ContainerWidget)widget).defaultRender(gui, widget, mx, my, pt);
                })
                .build();

        // --- Scrollbar ---
        // Coordenadas RELATIVAS al contenedor

        int scrollbarRelX = 501 / 2;
        int scrollbarRelY = 4 / 2;
        int scrollbarWidth = 13 / 2;
        // La altura de la scrollbar se ajusta al contenedor menos un pequeño margen (4px arriba + 4px abajo aprox)
        int scrollbarHeight = dynamicHeight - 4;

        // Calculamos la posición absoluta SOLO para el Scrollbar
        int scrollbarAbsX = x + scrollbarRelX;
        int scrollbarAbsY = y + scrollbarRelY;

        Scrollbar scroller = new Scrollbar.Builder(Scrollbar.Orientation.VERTICAL)
                .withTrack(scrollbarAbsX, scrollbarAbsY, scrollbarHeight)
                .withRenderer((gui, s) -> {
                    // Usamos los métodos de la propia Scrollbar para obtener posición y tamaño
                    Render.Fill(gui, s.getTrackX(), s.getHandleY(), scrollbarWidth, s.getHandleSize(), 0x7FFFFFFF);
                })
                .build();

        // --- ScrollablePanel ---
        // Coordenadas RELATIVAS al contenedor
        int panelRelX = 10 / 2;
        int panelRelY = 0 + 2;
        int panelWidth = 477 / 2;
        // La altura del panel se ajusta al contenedor
        int panelHeight = container.getHeight() - 2;
        int spacing = 10 / 2;

        this.panel = new ScrollablePanel.Builder(0, 0, panelWidth, panelHeight) // Posición inicial 0,0
                .withOrientation(ScrollablePanel.Orientation.VERTICAL)
                .withGridSize(2)
                .withSpacing(spacing)
                .withScrollbar(scroller)
                .withScissorPadding(2) // Añadimos un pequeño padding al scissor
                .build();

        // Añadimos el panel al contenedor usando coordenadas RELATIVAS
        this.container.addChild(this.panel, panelRelX, panelRelY);
    }

    public void populateDefault() {
        List<LevelSummary> worlds = WorldDataManager.getWorlds();
        panel.clearWidgets();

        if (worlds != null) {
            for (LevelSummary summary : worlds) {
                if (summary.getLevelId().equalsIgnoreCase("_temp_session")) continue;
                // REFACTORIZACIÓN: Pasamos el objeto 'summary' completo al constructor del botón.
                Button btn = new Button.Builder(0, 0, 233 / 2, 132 / 2)
                        .withRenderer((gui, widget, mx, my, pt) ->
                                Button_Renders.RenderWorldButton(gui, (JavaBaseWidget)widget, null, summary))
                        .withSound(Button_Sounds.STANDARD)
                        .onPress(b -> {
                            WorldDataManager.loadWorldById(summary.getLevelId());
                        })
                        .build();

                panel.addChild(btn);
            }
        }
    }

    /**
     * Devuelve el widget contenedor listo para ser añadido a la pantalla.
     */
    public ContainerWidget getWidget() {
        return this.container;
    }
}