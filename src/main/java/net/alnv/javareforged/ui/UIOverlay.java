package net.alnv.javareforged.ui;

import net.minecraft.client.gui.GuiGraphics;

public abstract class UIOverlay extends UILayout {

    @Override
    protected void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // Los overlays son transparentes por defecto.
        // El oscurecimiento (dimmer) lo maneja la MainScreen.
    }
}