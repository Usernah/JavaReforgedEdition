package net.alnv.javareforged.mixin.multiLocalPLayer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.List;
import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContext;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextExecution;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextManager;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientRuntimeStateAccess;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.alnv.javareforged.LocalPLayerAPI.split.ClientContextFlags;
import net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficController;
import net.alnv.javareforged.LocalPLayerAPI.split.Viewport;
import net.alnv.javareforged.LocalPLayerAPI.split.ViewportRenderContext;
import net.alnv.javareforged.mixin.multiLocalPLayer.MouseHandlerPositionAccessor;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.ReportedException;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private float zoom;

    @Shadow
    private float zoomX;

    @Shadow
    private float zoomY;

    @Shadow
    public abstract void renderLevel(DeltaTracker deltaTracker);

    @Shadow
    public abstract float getDepthFar();

    @Shadow
    public abstract void resize(int width, int height);

    @Unique
    private boolean tsw$skipSingleWorldPass;

    @Unique
    @Nullable
    private PostChain tsw$lastSizedPostEffect;

    @Unique
    private int tsw$lastPostEffectWidth = -1;

    @Unique
    private int tsw$lastPostEffectHeight = -1;

    @Unique
    private boolean tsw$renderedViewportScreensThisFrame;

    @Unique
    private float tsw$currentRenderPartialTick;
    @Unique
    @Nullable
    private ClientContextExecution.ContextScope tsw$hostRenderScope;

    @Inject(method = "render", at = @At("HEAD"))
    private void tsw$prepareViewportScreenRenderState(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        this.tsw$renderedViewportScreensThisFrame = false;
        this.tsw$currentRenderPartialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        this.tsw$restoreFullscreenPostEffectsIfNeeded();
        if (((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime() != null && this.tsw$hostRenderScope == null) {
            this.tsw$hostRenderScope = ClientContextExecution.enterPresentationContext(
                this.minecraft,
                ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID
            );
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void tsw$closeHostRenderScope(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        if (this.tsw$hostRenderScope != null) {
            this.tsw$hostRenderScope.close();
            this.tsw$hostRenderScope = null;
        }
    }

    @Redirect(
        method = "pick",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;hitResult:Lnet/minecraft/world/phys/HitResult;", opcode = Opcodes.PUTFIELD)
    )
    private void tsw$redirectHitResultWrite(Minecraft minecraft, HitResult hitResult) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)minecraft).tsw$getClientHostRuntime();
        if (runtime == null) {
            minecraft.hitResult = hitResult;
            return;
        }

        runtime.bindHitResultToActiveContext(hitResult);
        minecraft.hitResult = null;
    }

    @Redirect(
        method = "pick",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;crosshairPickEntity:Lnet/minecraft/world/entity/Entity;", opcode = Opcodes.PUTFIELD)
    )
    private void tsw$redirectCrosshairPickEntityWrite(Minecraft minecraft, Entity crosshairPickEntity) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)minecraft).tsw$getClientHostRuntime();
        if (runtime == null) {
            minecraft.crosshairPickEntity = crosshairPickEntity;
            return;
        }

        runtime.bindCrosshairPickEntityToActiveContext(crosshairPickEntity);
        minecraft.crosshairPickEntity = null;
    }

    @Redirect(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V")
    )
    private void tsw$renderViewports(GameRenderer instance, DeltaTracker deltaTracker) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        int[] visibleContextIds = runtime.visibleContextSlots();
        if (visibleContextIds.length <= 1 || this.minecraft.getOverlay() != null) {
            runtime.publishSharedTerrainFrameState();
            instance.renderLevel(deltaTracker);
            return;
        }

        this.tsw$skipSingleWorldPass = true;
        GpuTrafficController.beginFrame(visibleContextIds);
        try {
            int fullWidth = this.minecraft.getMainRenderTarget().viewWidth;
            int fullHeight = this.minecraft.getMainRenderTarget().viewHeight;
            runtime.publishSharedTerrainFrameState();
            this.tsw$prepareVisibleWorldFrames(deltaTracker, runtime, visibleContextIds, fullWidth, fullHeight);
            runtime.publishSharedTerrainFrameState();
            for (int clientContextId : visibleContextIds) {
                Viewport viewport = runtime.viewportForContext(clientContextId, fullWidth, fullHeight);
                if (viewport.isEmpty()) {
                    continue;
                }

                ClientContextExecution.runWithPresentationContext(this.minecraft, clientContextId, () -> {
                    this.tsw$resetSplitRenderState();
                    GpuTrafficController.beginSlotTurn(clientContextId);
                    try {
                        if (!runtime.isContextRenderable(clientContextId)) {
                            this.tsw$prepareViewportForScreenOnlyPass(runtime, clientContextId, viewport);
                            return;
                        }

                        this.tsw$renderLevelPass(deltaTracker, clientContextId, viewport);
                    } finally {
                        // Run deferred uploads against a neutral GL state instead of the tail of the previous world pass.
                        this.tsw$resetSplitRenderState();
                        GpuTrafficController.endSlotTurn(clientContextId);
                        this.tsw$resetSplitRenderState();
                    }
                });
            }
        } finally {
            GpuTrafficController.endFrame();
            ViewportRenderContext.end();
            runtime.restorePrimaryTerrainRendererLevel();
            this.minecraft.getEntityRenderDispatcher().setLevel(runtime.primaryContext().level());
            this.minecraft.getBlockEntityRenderDispatcher().setLevel(runtime.primaryContext().level());
            this.minecraft.getMainRenderTarget().bindWrite(true);
            RenderSystem.viewport(0, 0, this.minecraft.getMainRenderTarget().viewWidth, this.minecraft.getMainRenderTarget().viewHeight);
        }
    }

    @Redirect(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V")
    )
    private void tsw$renderHudForEachViewport(Gui gui, GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        List<Integer> visibleContextIds = runtime.visibleContextIds();
        if (visibleContextIds.size() <= 1 || this.minecraft.getOverlay() != null) {
            gui.render(guiGraphics, deltaTracker);
            return;
        }

        int fullWidth = this.minecraft.getMainRenderTarget().viewWidth;
        int fullHeight = this.minecraft.getMainRenderTarget().viewHeight;
        try {
            for (int clientContextId : visibleContextIds) {
                if (!runtime.isContextRenderable(clientContextId)) {
                    continue;
                }

                this.tsw$renderHudPass(guiGraphics, deltaTracker, clientContextId, runtime.viewportForContext(clientContextId, fullWidth, fullHeight), fullHeight);
            }
        } finally {
            ViewportRenderContext.end();
            this.tsw$restoreFullGuiState(fullWidth, fullHeight);
        }
    }

    @Redirect(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/client/ClientHooks;drawScreen(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/gui/GuiGraphics;IIF)V")
    )
    private void tsw$renderScreenForEachViewport(Screen screen, GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        List<Integer> visibleContextIds = runtime.visibleContextIds();
        if (visibleContextIds.size() <= 1 || this.minecraft.getOverlay() != null) {
            net.neoforged.neoforge.client.ClientHooks.drawScreen(screen, guiGraphics, mouseX, mouseY, partialTick);
            return;
        }
        this.tsw$renderedViewportScreensThisFrame = true;
    }

    @Redirect(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;handleDelayedNarration()V")
    )
    private void tsw$handleScreenNarrationPerViewport(Screen screen) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        List<Integer> visibleContextIds = runtime.visibleContextIds();
        if (visibleContextIds.size() <= 1) {
            screen.handleDelayedNarration();
            return;
        }
    }

    @Redirect(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/toasts/ToastComponent;render(Lnet/minecraft/client/gui/GuiGraphics;)V")
    )
    private void tsw$renderToastsForEachViewport(net.minecraft.client.gui.components.toasts.ToastComponent toast, GuiGraphics guiGraphics) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        List<Integer> visibleContextIds = runtime.visibleContextIds();
        if (visibleContextIds.size() <= 1 || this.minecraft.getOverlay() != null) {
            toast.render(guiGraphics);
            return;
        }

        int fullWidth = this.minecraft.getMainRenderTarget().viewWidth;
        int fullHeight = this.minecraft.getMainRenderTarget().viewHeight;
        try {
            if (this.tsw$hasAnyViewportScreen(runtime, visibleContextIds)) {
                this.tsw$renderedViewportScreensThisFrame = true;
                this.tsw$renderScreensForVisibleContexts(runtime, guiGraphics, this.tsw$currentRenderPartialTick);
                this.tsw$handleVisibleScreenNarration(runtime, visibleContextIds);
            }

            for (int clientContextId : visibleContextIds) {
                if (!runtime.isContextRenderable(clientContextId)) {
                    continue;
                }

                this.tsw$renderToastPass(guiGraphics, clientContextId, runtime.viewportForContext(clientContextId, fullWidth, fullHeight), fullHeight);
            }
        } finally {
            ViewportRenderContext.end();
            this.tsw$restoreFullGuiState(fullWidth, fullHeight);
        }
    }

    @Inject(method = "getProjectionMatrix", at = @At("HEAD"), cancellable = true)
    private void tsw$useViewportAspect(double fovDegrees, CallbackInfoReturnable<Matrix4f> cir) {
        if (!ViewportRenderContext.isActive()) {
            return;
        }

        Matrix4f matrix = new Matrix4f();
        if (this.zoom != 1.0F) {
            matrix.translate(this.zoomX, -this.zoomY, 0.0F);
            matrix.scale(this.zoom, this.zoom, 1.0F);
        }

        float aspect = (float)ViewportRenderContext.logicalWidth() / (float)Math.max(1, ViewportRenderContext.logicalHeight());
        cir.setReturnValue(matrix.perspective((float)(fovDegrees * (float)(Math.PI / 180.0)), aspect, 0.05F, this.getDepthFar()));
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V"))
    private void tsw$skipSingleOutline(LevelRenderer levelRenderer) {
        if (!this.tsw$skipSingleWorldPass) {
            levelRenderer.doEntityOutline();
        }
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/PostChain;process(F)V"))
    private void tsw$skipSinglePostProcess(PostChain postChain, float partialTicks) {
        if (!this.tsw$skipSingleWorldPass) {
            postChain.process(partialTicks);
        }
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;bindWrite(Z)V"))
    private void tsw$skipSingleMainBind(com.mojang.blaze3d.pipeline.RenderTarget renderTarget, boolean setViewport) {
        if (!this.tsw$skipSingleWorldPass) {
            renderTarget.bindWrite(setViewport);
            return;
        }

        this.tsw$skipSingleWorldPass = false;
    }

    @Unique
    private void tsw$renderLevelPass(DeltaTracker deltaTracker, int clientContextId, Viewport viewport) {
        ViewportRenderContext.begin(this.minecraft, clientContextId, viewport);
        this.minecraft.getMainRenderTarget().bindWrite(true);
        this.tsw$applyViewport(viewport, this.minecraft.getMainRenderTarget().viewHeight);
        this.tsw$clearCurrentViewport();
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        try {
            ClientContext context = runtime.contextManager().getOrCreateContext(clientContextId);
            this.tsw$renderContextViewport(runtime, context, deltaTracker, clientContextId, viewport);
        } finally {
            runtime.captureTerrainRendererForContext(clientContextId);
            ViewportRenderContext.end();
        }
    }

    @Unique
    private void tsw$prepareVisibleWorldFrames(
        DeltaTracker deltaTracker,
        ClientHostRuntime runtime,
        int[] visibleContextIds,
        int fullWidth,
        int fullHeight
    ) {
        for (int clientContextId : visibleContextIds) {
            if (!runtime.isContextRenderable(clientContextId)) {
                continue;
            }

            Viewport viewport = runtime.viewportForContext(clientContextId, fullWidth, fullHeight);
            if (viewport.isEmpty()) {
                continue;
            }

            ClientContextExecution.runWithPresentationContext(this.minecraft, clientContextId, () -> {
                ViewportRenderContext.begin(this.minecraft, clientContextId, viewport);
                try {
                    ClientContext context = runtime.contextManager().getOrCreateContext(clientContextId);
                    this.tsw$prepareContextViewport(runtime, context, deltaTracker, clientContextId);
                } finally {
                    ViewportRenderContext.end();
                }
            });
        }
    }

    @Unique
    private void tsw$prepareContextViewport(
        ClientHostRuntime runtime,
        ClientContext context,
        DeltaTracker deltaTracker,
        int clientContextId
    ) {
        runtime.prepareTerrainRendererForContext(clientContextId);
        GameRenderer contextGameRenderer = context.renderContext().requireGameRenderer();
        this.tsw$prepareContextCamera(context, contextGameRenderer, deltaTracker);
        LevelRenderer levelRenderer = context.renderContext().requireLevelRenderer();
        Camera camera = ((GameRendererMainCameraAccessor)contextGameRenderer).tsw$getMainCamera();
        double fov = ((GameRendererEffectsInvoker)contextGameRenderer).tsw$invokeGetFov(
            camera,
            deltaTracker.getGameTimeDeltaPartialTick(true),
            true
        );
        Matrix4f cullProjection = contextGameRenderer.getProjectionMatrix(Math.max(fov, (double)this.minecraft.options.fov().get().intValue()));
        Matrix4f frustumMatrix = new Matrix4f().rotation(camera.rotation().conjugate(new Quaternionf()));
        levelRenderer.prepareCullFrustum(camera.getPosition(), frustumMatrix, cullProjection);
        LevelRendererTerrainStateAccessor terrainState = (LevelRendererTerrainStateAccessor)levelRenderer;
        boolean hasCapturedFrustum = terrainState.tsw$getCapturedFrustum() != null;
        boolean isSpectator = context.player() != null && context.player().isSpectator();
        GpuTrafficController.beginPreparationPhase(clientContextId);
        try {
            LevelRendererGpuTrafficInvoker invoker = (LevelRendererGpuTrafficInvoker)levelRenderer;
            invoker.tsw$invokeSetupRender(camera, levelRenderer.getFrustum(), hasCapturedFrustum, isSpectator);
            runtime.prepareSharedTerrainPrepass(levelRenderer, clientContextId, camera);
            invoker.tsw$invokeCompileSections(camera);
            runtime.captureTerrainRendererForContext(clientContextId);
        } finally {
            GpuTrafficController.endPreparationPhase(clientContextId);
        }
    }

    @Unique
    private void tsw$renderContextViewport(
        ClientHostRuntime runtime,
        ClientContext context,
        DeltaTracker deltaTracker,
        int clientContextId,
        Viewport viewport
    ) {
        runtime.prepareTerrainRendererForContext(clientContextId);
        GameRenderer contextGameRenderer = context.renderContext().requireGameRenderer();
        GameRendererStateAccessor contextRendererState = (GameRendererStateAccessor)contextGameRenderer;
        PostChain contextPostEffect = contextRendererState.tsw$getPostEffect();
        this.tsw$resizePostEffectForPass(contextPostEffect);
        this.tsw$prepareContextCamera(context, contextGameRenderer, deltaTracker);
        this.tsw$bindContextRenderLevels(context);
        this.tsw$renderContextWorld(deltaTracker, contextGameRenderer, viewport);
        this.tsw$renderContextPostEffect(deltaTracker, contextRendererState, contextPostEffect, viewport);
    }

    @Unique
    private void tsw$bindContextRenderLevels(ClientContext context) {
        this.minecraft.getEntityRenderDispatcher().setLevel(context.level());
        this.minecraft.getBlockEntityRenderDispatcher().setLevel(context.level());
    }

    @Unique
    private void tsw$renderContextWorld(DeltaTracker deltaTracker, GameRenderer contextGameRenderer, Viewport viewport) {
        this.minecraft.getMainRenderTarget().bindWrite(true);
        this.tsw$applyViewport(viewport, this.minecraft.getMainRenderTarget().viewHeight);
        GpuTrafficController.drainCurrentSlotUploads();
        contextGameRenderer.renderLevel(deltaTracker);
        ClientRuntimeStateAccess.levelRenderer(this.minecraft).doEntityOutline();
    }

    @Unique
    private void tsw$renderContextPostEffect(
        DeltaTracker deltaTracker,
        GameRendererStateAccessor contextRendererState,
        @Nullable PostChain contextPostEffect,
        Viewport viewport
    ) {
        if (contextPostEffect == null || !contextRendererState.tsw$getEffectActive()) {
            this.minecraft.getMainRenderTarget().bindWrite(true);
            this.tsw$applyViewport(viewport, this.minecraft.getMainRenderTarget().viewHeight);
            return;
        }

        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.resetTextureMatrix();
        contextPostEffect.process(deltaTracker.getGameTimeDeltaTicks());
        this.minecraft.getMainRenderTarget().bindWrite(true);
        this.tsw$applyViewport(viewport, this.minecraft.getMainRenderTarget().viewHeight);
    }

    @Unique
    private void tsw$renderHudPass(GuiGraphics guiGraphics, DeltaTracker deltaTracker, int clientContextId, Viewport viewport, int fullHeight) {
        if (viewport.isEmpty()) {
            return;
        }

        ViewportRenderContext.beginGuiPass(this.minecraft, clientContextId, viewport);
        this.tsw$applyViewport(viewport, fullHeight);
        this.tsw$applyGuiProjection(ViewportRenderContext.guiWidth(), ViewportRenderContext.guiHeight());
        GuiGraphics localGuiGraphics = new GuiGraphics(this.minecraft, guiGraphics.bufferSource());
        ClientContextExecution.runWithPresentationContext(this.minecraft, clientContextId, () -> {
            ClientContext context = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime().contextManager().getOrCreateContext(clientContextId);
            GameRendererEffectsInvoker contextGameRenderer = (GameRendererEffectsInvoker)context.renderContext().requireGameRenderer();
            if (context.player() != null) {
                float intensity = net.minecraft.util.Mth.lerp(
                    deltaTracker.getGameTimeDeltaPartialTick(false),
                    context.player().oSpinningEffectIntensity,
                    context.player().spinningEffectIntensity
                );
                float screenEffectScale = this.minecraft.options.screenEffectScale().get().floatValue();
                if (intensity > 0.0F && context.player().hasEffect(MobEffects.CONFUSION) && screenEffectScale < 1.0F) {
                    contextGameRenderer.tsw$invokeRenderConfusionOverlay(localGuiGraphics, intensity * (1.0F - screenEffectScale));
                }
            }

            if (!this.minecraft.options.hideGui) {
                contextGameRenderer.tsw$invokeRenderItemActivationAnimation(localGuiGraphics, deltaTracker.getGameTimeDeltaPartialTick(false));
            }

            Gui activeGui = context.renderContext().requireGui();
            activeGui.render(localGuiGraphics, deltaTracker);
        });
        localGuiGraphics.flush();
        ViewportRenderContext.endGuiPass();
    }

    @Unique
    private void tsw$renderScreenPass(
        GuiGraphics guiGraphics,
        float partialTick,
        int clientContextId,
        Viewport viewport,
        int fullHeight,
        int mouseX,
        int mouseY
    ) {
        if (viewport.isEmpty()) {
            return;
        }

        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        Screen screen = runtime.contextManager().getOrCreateContext(clientContextId).screen();
        if (screen == null) {
            return;
        }

        this.tsw$ensureScreenSize(clientContextId, viewport);
        MouseHandlerPositionAccessor mouseAccessor = (MouseHandlerPositionAccessor)this.minecraft.mouseHandler;
        int localMouseX = ViewportRenderContext.rawMouseToLocalGuiX(this.minecraft, viewport, mouseAccessor.tsw$getXpos());
        int localMouseY = ViewportRenderContext.rawMouseToLocalGuiY(this.minecraft, viewport, mouseAccessor.tsw$getYpos());
        ViewportRenderContext.beginGuiPass(this.minecraft, clientContextId, viewport);
        this.tsw$applyViewport(viewport, fullHeight);
        this.tsw$applyGuiProjection(ViewportRenderContext.guiWidth(), ViewportRenderContext.guiHeight());
        GuiGraphics localGuiGraphics = new GuiGraphics(this.minecraft, guiGraphics.bufferSource());
        ClientContextExecution.runWithPresentationContext(this.minecraft, clientContextId, () -> this.tsw$drawScreen(screen, localGuiGraphics, localMouseX, localMouseY, partialTick));
        localGuiGraphics.flush();
        ViewportRenderContext.endGuiPass();
    }

    @Unique
    private void tsw$renderScreensForVisibleContexts(ClientHostRuntime runtime, GuiGraphics guiGraphics, float partialTick) {
        List<Integer> visibleContextIds = runtime.visibleContextIds();
        int fullWidth = this.minecraft.getMainRenderTarget().viewWidth;
        int fullHeight = this.minecraft.getMainRenderTarget().viewHeight;
        try {
            for (int clientContextId : visibleContextIds) {
                Screen contextScreen = runtime.contextManager().getOrCreateContext(clientContextId).screen();
                if (contextScreen == null) {
                    continue;
                }

                this.tsw$renderScreenPass(
                    guiGraphics,
                    partialTick,
                    clientContextId,
                    runtime.viewportForContext(clientContextId, fullWidth, fullHeight),
                    fullHeight,
                    0,
                    0
                );
            }
        } finally {
            ViewportRenderContext.end();
            this.tsw$restoreFullGuiState(fullWidth, fullHeight);
        }
    }

    @Unique
    private boolean tsw$hasAnyViewportScreen(ClientHostRuntime runtime, List<Integer> visibleContextIds) {
        for (int clientContextId : visibleContextIds) {
            if (runtime.contextManager().getOrCreateContext(clientContextId).screen() != null) {
                return true;
            }
        }
        return false;
    }

    @Unique
    private void tsw$handleVisibleScreenNarration(ClientHostRuntime runtime, List<Integer> visibleContextIds) {
        int targetContextId = runtime.controlledContextId();
        for (int clientContextId : visibleContextIds) {
            if (runtime.contextManager().getOrCreateContext(clientContextId).screen() != null) {
                targetContextId = clientContextId;
                break;
            }
        }

        int finalContextId = targetContextId;
        ClientContextExecution.runWithExecutionContext(this.minecraft, finalContextId, () -> {
            Screen contextScreen = runtime.contextManager().getOrCreateContext(finalContextId).screen();
            if (contextScreen != null) {
                contextScreen.handleDelayedNarration();
            }
        });
    }

    @Unique
    private void tsw$renderToastPass(
        GuiGraphics guiGraphics,
        int clientContextId,
        Viewport viewport,
        int fullHeight
    ) {
        if (viewport.isEmpty()) {
            return;
        }

        ViewportRenderContext.beginGuiPass(this.minecraft, clientContextId, viewport);
        this.tsw$applyViewport(viewport, fullHeight);
        this.tsw$applyGuiProjection(ViewportRenderContext.guiWidth(), ViewportRenderContext.guiHeight());
        GuiGraphics localGuiGraphics = new GuiGraphics(this.minecraft, guiGraphics.bufferSource());
        ClientContextExecution.runWithPresentationContext(this.minecraft, clientContextId, () -> {
            ClientContext context = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime().contextManager().getOrCreateContext(clientContextId);
            context.renderContext().requireToast().render(localGuiGraphics);
        });
        localGuiGraphics.flush();
        ViewportRenderContext.endGuiPass();
    }

    @Unique
    private void tsw$ensureScreenSize(int clientContextId, Viewport viewport) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        Screen screen = runtime.contextManager().getOrCreateContext(clientContextId).screen();
        if (screen == null || viewport.isEmpty()) {
            return;
        }

        ClientContextExecution.runWithPresentationContext(this.minecraft, clientContextId, () ->
            runtime.ensureScreenReadyForContext(this.minecraft, clientContextId)
        );
    }

    @Unique
    private void tsw$drawScreen(Screen screen, GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (!NeoForge.EVENT_BUS.post(new ScreenEvent.Render.Pre(screen, guiGraphics, mouseX, mouseY, partialTick)).isCanceled()) {
            screen.renderWithTooltip(guiGraphics, mouseX, mouseY, partialTick);
        }
        NeoForge.EVENT_BUS.post(new ScreenEvent.Render.Post(screen, guiGraphics, mouseX, mouseY, partialTick));
    }

    @Unique
    private void tsw$clearViewport(int clientContextId, Viewport viewport) {
        ViewportRenderContext.begin(this.minecraft, clientContextId, viewport);
        try {
            this.minecraft.getMainRenderTarget().bindWrite(true);
            this.tsw$clearCurrentViewport();
        } finally {
            ViewportRenderContext.end();
        }
    }

    @Unique
    private void tsw$prepareViewportForScreenOnlyPass(ClientHostRuntime runtime, int clientContextId, Viewport viewport) {
        Screen screen = runtime.contextManager().getOrCreateContext(clientContextId).screen();
        if (screen == null) {
            this.tsw$clearViewport(clientContextId, viewport);
            return;
        }

        ViewportRenderContext.begin(this.minecraft, clientContextId, viewport);
        try {
            this.minecraft.getMainRenderTarget().bindWrite(true);
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        } finally {
            ViewportRenderContext.end();
        }
    }

    @Unique
    private void tsw$clearCurrentViewport() {
        RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
        RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    @Unique
    private void tsw$resetSplitRenderState() {
        this.minecraft.getMainRenderTarget().bindWrite(true);
        VertexBuffer.unbind();
        RenderSystem.disableScissor();
        RenderSystem.resetTextureMatrix();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    @Unique
    private void tsw$resizePostEffectForPass(@Nullable PostChain postEffect) {
        if (!ViewportRenderContext.isActive() || postEffect == null) {
            this.tsw$lastSizedPostEffect = null;
            this.tsw$lastPostEffectWidth = -1;
            this.tsw$lastPostEffectHeight = -1;
            return;
        }

        int width = ViewportRenderContext.logicalWidth();
        int height = ViewportRenderContext.logicalHeight();
        if (postEffect != this.tsw$lastSizedPostEffect || this.tsw$lastPostEffectWidth != width || this.tsw$lastPostEffectHeight != height) {
            postEffect.resize(width, height);
            this.tsw$lastSizedPostEffect = postEffect;
            this.tsw$lastPostEffectWidth = width;
            this.tsw$lastPostEffectHeight = height;
        }
    }

    @Unique
    private void tsw$applyViewport(Viewport viewport, int framebufferHeight) {
        int glX = viewport.x();
        int glY = framebufferHeight - (viewport.y() + viewport.height());
        RenderSystem.viewport(glX, glY, viewport.width(), viewport.height());
    }

    @Unique
    private void tsw$applyGuiProjection(int guiWidth, int guiHeight) {
        Matrix4f matrix = new Matrix4f().setOrtho(
            0.0F,
            (float)guiWidth,
            (float)guiHeight,
            0.0F,
            1000.0F,
            net.neoforged.neoforge.client.ClientHooks.getGuiFarPlane()
        );
        RenderSystem.setProjectionMatrix(matrix, VertexSorting.ORTHOGRAPHIC_Z);
        Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.identity();
        modelViewStack.translation(0.0F, 0.0F, 10000F - net.neoforged.neoforge.client.ClientHooks.getGuiFarPlane());
        RenderSystem.applyModelViewMatrix();
    }

    @Unique
    private void tsw$restoreFullGuiState(int fullWidth, int fullHeight) {
        this.minecraft.getMainRenderTarget().bindWrite(true);
        RenderSystem.viewport(0, 0, fullWidth, fullHeight);
        this.tsw$applyGuiProjection(this.minecraft.getWindow().getGuiScaledWidth(), this.minecraft.getWindow().getGuiScaledHeight());
    }

    @Unique
    private void tsw$prepareContextCamera(ClientContext context, GameRenderer contextGameRenderer, DeltaTracker deltaTracker) {
        Camera mainCamera = ((GameRendererMainCameraAccessor)contextGameRenderer).tsw$getMainCamera();
        if (context.level() == null) {
            mainCamera.reset();
            return;
        }

        Entity activeCamera = context.cameraEntity() != null ? context.cameraEntity() : context.player();
        if (activeCamera == null) {
            mainCamera.reset();
            return;
        }

        float partialTick = context.level().tickRateManager().isEntityFrozen(activeCamera)
            ? 1.0F
            : deltaTracker.getGameTimeDeltaPartialTick(true);
        mainCamera.setup(
            context.level(),
            activeCamera,
            !this.minecraft.options.getCameraType().isFirstPerson(),
            this.minecraft.options.getCameraType().isMirrored(),
            partialTick
        );
        mainCamera.tick();
    }

    @Unique
    private void tsw$restoreFullscreenPostEffectsIfNeeded() {
        if (ViewportRenderContext.isAnyPassActive() || ClientContextFlags.VISIBLE_CONTEXT_COUNT > 1) {
            return;
        }

        GameRendererStateAccessor accessor = (GameRendererStateAccessor)(Object)this;
        PostChain postEffect = accessor.tsw$getPostEffect();
        PostChain blurEffect = accessor.tsw$getBlurEffect();
        if (postEffect == null && blurEffect == null) {
            this.tsw$lastSizedPostEffect = null;
            this.tsw$lastPostEffectWidth = -1;
            this.tsw$lastPostEffectHeight = -1;
            return;
        }

        int width = this.minecraft.getMainRenderTarget().viewWidth > 0
            ? this.minecraft.getMainRenderTarget().viewWidth
            : this.minecraft.getWindow().getWidth();
        int height = this.minecraft.getMainRenderTarget().viewHeight > 0
            ? this.minecraft.getMainRenderTarget().viewHeight
            : this.minecraft.getWindow().getHeight();
        if (this.tsw$lastPostEffectWidth != width || this.tsw$lastPostEffectHeight != height || this.tsw$lastSizedPostEffect != postEffect) {
            this.resize(width, height);
            this.tsw$lastSizedPostEffect = postEffect;
            this.tsw$lastPostEffectWidth = width;
            this.tsw$lastPostEffectHeight = height;
        }
    }

}
