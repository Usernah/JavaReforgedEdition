package net.alnv.javareforged.LocalPLayerAPI.screen;

import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientRuntimeStateAccess;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;

public final class SplitSecondaryPauseScreen extends Screen {
    private final int clientContextId;

    public SplitSecondaryPauseScreen(int clientContextId) {
        super(Component.translatable("menu.game"));
        this.clientContextId = clientContextId;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2 - 100;
        int top = this.height / 4 + 24;
        this.addRenderableWidget(
            Button.builder(Component.translatable("menu.returnToGame"), button -> this.onClose()).bounds(centerX, top, 200, 20).build()
        );
        this.addRenderableWidget(
            Button.builder(Component.translatable("menu.options"), button -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options)))
                .bounds(centerX, top + 24, 200, 20)
                .build()
        );
        this.addRenderableWidget(
            Button.builder(Component.translatable("menu.disconnect"), button -> this.tsw$disconnectSecondary()).bounds(centerX, top + 48, 200, 20).build()
        );
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(null);
        if (ClientRuntimeStateAccess.player(this.minecraft) != null) {
            this.minecraft.mouseHandler.grabMouse();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 40, 16777215);
    }

    private void tsw$disconnectSecondary() {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        if (runtime != null) {
            runtime.disconnectSecondaryContext(this.minecraft, this.clientContextId);
        }
    }
}
