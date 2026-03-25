package net.alnv.javareforged.LocalPLayerAPI.screen;

import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientRuntimeStateAccess;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;

public final class SplitSecondaryDeathScreen extends Screen {
    private final int clientContextId;
    @Nullable
    private final Component causeOfDeath;
    private final boolean hardcore;
    private int delayTicker;
    @Nullable
    private Button respawnButton;
    @Nullable
    private Button disconnectButton;
    private Component deathScore = CommonComponents.EMPTY;

    public SplitSecondaryDeathScreen(int clientContextId, @Nullable Component causeOfDeath, boolean hardcore) {
        super(Component.translatable(hardcore ? "deathScreen.title.hardcore" : "deathScreen.title"));
        this.clientContextId = clientContextId;
        this.causeOfDeath = causeOfDeath;
        this.hardcore = hardcore;
    }

    @Override
    protected void init() {
        this.delayTicker = 0;
        Component respawnText = this.hardcore ? Component.translatable("deathScreen.spectate") : Component.translatable("deathScreen.respawn");
        this.respawnButton = this.addRenderableWidget(
            Button.builder(respawnText, button -> {
                LocalPlayer player = ClientRuntimeStateAccess.player(this.minecraft);
                if (player != null) {
                    player.respawn();
                    button.active = false;
                }
            }).bounds(this.width / 2 - 100, this.height / 4 + 72, 200, 20).build()
        );
        this.disconnectButton = this.addRenderableWidget(
            Button.builder(Component.translatable("menu.disconnect"), button -> {
                button.active = false;
                this.tsw$disconnectSecondary();
            }).bounds(this.width / 2 - 100, this.height / 4 + 96, 200, 20).build()
        );
        this.tsw$setButtonsActive(false);
        Player player = ClientRuntimeStateAccess.player(this.minecraft);
        int score = player != null ? player.getScore() : 0;
        this.deathScore = Component.translatable("deathScreen.score.value", Component.literal(Integer.toString(score)).withStyle(ChatFormatting.YELLOW));
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        this.delayTicker++;
        if (this.delayTicker >= 20) {
            this.tsw$setButtonsActive(true);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(2.0F, 2.0F, 2.0F);
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 4, 30, 16777215);
        guiGraphics.pose().popPose();
        if (this.causeOfDeath != null) {
            guiGraphics.drawCenteredString(this.font, this.causeOfDeath, this.width / 2, 85, 16777215);
        }
        guiGraphics.drawCenteredString(this.font, this.deathScore, this.width / 2, 100, 16777215);
        if (this.causeOfDeath != null && mouseY > 85 && mouseY < 94) {
            Style style = this.tsw$getClickedComponentStyleAt(mouseX);
            guiGraphics.renderComponentHoverEffect(this.font, style, mouseX, mouseY);
        }
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fillGradient(0, 0, this.width, this.height, 1615855616, -1602211792);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.causeOfDeath != null && mouseY > 85.0 && mouseY < 94.0) {
            Style style = this.tsw$getClickedComponentStyleAt((int)mouseX);
            if (style != null && style.getClickEvent() != null && style.getClickEvent().getAction() == ClickEvent.Action.OPEN_URL) {
                this.handleComponentClicked(style);
                return false;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Nullable
    private Style tsw$getClickedComponentStyleAt(int mouseX) {
        if (this.causeOfDeath == null) {
            return null;
        }
        int width = this.minecraft.font.width(this.causeOfDeath);
        int minX = this.width / 2 - width / 2;
        int maxX = this.width / 2 + width / 2;
        return mouseX >= minX && mouseX <= maxX ? this.minecraft.font.getSplitter().componentStyleAtWidth(this.causeOfDeath, mouseX - minX) : null;
    }

    private void tsw$setButtonsActive(boolean active) {
        if (this.respawnButton != null) {
            this.respawnButton.active = active;
        }
        if (this.disconnectButton != null) {
            this.disconnectButton.active = active;
        }
    }

    private void tsw$disconnectSecondary() {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        if (runtime != null) {
            runtime.disconnectSecondaryContext(this.minecraft, this.clientContextId);
        }
    }
}
