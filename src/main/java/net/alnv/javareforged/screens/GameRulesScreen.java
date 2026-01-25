package net.alnv.javareforged.screens;

import net.alnv.javareforged.network.ServerActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
// CORRECCIÓN: Importamos la clase que "envuelve" nuestro paquete personalizado.
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.world.level.GameRules;

public class GameRulesScreen extends Screen {

    public GameRulesScreen() {
        super(Component.literal("Modificar Mundo"));
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();

        // Los botones para las GameRules se mantienen igual
        GameRules gameRules = this.minecraft.level.getGameRules();
        int row1_y = this.height / 4 + 24;
        this.addRenderableWidget(CycleButton.onOffBuilder(gameRules.getRule(GameRules.RULE_KEEPINVENTORY).get())
                .create(this.width / 2 - 155, row1_y, 150, 20, Component.literal("Keep Inventory"),
                        (btn, val) -> this.minecraft.player.connection.sendCommand("gamerule keepInventory " + val)));

        this.addRenderableWidget(CycleButton.onOffBuilder(gameRules.getRule(GameRules.RULE_DAYLIGHT).get())
                .create(this.width / 2 + 5, row1_y, 150, 20, Component.literal("Daylight Cycle"),
                        (btn, val) -> this.minecraft.player.connection.sendCommand("gamerule doDaylightCycle " + val)));

        // --- Fila 2: Modo de Juego (Usa el nuevo método de envío) ---
        int row2_y = row1_y + 48;
        this.addRenderableWidget(Button.builder(Component.literal("Survival"), btn -> sendPacketAction(ServerActionPacket.Action.SET_GAMEMODE_SURVIVAL))
                .bounds(this.width / 2 - 155, row2_y, 100, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Creativo"), btn -> sendPacketAction(ServerActionPacket.Action.SET_GAMEMODE_CREATIVE))
                .bounds(this.width / 2 - 50, row2_y, 100, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Espectador"), btn -> sendPacketAction(ServerActionPacket.Action.SET_GAMEMODE_SPECTATOR))
                .bounds(this.width / 2 + 55, row2_y, 100, 20).build());

        // --- Fila 3: Clima y Hora (Usa el nuevo método de envío) ---
        int row3_y = row2_y + 48;
        this.addRenderableWidget(Button.builder(Component.literal("Despejado"), btn -> sendPacketAction(ServerActionPacket.Action.SET_WEATHER_CLEAR))
                .bounds(this.width / 2 - 155, row3_y, 70, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Lluvia"), btn -> sendPacketAction(ServerActionPacket.Action.SET_WEATHER_RAIN))
                .bounds(this.width / 2 - 75, row3_y, 70, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Día"), btn -> sendPacketAction(ServerActionPacket.Action.SET_TIME_DAY))
                .bounds(this.width / 2 + 5, row3_y, 70, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Noche"), btn -> sendPacketAction(ServerActionPacket.Action.SET_TIME_NIGHT))
                .bounds(this.width / 2 + 85, row3_y, 70, 20).build());

        // --- Botón para cerrar ---
        this.addRenderableWidget(Button.builder(Component.literal("Hecho"), button -> this.onClose())
                .bounds(this.width / 2 - 100, this.height - 38, 200, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFF);
        guiGraphics.drawCenteredString(this.font, "Reglas del Mundo", this.width / 2, this.height / 4 + 8, 0xAAAAAA);
        guiGraphics.drawCenteredString(this.font, "Modo de Juego", this.width / 2, this.height / 4 + 56, 0xAAAAAA);
        guiGraphics.drawCenteredString(this.font, "Clima y Hora", this.width / 2, this.height / 4 + 104, 0xAAAAAA);
    }
    
    // CORRECCIÓN: Método de envío actualizado para no usar PayloadChannels.
    private void sendPacketAction(ServerActionPacket.Action action) {
        if (this.minecraft != null && this.minecraft.player != null) {
            // Creamos nuestro paquete de datos (payload)
            var payload = new ServerActionPacket(action);
            // Creamos el paquete contenedor y lo enviamos a través de la conexión del jugador.
            // Esta es la forma más directa de enviar un paquete personalizado al servidor.
            this.minecraft.player.connection.send(new ServerboundCustomPayloadPacket(payload));
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(null);
        }
    }
}