package net.alnv.javareforged.LocalPLayerAPI.debug;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.logging.LogUtils;
import java.util.Locale;
import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContext;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextManager;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientRenderContext;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientRuntimeStateAccess;
import net.alnv.javareforged.LocalPLayerAPI.context.ContextOwnedScreen;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import org.slf4j.Logger;

public final class ClientRuntimeDebugCommands {
    private static final Logger LOGGER = LogUtils.getLogger();

    private ClientRuntimeDebugCommands() {
    }

    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("tsw_context_probe")
                .executes(ClientRuntimeDebugCommands::probeActiveContext)
        );
        event.getDispatcher().register(
            Commands.literal("tsw_context_player_owner")
                .then(Commands.literal("strict").executes(context -> setPlayerOwnershipMode(context, true)))
                .then(Commands.literal("mirror").executes(context -> setPlayerOwnershipMode(context, false)))
        );
        event.getDispatcher().register(
            Commands.literal("tsw_context_render_owner")
                .then(Commands.literal("strict").executes(context -> setRenderOwnershipMode(context, true)))
                .then(Commands.literal("mirror").executes(context -> setRenderOwnershipMode(context, false)))
        );
        event.getDispatcher().register(
            Commands.literal("tsw_context_create_secondary")
                .executes(ClientRuntimeDebugCommands::createSecondaryContext)
        );
        event.getDispatcher().register(
            Commands.literal("tsw_context_set_active")
                .then(
                    Commands.argument(
                        "id",
                        IntegerArgumentType.integer(
                            ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID,
                            ClientContextManager.MAX_CLIENT_CONTEXTS - 1
                        )
                    ).executes(ClientRuntimeDebugCommands::setActiveContext)
                )
        );
    }

    private static int probeActiveContext(CommandContext<CommandSourceStack> context) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientHostRuntime runtime = ((MinecraftHostBridge)minecraft).tsw$getClientHostRuntime();
        ClientContext activeContext = runtime.activeContext();
        ClientRenderContext runtimeRenderContext = activeContext.renderContext();
        LocalPlayer runtimePlayer = activeContext.player();
        ClientLevel runtimeLevel = activeContext.level();
        MultiPlayerGameMode runtimeGameMode = activeContext.gameMode();
        Entity runtimeCamera = activeContext.cameraEntity();
        Entity runtimeCrosshairPickEntity = activeContext.crosshairPickEntity();
        Screen runtimeScreen = runtime.currentScreen();
        HitResult runtimeHitResult = activeContext.hitResult();
        String drift = runtime.describeActiveContextDrift(minecraft);

        sendProbeLine(minecraft, "active_context=" + runtime.contextManager().getActiveClientContextId());
        sendProbeLine(minecraft, "runtime.strict_player_ownership=" + runtime.isStrictPlayerOwnership());
        sendProbeLine(minecraft, "runtime.strict_render_ownership=" + runtime.isStrictRenderOwnership());
        sendProbeLine(minecraft, "runtime.player=" + describePlayer(runtimePlayer) + " same_as_vanilla=" + (runtimePlayer == minecraft.player));
        sendProbeLine(minecraft, "runtime.player_rot=" + describeRotation(runtimePlayer));
        sendProbeLine(minecraft, "runtime.level=" + describeLevel(runtimeLevel) + " same_as_vanilla=" + (runtimeLevel == minecraft.level));
        sendProbeLine(minecraft, "runtime.gameMode=" + describeGameMode(runtimeGameMode) + " same_as_vanilla=" + (runtimeGameMode == minecraft.gameMode));
        sendProbeLine(minecraft, "runtime.gui=" + describeObject(runtimeRenderContext.gui()) + " same_as_vanilla=" + (runtimeRenderContext.gui() == minecraft.gui));
        sendProbeLine(
            minecraft,
            "runtime.gameRenderer=" + describeObject(runtimeRenderContext.gameRenderer()) + " same_as_vanilla=" + (runtimeRenderContext.gameRenderer() == minecraft.gameRenderer)
        );
        sendProbeLine(
            minecraft,
            "runtime.levelRenderer=" + describeObject(runtimeRenderContext.levelRenderer()) + " same_as_vanilla=" + (runtimeRenderContext.levelRenderer() == minecraft.levelRenderer)
        );
        sendProbeLine(
            minecraft,
            "runtime.particleEngine=" + describeObject(runtimeRenderContext.particleEngine()) + " same_as_vanilla=" + (runtimeRenderContext.particleEngine() == minecraft.particleEngine)
        );
        sendProbeLine(minecraft, "runtime.camera=" + describeEntity(runtimeCamera) + " getCameraEntity_same=" + (runtimeCamera == minecraft.getCameraEntity()));
        sendProbeLine(minecraft, "runtime.camera_rot=" + describeRotation(runtimeCamera) + " raw_camera=" + describeEntity(minecraft.cameraEntity));
        sendProbeLine(minecraft, "runtime.crosshairPickEntity=" + describeEntity(runtimeCrosshairPickEntity) + " same_as_vanilla=" + (runtimeCrosshairPickEntity == minecraft.crosshairPickEntity));
        sendProbeLine(minecraft, "runtime.hitResult=" + describeHitResult(runtimeHitResult) + " same_as_vanilla=" + (runtimeHitResult == minecraft.hitResult));
        sendProbeLine(minecraft, "runtime.screen=" + describeScreen(runtimeScreen) + " owner=" + describeScreenOwner(runtimeScreen));
        sendProbeLine(minecraft, "runtime.raw_screen=" + describeScreen(minecraft.screen));
        sendProbeLine(minecraft, "runtime.mouse_grabbed=" + minecraft.mouseHandler.isMouseGrabbed());
        sendProbeLine(
            minecraft,
            "runtime.last_world_mouse="
                + "grabbed=" + runtime.lastWorldMouseGrabbed()
                + ",window_active=" + runtime.lastWorldMouseWindowActive()
                + ",ignore_first_move=" + runtime.lastWorldMouseIgnoreFirstMove()
                + ",dx=" + formatDouble(runtime.lastWorldAccumulatedDX())
                + ",dy=" + formatDouble(runtime.lastWorldAccumulatedDY())
                + ",screen=" + describeNullable(runtime.lastWorldMouseScreen())
                + ",player_rot=" + describeNullable(runtime.lastWorldMousePlayerRotation())
                + ",camera_rot=" + describeNullable(runtime.lastWorldMouseCameraRotation())
        );
        sendProbeLine(
            minecraft,
            "runtime.last_nonzero_world_turn="
                + "dx=" + formatDouble(runtime.lastNonZeroWorldAccumulatedDX())
                + ",dy=" + formatDouble(runtime.lastNonZeroWorldAccumulatedDY())
                + ",player_before=" + describeNullable(runtime.lastNonZeroWorldMousePlayerRotationBefore())
                + ",player_after=" + describeNullable(runtime.lastNonZeroWorldMousePlayerRotationAfter())
                + ",camera_before=" + describeNullable(runtime.lastNonZeroWorldMouseCameraRotationBefore())
                + ",camera_after=" + describeNullable(runtime.lastNonZeroWorldMouseCameraRotationAfter())
        );
        sendProbeLine(minecraft, "runtime.drift=" + (drift != null ? drift : "none"));
        return 1;
    }

    private static int setPlayerOwnershipMode(CommandContext<CommandSourceStack> context, boolean strict) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientHostRuntime runtime = ((MinecraftHostBridge)minecraft).tsw$getClientHostRuntime();
        runtime.setStrictPlayerOwnership(strict);
        runtime.applyPlayerOwnershipToVanilla(minecraft);
        sendProbeLine(minecraft, "runtime.player_owner_mode=" + (runtime.isStrictPlayerOwnership() ? "strict" : "mirror"));
        sendProbeLine(minecraft, "runtime.player_owner_mode.raw_player=" + describePlayer(minecraft.player));
        String drift = runtime.describeActiveContextDrift(minecraft);
        sendProbeLine(minecraft, "runtime.drift=" + (drift != null ? drift : "none"));
        return 1;
    }

    private static int setRenderOwnershipMode(CommandContext<CommandSourceStack> context, boolean strict) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientHostRuntime runtime = ((MinecraftHostBridge)minecraft).tsw$getClientHostRuntime();
        runtime.setStrictRenderOwnership(strict);
        runtime.applyRenderOwnershipToVanilla(minecraft);
        sendProbeLine(minecraft, "runtime.render_owner_mode=" + (runtime.isStrictRenderOwnership() ? "strict" : "mirror"));
        sendProbeLine(minecraft, "runtime.render_owner_mode.raw_gui=" + describeObject(minecraft.gui));
        sendProbeLine(minecraft, "runtime.render_owner_mode.raw_gameRenderer=" + describeObject(minecraft.gameRenderer));
        sendProbeLine(minecraft, "runtime.render_owner_mode.raw_levelRenderer=" + describeObject(minecraft.levelRenderer));
        sendProbeLine(minecraft, "runtime.render_owner_mode.raw_particleEngine=" + describeObject(minecraft.particleEngine));
        String drift = runtime.describeActiveContextDrift(minecraft);
        sendProbeLine(minecraft, "runtime.drift=" + (drift != null ? drift : "none"));
        return 1;
    }

    private static int createSecondaryContext(CommandContext<CommandSourceStack> context) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientHostRuntime runtime = ((MinecraftHostBridge)minecraft).tsw$getClientHostRuntime();
        var session = runtime.createSecondaryContextFromPrimary(minecraft);
        if (session == null) {
            sendProbeLine(minecraft, "runtime.create_secondary=failed");
            return 0;
        }

        sendProbeLine(minecraft, "runtime.create_secondary=context_" + session.clientContextId());
        sendProbeLine(minecraft, "runtime.create_secondary.profile=" + (session.profile() != null ? session.profile().getName() : "null"));
        sendProbeLine(minecraft, "runtime.create_secondary.connected=" + session.isConnected());
        return 1;
    }

    private static int setActiveContext(CommandContext<CommandSourceStack> context) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientHostRuntime runtime = ((MinecraftHostBridge)minecraft).tsw$getClientHostRuntime();
        int clientContextId = IntegerArgumentType.getInteger(context, "id");
        if (!runtime.activateContext(minecraft, clientContextId)) {
            sendProbeLine(minecraft, "runtime.active_context_set=failed:" + clientContextId);
            return 0;
        }

        sendProbeLine(minecraft, "runtime.active_context_set=" + clientContextId);
        return probeActiveContext(context);
    }

    private static void sendProbeLine(Minecraft minecraft, String line) {
        LOGGER.info("TSW probe {}", line);
        LocalPlayer runtimePlayer = ClientRuntimeStateAccess.player(minecraft);
        if (runtimePlayer != null) {
            runtimePlayer.sendSystemMessage(Component.literal("[TSW] " + line));
        }
    }

    private static String describePlayer(@Nullable LocalPlayer player) {
        return player != null ? player.getGameProfile().getName() + "#" + player.getId() : "null";
    }

    private static String describeLevel(@Nullable ClientLevel level) {
        return level != null ? level.dimension().location().toString() : "null";
    }

    private static String describeEntity(@Nullable Entity entity) {
        return entity != null ? entity.getType().toShortString() + "#" + entity.getId() : "null";
    }

    private static String describeRotation(@Nullable Entity entity) {
        return entity != null ? String.format(Locale.ROOT, "yaw=%.2f,pitch=%.2f", entity.getYRot(), entity.getXRot()) : "null";
    }

    private static String formatDouble(double value) {
        return String.format(Locale.ROOT, "%.4f", value);
    }

    private static String describeNullable(@Nullable String value) {
        return value != null ? value : "null";
    }

    private static String describeGameMode(@Nullable MultiPlayerGameMode gameMode) {
        return gameMode != null ? gameMode.getClass().getSimpleName() : "null";
    }

    private static String describeHitResult(@Nullable HitResult hitResult) {
        return hitResult != null ? hitResult.getType().name() : "null";
    }

    private static String describeScreen(@Nullable Screen screen) {
        return screen != null ? screen.getClass().getSimpleName() : "null";
    }

    private static String describeScreenOwner(@Nullable Screen screen) {
        if (screen instanceof ContextOwnedScreen ownedScreen) {
            return ownedScreen.tsw$getClientContextId() == ContextOwnedScreen.HOST_CONTEXT_ID ? "host" : Integer.toString(ownedScreen.tsw$getClientContextId());
        }
        return "none";
    }

    private static String describeObject(@Nullable Object object) {
        return object != null ? object.getClass().getSimpleName() + "@" + Integer.toHexString(System.identityHashCode(object)) : "null";
    }
}
