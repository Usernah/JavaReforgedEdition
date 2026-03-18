package net.alnv.javareforged.LocalPLayerAPI.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SplitContextJoiningScreen extends Screen {
    private final Component subtitle;
    private int tickCount;

    public SplitContextJoiningScreen(Component subtitle) {
        super(Component.literal("Joining Player"));
        this.subtitle = subtitle;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        this.tickCount++;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        guiGraphics.drawCenteredString(this.font, this.title, centerX, centerY - 18, 16777215);
        guiGraphics.drawCenteredString(this.font, this.subtitle, centerX, centerY, 11184810);
        guiGraphics.drawCenteredString(this.font, Component.literal(this.tsw$animatedDots()), centerX, centerY + 18, 16777215);
    }

    private String tsw$animatedDots() {
        return switch ((this.tickCount / 10) % 4) {
            case 1 -> ".";
            case 2 -> "..";
            case 3 -> "...";
            default -> "";
        };
    }
}
