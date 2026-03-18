package net.alnv.javareforged.LocalPLayerAPI.context;

import javax.annotation.Nullable;
import net.alnv.javareforged.mixin.multiLocalPLayer.GameRendererHostAccessor;
import net.alnv.javareforged.mixin.multiLocalPLayer.GameRendererItemInHandAccessor;
import net.alnv.javareforged.mixin.multiLocalPLayer.GameRendererMainCameraAccessor;
import net.alnv.javareforged.mixin.multiLocalPLayer.MinecraftToastAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;

public final class ClientRuntimeStateAccess {
    private ClientRuntimeStateAccess() {
    }

    @Nullable
    public static ClientHostRuntime runtime(Minecraft minecraft) {
        if (minecraft instanceof MinecraftHostBridge hostBridge) {
            return hostBridge.tsw$getClientHostRuntime();
        }
        return null;
    }

    @Nullable
    public static ClientContext activeContext(Minecraft minecraft) {
        ClientHostRuntime runtime = runtime(minecraft);
        if (runtime == null) {
            return null;
        }
        Integer gameplayContextId = tryGameplayContextId(minecraft, runtime);
        return gameplayContextId != null ? runtime.contextManager().getOrCreateContext(gameplayContextId) : null;
    }

    @Nullable
    public static LocalPlayer player(Minecraft minecraft) {
        ClientContext gameplayContext = activeContext(minecraft);
        if (gameplayContext != null) {
            return gameplayContext.player();
        }
        return minecraft.player;
    }

    @Nullable
    public static ClientLevel level(Minecraft minecraft) {
        ClientContext gameplayContext = activeContext(minecraft);
        if (gameplayContext != null) {
            return gameplayContext.level();
        }
        return minecraft.level;
    }

    @Nullable
    public static MultiPlayerGameMode gameMode(Minecraft minecraft) {
        ClientContext gameplayContext = activeContext(minecraft);
        if (gameplayContext != null) {
            return gameplayContext.gameMode();
        }
        return minecraft.gameMode;
    }

    @Nullable
    public static Screen screen(Minecraft minecraft) {
        ClientHostRuntime runtime = runtime(minecraft);
        if (runtime != null) {
            return runtime.currentScreen();
        }
        return minecraft.screen;
    }

    @Nullable
    public static Entity cameraEntity(Minecraft minecraft) {
        ClientContext gameplayContext = activeContext(minecraft);
        if (gameplayContext != null) {
            Entity cameraEntity = gameplayContext.cameraEntity();
            return cameraEntity != null ? cameraEntity : gameplayContext.player();
        }
        if (minecraft.cameraEntity != null) {
            return minecraft.cameraEntity;
        }
        return player(minecraft);
    }

    @Nullable
    public static Entity crosshairPickEntity(Minecraft minecraft) {
        ClientContext gameplayContext = activeContext(minecraft);
        if (gameplayContext != null) {
            return gameplayContext.crosshairPickEntity();
        }
        return minecraft.crosshairPickEntity;
    }

    @Nullable
    public static HitResult hitResult(Minecraft minecraft) {
        ClientContext gameplayContext = activeContext(minecraft);
        if (gameplayContext != null) {
            return gameplayContext.hitResult();
        }
        return minecraft.hitResult;
    }

    public static Gui gui(Minecraft minecraft) {
        ClientHostRuntime runtime = runtime(minecraft);
        if (runtime != null) {
            return runtime.activeRenderContext().requireGui();
        }
        return minecraft.gui;
    }

    public static GameRenderer gameRenderer(Minecraft minecraft) {
        ClientHostRuntime runtime = runtime(minecraft);
        if (runtime != null) {
            return runtime.activeRenderContext().requireGameRenderer();
        }
        return minecraft.gameRenderer;
    }

    public static LevelRenderer levelRenderer(Minecraft minecraft) {
        ClientHostRuntime runtime = runtime(minecraft);
        if (runtime != null) {
            return runtime.activeRenderContext().requireLevelRenderer();
        }
        return minecraft.levelRenderer;
    }

    public static ParticleEngine particleEngine(Minecraft minecraft) {
        ClientHostRuntime runtime = runtime(minecraft);
        if (runtime != null) {
            return runtime.activeRenderContext().requireParticleEngine();
        }
        return minecraft.particleEngine;
    }

    public static ToastComponent toast(Minecraft minecraft) {
        ClientHostRuntime runtime = runtime(minecraft);
        if (runtime != null) {
            return runtime.activeRenderContext().requireToast();
        }
        return ((MinecraftToastAccessor)(Object)minecraft).tsw$getToast();
    }

    public static Camera mainCamera(GameRenderer gameRenderer) {
        Minecraft minecraft = ((GameRendererHostAccessor)gameRenderer).tsw$getMinecraft();
        ClientHostRuntime runtime = runtime(minecraft);
        if (runtime != null) {
            return runtime.activeRenderContext().requireMainCamera();
        }
        return ((GameRendererMainCameraAccessor)gameRenderer).tsw$getMainCamera();
    }

    public static ItemInHandRenderer itemInHandRenderer(GameRenderer gameRenderer) {
        Minecraft minecraft = ((GameRendererHostAccessor)gameRenderer).tsw$getMinecraft();
        ClientHostRuntime runtime = runtime(minecraft);
        if (runtime != null) {
            return runtime.activeRenderContext().requireItemInHandRenderer();
        }
        return ((GameRendererItemInHandAccessor)gameRenderer).tsw$getItemInHandRenderer();
    }

    @Nullable
    private static Integer gameplayContextId(Minecraft minecraft, ClientHostRuntime runtime) {
        Integer currentContextId = ClientContextExecution.currentContextId();
        if (currentContextId != null) {
            return currentContextId;
        }

        Integer inputContextId = ClientContextExecution.inputContextId();
        if (inputContextId != null) {
            return inputContextId;
        }

        if (runtime.visibleContextIds().size() > 1) {
            throw new IllegalStateException("TSW gameplay state requested without explicit context while split is active");
        }

        return runtime.controlledContextId();
    }

    @Nullable
    private static Integer tryGameplayContextId(Minecraft minecraft, ClientHostRuntime runtime) {
        try {
            return gameplayContextId(minecraft, runtime);
        } catch (IllegalStateException ignored) {
            return null;
        }
    }
}
