package net.alnv.javareforged.mixin.multiLocalPLayer;

import java.util.UUID;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextExecution;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextManager;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.entity.Entity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "handleLogin", at = @At("HEAD"))
    private void tsw$bindContextConnectionOnLogin(CallbackInfo ci) {
        this.tsw$bindCurrentConnectionToContext();
    }

    @Inject(method = "handleRespawn", at = @At("HEAD"))
    private void tsw$bindContextConnectionOnRespawn(ClientboundRespawnPacket packet, CallbackInfo ci) {
        this.tsw$bindCurrentConnectionToContext();
    }

    @Inject(method = "handleLevelChunkWithLight", at = @At("TAIL"))
    private void tsw$publishSecondaryChunkArrival(ClientboundLevelChunkWithLightPacket packet, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return;
        }

        ClientHostRuntime runtime = ((MinecraftHostBridge)minecraft).tsw$getClientHostRuntime();
        if (runtime == null) {
            return;
        }

        Integer currentContextId = ClientContextExecution.currentContextId();
        if (currentContextId == null || currentContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            return;
        }

        runtime.onSecondaryTerrainChunkLoaded(currentContextId, new ChunkPos(packet.getX(), packet.getZ()));
    }

    @Redirect(
        method = "handleLogin",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;gameMode:Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;", opcode = Opcodes.PUTFIELD)
    )
    private void tsw$redirectGameModeWrite(Minecraft minecraft, MultiPlayerGameMode gameMode) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)minecraft).tsw$getClientHostRuntime();
        if (runtime == null) {
            minecraft.gameMode = gameMode;
            return;
        }

        runtime.bindGameModeToActiveContext(gameMode);
        minecraft.gameMode = null;
    }

    @Redirect(
        method = {"handleLogin", "handleRespawn"},
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;player:Lnet/minecraft/client/player/LocalPlayer;", opcode = Opcodes.PUTFIELD)
    )
    private void tsw$redirectPlayerWrite(Minecraft minecraft, LocalPlayer player) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)minecraft).tsw$getClientHostRuntime();
        if (runtime == null) {
            minecraft.player = player;
            return;
        }

        runtime.bindPlayerToActiveContext(player);
        minecraft.player = null;
    }

    @Redirect(
        method = {"handleLogin", "handleRespawn"},
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;cameraEntity:Lnet/minecraft/world/entity/Entity;", opcode = Opcodes.PUTFIELD)
    )
    private void tsw$redirectCameraWrite(Minecraft minecraft, Entity cameraEntity) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)minecraft).tsw$getClientHostRuntime();
        if (runtime == null) {
            minecraft.cameraEntity = cameraEntity;
            return;
        }

        runtime.bindCameraEntityToActiveContext(cameraEntity);
        minecraft.cameraEntity = null;
    }

    @Redirect(
        method = "handleLogin",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/server/IntegratedServer;setUUID(Ljava/util/UUID;)V")
    )
    private void tsw$skipIntegratedServerOwnerUuid(IntegratedServer server, UUID uuid) {
        Integer currentContextId = ClientContextExecution.currentContextId();
        if (currentContextId == null || currentContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            server.setUUID(uuid);
        }
    }

    @Redirect(
        method = "handleLogin",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getConnection()Lnet/minecraft/client/multiplayer/ClientPacketListener;")
    )
    private ClientPacketListener tsw$useCurrentListenerForSecondaryLogin(Minecraft minecraft) {
        Integer currentContextId = ClientContextExecution.currentContextId();
        if (currentContextId != null && currentContextId != ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            return (ClientPacketListener)(Object)this;
        }
        return minecraft.getConnection();
    }

    private void tsw$bindCurrentConnectionToContext() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return;
        }

        ClientHostRuntime runtime = ((MinecraftHostBridge)minecraft).tsw$getClientHostRuntime();
        if (runtime == null) {
            return;
        }

        Connection connection = ((ClientPacketListener)(Object)this).getConnection();
        if (connection == null) {
            return;
        }

        Integer currentContextId = ClientContextExecution.currentContextId();
        if (currentContextId == null) {
            currentContextId = runtime.contextIdForConnection(connection);
        }
        if (currentContextId == null && runtime.primaryPacketListener() == (ClientPacketListener)(Object)this) {
            currentContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
        }
        if (currentContextId != null) {
            runtime.bindConnection(connection, currentContextId);
        }
    }

}
