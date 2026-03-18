package net.alnv.javareforged.layouts;

import net.alnv.javareforged.ui.TransitionType;
import net.alnv.javareforged.ui.UILayout;
import net.alnv.javareforged.API.render.Draw;
import net.alnv.javareforged.API.render.Render;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

public class LoadingLayout extends UILayout {

    private final Runnable heavyTask;
    private final Supplier<UILayout> nextLayoutSupplier;
    private boolean taskStarted = false;

    public LoadingLayout(Runnable heavyTask, Supplier<UILayout> nextLayoutSupplier) {
        this.heavyTask = heavyTask;
        this.nextLayoutSupplier = nextLayoutSupplier;
    }

    @Override
    protected void initLayout() {
        if (!taskStarted) {
            taskStarted = true;
            // Ejecutar tarea en hilo separado
            new Thread(() -> {
                heavyTask.run(); // Tarea pesada (ej. cargar mundos)
                
                // Volver al hilo principal para cambiar de layout
                Minecraft.getInstance().execute(() -> {
                    screen.switchLayout(nextLayoutSupplier.get(), TransitionType.FADE, 500);
                });
            }).start();
        }
    }

    @Override
    protected void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // Fondo negro o el video si quisieras pasarlo
        Render.Fill(gui, 0, 0, width, height, 0xFF000000);
        
        // Texto de carga o spinner
        Draw.text(Component.literal("Cargando..."), width / 2, height / 2).align(Render.TextAlign.CENTER).draw(gui);
    }
}