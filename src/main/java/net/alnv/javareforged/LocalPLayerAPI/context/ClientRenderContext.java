package net.alnv.javareforged.LocalPLayerAPI.context;

import javax.annotation.Nullable;
import net.minecraft.client.Camera;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.LevelRenderer;

public final class ClientRenderContext {
    @Nullable
    private Gui gui;
    @Nullable
    private GameRenderer gameRenderer;
    @Nullable
    private LevelRenderer levelRenderer;
    @Nullable
    private ParticleEngine particleEngine;
    @Nullable
    private ToastComponent toast;
    @Nullable
    private Camera mainCamera;
    @Nullable
    private ItemInHandRenderer itemInHandRenderer;
    @Nullable
    private SessionPresentationState presentationState;

    public void bind(@Nullable Gui gui, @Nullable GameRenderer gameRenderer, @Nullable LevelRenderer levelRenderer, @Nullable ParticleEngine particleEngine) {
        this.bind(gui, gameRenderer, levelRenderer, particleEngine, this.toast, this.mainCamera, this.itemInHandRenderer, this.presentationState);
    }

    public void bind(
        @Nullable Gui gui,
        @Nullable GameRenderer gameRenderer,
        @Nullable LevelRenderer levelRenderer,
        @Nullable ParticleEngine particleEngine,
        @Nullable ToastComponent toast,
        @Nullable Camera mainCamera,
        @Nullable ItemInHandRenderer itemInHandRenderer,
        @Nullable SessionPresentationState presentationState
    ) {
        this.gui = gui;
        this.gameRenderer = gameRenderer;
        this.levelRenderer = levelRenderer;
        this.particleEngine = particleEngine;
        this.toast = toast;
        this.mainCamera = mainCamera;
        this.itemInHandRenderer = itemInHandRenderer;
        this.presentationState = presentationState;
    }

    public void bindVanillaRenderState(Gui gui, GameRenderer gameRenderer, LevelRenderer levelRenderer, ParticleEngine particleEngine) {
        this.bind(gui, gameRenderer, levelRenderer, particleEngine);
    }

    public void copyFrom(ClientRenderContext renderContext) {
        this.bind(
            renderContext.gui,
            renderContext.gameRenderer,
            renderContext.levelRenderer,
            renderContext.particleEngine,
            renderContext.toast,
            renderContext.mainCamera,
            renderContext.itemInHandRenderer,
            renderContext.presentationState != null ? renderContext.presentationState.copy() : null
        );
    }

    public void clear() {
        this.bind(null, null, null, null, null, null, null, null);
    }

    public boolean isBound() {
        return this.gui != null
            && this.gameRenderer != null
            && this.levelRenderer != null
            && this.particleEngine != null
            && this.toast != null
            && this.mainCamera != null
            && this.itemInHandRenderer != null;
    }

    public Gui requireGui() {
        if (this.gui == null) {
            throw new IllegalStateException("TSW active render context has no Gui bound");
        }
        return this.gui;
    }

    public GameRenderer requireGameRenderer() {
        if (this.gameRenderer == null) {
            throw new IllegalStateException("TSW active render context has no GameRenderer bound");
        }
        return this.gameRenderer;
    }

    public LevelRenderer requireLevelRenderer() {
        if (this.levelRenderer == null) {
            throw new IllegalStateException("TSW active render context has no LevelRenderer bound");
        }
        return this.levelRenderer;
    }

    public ParticleEngine requireParticleEngine() {
        if (this.particleEngine == null) {
            throw new IllegalStateException("TSW active render context has no ParticleEngine bound");
        }
        return this.particleEngine;
    }

    public ToastComponent requireToast() {
        if (this.toast == null) {
            throw new IllegalStateException("TSW active render context has no ToastComponent bound");
        }
        return this.toast;
    }

    public Camera requireMainCamera() {
        if (this.mainCamera == null) {
            throw new IllegalStateException("TSW active render context has no Camera bound");
        }
        return this.mainCamera;
    }

    public ItemInHandRenderer requireItemInHandRenderer() {
        if (this.itemInHandRenderer == null) {
            throw new IllegalStateException("TSW active render context has no ItemInHandRenderer bound");
        }
        return this.itemInHandRenderer;
    }

    @Nullable
    public Gui gui() {
        return this.gui;
    }

    @Nullable
    public GameRenderer gameRenderer() {
        return this.gameRenderer;
    }

    @Nullable
    public LevelRenderer levelRenderer() {
        return this.levelRenderer;
    }

    @Nullable
    public ParticleEngine particleEngine() {
        return this.particleEngine;
    }

    @Nullable
    public ToastComponent toast() {
        return this.toast;
    }

    @Nullable
    public Camera mainCamera() {
        return this.mainCamera;
    }

    @Nullable
    public ItemInHandRenderer itemInHandRenderer() {
        return this.itemInHandRenderer;
    }

    @Nullable
    public GameRendererState gameRendererState() {
        return this.presentationState != null ? this.presentationState.gameRendererState() : null;
    }

    public void bindGameRendererState(@Nullable GameRendererState gameRendererState) {
        if (this.presentationState == null) {
            this.presentationState = new SessionPresentationState();
        }
        this.presentationState.bindGameRendererState(gameRendererState);
    }

    @Nullable
    public ParticleEngineState particleEngineState() {
        return this.presentationState != null ? this.presentationState.particleEngineState() : null;
    }

    public void bindParticleEngineState(@Nullable ParticleEngineState particleEngineState) {
        if (this.presentationState == null) {
            this.presentationState = new SessionPresentationState();
        }
        this.presentationState.bindParticleEngineState(particleEngineState);
    }

    @Nullable
    public GuiState guiState() {
        return this.presentationState != null ? this.presentationState.guiState() : null;
    }

    public void bindGuiState(@Nullable GuiState guiState) {
        if (this.presentationState == null) {
            this.presentationState = new SessionPresentationState();
        }
        this.presentationState.bindGuiState(guiState);
    }

    @Nullable
    public ItemInHandRendererState itemInHandRendererState() {
        return this.presentationState != null ? this.presentationState.itemInHandRendererState() : null;
    }

    public void bindItemInHandRendererState(@Nullable ItemInHandRendererState itemInHandRendererState) {
        if (this.presentationState == null) {
            this.presentationState = new SessionPresentationState();
        }
        this.presentationState.bindItemInHandRendererState(itemInHandRendererState);
    }

    @Nullable
    public SessionPresentationState presentationState() {
        return this.presentationState;
    }

    public void bindPresentationState(@Nullable SessionPresentationState presentationState) {
        this.presentationState = presentationState;
    }
}
