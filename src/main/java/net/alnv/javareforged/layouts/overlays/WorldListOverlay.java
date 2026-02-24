package net.alnv.javareforged.layouts.overlays;

import net.alnv.javareforged.components.WorldList;
import net.alnv.javareforged.ui.UIOverlay;
import net.alnv.reforgedapi.API.render.Render;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;

public class WorldListOverlay extends UIOverlay {

    @Override
    protected void initLayout() {

        int x = 59 / 2;
        int y = 72 / 2;

        WorldList worldList = new WorldList(x, y);
        worldList.populateDefault();
        
        // Ahora que WorldList es un ContainerWidget, simplemente lo añadimos
        this.addWidget(worldList.getWidget());
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // 1. Fondo oscuro para resaltar el overlay
        Render.Fill(gui, 0, 0, this.width, this.height, 0x4C000000);
        
        // 2. Renderizar los widgets manualmente (necesario si UIOverlay no lo hace)
        for (AbstractWidget widget : this.widgets) {
            widget.render(gui, mouseX, mouseY, partialTick);
        }
        
        // 3. Llamar a super por si hay lógica extra, aunque el renderizado principal ya está hecho
        super.render(gui, mouseX, mouseY, partialTick);
    }
}