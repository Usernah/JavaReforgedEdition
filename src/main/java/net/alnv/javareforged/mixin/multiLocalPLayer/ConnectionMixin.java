package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextExecution;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextManager;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Connection.class)
public abstract class ConnectionMixin {
    @Redirect(
        method = "channelRead0",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;genericsFtw(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;)V")
    )
    private void tsw$routePacketToClientContext(Packet<?> packet, PacketListener listener) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft instanceof MinecraftHostBridge hostBridge)) {
            tsw$handlePacket(packet, listener);
            return;
        }

        ClientHostRuntime runtime = hostBridge.tsw$getClientHostRuntime();
        if (runtime == null) {
            tsw$handlePacket(packet, listener);
            return;
        }

        Integer clientContextId = runtime.contextIdForConnection((Connection)(Object)this);
        if (clientContextId == null) {
            clientContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
        }

        ClientContextExecution.beginScheduling(clientContextId);
        try {
            if (minecraft != null && minecraft.isSameThread()) {
                ClientContextExecution.runWithExecutionContext(minecraft, clientContextId, () -> tsw$handlePacket(packet, listener));
            } else {
                tsw$handlePacket(packet, listener);
            }
        } finally {
            ClientContextExecution.endScheduling();
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void tsw$handlePacket(Packet packet, PacketListener listener) {
        packet.handle(listener);
    }
}
