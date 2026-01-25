package net.alnv.javareforged.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import static net.alnv.javareforged.Javareforged.MODID;

public record ServerActionPacket(Action action) implements CustomPacketPayload {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(MODID, "server_action");
    public static final Type<ServerActionPacket> TYPE = new Type<>(ID);

    // CORRECCIÓN FINAL: Usamos CustomPacketPayload.codec() en lugar de StreamCodec.of().
    // Este método de ayuda está diseñado para trabajar con referencias a métodos de instancia
    // y espera el orden de argumentos correcto (paquete, buffer), solucionando el error.
    public static final StreamCodec<FriendlyByteBuf, ServerActionPacket> STREAM_CODEC = CustomPacketPayload.codec(
            ServerActionPacket::write,
            ServerActionPacket::new
    );
    
    // El resto de la clase permanece sin cambios...

    public enum Action {
        SET_GAMEMODE_SURVIVAL,
        SET_GAMEMODE_CREATIVE,
        SET_GAMEMODE_SPECTATOR,
        SET_WEATHER_CLEAR,
        SET_WEATHER_RAIN,
        SET_TIME_DAY,
        SET_TIME_NIGHT
    }

    public ServerActionPacket(FriendlyByteBuf buf) {
        this(buf.readEnum(Action.class));
    }

    // Este es un método de instancia, por lo que su firma implícita es (this, buf).
    // CustomPacketPayload.codec() entiende este orden.
    public void write(FriendlyByteBuf buf) {
        buf.writeEnum(action);
    }

    @Override
    public Type<ServerActionPacket> type() {
        return TYPE;
    }

    public static void handle(ServerActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !player.hasPermissions(2)) {
                return;
            }
            
            ServerLevel serverLevel = player.serverLevel();
            switch (packet.action()) {
                case SET_GAMEMODE_SURVIVAL -> player.setGameMode(GameType.SURVIVAL);
                case SET_GAMEMODE_CREATIVE -> player.setGameMode(GameType.CREATIVE);
                case SET_GAMEMODE_SPECTATOR -> player.setGameMode(GameType.SPECTATOR);
                case SET_WEATHER_CLEAR -> serverLevel.setWeatherParameters(6000, 0, false, false);
                case SET_WEATHER_RAIN -> serverLevel.setWeatherParameters(0, 6000, true, false);
                case SET_TIME_DAY -> serverLevel.setDayTime(1000);
                case SET_TIME_NIGHT -> serverLevel.setDayTime(13000);
            }
        });
    }
}