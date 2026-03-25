package net.alnv.javareforged.LocalPLayerAPI.screen;

import net.minecraft.client.gui.screens.PauseScreen;

public final class SplitPrimaryPauseScreen extends PauseScreen {
    public SplitPrimaryPauseScreen() {
        super(true);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
