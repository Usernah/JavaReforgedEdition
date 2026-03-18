package net.alnv.javareforged.ui;

import net.minecraft.client.gui.GuiGraphics;

import javax.annotation.Nullable;

public abstract class UIOverlay extends UILayout {

    // 🎬 CONSTRUCTOR 1: Recibe el padre y se lo pasa a UILayout
    public UIOverlay(@Nullable UILayout parentLayout) {
        super(parentLayout);
    }

    // 🎬 CONSTRUCTOR 2: Por si alguna vez abres un overlay sin padre
    public UIOverlay() {
        super(null);
    }

    @Override
    protected void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // Los overlays son transparentes por defecto.
        // El oscurecimiento (dimmer) lo maneja la MainScreen.
    }
}