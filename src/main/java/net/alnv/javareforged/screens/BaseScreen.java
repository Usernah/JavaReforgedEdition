package net.alnv.javareforged.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Nuestra clase base para todas las pantallas del mod.
 * Centraliza la lógica común, como el fondo de panorama.
 */
public abstract class BaseScreen extends Screen {

    protected BaseScreen(Component title) {
        super(title);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        this.drawUI(guiGraphics,mouseX,mouseY,partialTick);
    }

    public void drawUI (GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {

    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        net.alnv.javareforged.API.utils.PanoramaRender360.render(guiGraphics, this.width, this.height);
    }
}
