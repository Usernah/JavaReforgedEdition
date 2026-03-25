package net.alnv.javareforged.LocalPLayerAPI.context;

import javax.annotation.Nullable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;

public final class ClientContext {
    private final int clientContextId;
    private final ClientRenderContext renderContext = new ClientRenderContext();
    @Nullable
    private MultiPlayerGameMode gameMode;
    @Nullable
    private ClientLevel level;
    @Nullable
    private LocalPlayer player;
    @Nullable
    private Entity cameraEntity;
    @Nullable
    private Entity crosshairPickEntity;
    @Nullable
    private Screen screen;
    @Nullable
    private HitResult hitResult;

    public ClientContext(int clientContextId) {
        this.clientContextId = clientContextId;
    }

    public int clientContextId() {
        return this.clientContextId;
    }

    public ClientRenderContext renderContext() {
        return this.renderContext;
    }

    @Nullable
    public MultiPlayerGameMode gameMode() {
        return this.gameMode;
    }

    public void bindGameMode(@Nullable MultiPlayerGameMode gameMode) {
        this.gameMode = gameMode;
    }

    @Nullable
    public ClientLevel level() {
        return this.level;
    }

    public void bindLevel(@Nullable ClientLevel level) {
        this.level = level;
    }

    @Nullable
    public LocalPlayer player() {
        return this.player;
    }

    public void bindPlayer(@Nullable LocalPlayer player) {
        this.player = player;
    }

    @Nullable
    public Entity cameraEntity() {
        return this.cameraEntity;
    }

    public void bindCameraEntity(@Nullable Entity cameraEntity) {
        this.cameraEntity = cameraEntity;
    }

    @Nullable
    public Entity crosshairPickEntity() {
        return this.crosshairPickEntity;
    }

    public void bindCrosshairPickEntity(@Nullable Entity crosshairPickEntity) {
        this.crosshairPickEntity = crosshairPickEntity;
    }

    @Nullable
    public Screen screen() {
        return this.screen;
    }

    public void bindScreen(@Nullable Screen screen) {
        this.screen = screen;
        if (screen instanceof ContextOwnedScreen ownedScreen) {
            ownedScreen.tsw$setClientContextId(this.clientContextId);
        }
    }

    @Nullable
    public HitResult hitResult() {
        return this.hitResult;
    }

    public void bindHitResult(@Nullable HitResult hitResult) {
        this.hitResult = hitResult;
    }

    public void clearWorldBinding() {
        this.gameMode = null;
        this.level = null;
        this.player = null;
        this.cameraEntity = null;
        this.crosshairPickEntity = null;
        this.hitResult = null;
    }
}
