package net.alnv.javareforged.screens;

import net.alnv.javareforged.API.components.widgets.Button;
import net.alnv.javareforged.API.components.widgets.ScrollablePanel;
import net.alnv.javareforged.API.components.widgets.Scrollbar;
import net.alnv.javareforged.API.render.Render;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class TestScreen extends Screen {

    private ScrollablePanel scrollPanel;
    private int buttonCounter = 0;

    public TestScreen() {
        super(Component.literal("Test Screen"));
    }

    @Override
    protected void init() {
        super.init();
        
        // Crear la barra de desplazamiento
        Scrollbar scroller = new Scrollbar.Builder(Scrollbar.Orientation.VERTICAL)
                .withTrack(this.width - 25, 20, this.height - 40)
                .withRenderer((gui, s) -> {
                    // 1. Dibujar Track (Fondo)
                    Render.Fill(gui, s.getTrackX(), s.getTrackY(), 6, s.getTrackLength(), 0xFF222222);
                    
                    // 2. Dibujar Handle (Barra)
                    int handleH = (int) (s.getTrackLength() * s.handleLength);
                    int availableSpace = s.getTrackLength() - handleH;
                    int handleY = s.getTrackY() + (int) (availableSpace * s.handlePosition);
                    
                    // Asegurar que el handle no sea menor a un tamaño mínimo
                    if (handleH < 10) handleH = 10;
                    
                    Render.Fill(gui, s.getTrackX(), handleY, 6, handleH, 0xFF888888);
                })
                .build();

        this.scrollPanel = new ScrollablePanel.Builder(20, 20, 150, this.height - 40)
                .withOrientation(ScrollablePanel.Orientation.VERTICAL)
                .withSpacing(2)
                .withScrollbar(scroller)
                .build();
        
        for (int i = 0; i < 20; i++) {
            scrollPanel.addChild(createTestButton());
        }
        
        this.addRenderableWidget(this.scrollPanel);

        Button addButton = new Button.Builder(200, 20, 100, 20)
                .onPress(btn -> scrollPanel.addChild(createTestButton()))
                .withRenderer((gui, widget, mx, my, pt) -> {
                    gui.fill(widget.getX(), widget.getY(), widget.getX() + widget.getWidth(), widget.getY() + widget.getHeight(), 0xFF808080);
                    gui.drawCenteredString(this.font, "Añadir Botón", widget.getX() + widget.getWidth() / 2, widget.getY() + (widget.getHeight() - 8) / 2, 0xFFFFFFFF);
                })
                .build();
        this.addRenderableWidget(addButton);

        Button removeButton = new Button.Builder(200, 50, 100, 20)
                .onPress(btn -> scrollPanel.removeLastWidget())
                .withRenderer((gui, widget, mx, my, pt) -> {
                    gui.fill(widget.getX(), widget.getY(), widget.getX() + widget.getWidth(), widget.getY() + widget.getHeight(), 0xFF808080);
                    gui.drawCenteredString(this.font, "Quitar Botón", widget.getX() + widget.getWidth() / 2, widget.getY() + (widget.getHeight() - 8) / 2, 0xFFFFFFFF);
                })
                .build();
        this.addRenderableWidget(removeButton);
    }

    private Button createTestButton() {
        buttonCounter++;
        String buttonText = "Botón de Prueba " + buttonCounter;
        
        return new Button.Builder(0, 0, 140, 20)
                .onPress(btn -> System.out.println("Click en " + buttonText))
                .withRenderer((gui, widget, mx, my, pt) -> {
                    int color = widget.isHoveredOrFocused() ? 0xFFC0C0C0 : 0xFF808080;
                    gui.fill(widget.getX(), widget.getY(), widget.getX() + widget.getWidth(), widget.getY() + widget.getHeight(), color);
                    gui.drawCenteredString(this.font, buttonText, widget.getX() + widget.getWidth() / 2, widget.getY() + (widget.getHeight() - 8) / 2, 0xFFFFFFFF);
                })
                .build();
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gui, mouseX, mouseY, partialTick);
        super.render(gui, mouseX, mouseY, partialTick);
    }
}