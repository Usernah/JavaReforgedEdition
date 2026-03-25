package net.alnv.javareforged.LocalPLayerAPI.context;

import javax.annotation.Nullable;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemInHandRenderer;

public final class SessionPresentationState {
    @Nullable
    private GuiState guiState;
    @Nullable
    private GameRendererState gameRendererState;
    @Nullable
    private ItemInHandRendererState itemInHandRendererState;
    @Nullable
    private ParticleEngineState particleEngineState;

    public static SessionPresentationState capture(
        @Nullable Gui gui,
        @Nullable GameRenderer gameRenderer,
        @Nullable ItemInHandRenderer itemInHandRenderer,
        @Nullable ParticleEngine particleEngine
    ) {
        SessionPresentationState state = new SessionPresentationState();
        state.captureFrom(gui, gameRenderer, itemInHandRenderer, particleEngine);
        return state;
    }

    public static SessionPresentationState createSecondaryBaseline(
        @Nullable Gui gui,
        @Nullable GameRenderer gameRenderer,
        @Nullable ItemInHandRenderer itemInHandRenderer,
        @Nullable ParticleEngine particleEngine,
        @Nullable ClientLevel level
    ) {
        SessionPresentationState state = new SessionPresentationState();
        if (gui != null) {
            state.guiState = GuiState.capture(gui);
        }
        if (gameRenderer != null) {
            state.gameRendererState = GameRendererState.createSecondaryBaseline(gameRenderer);
        }
        if (itemInHandRenderer != null) {
            state.itemInHandRendererState = ItemInHandRendererState.capture(itemInHandRenderer);
        }
        if (particleEngine != null) {
            state.particleEngineState = ParticleEngineState.createEmptyLike(particleEngine, level);
        }
        return state;
    }

    public SessionPresentationState copy() {
        SessionPresentationState copy = new SessionPresentationState();
        copy.guiState = this.guiState != null ? this.guiState.copy() : null;
        copy.gameRendererState = this.gameRendererState != null ? this.gameRendererState.copy() : null;
        copy.itemInHandRendererState = this.itemInHandRendererState != null ? this.itemInHandRendererState.copy() : null;
        copy.particleEngineState = this.particleEngineState;
        return copy;
    }

    public void captureFrom(
        @Nullable Gui gui,
        @Nullable GameRenderer gameRenderer,
        @Nullable ItemInHandRenderer itemInHandRenderer,
        @Nullable ParticleEngine particleEngine
    ) {
        if (gui != null) {
            this.guiState = GuiState.capture(gui);
        }
        if (gameRenderer != null) {
            this.gameRendererState = GameRendererState.capture(gameRenderer);
        }
        if (itemInHandRenderer != null) {
            this.itemInHandRendererState = ItemInHandRendererState.capture(itemInHandRenderer);
        }
        if (particleEngine != null) {
            this.particleEngineState = ParticleEngineState.capture(particleEngine);
        }
    }

    public void applyTo(
        @Nullable Gui gui,
        @Nullable GameRenderer gameRenderer,
        @Nullable ItemInHandRenderer itemInHandRenderer,
        @Nullable ParticleEngine particleEngine
    ) {
        if (gui != null && this.guiState != null) {
            this.guiState.applyTo(gui);
        }
        if (gameRenderer != null && this.gameRendererState != null) {
            this.gameRendererState.applyTo(gameRenderer);
        }
        if (itemInHandRenderer != null && this.itemInHandRendererState != null) {
            this.itemInHandRendererState.applyTo(itemInHandRenderer);
        }
        if (particleEngine != null && this.particleEngineState != null) {
            this.particleEngineState.apply(particleEngine);
        }
    }

    @Nullable
    public GuiState guiState() {
        return this.guiState;
    }

    public void bindGuiState(@Nullable GuiState guiState) {
        this.guiState = guiState;
    }

    @Nullable
    public GameRendererState gameRendererState() {
        return this.gameRendererState;
    }

    public void bindGameRendererState(@Nullable GameRendererState gameRendererState) {
        this.gameRendererState = gameRendererState;
    }

    @Nullable
    public ItemInHandRendererState itemInHandRendererState() {
        return this.itemInHandRendererState;
    }

    public void bindItemInHandRendererState(@Nullable ItemInHandRendererState itemInHandRendererState) {
        this.itemInHandRendererState = itemInHandRendererState;
    }

    @Nullable
    public ParticleEngineState particleEngineState() {
        return this.particleEngineState;
    }

    public void bindParticleEngineState(@Nullable ParticleEngineState particleEngineState) {
        this.particleEngineState = particleEngineState;
    }
}
