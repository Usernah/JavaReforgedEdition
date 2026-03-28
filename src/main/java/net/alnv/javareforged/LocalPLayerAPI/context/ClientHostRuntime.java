package net.alnv.javareforged.LocalPLayerAPI.context;

import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.screen.SplitPrimaryPauseScreen;
import net.alnv.javareforged.LocalPLayerAPI.screen.SplitSecondaryPauseScreen;
import net.alnv.javareforged.LocalPLayerAPI.split.ClientContextFlags;
import net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficController;
import net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficSlotOwner;
import net.alnv.javareforged.LocalPLayerAPI.split.SplitScreenKeys;
import net.alnv.javareforged.LocalPLayerAPI.split.Viewport;
import net.alnv.javareforged.LocalPLayerAPI.split.ViewportLayout;
import net.alnv.javareforged.LocalPLayerAPI.split.ViewportRenderContext;
import net.alnv.javareforged.LocalPLayerAPI.context.terrain.SharedTerrainBackend;
import net.alnv.javareforged.LocalPLayerAPI.context.terrain.SharedTerrainCompileScheduler;
import net.alnv.javareforged.LocalPLayerAPI.context.terrain.SharedTerrainSection;
import net.alnv.javareforged.mixin.multiLocalPLayer.CompiledSectionStateAccessor;
import net.alnv.javareforged.mixin.multiLocalPLayer.LevelRendererLevelAccessor;
import net.alnv.javareforged.mixin.multiLocalPLayer.LevelRendererTerrainStateAccessor;
import net.alnv.javareforged.mixin.multiLocalPLayer.RenderSectionCompileInvoker;
import net.alnv.javareforged.mixin.multiLocalPLayer.RenderSectionStateAccessor;
import net.alnv.javareforged.mixin.multiLocalPLayer.SectionRenderDispatcherCompileAccessor;
import net.alnv.javareforged.mixin.multiLocalPLayer.SectionRenderDispatcherStateAccessor;
import net.minecraft.CrashReport;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.SectionBufferBuilderPool;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.client.renderer.chunk.VisibilitySet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.Connection;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.HitResult;
import org.slf4j.Logger;
import net.alnv.javareforged.mixin.multiLocalPLayer.ViewAreaAccessor;

public final class ClientHostRuntime {
    private static final boolean SHARED_TERRAIN_PIPELINE_ENABLED = false;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_SECONDARY_CONTEXTS = ClientContextManager.MAX_CLIENT_CONTEXTS - 1;
    private static final Executor DIRECT_EXECUTOR = Runnable::run;
    private final ClientContextManager clientContextManager = new ClientContextManager();
    private final ClientContextSession[] sessionsByContextId = new ClientContextSession[ClientContextManager.MAX_CLIENT_CONTEXTS];
    private final TerrainSlotState[] terrainStateByContextId = new TerrainSlotState[ClientContextManager.MAX_CLIENT_CONTEXTS];
    private final SharedTerrainBackend sharedTerrainBackend = new SharedTerrainBackend();
    private final SharedTerrainCompileScheduler sharedTerrainCompileScheduler = new SharedTerrainCompileScheduler();
    private final Queue<ChunkPos> stagedChunkLoads = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean stagedTerrainInvalidation = new AtomicBoolean();
    private final AtomicLong sharedTerrainCompileGeneration = new AtomicLong();
    private final Map<Connection, Integer> contextIdsByConnection = new LinkedHashMap<>();
    private final ClientSessionRunner sessionRunner;
    @Nullable
    private ViewportLayout manualViewportLayout;
    private boolean strictPlayerOwnership;
    private boolean strictRenderOwnership;
    @Nullable
    private Integer appliedPresentationContextId;
    @Nullable
    private String lastReportedDrift;
    private boolean lastWorldMouseGrabbed;
    private double lastWorldAccumulatedDX;
    private double lastWorldAccumulatedDY;
    @Nullable
    private String lastWorldMousePlayerRotation;
    @Nullable
    private String lastWorldMouseCameraRotation;
    @Nullable
    private String lastWorldMouseScreen;
    private boolean lastWorldMouseIgnoreFirstMove;
    private boolean lastWorldMouseWindowActive;
    private double lastNonZeroWorldAccumulatedDX;
    private double lastNonZeroWorldAccumulatedDY;
    @Nullable
    private String lastNonZeroWorldMousePlayerRotationBefore;
    @Nullable
    private String lastNonZeroWorldMousePlayerRotationAfter;
    @Nullable
    private String lastNonZeroWorldMouseCameraRotationBefore;
    @Nullable
    private String lastNonZeroWorldMouseCameraRotationAfter;

    public ClientHostRuntime() {
        this.strictPlayerOwnership = true;
        this.strictRenderOwnership = true;
        this.sessionRunner = new ClientSessionRunner(this);
        this.sessionsByContextId[ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID] = new ClientContextSession(ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID, null);
    }

    public ClientContextManager contextManager() {
        return this.clientContextManager;
    }

    public ClientContext primaryContext() {
        return this.clientContextManager.getOrCreateContext(ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID);
    }

    @Nullable
    public ClientPacketListener primaryPacketListener() {
        LocalPlayer primaryPlayer = this.primaryContext().player();
        return primaryPlayer != null ? primaryPlayer.connection : null;
    }

    @Nullable
    public Connection primaryConnection() {
        ClientPacketListener primaryPacketListener = this.primaryPacketListener();
        return primaryPacketListener != null ? primaryPacketListener.getConnection() : null;
    }

    public ClientContext activeContext() {
        return this.clientContextManager.getOrCreateContext(this.runtimeContextId());
    }

    @Nullable
    public Integer appliedPresentationContextId() {
        return this.appliedPresentationContextId;
    }

    @Nullable
    public ClientContextSession sessionForContext(int clientContextId) {
        return ClientContextManager.isValidClientContextId(clientContextId) ? this.sessionsByContextId[clientContextId] : null;
    }

    public ClientContextSession primarySession() {
        ClientContextSession session = this.sessionsByContextId[ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID];
        if (session == null) {
            session = new ClientContextSession(ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID, null);
            this.sessionsByContextId[ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID] = session;
        }
        return session;
    }

    @Nullable
    public ClientContextSession createSecondaryContextFromPrimary(Minecraft minecraft) {
        LocalPlayer primaryPlayer = this.primaryContext().player();
        if (primaryPlayer == null || minecraft.getSingleplayerServer() == null) {
            return null;
        }

        if (this.secondarySessionCount() >= MAX_SECONDARY_CONTEXTS) {
            return null;
        }

        int clientContextId = this.nextSecondaryContextId();
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return null;
        }
        ClientContextSession session = new ClientContextSession(clientContextId, ClientContextSession.profileFor(primaryPlayer, clientContextId + 1));
        this.sessionsByContextId[clientContextId] = session;
        this.clientContextManager.getOrCreateContext(clientContextId);
        this.ensureRenderStateForContext(minecraft, clientContextId);
        session.ensureConnected(minecraft, this);
        LOGGER.info("TSW runtime created secondary client context {} for {}", clientContextId, primaryPlayer.getGameProfile().getName());
        return session;
    }

    public boolean activateContext(Minecraft minecraft, int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return false;
        }
        if (clientContextId != ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID && this.sessionsByContextId[clientContextId] == null) {
            return false;
        }

        this.clientContextManager.setActiveClientContextId(clientContextId);
        this.ensureRenderStateForContext(minecraft, clientContextId);
        if (this.presentContextCount() <= 1) {
            this.activatePresentationContext(minecraft, clientContextId);
        } else {
            this.activatePresentationContext(minecraft, ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID);
        }
        this.syncMouseForControlledContext(minecraft);
        LOGGER.info("TSW runtime activated client context {}", clientContextId);
        return true;
    }

    public void shutdownSecondaryContexts(Minecraft minecraft) {
        this.resetToPrimary();
        this.activatePresentationContext(minecraft, ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID);
    }

    public boolean isSplitActive() {
        return this.secondarySessionCount() > 0;
    }

    public boolean isControllingContext(int clientContextId) {
        return this.clientContextManager.getActiveClientContextId() == clientContextId;
    }

    public int controlledContextId() {
        return this.clientContextManager.getActiveClientContextId();
    }

    public ViewportLayout layout() {
        if (this.manualViewportLayout != null) {
            return this.manualViewportLayout;
        }
        return ViewportLayout.forContextCount(this.presentContextCount());
    }

    public int visibleContextCount() {
        int[] visibleContextIds = new int[ClientContextManager.MAX_CLIENT_CONTEXTS];
        int visibleCount = this.collectVisibleContextIds(visibleContextIds);
        ClientContextFlags.VISIBLE_CONTEXT_COUNT = visibleCount;
        return visibleCount;
    }

    public int[] visibleContextSlots() {
        int[] visibleContextIds = new int[ClientContextManager.MAX_CLIENT_CONTEXTS];
        int visibleCount = this.collectVisibleContextIds(visibleContextIds);
        ClientContextFlags.VISIBLE_CONTEXT_COUNT = visibleCount;
        return Arrays.copyOf(visibleContextIds, visibleCount);
    }

    public List<Integer> visibleContextIds() {
        int[] visibleContextIds = this.visibleContextSlots();
        List<Integer> visible = new ArrayList<>(visibleContextIds.length);
        for (int clientContextId : visibleContextIds) {
            visible.add(clientContextId);
        }
        return List.copyOf(visible);
    }

    public Viewport viewportForContext(int clientContextId, int width, int height) {
        int[] visibleContextIds = this.visibleContextSlots();
        for (int index = 0; index < visibleContextIds.length; index++) {
            if (visibleContextIds[index] == clientContextId) {
                return this.layout().viewportFor(index, width, height);
            }
        }
        return this.layout().viewportFor(0, width, height);
    }

    public boolean isContextRenderable(int clientContextId) {
        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        LocalPlayer player = context.player();
        ClientLevel level = context.level();
        MultiPlayerGameMode gameMode = context.gameMode();
        Entity cameraEntity = context.cameraEntity() != null ? context.cameraEntity() : player;
        ClientContextSession session = this.sessionsByContextId[clientContextId];
        boolean connectionReady = session == null || session.isConnected();
        return level != null
            && player != null
            && gameMode != null
            && cameraEntity != null
            && player.level() == level
            && cameraEntity.level() == level
            && !player.isRemoved()
            && !cameraEntity.isRemoved()
            && connectionReady;
    }

    public void cycleSplitPlayersAndLayout(Minecraft minecraft) {
        if (this.activeSessionCount() < ClientContextManager.MAX_CLIENT_CONTEXTS) {
            this.createSecondaryContextFromPrimary(minecraft);
            this.manualViewportLayout = this.defaultLayoutForSessionCount(this.activeSessionCount());
        } else {
            this.resetToPrimary();
        }

        ClientContextFlags.VISIBLE_CONTEXT_COUNT = this.visibleContextCount();
        this.refreshLayoutSensitiveRenderState(minecraft);
        if (this.presentContextCount() > 1) {
            this.activatePresentationContext(minecraft, ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID);
        } else {
            this.activatePresentationContext(minecraft, this.controlledContextId());
        }
        LOGGER.info("TSW runtime split layout {}", this.layout().id());
    }

    public void cycleControlledContext(Minecraft minecraft) {
        int[] visibleContextIds = this.visibleContextSlots();
        int[] controllableContextIds = new int[ClientContextManager.MAX_CLIENT_CONTEXTS];
        int controllableCount = 0;
        for (int clientContextId : visibleContextIds) {
            if (this.isContextControllable(clientContextId)) {
                controllableContextIds[controllableCount++] = clientContextId;
            }
        }

        if (controllableCount == 0) {
            controllableContextIds[controllableCount++] = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
        }

        int activeClientContextId = this.clientContextManager.getActiveClientContextId();
        int nextIndex = 0;
        for (int index = 0; index < controllableCount; index++) {
            if (controllableContextIds[index] == activeClientContextId) {
                nextIndex = (index + 1) % controllableCount;
                break;
            }
        }

        int nextContextId = controllableContextIds[nextIndex];
        this.activateContext(minecraft, nextContextId);
        LOGGER.info("TSW runtime control focus moved to context {} ({})", nextContextId, describePlayer(this.clientContextManager.getOrCreateContext(nextContextId).player()));
    }

    public void tickManagedSessions(Minecraft minecraft) {
        this.handleSplitToggleInput(minecraft);
        this.handleControlCycleInput(minecraft);
        this.sessionRunner.tickAllSessions(minecraft);
        ClientContextFlags.VISIBLE_CONTEXT_COUNT = this.visibleContextCount();
    }

    public void bindConnection(Connection connection, int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }
        ClientContextSession session = this.ensureSession(clientContextId, null);
        session.setConnection(connection);
        this.contextIdsByConnection.put(connection, clientContextId);
    }

    public void unbindConnection(Connection connection) {
        Integer clientContextId = this.contextIdsByConnection.remove(connection);
        if (clientContextId == null) {
            return;
        }

        ClientContextSession session = this.sessionsByContextId[clientContextId];
        if (session != null && session.connection() == connection) {
            session.setConnection(null);
        }
    }

    @Nullable
    public Integer contextIdForConnection(Connection connection) {
        Integer mappedContextId = this.contextIdsByConnection.get(connection);
        if (mappedContextId != null) {
            return mappedContextId;
        }
        ClientContextSession primarySession = this.sessionsByContextId[ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID];
        if (primarySession != null && primarySession.connection() == connection) {
            return ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
        }
        return null;
    }

    @Nullable
    public ClientContextSession sessionForConnection(Connection connection) {
        Integer clientContextId = this.contextIdForConnection(connection);
        return clientContextId != null ? this.sessionsByContextId[clientContextId] : null;
    }

    public boolean isStrictPlayerOwnership() {
        return this.strictPlayerOwnership;
    }

    public void setStrictPlayerOwnership(boolean strictPlayerOwnership) {
        this.strictPlayerOwnership = true;
        LOGGER.info(
            "TSW runtime player ownership mode set to {} for context {}",
            "STRICT",
            this.clientContextManager.getActiveClientContextId()
        );
        if (!strictPlayerOwnership) {
            LOGGER.warn("TSW runtime host-pure mode ignores non-strict player ownership requests");
        }
    }

    public boolean isStrictRenderOwnership() {
        return this.strictRenderOwnership;
    }

    public void setStrictRenderOwnership(boolean strictRenderOwnership) {
        this.strictRenderOwnership = true;
        LOGGER.info(
            "TSW runtime render ownership mode set to {} for context {}",
            "STRICT",
            this.clientContextManager.getActiveClientContextId()
        );
        if (!strictRenderOwnership) {
            LOGGER.warn("TSW runtime host-pure mode ignores non-strict render ownership requests");
        }
    }

    public void applyPlayerOwnershipToVanilla(Minecraft minecraft) {
        minecraft.player = null;
        minecraft.level = null;
        minecraft.gameMode = null;
        minecraft.cameraEntity = null;
        minecraft.crosshairPickEntity = null;
        minecraft.hitResult = null;
        minecraft.screen = null;
    }

    public void applyRenderOwnershipToVanilla(Minecraft minecraft) {
        if (!(minecraft instanceof MinecraftHostBridge hostBridge)) {
            return;
        }

        hostBridge.tsw$setVanillaRenderState(null, null, null, null);
    }

    public void bootstrapPrimaryRenderContext(
        Gui gui,
        GameRenderer gameRenderer,
        LevelRenderer levelRenderer,
        ParticleEngine particleEngine,
        @Nullable ToastComponent toast,
        Camera mainCamera,
        ItemInHandRenderer itemInHandRenderer
    ) {
        this.bindRenderStateToContext(
            ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID,
            gui,
            gameRenderer,
            levelRenderer,
            particleEngine,
            toast,
            mainCamera,
            itemInHandRenderer,
            SessionPresentationState.capture(gui, gameRenderer, itemInHandRenderer, particleEngine)
        );
        this.appliedPresentationContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
        LOGGER.debug("TSW runtime bootstrapped primary render context {}", ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID);
    }

    public void finalizePrimaryPresentationState(Minecraft minecraft, @Nullable ToastComponent toast) {
        ClientRenderContext renderContext = this.primaryContext().renderContext();
        SessionPresentationState presentationState = renderContext.presentationState();
        if (presentationState == null) {
            presentationState = SessionPresentationState.capture(
                renderContext.gui(),
                renderContext.gameRenderer(),
                renderContext.itemInHandRenderer(),
                renderContext.particleEngine()
            );
        }
        this.bindRenderStateToContext(
            ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID,
            renderContext.gui(),
            renderContext.gameRenderer(),
            renderContext.levelRenderer(),
            renderContext.particleEngine(),
            toast != null ? toast : renderContext.toast(),
            renderContext.mainCamera(),
            renderContext.itemInHandRenderer(),
            presentationState
        );
        this.activatePresentationContext(minecraft, ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID);
    }

    public void bindRenderStateToActiveContext(@Nullable Gui gui, @Nullable GameRenderer gameRenderer, @Nullable LevelRenderer levelRenderer, @Nullable ParticleEngine particleEngine) {
        ClientRenderContext currentRenderContext = this.clientContextManager.getOrCreateContext(this.runtimeContextId()).renderContext();
        this.bindRenderStateToContext(
            this.runtimeContextId(),
            gui,
            gameRenderer,
            levelRenderer,
            particleEngine,
            currentRenderContext.toast(),
            currentRenderContext.mainCamera(),
            currentRenderContext.itemInHandRenderer(),
            currentRenderContext.presentationState()
        );
    }

    public ClientRenderContext activeRenderContext() {
        return this.clientContextManager.getOrCreateContext(this.renderContextId()).renderContext();
    }

    public void activatePresentationContext(Minecraft minecraft, int clientContextId) {
        this.ensureRenderStateForContext(minecraft, clientContextId);
        if (this.appliedPresentationContextId != null && this.appliedPresentationContextId == clientContextId) {
            return;
        }

        if (this.appliedPresentationContextId != null) {
            this.capturePresentationState(minecraft, this.appliedPresentationContextId);
        }

        this.applyPresentationState(minecraft, clientContextId);
    }

    public void restorePresentationContext(Minecraft minecraft, @Nullable Integer clientContextId) {
        int restoreContextId = clientContextId != null ? clientContextId : this.defaultPresentationContextId();
        if (!this.isPresentationContextAvailable(restoreContextId)) {
            restoreContextId = this.defaultPresentationContextId();
        }
        this.activatePresentationContext(minecraft, restoreContextId);
    }

    public void capturePresentationState(Minecraft minecraft, int clientContextId) {
        this.ensureRenderStateForContext(minecraft, clientContextId);
        ClientRenderContext renderContext = this.clientContextManager.getOrCreateContext(clientContextId).renderContext();
        SessionPresentationState presentationState = renderContext.presentationState();
        if (presentationState == null) {
            presentationState = new SessionPresentationState();
            renderContext.bindPresentationState(presentationState);
        }
        presentationState.captureFrom(renderContext.gui(), renderContext.gameRenderer(), renderContext.itemInHandRenderer(), renderContext.particleEngine());
    }

    public void applyPresentationState(Minecraft minecraft, int clientContextId) {
        this.ensureRenderStateForContext(minecraft, clientContextId);
        ClientRenderContext renderContext = this.clientContextManager.getOrCreateContext(clientContextId).renderContext();
        SessionPresentationState presentationState = renderContext.presentationState();
        if (presentationState != null) {
            presentationState.applyTo(renderContext.gui(), renderContext.gameRenderer(), renderContext.itemInHandRenderer(), renderContext.particleEngine());
        }
        this.appliedPresentationContextId = clientContextId;
    }

    @Nullable
    public Screen currentScreen() {
        int clientContextId = this.runtimeContextId();
        return this.screenForContext(clientContextId);
    }

    public void bindScreenToActiveContext(@Nullable Screen screen) {
        Minecraft minecraft = Minecraft.getInstance();
        int clientContextId = this.runtimeContextId();
        if (minecraft == null) {
            this.clientContextManager.getOrCreateContext(clientContextId).bindScreen(screen);
            return;
        }
        this.bindScreenFromVanillaForContext(minecraft, clientContextId, screen);
    }

    public void tagScreenOwner(@Nullable Screen screen) {
        int clientContextId = this.runtimeContextId();
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }
        ClientContextSession session = this.ensureSession(clientContextId, null);
        session.screenLifecycle().tagScreenOwner(screen);
    }

    public void ensureScreenReadyForContext(Minecraft minecraft, int clientContextId) {
        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        ClientContextSession session = this.sessionsByContextId[clientContextId];
        if (session != null) {
            session.screenLifecycle().ensureScreenReady(minecraft, this, context.screen());
        }
    }

    @Nullable
    public Screen screenForContext(int clientContextId) {
        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        ClientContextSession session = ClientContextManager.isValidClientContextId(clientContextId) ? this.sessionsByContextId[clientContextId] : null;
        return session != null ? session.screenLifecycle().currentScreen(context) : context.screen();
    }

    public void openScreenForContext(Minecraft minecraft, int clientContextId, @Nullable Screen screen) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }
        Screen previousScreen = this.screenForContext(clientContextId);
        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        ClientContextSession session = this.ensureSession(clientContextId, null);
        session.screenLifecycle().bindScreen(minecraft, this, context, screen);
        Screen currentScreen = session.screenLifecycle().currentScreen(context);
        this.syncMouseForControlledContext(minecraft);
        if (!sameScreen(previousScreen, currentScreen)) {
            LOGGER.debug("TSW runtime opened screen {} for context {}", describeScreen(currentScreen), clientContextId);
        }
    }

    public void bindScreenFromVanillaForContext(Minecraft minecraft, int clientContextId, @Nullable Screen screen) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }
        Screen previousScreen = this.screenForContext(clientContextId);
        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        ClientContextSession session = this.ensureSession(clientContextId, null);
        session.screenLifecycle().bindScreenFromVanilla(minecraft, this, context, screen);
        Screen currentScreen = session.screenLifecycle().currentScreen(context);
        this.syncMouseForControlledContext(minecraft);
        if (!sameScreen(previousScreen, currentScreen)) {
            LOGGER.debug("TSW runtime bound vanilla screen {} to context {}", describeScreen(currentScreen), clientContextId);
        }
    }

    public boolean openSplitPauseScreen(Minecraft minecraft, boolean pauseOnly) {
        if (!this.isSplitActive()) {
            return false;
        }

        if (pauseOnly) {
            return true;
        }

        int clientContextId = this.controlledContextId();
        if (!this.isContextControllable(clientContextId)) {
            return false;
        }

        if (clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            this.openScreenForContext(minecraft, clientContextId, new SplitPrimaryPauseScreen());
        } else {
            this.openScreenForContext(minecraft, clientContextId, new SplitSecondaryPauseScreen(clientContextId));
        }
        return true;
    }

    public boolean disconnectSecondaryContext(Minecraft minecraft, int clientContextId) {
        if (clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            return false;
        }
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return false;
        }

        ClientContextExecution.replaceContext(clientContextId, ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID);
        ClientContextSession session = this.sessionsByContextId[clientContextId];
        this.sessionsByContextId[clientContextId] = null;
        if (session == null) {
            return false;
        }

        if (this.appliedPresentationContextId != null && this.appliedPresentationContextId == clientContextId) {
            this.activatePresentationContext(minecraft, ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID);
        }

        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        session.screenLifecycle().clearScreen(context);
        session.disconnect(this);
        context.renderContext().clear();
        this.clearContextRuntimeState(clientContextId);

        if (this.controlledContextId() == clientContextId) {
            this.clientContextManager.setActiveClientContextId(ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID);
        }

        this.recompactLayoutAfterSecondaryRemoval();
        ClientContextFlags.VISIBLE_CONTEXT_COUNT = this.visibleContextCount();
        this.refreshLayoutSensitiveRenderState(minecraft);
        if (this.presentContextCount() > 1) {
            this.activatePresentationContext(minecraft, ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID);
        } else {
            this.activatePresentationContext(minecraft, this.controlledContextId());
        }
        this.syncMouseForControlledContext(minecraft);
        LOGGER.info("TSW runtime disconnected secondary context {}", clientContextId);
        return true;
    }

    public void bindLevelToActiveContext(@Nullable ClientLevel level) {
        int clientContextId = this.runtimeContextId();
        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        ClientLevel previousLevel = context.level();
        context.bindLevel(level);
        this.clearSharedTerrainState(clientContextId);
        if (clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            this.sharedTerrainBackend.reset();
            this.sharedTerrainCompileScheduler.reset();
            this.sharedTerrainCompileGeneration.incrementAndGet();
            this.clearPendingSharedTerrainPayloads();
            this.stagedChunkLoads.clear();
            this.stagedTerrainInvalidation.set(false);
            for (int index = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID + 1; index < ClientContextManager.MAX_CLIENT_CONTEXTS; index++) {
                this.clearSharedTerrainState(index);
            }
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            this.ensureRenderStateForContext(minecraft, clientContextId);
        }
        ClientRenderContext renderContext = context.renderContext();
        LevelRenderer levelRenderer = renderContext.levelRenderer();
        if (levelRenderer != null && !this.isSharedTerrainRenderer(clientContextId, levelRenderer)) {
            levelRenderer.setLevel(level);
            levelRenderer.allChanged();
            levelRenderer.needsUpdate();
        }
        if (renderContext.particleEngineState() != null) {
            renderContext.bindParticleEngineState(renderContext.particleEngineState().withLevel(level));
        }
        if (this.appliedPresentationContextId != null && this.appliedPresentationContextId == clientContextId) {
            if (minecraft != null) {
                this.applyPresentationState(minecraft, clientContextId);
            }
        }
        if (!sameLevel(previousLevel, level)) {
            LOGGER.debug("TSW runtime bound level {} to context {}", describeLevel(level), clientContextId);
        }
    }

    public void bindGameModeToActiveContext(@Nullable MultiPlayerGameMode gameMode) {
        int clientContextId = this.runtimeContextId();
        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        MultiPlayerGameMode previousGameMode = context.gameMode();
        context.bindGameMode(gameMode);
        if (previousGameMode != gameMode) {
            LOGGER.debug("TSW runtime bound game mode {} to context {}", gameMode != null ? gameMode.getClass().getSimpleName() : "null", clientContextId);
        }
    }

    public void bindPlayerToActiveContext(@Nullable LocalPlayer player) {
        int clientContextId = this.runtimeContextId();
        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        LocalPlayer previousPlayer = context.player();
        context.bindPlayer(player);
        if (!samePlayer(previousPlayer, player)) {
            LOGGER.debug("TSW runtime bound player {} to context {}", describePlayer(player), clientContextId);
        }
    }

    public void bindCameraEntityToActiveContext(@Nullable Entity cameraEntity) {
        int clientContextId = this.runtimeContextId();
        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        Entity previousCameraEntity = context.cameraEntity();
        context.bindCameraEntity(cameraEntity);
        if (!sameEntity(previousCameraEntity, cameraEntity)) {
            LOGGER.debug("TSW runtime bound camera {} to context {}", describeEntity(cameraEntity), clientContextId);
        }
    }

    public void bindCrosshairPickEntityToActiveContext(@Nullable Entity crosshairPickEntity) {
        int clientContextId = this.runtimeContextId();
        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        Entity previousCrosshairEntity = context.crosshairPickEntity();
        context.bindCrosshairPickEntity(crosshairPickEntity);
        if (!sameEntity(previousCrosshairEntity, crosshairPickEntity)) {
            LOGGER.debug("TSW runtime bound crosshair entity {} to context {}", describeEntity(crosshairPickEntity), clientContextId);
        }
    }

    public void bindHitResultToActiveContext(@Nullable HitResult hitResult) {
        int clientContextId = this.runtimeContextId();
        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        HitResult previousHitResult = context.hitResult();
        context.bindHitResult(hitResult);
        if (!sameHitResult(previousHitResult, hitResult)) {
            LOGGER.debug("TSW runtime bound hit result {} to context {}", describeHitResult(hitResult), clientContextId);
        }
    }

    public void clearActiveContextWorldBinding() {
        this.activeContext().clearWorldBinding();
        LOGGER.debug("TSW runtime cleared world binding for context {}", this.runtimeContextId());
    }

    public void logActiveContextDriftIfAny(Minecraft minecraft) {
        String drift = this.describeActiveContextDrift(minecraft);
        if (drift == null) {
            this.lastReportedDrift = null;
            return;
        }
        if (!drift.equals(this.lastReportedDrift)) {
            LOGGER.warn("TSW runtime drift detected on context {}: {}", this.clientContextManager.getActiveClientContextId(), drift);
            this.lastReportedDrift = drift;
        }
    }

    public void captureWorldMouseState(
        boolean mouseGrabbed,
        boolean windowActive,
        boolean ignoreFirstMove,
        double accumulatedDX,
        double accumulatedDY,
        @Nullable Entity cameraEntity,
        @Nullable LocalPlayer player,
        @Nullable Screen screen
    ) {
        this.lastWorldMouseGrabbed = mouseGrabbed;
        this.lastWorldMouseWindowActive = windowActive;
        this.lastWorldMouseIgnoreFirstMove = ignoreFirstMove;
        this.lastWorldAccumulatedDX = accumulatedDX;
        this.lastWorldAccumulatedDY = accumulatedDY;
        this.lastWorldMousePlayerRotation = describeRotation(player);
        this.lastWorldMouseCameraRotation = describeRotation(cameraEntity);
        this.lastWorldMouseScreen = describeScreen(screen);
    }

    public boolean lastWorldMouseGrabbed() {
        return this.lastWorldMouseGrabbed;
    }

    public double lastWorldAccumulatedDX() {
        return this.lastWorldAccumulatedDX;
    }

    public double lastWorldAccumulatedDY() {
        return this.lastWorldAccumulatedDY;
    }

    public boolean lastWorldMouseIgnoreFirstMove() {
        return this.lastWorldMouseIgnoreFirstMove;
    }

    public boolean lastWorldMouseWindowActive() {
        return this.lastWorldMouseWindowActive;
    }

    @Nullable
    public String lastWorldMousePlayerRotation() {
        return this.lastWorldMousePlayerRotation;
    }

    @Nullable
    public String lastWorldMouseCameraRotation() {
        return this.lastWorldMouseCameraRotation;
    }

    @Nullable
    public String lastWorldMouseScreen() {
        return this.lastWorldMouseScreen;
    }

    public void captureLastNonZeroWorldTurn(
        double accumulatedDX,
        double accumulatedDY,
        @Nullable String cameraRotationBefore,
        @Nullable Entity cameraEntityAfter,
        @Nullable String playerRotationBefore,
        @Nullable LocalPlayer playerAfter
    ) {
        this.lastNonZeroWorldAccumulatedDX = accumulatedDX;
        this.lastNonZeroWorldAccumulatedDY = accumulatedDY;
        this.lastNonZeroWorldMousePlayerRotationBefore = playerRotationBefore;
        this.lastNonZeroWorldMousePlayerRotationAfter = describeRotation(playerAfter);
        this.lastNonZeroWorldMouseCameraRotationBefore = cameraRotationBefore;
        this.lastNonZeroWorldMouseCameraRotationAfter = describeRotation(cameraEntityAfter);
    }

    public double lastNonZeroWorldAccumulatedDX() {
        return this.lastNonZeroWorldAccumulatedDX;
    }

    public double lastNonZeroWorldAccumulatedDY() {
        return this.lastNonZeroWorldAccumulatedDY;
    }

    @Nullable
    public String lastNonZeroWorldMousePlayerRotationBefore() {
        return this.lastNonZeroWorldMousePlayerRotationBefore;
    }

    @Nullable
    public String lastNonZeroWorldMousePlayerRotationAfter() {
        return this.lastNonZeroWorldMousePlayerRotationAfter;
    }

    @Nullable
    public String lastNonZeroWorldMouseCameraRotationBefore() {
        return this.lastNonZeroWorldMouseCameraRotationBefore;
    }

    @Nullable
    public String lastNonZeroWorldMouseCameraRotationAfter() {
        return this.lastNonZeroWorldMouseCameraRotationAfter;
    }

    @Nullable
    public String describeActiveContextDrift(Minecraft minecraft) {
        ClientContext activeContext = this.activeContext();
        List<String> drift = new ArrayList<>();
        addUnexpectedRawState(drift, "raw_player", minecraft.player, describePlayer(minecraft.player));
        addUnexpectedRawState(drift, "raw_level", minecraft.level, describeLevel(minecraft.level));
        addUnexpectedRawState(drift, "raw_gameMode", minecraft.gameMode, describeObject(minecraft.gameMode));
        addUnexpectedRawState(drift, "raw_camera", minecraft.cameraEntity, describeEntity(minecraft.cameraEntity));
        addUnexpectedRawState(drift, "raw_screen", minecraft.screen, describeScreen(minecraft.screen));
        addUnexpectedRawState(drift, "raw_crosshairEntity", minecraft.crosshairPickEntity, describeEntity(minecraft.crosshairPickEntity));
        addUnexpectedRawState(drift, "raw_hitResult", minecraft.hitResult, describeHitResult(minecraft.hitResult));
        addUnexpectedRawState(drift, "raw_gui", minecraft.gui, describeObject(minecraft.gui));
        addUnexpectedRawState(drift, "raw_gameRenderer", minecraft.gameRenderer, describeObject(minecraft.gameRenderer));
        addUnexpectedRawState(drift, "raw_levelRenderer", minecraft.levelRenderer, describeObject(minecraft.levelRenderer));
        addUnexpectedRawState(drift, "raw_particleEngine", minecraft.particleEngine, describeObject(minecraft.particleEngine));
        if (activeContext.player() == null && this.currentScreen() == null) {
            addUnexpectedRawState(drift, "raw_screen_without_context", minecraft.screen, describeScreen(minecraft.screen));
        }
        return drift.isEmpty() ? null : String.join(" | ", drift);
    }

    private static void addDrift(List<String> drift, String label, @Nullable Object runtimeValue, @Nullable Object vanillaValue, String runtimeDescription, String vanillaDescription) {
        if (runtimeValue != vanillaValue) {
            drift.add(label + "=" + runtimeDescription + " != " + vanillaDescription);
        }
    }

    private static void addUnexpectedRawState(List<String> drift, String label, @Nullable Object rawValue, String rawDescription) {
        if (rawValue != null) {
            drift.add(label + "=" + rawDescription);
        }
    }

    private void bindRenderStateToContext(
        int clientContextId,
        @Nullable Gui gui,
        @Nullable GameRenderer gameRenderer,
        @Nullable LevelRenderer levelRenderer,
        @Nullable ParticleEngine particleEngine,
        @Nullable ToastComponent toast,
        @Nullable Camera mainCamera,
        @Nullable ItemInHandRenderer itemInHandRenderer,
        @Nullable SessionPresentationState presentationState
    ) {
        ClientRenderContext renderContext = this.clientContextManager.getOrCreateContext(clientContextId).renderContext();
        boolean changed = renderContext.gui() != gui
            || renderContext.gameRenderer() != gameRenderer
            || renderContext.levelRenderer() != levelRenderer
            || renderContext.particleEngine() != particleEngine
            || renderContext.toast() != toast
            || renderContext.mainCamera() != mainCamera
            || renderContext.itemInHandRenderer() != itemInHandRenderer
            || renderContext.presentationState() != presentationState;
        this.bindGpuTrafficSlot(clientContextId, levelRenderer);
        renderContext.bind(gui, gameRenderer, levelRenderer, particleEngine, toast, mainCamera, itemInHandRenderer, presentationState);
        if (changed) {
            LOGGER.debug(
                "TSW runtime bound render state gui={}, gameRenderer={}, levelRenderer={}, particleEngine={}, toast={}, camera={}, itemInHandRenderer={}, presentationState={} to context {}",
                describeObject(gui),
                describeObject(gameRenderer),
                describeObject(levelRenderer),
                describeObject(particleEngine),
                describeObject(toast),
                describeObject(mainCamera),
                describeObject(itemInHandRenderer),
                describeObject(presentationState),
                clientContextId
            );
        }
    }

    private void bindGpuTrafficSlot(int clientContextId, @Nullable LevelRenderer levelRenderer) {
        if (clientContextId != ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID && this.isPrimaryTerrainRenderer(levelRenderer)) {
            return;
        }
        if (levelRenderer instanceof GpuTrafficSlotOwner slotOwner) {
            slotOwner.tsw$setGpuTrafficSlotId(clientContextId);
        }
    }

    List<ClientContextSession> sessionsSnapshot() {
        List<ClientContextSession> sessions = new ArrayList<>();
        for (int clientContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID; clientContextId < ClientContextManager.MAX_CLIENT_CONTEXTS; clientContextId++) {
            ClientContextSession session = this.sessionsByContextId[clientContextId];
            if (session != null) {
                sessions.add(session);
            }
        }
        return sessions;
    }

    void ensureRenderStateForContext(Minecraft minecraft, int clientContextId) {
        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        ClientRenderContext primaryRenderContext = this.primaryContext().renderContext();
        ClientRenderContext renderContext = context.renderContext();
        Gui gui = renderContext.gui();
        GameRenderer gameRenderer = renderContext.gameRenderer();
        LevelRenderer levelRenderer = renderContext.levelRenderer();
        ParticleEngine particleEngine = renderContext.particleEngine();
        ToastComponent toast = renderContext.toast();
        Camera mainCamera = renderContext.mainCamera();
        ItemInHandRenderer itemInHandRenderer = renderContext.itemInHandRenderer();
        SessionPresentationState presentationState = renderContext.presentationState();
        boolean createdLevelRenderer = false;
        boolean primaryContext = clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
        LevelRenderer primaryLevelRenderer = primaryRenderContext.levelRenderer();
        boolean sharePrimaryTerrainRenderer = SHARED_TERRAIN_PIPELINE_ENABLED && !primaryContext && primaryLevelRenderer != null;

        if (gui == null || (!primaryContext && isBorrowed(gui, primaryRenderContext.gui()))) {
            gui = new Gui(minecraft);
        }
        if (toast == null || (!primaryContext && isBorrowed(toast, primaryRenderContext.toast()))) {
            toast = new ToastComponent(minecraft);
        }
        if (mainCamera == null || (!primaryContext && isBorrowed(mainCamera, primaryRenderContext.mainCamera()))) {
            mainCamera = new Camera();
        }

        boolean needsIndependentRenderStack = !primaryContext && (
            gameRenderer == null
                || (!sharePrimaryTerrainRenderer && levelRenderer == null)
                || itemInHandRenderer == null
                || isBorrowed(gameRenderer, primaryRenderContext.gameRenderer())
                || isBorrowed(itemInHandRenderer, primaryRenderContext.itemInHandRenderer())
        );

        if (needsIndependentRenderStack) {
            RenderBuffers renderBuffers = new RenderBuffers(Math.max(1, Runtime.getRuntime().availableProcessors()));
            itemInHandRenderer = new ItemInHandRenderer(minecraft, minecraft.getEntityRenderDispatcher(), minecraft.getItemRenderer());
            gameRenderer = this.createIndependentGameRenderer(minecraft, itemInHandRenderer, renderBuffers);
            if (sharePrimaryTerrainRenderer) {
                levelRenderer = primaryLevelRenderer;
            } else {
                levelRenderer = this.createIndependentLevelRenderer(minecraft, renderBuffers, context.level());
                createdLevelRenderer = true;
            }
        } else if (sharePrimaryTerrainRenderer) {
            levelRenderer = primaryLevelRenderer;
        } else if (primaryContext && levelRenderer == null) {
            throw new IllegalStateException("TSW primary render context lost its LevelRenderer");
        }

        if (particleEngine == null || (!primaryContext && isBorrowed(particleEngine, primaryRenderContext.particleEngine()))) {
            particleEngine = context.level() != null ? this.createIndependentParticleEngine(minecraft, context.level()) : null;
        }
        if (presentationState == null) {
            presentationState = clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID
                ? SessionPresentationState.capture(gui, gameRenderer, itemInHandRenderer, particleEngine)
                : SessionPresentationState.createSecondaryBaseline(gui, gameRenderer, itemInHandRenderer, particleEngine, context.level());
        } else {
            if (presentationState.guiState() == null && gui != null) {
                presentationState.bindGuiState(GuiState.capture(gui));
            }
            if (presentationState.gameRendererState() == null && gameRenderer != null) {
                presentationState.bindGameRendererState(
                    clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID
                        ? GameRendererState.capture(gameRenderer)
                        : GameRendererState.createSecondaryBaseline(gameRenderer)
                );
            }
            if (presentationState.itemInHandRendererState() == null && itemInHandRenderer != null) {
                presentationState.bindItemInHandRendererState(ItemInHandRendererState.capture(itemInHandRenderer));
            }
            if (presentationState.particleEngineState() == null && particleEngine != null) {
                presentationState.bindParticleEngineState(
                    clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID
                        ? ParticleEngineState.capture(particleEngine)
                        : ParticleEngineState.createEmptyLike(particleEngine, context.level())
                );
            }
        }

        if (createdLevelRenderer) {
            levelRenderer.setLevel(context.level());
        }
        if (presentationState != null && presentationState.particleEngineState() != null) {
            presentationState.bindParticleEngineState(presentationState.particleEngineState().withLevel(context.level()));
        }
        this.bindRenderStateToContext(
            clientContextId,
            gui,
            gameRenderer,
            levelRenderer,
            particleEngine,
            toast,
            mainCamera,
            itemInHandRenderer,
            presentationState
        );
        this.assertNoBorrowedRenderState(clientContextId, primaryRenderContext, context.renderContext());
    }

    void clearContextRuntimeState(int clientContextId) {
        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        context.clearWorldBinding();
        this.clearSharedTerrainState(clientContextId);
        if (clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            this.sharedTerrainBackend.reset();
            this.sharedTerrainCompileScheduler.reset();
            this.stagedChunkLoads.clear();
            this.stagedTerrainInvalidation.set(false);
        }
        ClientContextSession session = this.sessionsByContextId[clientContextId];
        if (session != null) {
            session.screenLifecycle().clearScreen(context);
        } else {
            context.bindScreen(null);
        }
        ClientRenderContext renderContext = context.renderContext();
        LevelRenderer levelRenderer = renderContext.levelRenderer();
        if (levelRenderer != null && !this.isSharedTerrainRenderer(clientContextId, levelRenderer)) {
            levelRenderer.setLevel(null);
            levelRenderer.allChanged();
            levelRenderer.needsUpdate();
        }
        SessionPresentationState presentationState = renderContext.presentationState();
        if (presentationState != null && presentationState.particleEngineState() != null) {
            presentationState.bindParticleEngineState(presentationState.particleEngineState().withLevel(null));
        }
        if (this.appliedPresentationContextId != null && this.appliedPresentationContextId == clientContextId) {
            this.appliedPresentationContextId = null;
        }
    }

    private GameRenderer createIndependentGameRenderer(Minecraft minecraft, ItemInHandRenderer itemInHandRenderer, RenderBuffers renderBuffers) {
        GameRenderer gameRenderer = new GameRenderer(minecraft, itemInHandRenderer, minecraft.getResourceManager(), renderBuffers);
        PreparableReloadListener reloadListener = gameRenderer.createReloadListener();
        reloadListener.reload(
            directPreparationBarrier(),
            minecraft.getResourceManager(),
            InactiveProfiler.INSTANCE,
            InactiveProfiler.INSTANCE,
            DIRECT_EXECUTOR,
            DIRECT_EXECUTOR
        ).join();
        gameRenderer.preloadUiShader(minecraft.getVanillaPackResources().asProvider());
        return gameRenderer;
    }

    private LevelRenderer createIndependentLevelRenderer(Minecraft minecraft, RenderBuffers renderBuffers, @Nullable ClientLevel level) {
        LevelRenderer levelRenderer = new LevelRenderer(minecraft, minecraft.getEntityRenderDispatcher(), minecraft.getBlockEntityRenderDispatcher(), renderBuffers);
        levelRenderer.onResourceManagerReload(minecraft.getResourceManager());
        levelRenderer.resize(this.currentMainTargetWidth(minecraft), this.currentMainTargetHeight(minecraft));
        levelRenderer.setLevel(level);
        return levelRenderer;
    }

    @Nullable
    private ParticleEngine createIndependentParticleEngine(Minecraft minecraft, @Nullable ClientLevel level) {
        if (level == null) {
            return null;
        }

        ParticleEngine particleEngine = new ParticleEngine(level, minecraft.getTextureManager());
        net.neoforged.neoforge.client.ClientHooks.onRegisterParticleProviders(particleEngine);
        particleEngine.reload(
            directPreparationBarrier(),
            minecraft.getResourceManager(),
            InactiveProfiler.INSTANCE,
            InactiveProfiler.INSTANCE,
            DIRECT_EXECUTOR,
            DIRECT_EXECUTOR
        ).join();
        return particleEngine;
    }

    private void assertNoBorrowedRenderState(int clientContextId, ClientRenderContext primaryRenderContext, ClientRenderContext renderContext) {
        if (clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            return;
        }

        assertNotBorrowed(clientContextId, "Gui", renderContext.gui(), primaryRenderContext.gui());
        assertNotBorrowed(clientContextId, "GameRenderer", renderContext.gameRenderer(), primaryRenderContext.gameRenderer());
        if (!this.isSharedTerrainRenderer(clientContextId, renderContext.levelRenderer())) {
            assertNotBorrowed(clientContextId, "LevelRenderer", renderContext.levelRenderer(), primaryRenderContext.levelRenderer());
        }
        assertNotBorrowed(clientContextId, "ParticleEngine", renderContext.particleEngine(), primaryRenderContext.particleEngine());
        assertNotBorrowed(clientContextId, "ToastComponent", renderContext.toast(), primaryRenderContext.toast());
        assertNotBorrowed(clientContextId, "Camera", renderContext.mainCamera(), primaryRenderContext.mainCamera());
        assertNotBorrowed(clientContextId, "ItemInHandRenderer", renderContext.itemInHandRenderer(), primaryRenderContext.itemInHandRenderer());
    }

    public boolean isSharedTerrainRenderer(int clientContextId, @Nullable LevelRenderer levelRenderer) {
        return SHARED_TERRAIN_PIPELINE_ENABLED
            && clientContextId != ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID
            && this.isPrimaryTerrainRenderer(levelRenderer);
    }

    public void prepareTerrainRendererForContext(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }

        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        LevelRenderer levelRenderer = context.renderContext().levelRenderer();
        if (levelRenderer == null) {
            return;
        }

        if (!SHARED_TERRAIN_PIPELINE_ENABLED) {
            if (((LevelRendererLevelAccessor)levelRenderer).tsw$getLevelReference() != context.level()) {
                levelRenderer.setLevel(context.level());
            }
            return;
        }

        if (clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID || this.isSharedTerrainRenderer(clientContextId, levelRenderer)) {
            ((LevelRendererLevelAccessor)levelRenderer).tsw$setLevelReference(context.level());
            boolean recreatedViewArea = this.applySharedTerrainState(clientContextId, levelRenderer);
            this.repositionSharedTerrainForContext(context, levelRenderer);
            if (recreatedViewArea) {
                this.rehydrateTerrainFrontend(levelRenderer, this.sharedTerrainState(clientContextId));
            }
        }
    }

    public void captureTerrainRendererForContext(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }

        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        LevelRenderer levelRenderer = context.renderContext().levelRenderer();
        if (levelRenderer == null) {
            return;
        }

        if (!SHARED_TERRAIN_PIPELINE_ENABLED) {
            return;
        }

        if (clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID || this.isSharedTerrainRenderer(clientContextId, levelRenderer)) {
            this.captureSharedTerrainState(clientContextId, levelRenderer);
        }
    }

    public void restorePrimaryTerrainRendererLevel() {
        this.prepareTerrainRendererForContext(ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID);
    }

    public SharedTerrainBackend sharedTerrainBackend() {
        return this.sharedTerrainBackend;
    }

    public void publishSharedTerrainFrameState() {
        if (!SHARED_TERRAIN_PIPELINE_ENABLED) {
            return;
        }

        this.enqueuePendingSharedTerrainUploads();
        GpuTrafficController.drainSharedTerrainUploads();

        boolean invalidateViews = this.stagedTerrainInvalidation.getAndSet(false);
        if (invalidateViews) {
            this.invalidateAllTerrainViews();
        }

        ChunkPos chunkPos;
        while ((chunkPos = this.stagedChunkLoads.poll()) != null) {
            for (int clientContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID; clientContextId < ClientContextManager.MAX_CLIENT_CONTEXTS; clientContextId++) {
                TerrainSlotState state = this.terrainStateByContextId[clientContextId];
                if (state != null && state.hasAttachedTerrainFrontend()) {
                    state.sectionOcclusionGraph.onChunkLoaded(chunkPos);
                }
            }
        }

        for (SharedTerrainBackend.StagedCompiledSection stagedCompiledSection : this.sharedTerrainBackend.publishStagedCompiles()) {
            this.sharedTerrainCompileScheduler.markCompiled(stagedCompiledSection.sectionKey(), stagedCompiledSection.revision());
            SharedTerrainSection sharedSection = this.sharedTerrainBackend.find(stagedCompiledSection.sectionKey());
            for (int clientContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID; clientContextId < ClientContextManager.MAX_CLIENT_CONTEXTS; clientContextId++) {
                TerrainSlotState state = this.terrainStateByContextId[clientContextId];
                if (state == null || sharedSection == null) {
                    continue;
                }

                SectionRenderDispatcher.RenderSection renderSection = this.renderSectionForKey(state.viewArea(), stagedCompiledSection.sectionKey());
                if (renderSection != null) {
                    renderSection.compiled.set(sharedSection.compiledSection());
                    state.sectionOcclusionGraph.onSectionCompiled(renderSection);
                }
            }
        }
    }

    public boolean shouldUseSharedTerrainCompileScheduler(@Nullable LevelRenderer levelRenderer) {
        return SHARED_TERRAIN_PIPELINE_ENABLED && this.isPrimaryTerrainRenderer(levelRenderer);
    }

    public void ensureSharedTerrainVisibleSections(LevelRenderer levelRenderer, int clientContextId) {
        if (!SHARED_TERRAIN_PIPELINE_ENABLED
            || !this.isPrimaryTerrainRenderer(levelRenderer)
            || !ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }

        LevelRendererTerrainStateAccessor accessor = (LevelRendererTerrainStateAccessor)levelRenderer;
        ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections = accessor.tsw$getVisibleSections();
        TerrainSlotState state = this.terrainStateByContextId[clientContextId];
        if (state == null) {
            return;
        }

        if (!visibleSections.isEmpty()) {
            return;
        }
        this.populateVisibleSectionsFallback(state, visibleSections);
    }

    public void prepareSharedTerrainPrepass(LevelRenderer levelRenderer, int clientContextId, @Nullable Camera camera) {
        if (!SHARED_TERRAIN_PIPELINE_ENABLED
            || !this.isPrimaryTerrainRenderer(levelRenderer)
            || !ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }

        TerrainSlotState state = this.sharedTerrainState(clientContextId);
        LevelRendererTerrainStateAccessor accessor = (LevelRendererTerrainStateAccessor)levelRenderer;
        ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections = accessor.tsw$getVisibleSections();
        if (visibleSections.isEmpty()) {
            this.populateVisibleSectionsFallback(state, visibleSections);
        } else {
            state.visibleSections.clear();
            state.visibleSections.addAll(visibleSections);
        }

        this.prepareSharedTerrainCompileCandidates(state);
        SectionRenderDispatcher dispatcher = accessor.tsw$getSectionRenderDispatcher();
        if (camera != null && dispatcher != null) {
            this.prepareSharedTerrainTranslucentResorts(state, accessor, dispatcher, camera);
        }
    }

    public void compileSharedTerrainSections(LevelRenderer levelRenderer) {
        if (!SHARED_TERRAIN_PIPELINE_ENABLED || !this.isPrimaryTerrainRenderer(levelRenderer)) {
            return;
        }

        int clientContextId = ClientContextExecution.currentContextId() != null
            ? ClientContextExecution.currentContextId()
            : ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
        TerrainSlotState state = this.sharedTerrainState(clientContextId);
        LevelRendererTerrainStateAccessor accessor = (LevelRendererTerrainStateAccessor)levelRenderer;
        SectionRenderDispatcher dispatcher = accessor.tsw$getSectionRenderDispatcher();
        if (state.preparedCompileCandidates.isEmpty()) {
            this.prepareSharedTerrainPrepass(levelRenderer, clientContextId, null);
        }

        List<TerrainSlotState.SharedTerrainCompileCandidate> candidates = new ArrayList<>(state.preparedCompileCandidates);
        state.clearPreparedTerrainPrepass();
        if (dispatcher == null || candidates.isEmpty()) {
            return;
        }

        RenderRegionCache renderRegionCache = new RenderRegionCache();
        SectionRenderDispatcherCompileAccessor dispatcherAccessor = (SectionRenderDispatcherCompileAccessor)dispatcher;
        SectionBufferBuilderPool bufferPool = dispatcherAccessor.tsw$getBufferPool();
        SectionCompiler sectionCompiler = dispatcherAccessor.tsw$getSectionCompiler();
        Executor executor = dispatcherAccessor.tsw$getExecutor();
        ClientLevel level = ((SectionRenderDispatcherStateAccessor)dispatcher).tsw$getLevel();
        long generation = this.sharedTerrainCompileGeneration.get();
        int budget = this.sharedTerrainCompileBudget();
        int compiledCount = 0;
        for (TerrainSlotState.SharedTerrainCompileCandidate candidate : candidates) {
            if (compiledCount >= budget) {
                break;
            }
            if (!this.sharedTerrainCompileScheduler.beginCompile(candidate.sectionKey(), candidate.dirtyRevision())) {
                continue;
            }

            if (level == null || !candidate.renderSection().hasAllNeighbors()) {
                this.sharedTerrainCompileScheduler.abortCompile(candidate.sectionKey(), candidate.dirtyRevision());
                continue;
            }

            var additionalRenderers = net.neoforged.neoforge.client.ClientHooks.gatherAdditionalRenderers(candidate.origin(), level);
            RenderChunkRegion region = renderRegionCache.createRegion(level, SectionPos.of(candidate.origin()), additionalRenderers.isEmpty());
            if (region == null) {
                SharedTerrainBackend.PendingUploadPayload displacedPayload = this.sharedTerrainBackend.stagePendingUploadPayload(
                    SharedTerrainBackend.PendingUploadPayload.empty(generation, dispatcher, bufferPool, candidate.sectionKey(), candidate.dirtyRevision())
                );
                if (displacedPayload != null) {
                    this.cleanupSharedTerrainCompilePayload(displacedPayload, false);
                }
                compiledCount++;
                continue;
            }

            SectionBufferBuilderPack bufferPack = bufferPool.acquire();
            if (bufferPack == null) {
                this.sharedTerrainCompileScheduler.abortCompile(candidate.sectionKey(), candidate.dirtyRevision());
                break;
            }

            this.scheduleSharedTerrainCompile(
                generation,
                dispatcher,
                bufferPool,
                sectionCompiler,
                executor,
                candidate,
                region,
                additionalRenderers,
                bufferPack
            );
            compiledCount++;
        }
    }

    private void prepareSharedTerrainCompileCandidates(TerrainSlotState state) {
        state.clearPreparedTerrainPrepass();
        for (SectionRenderDispatcher.RenderSection renderSection : state.visibleSections) {
            if (!renderSection.isDirty()) {
                continue;
            }

            TerrainSlotState.SharedTerrainCompileCandidate candidate = this.createSharedTerrainCompileCandidate(renderSection);
            if (candidate != null) {
                state.preparedCompileCandidates.add(candidate);
            }
        }

        state.preparedCompileCandidates.sort(
            Comparator.comparing(TerrainSlotState.SharedTerrainCompileCandidate::prioritize).reversed()
                .thenComparingDouble(TerrainSlotState.SharedTerrainCompileCandidate::nearestDistanceSqr)
        );
    }

    private void prepareSharedTerrainTranslucentResorts(
        TerrainSlotState state,
        LevelRendererTerrainStateAccessor accessor,
        SectionRenderDispatcher dispatcher,
        Camera camera
    ) {
        double camX = camera.getPosition().x;
        double camY = camera.getPosition().y;
        double camZ = camera.getPosition().z;
        double dx = camX - state.xTransparentOld;
        double dy = camY - state.yTransparentOld;
        double dz = camZ - state.zTransparentOld;
        if (dx * dx + dy * dy + dz * dz <= 1.0) {
            return;
        }

        int sectionX = SectionPos.posToSectionCoord(camX);
        int sectionY = SectionPos.posToSectionCoord(camY);
        int sectionZ = SectionPos.posToSectionCoord(camZ);
        boolean changedSection = sectionX != SectionPos.posToSectionCoord(state.xTransparentOld)
            || sectionY != SectionPos.posToSectionCoord(state.yTransparentOld)
            || sectionZ != SectionPos.posToSectionCoord(state.zTransparentOld);
        state.xTransparentOld = camX;
        state.yTransparentOld = camY;
        state.zTransparentOld = camZ;
        accessor.tsw$setXTransparentOld(camX);
        accessor.tsw$setYTransparentOld(camY);
        accessor.tsw$setZTransparentOld(camZ);

        int resorted = 0;
        for (SectionRenderDispatcher.RenderSection renderSection : state.visibleSections) {
            if (resorted >= 15) {
                break;
            }
            if ((changedSection || renderSection.isAxisAlignedWith(sectionX, sectionY, sectionZ))
                && renderSection.resortTransparency(RenderType.translucent(), dispatcher)) {
                resorted++;
            }
        }
    }

    private void scheduleSharedTerrainCompile(
        long generation,
        SectionRenderDispatcher dispatcher,
        SectionBufferBuilderPool bufferPool,
        SectionCompiler sectionCompiler,
        Executor executor,
        TerrainSlotState.SharedTerrainCompileCandidate candidate,
        RenderChunkRegion region,
        List<net.neoforged.neoforge.client.event.AddSectionGeometryEvent.AdditionalSectionRenderer> additionalRenderers,
        SectionBufferBuilderPack bufferPack
    ) {
        CompletableFuture.supplyAsync(
                () -> this.compileSharedTerrainPayload(
                    generation,
                    dispatcher,
                    bufferPool,
                    sectionCompiler,
                    candidate,
                    region,
                    additionalRenderers,
                    bufferPack
                ),
                executor
            )
            .whenComplete((payload, throwable) -> {
                if (throwable != null) {
                    this.sharedTerrainCompileScheduler.abortCompile(candidate.sectionKey(), candidate.dirtyRevision());
                    bufferPack.discardAll();
                    bufferPool.release(bufferPack);
                    Minecraft.getInstance().delayCrash(CrashReport.forThrowable(throwable, "Compiling shared terrain section"));
                    return;
                }

                if (payload == null) {
                    this.sharedTerrainCompileScheduler.abortCompile(candidate.sectionKey(), candidate.dirtyRevision());
                    bufferPack.discardAll();
                    bufferPool.release(bufferPack);
                    return;
                }

                SharedTerrainBackend.PendingUploadPayload displacedPayload = this.sharedTerrainBackend.stagePendingUploadPayload(payload);
                if (displacedPayload != null) {
                    this.cleanupSharedTerrainCompilePayload(displacedPayload, false);
                }
            });
    }

    @Nullable
    private SharedTerrainBackend.PendingUploadPayload compileSharedTerrainPayload(
        long generation,
        SectionRenderDispatcher dispatcher,
        SectionBufferBuilderPool bufferPool,
        SectionCompiler sectionCompiler,
        TerrainSlotState.SharedTerrainCompileCandidate candidate,
        RenderChunkRegion region,
        List<net.neoforged.neoforge.client.event.AddSectionGeometryEvent.AdditionalSectionRenderer> additionalRenderers,
        SectionBufferBuilderPack bufferPack
    ) {
        if (generation != this.sharedTerrainCompileGeneration.get()
            || !this.sharedTerrainCompileScheduler.isPending(candidate.sectionKey(), candidate.dirtyRevision())) {
            return null;
        }

        SectionCompiler.Results results = sectionCompiler.compile(
            SectionPos.of(candidate.origin()),
            region,
            this.createSharedTerrainVertexSorting(dispatcher, candidate.origin()),
            bufferPack,
            additionalRenderers
        );
        SectionRenderDispatcher.CompiledSection compiledSection = this.createSharedCompiledSection(results);
        return new SharedTerrainBackend.PendingUploadPayload(
            generation,
            dispatcher,
            bufferPool,
            candidate.sectionKey(),
            candidate.dirtyRevision(),
            compiledSection,
            results,
            bufferPack
        );
    }

    private void enqueuePendingSharedTerrainUploads() {
        long generation = this.sharedTerrainCompileGeneration.get();
        for (SharedTerrainBackend.PendingUploadPayload payload : this.sharedTerrainBackend.drainPendingUploadPayloads()) {
            if (payload.generation() != generation || !this.sharedTerrainCompileScheduler.shouldAcceptPayload(payload.sectionKey(), payload.dirtyRevision())) {
                this.sharedTerrainCompileScheduler.abortCompile(payload.sectionKey(), payload.dirtyRevision());
                this.cleanupSharedTerrainCompilePayload(payload, false);
                continue;
            }

            this.enqueueSharedTerrainUploads(payload);
        }
    }

    private void enqueueSharedTerrainUploads(SharedTerrainBackend.PendingUploadPayload payload) {
        SharedTerrainSection sharedSection = this.sharedTerrainBackend.find(payload.sectionKey());
        if (sharedSection == null) {
            this.sharedTerrainCompileScheduler.abortCompile(payload.sectionKey(), payload.dirtyRevision());
            this.cleanupSharedTerrainCompilePayload(payload, false);
            return;
        }

        List<CompletableFuture<Void>> uploads = new ArrayList<>(payload.results().renderedLayers.size());
        payload.results().renderedLayers.forEach((renderType, meshData) -> {
            com.mojang.blaze3d.vertex.VertexBuffer vertexBuffer = sharedSection.buffer(renderType);
            uploads.add(
                GpuTrafficController.enqueueSharedTerrainUpload(
                    net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficStage.SECTION_UPLOAD,
                    payload.dispatcher(),
                    () -> {
                        if (vertexBuffer.isInvalid()) {
                            meshData.close();
                            return;
                        }

                        vertexBuffer.bind();
                        vertexBuffer.upload(meshData);
                        com.mojang.blaze3d.vertex.VertexBuffer.unbind();
                    },
                    () -> this.isSharedTerrainUploadCurrent(payload),
                    meshData::close
                )
            );
        });

        CompletableFuture<Void> uploadFuture = uploads.isEmpty()
            ? CompletableFuture.completedFuture(null)
            : CompletableFuture.allOf(uploads.toArray(CompletableFuture[]::new));
        uploadFuture.whenComplete((ignored, throwable) -> {
            if (throwable != null) {
                this.sharedTerrainCompileScheduler.abortCompile(payload.sectionKey(), payload.dirtyRevision());
                this.cleanupSharedTerrainCompilePayload(payload, false);
                Minecraft.getInstance().delayCrash(CrashReport.forThrowable(throwable, "Uploading shared terrain section"));
                return;
            }

            if (!this.isSharedTerrainUploadCurrent(payload)) {
                this.sharedTerrainCompileScheduler.abortCompile(payload.sectionKey(), payload.dirtyRevision());
                this.cleanupSharedTerrainCompilePayload(payload, false);
                return;
            }

            LevelRenderer primaryLevelRenderer = ((SectionRenderDispatcherStateAccessor)payload.dispatcher()).tsw$getRenderer();
            SectionRenderDispatcher.RenderSection renderSection = primaryLevelRenderer != null
                ? this.renderSectionForKey(((LevelRendererTerrainStateAccessor)primaryLevelRenderer).tsw$getViewArea(), payload.sectionKey())
                : null;
            if (renderSection != null) {
                ((RenderSectionCompileInvoker)renderSection).tsw$invokeUpdateGlobalBlockEntities(payload.results().globalBlockEntities);
            }

            this.sharedTerrainBackend.stageCompiled(payload.sectionKey(), payload.dirtyRevision(), payload.compiledSection());
            this.cleanupSharedTerrainCompilePayload(payload, true);
        });
    }

    private boolean isSharedTerrainUploadCurrent(SharedTerrainBackend.PendingUploadPayload payload) {
        if (payload.generation() != this.sharedTerrainCompileGeneration.get()) {
            return false;
        }

        SharedTerrainSection sharedSection = this.sharedTerrainBackend.find(payload.sectionKey());
        return sharedSection != null
            && sharedSection.dirtyRevision() == payload.dirtyRevision()
            && this.sharedTerrainCompileScheduler.shouldAcceptPayload(payload.sectionKey(), payload.dirtyRevision());
    }

    private void cleanupSharedTerrainCompilePayload(SharedTerrainBackend.PendingUploadPayload payload, boolean uploaded) {
        payload.results().release();
        if (payload.bufferPack() == null) {
            return;
        }

        if (uploaded) {
            payload.bufferPack().clearAll();
        } else {
            payload.bufferPack().discardAll();
        }
        payload.bufferPool().release(payload.bufferPack());
    }

    private void clearPendingSharedTerrainPayloads() {
        this.sharedTerrainBackend.discardPendingUploadPayloads(payload -> this.cleanupSharedTerrainCompilePayload(payload, false));
    }

    private SectionRenderDispatcher.CompiledSection createSharedCompiledSection(SectionCompiler.Results results) {
        SectionRenderDispatcher.CompiledSection compiledSection = new SectionRenderDispatcher.CompiledSection();
        CompiledSectionStateAccessor accessor = (CompiledSectionStateAccessor)(Object)compiledSection;
        accessor.tsw$setVisibilitySet(results.visibilitySet);
        accessor.tsw$getRenderableBlockEntities().addAll(results.blockEntities);
        accessor.tsw$getHasBlocks().addAll(results.renderedLayers.keySet());
        accessor.tsw$setTransparencyState(results.transparencyState);
        return compiledSection;
    }

    private VertexSorting createSharedTerrainVertexSorting(SectionRenderDispatcher dispatcher, BlockPos origin) {
        return VertexSorting.byDistance(
            (float)(dispatcher.getCameraPosition().x - (double)origin.getX()),
            (float)(dispatcher.getCameraPosition().y - (double)origin.getY()),
            (float)(dispatcher.getCameraPosition().z - (double)origin.getZ())
        );
    }

    @Nullable
    private TerrainSlotState.SharedTerrainCompileCandidate createSharedTerrainCompileCandidate(
        SectionRenderDispatcher.RenderSection renderSection
    ) {
        long sectionKey = sectionKey(renderSection.getOrigin());
        SharedTerrainSection sharedSection = this.sharedTerrainBackend.section(sectionKey);
        if (sharedSection.dirtyRevision() == 0L && sharedSection.compiledData() == null) {
            sharedSection = this.sharedTerrainBackend.markDirty(sectionKey, renderSection.isDirtyFromPlayer());
            this.sharedTerrainCompileScheduler.markDirty(sharedSection.sectionKey(), sharedSection.dirtyRevision());
        }
        if (!sharedSection.isDirty()) {
            return null;
        }

        long dirtyRevision = sharedSection.dirtyRevision();
        if (!this.sharedTerrainCompileScheduler.isPending(sectionKey, dirtyRevision)) {
            return null;
        }

        double nearestDistanceSqr = this.minTerrainAnchorDistanceSqr(renderSection.getOrigin());
        boolean prioritize = this.shouldPrioritizeTerrainSection(renderSection, nearestDistanceSqr);
        return new TerrainSlotState.SharedTerrainCompileCandidate(
            renderSection,
            renderSection.getOrigin().immutable(),
            sectionKey,
            dirtyRevision,
            nearestDistanceSqr,
            prioritize
        );
    }

    public void onSharedTerrainSectionCompiled(LevelRenderer levelRenderer, SectionRenderDispatcher.RenderSection renderSection) {
        if (!SHARED_TERRAIN_PIPELINE_ENABLED || !this.isPrimaryTerrainRenderer(levelRenderer)) {
            return;
        }

        long sectionKey = sectionKey(renderSection.getOrigin());
        SharedTerrainSection sharedSection = this.sharedTerrainBackend.section(sectionKey);
        SharedTerrainBackend.StagedCompiledSection stagedCompiledSection = this.sharedTerrainBackend.stageCompiled(
            sectionKey,
            sharedSection.dirtyRevision(),
            renderSection.compiled.get()
        );
        this.sharedTerrainCompileScheduler.markCompiled(stagedCompiledSection.sectionKey(), stagedCompiledSection.revision());
    }

    public void onSharedTerrainSectionDirty(LevelRenderer levelRenderer, int sectionX, int sectionY, int sectionZ, boolean reRenderOnMainThread) {
        if (!SHARED_TERRAIN_PIPELINE_ENABLED || !this.isPrimaryTerrainRenderer(levelRenderer)) {
            return;
        }

        SharedTerrainSection section = this.sharedTerrainBackend.markDirty(SectionPos.asLong(sectionX, sectionY, sectionZ), reRenderOnMainThread);
        this.sharedTerrainCompileScheduler.markDirty(section.sectionKey(), section.dirtyRevision());
    }

    public void onSharedTerrainChunkLoaded(LevelRenderer levelRenderer, ChunkPos chunkPos) {
        if (!SHARED_TERRAIN_PIPELINE_ENABLED || !this.isPrimaryTerrainRenderer(levelRenderer)) {
            return;
        }

        ClientLevel level = ((LevelRendererLevelAccessor)levelRenderer).tsw$getLevelReference();
        if (level != null) {
            for (int sectionY = level.getMinSection(); sectionY < level.getMaxSection(); sectionY++) {
                SharedTerrainSection section = this.sharedTerrainBackend.markDirty(SectionPos.asLong(chunkPos.x, sectionY, chunkPos.z), false);
                this.sharedTerrainCompileScheduler.markDirty(section.sectionKey(), section.dirtyRevision());
            }
        }
        this.stagedChunkLoads.add(chunkPos);
    }

    public void invalidateSharedTerrainViews(LevelRenderer levelRenderer) {
        if (!SHARED_TERRAIN_PIPELINE_ENABLED || !this.isPrimaryTerrainRenderer(levelRenderer)) {
            return;
        }

        this.stagedTerrainInvalidation.set(true);
    }

    private void invalidateAllTerrainViews() {
        for (int clientContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID; clientContextId < ClientContextManager.MAX_CLIENT_CONTEXTS; clientContextId++) {
            TerrainSlotState state = this.terrainStateByContextId[clientContextId];
            if (state != null) {
                state.sectionOcclusionGraph.invalidate();
            }
        }
    }

    private boolean isPrimaryTerrainRenderer(@Nullable LevelRenderer levelRenderer) {
        LevelRenderer primaryLevelRenderer = this.primaryContext().renderContext().levelRenderer();
        return levelRenderer != null && primaryLevelRenderer != null && levelRenderer == primaryLevelRenderer;
    }

    private boolean applySharedTerrainState(int clientContextId, LevelRenderer levelRenderer) {
        TerrainSlotState state = this.sharedTerrainState(clientContextId);
        LevelRendererTerrainStateAccessor accessor = (LevelRendererTerrainStateAccessor)levelRenderer;
        SectionRenderDispatcher dispatcher = accessor.tsw$getSectionRenderDispatcher();
        ClientLevel level = ((LevelRendererLevelAccessor)levelRenderer).tsw$getLevelReference();
        boolean recreatedViewArea = false;
        if (dispatcher != null && level != null) {
            recreatedViewArea = state.ensureViewArea(levelRenderer, dispatcher, level, this.sharedTerrainViewDistance());
            accessor.tsw$setViewArea(state.viewArea());
        }
        accessor.tsw$setSectionOcclusionGraph(state.sectionOcclusionGraph);
        ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections = accessor.tsw$getVisibleSections();
        visibleSections.clear();
        visibleSections.addAll(state.visibleSections);
        accessor.tsw$setLastCameraSectionX(state.lastCameraSectionX);
        accessor.tsw$setLastCameraSectionY(state.lastCameraSectionY);
        accessor.tsw$setLastCameraSectionZ(state.lastCameraSectionZ);
        accessor.tsw$setPrevCamX(state.prevCamX);
        accessor.tsw$setPrevCamY(state.prevCamY);
        accessor.tsw$setPrevCamZ(state.prevCamZ);
        accessor.tsw$setPrevCamRotX(state.prevCamRotX);
        accessor.tsw$setPrevCamRotY(state.prevCamRotY);
        accessor.tsw$setXTransparentOld(state.xTransparentOld);
        accessor.tsw$setYTransparentOld(state.yTransparentOld);
        accessor.tsw$setZTransparentOld(state.zTransparentOld);
        accessor.tsw$setGenerateClouds(state.generateClouds);
        accessor.tsw$setPrevCloudX(state.prevCloudX);
        accessor.tsw$setPrevCloudY(state.prevCloudY);
        accessor.tsw$setPrevCloudZ(state.prevCloudZ);
        accessor.tsw$setPrevCloudColor(state.prevCloudColor);
        accessor.tsw$setPrevCloudsType(state.prevCloudsType);
        accessor.tsw$setCloudBuffer(state.cloudBuffer);
        return recreatedViewArea;
    }

    private void captureSharedTerrainState(int clientContextId, LevelRenderer levelRenderer) {
        TerrainSlotState state = this.sharedTerrainState(clientContextId);
        LevelRendererTerrainStateAccessor accessor = (LevelRendererTerrainStateAccessor)levelRenderer;
        state.sectionOcclusionGraph = accessor.tsw$getSectionOcclusionGraph();
        state.visibleSections.clear();
        state.visibleSections.addAll(accessor.tsw$getVisibleSections());
        state.lastCameraSectionX = accessor.tsw$getLastCameraSectionX();
        state.lastCameraSectionY = accessor.tsw$getLastCameraSectionY();
        state.lastCameraSectionZ = accessor.tsw$getLastCameraSectionZ();
        state.prevCamX = accessor.tsw$getPrevCamX();
        state.prevCamY = accessor.tsw$getPrevCamY();
        state.prevCamZ = accessor.tsw$getPrevCamZ();
        state.prevCamRotX = accessor.tsw$getPrevCamRotX();
        state.prevCamRotY = accessor.tsw$getPrevCamRotY();
        state.xTransparentOld = accessor.tsw$getXTransparentOld();
        state.yTransparentOld = accessor.tsw$getYTransparentOld();
        state.zTransparentOld = accessor.tsw$getZTransparentOld();
        state.generateClouds = accessor.tsw$getGenerateClouds();
        state.prevCloudX = accessor.tsw$getPrevCloudX();
        state.prevCloudY = accessor.tsw$getPrevCloudY();
        state.prevCloudZ = accessor.tsw$getPrevCloudZ();
        state.prevCloudColor = accessor.tsw$getPrevCloudColor();
        state.prevCloudsType = accessor.tsw$getPrevCloudsType();
        state.cloudBuffer = accessor.tsw$getCloudBuffer();
    }

    private TerrainSlotState sharedTerrainState(int clientContextId) {
        TerrainSlotState state = this.terrainStateByContextId[clientContextId];
        if (state == null) {
            state = new TerrainSlotState();
            this.terrainStateByContextId[clientContextId] = state;
        }
        return state;
    }

    private void repositionSharedTerrainForContext(ClientContext context, LevelRenderer levelRenderer) {
        ViewArea viewArea = this.sharedTerrainState(context.clientContextId()).viewArea();
        Entity terrainAnchor = context.cameraEntity() != null ? context.cameraEntity() : context.player();
        if (viewArea == null || terrainAnchor == null) {
            return;
        }

        viewArea.repositionCamera(terrainAnchor.getX(), terrainAnchor.getZ());
    }

    private void rehydrateTerrainFrontend(LevelRenderer levelRenderer, TerrainSlotState state) {
        ViewArea viewArea = state.viewArea();
        if (viewArea == null) {
            return;
        }

        SectionRenderDispatcher.RenderSection[] renderSections = ((ViewAreaAccessor)viewArea).tsw$getSections();
        Set<Long> loadedChunks = new HashSet<>();
        state.visibleSections.clear();
        for (SectionRenderDispatcher.RenderSection renderSection : renderSections) {
            long sectionKey = sectionKey(renderSection.getOrigin());
            SharedTerrainSection sharedSection = this.sharedTerrainBackend.find(sectionKey);
            if (sharedSection == null) {
                continue;
            }

            renderSection.compiled.set(sharedSection.compiledSection());
            RenderSectionStateAccessor accessor = (RenderSectionStateAccessor)renderSection;
            accessor.tsw$setDirtyFlag(sharedSection.isDirty());
            accessor.tsw$setPlayerChanged(sharedSection.isDirtyFromPlayer());
            if (sharedSection.compiledData() != null) {
                loadedChunks.add(ChunkPos.asLong(SectionPos.x(sectionKey), SectionPos.z(sectionKey)));
            }
        }

        for (long chunkKey : loadedChunks) {
            state.sectionOcclusionGraph.onChunkLoaded(new ChunkPos(ChunkPos.getX(chunkKey), ChunkPos.getZ(chunkKey)));
        }

        for (SectionRenderDispatcher.RenderSection renderSection : renderSections) {
            long sectionKey = sectionKey(renderSection.getOrigin());
            SharedTerrainSection sharedSection = this.sharedTerrainBackend.find(sectionKey);
            if (sharedSection == null || sharedSection.compiledData() == null) {
                continue;
            }

            state.sectionOcclusionGraph.onSectionCompiled(renderSection);
        }

        LevelRendererTerrainStateAccessor accessor = (LevelRendererTerrainStateAccessor)levelRenderer;
        ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections = accessor.tsw$getVisibleSections();
        visibleSections.clear();
        this.populateVisibleSectionsFallback(state, visibleSections);
    }

    private void populateVisibleSectionsFallback(
        TerrainSlotState state,
        ObjectArrayList<SectionRenderDispatcher.RenderSection> destination
    ) {
        ViewArea viewArea = state.viewArea();
        if (viewArea == null) {
            return;
        }

        state.visibleSections.clear();
        destination.clear();
        for (SectionRenderDispatcher.RenderSection renderSection : ((ViewAreaAccessor)viewArea).tsw$getSections()) {
            SharedTerrainSection sharedSection = this.sharedTerrainBackend.find(sectionKey(renderSection.getOrigin()));
            if (sharedSection == null || sharedSection.compiledData() == null) {
                continue;
            }

            SectionRenderDispatcher.CompiledSection compiledSection = sharedSection.compiledSection();
            if (compiledSection.hasNoRenderableLayers() && compiledSection.getRenderableBlockEntities().isEmpty()) {
                continue;
            }

            state.visibleSections.add(renderSection);
            destination.add(renderSection);
        }
    }

    private void clearSharedTerrainState(int clientContextId) {
        TerrainSlotState state = this.terrainStateByContextId[clientContextId];
        if (state != null) {
            state.dispose();
            this.terrainStateByContextId[clientContextId] = null;
        }
    }

    private static long sectionKey(BlockPos origin) {
        return SectionPos.asLong(
            SectionPos.blockToSectionCoord(origin.getX()),
            SectionPos.blockToSectionCoord(origin.getY()),
            SectionPos.blockToSectionCoord(origin.getZ())
        );
    }

    private double minTerrainAnchorDistanceSqr(BlockPos origin) {
        double centerX = origin.getX() + 8.0;
        double centerY = origin.getY() + 8.0;
        double centerZ = origin.getZ() + 8.0;
        double nearest = Double.MAX_VALUE;

        for (int clientContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID; clientContextId < ClientContextManager.MAX_CLIENT_CONTEXTS; clientContextId++) {
            if (!this.isContextRenderable(clientContextId)) {
                continue;
            }

            ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
            Entity terrainAnchor = context.cameraEntity() != null ? context.cameraEntity() : context.player();
            if (terrainAnchor == null || terrainAnchor.isRemoved()) {
                continue;
            }

            double dx = centerX - terrainAnchor.getX();
            double dy = centerY - terrainAnchor.getY();
            double dz = centerZ - terrainAnchor.getZ();
            nearest = Math.min(nearest, dx * dx + dy * dy + dz * dz);
        }

        return nearest;
    }

    private boolean shouldPrioritizeTerrainSection(SectionRenderDispatcher.RenderSection renderSection, double nearestDistanceSqr) {
        PrioritizeChunkUpdates prioritizeChunkUpdates = Minecraft.getInstance().options.prioritizeChunkUpdates().get();
        if (prioritizeChunkUpdates == PrioritizeChunkUpdates.PLAYER_AFFECTED) {
            return renderSection.isDirtyFromPlayer();
        }
        if (prioritizeChunkUpdates == PrioritizeChunkUpdates.NEARBY) {
            return renderSection.isDirtyFromPlayer() || nearestDistanceSqr < 768.0;
        }
        return false;
    }

    private int sharedTerrainCompileBudget() {
        int visibleContexts = Math.max(1, this.visibleContextCount());
        return Math.max(2, 8 / visibleContexts);
    }

    private int sharedTerrainViewDistance() {
        int baseViewDistance = Minecraft.getInstance().options.getEffectiveRenderDistance();
        int visibleContexts = Math.max(1, this.visibleContextCount());
        if (visibleContexts <= 1) {
            return baseViewDistance;
        }

        return Math.max(4, (int)Math.round(baseViewDistance / Math.sqrt(visibleContexts)));
    }

    @Nullable
    private SectionRenderDispatcher.RenderSection renderSectionForKey(@Nullable ViewArea viewArea, long sectionKey) {
        if (viewArea == null) {
            return null;
        }

        int sectionX = SectionPos.x(sectionKey);
        int sectionY = SectionPos.y(sectionKey);
        int sectionZ = SectionPos.z(sectionKey);
        int minSectionY = viewArea.getLevelHeightAccessor().getMinSection();
        ViewAreaAccessor accessor = (ViewAreaAccessor)viewArea;
        int yIndex = sectionY - minSectionY;
        if (yIndex < 0 || yIndex >= accessor.tsw$getSectionGridSizeY()) {
            return null;
        }

        int xIndex = Math.floorMod(sectionX, accessor.tsw$getSectionGridSizeX());
        int zIndex = Math.floorMod(sectionZ, accessor.tsw$getSectionGridSizeZ());
        SectionRenderDispatcher.RenderSection renderSection = accessor.tsw$getSections()[
            (zIndex * accessor.tsw$getSectionGridSizeY() + yIndex) * accessor.tsw$getSectionGridSizeX() + xIndex
        ];
        BlockPos origin = renderSection.getOrigin();
        return SectionPos.blockToSectionCoord(origin.getX()) == sectionX
                && SectionPos.blockToSectionCoord(origin.getY()) == sectionY
                && SectionPos.blockToSectionCoord(origin.getZ()) == sectionZ
            ? renderSection
            : null;
    }

    private static void assertNotBorrowed(int clientContextId, String label, @Nullable Object candidate, @Nullable Object primaryObject) {
        if (isBorrowed(candidate, primaryObject)) {
            throw new IllegalStateException("TSW context " + clientContextId + " borrowed primary " + label);
        }
    }

    private static boolean isBorrowed(@Nullable Object candidate, @Nullable Object primaryObject) {
        return candidate != null && primaryObject != null && candidate == primaryObject;
    }

    private static PreparableReloadListener.PreparationBarrier directPreparationBarrier() {
        return new PreparableReloadListener.PreparationBarrier() {
            @Override
            public <T> CompletableFuture<T> wait(T preparedObject) {
                return CompletableFuture.completedFuture(preparedObject);
            }
        };
    }

    private int nextSecondaryContextId() {
        for (int clientContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID + 1; clientContextId < ClientContextManager.MAX_CLIENT_CONTEXTS; clientContextId++) {
            if (this.sessionsByContextId[clientContextId] == null) {
                return clientContextId;
            }
        }
        return -1;
    }

    private int runtimeContextId() {
        Integer currentContextId = ClientContextExecution.currentContextId();
        if (currentContextId != null) {
            return currentContextId;
        }
        return this.defaultAmbientContextId();
    }

    private int renderContextId() {
        Integer currentContextId = ClientContextExecution.currentContextId();
        if (currentContextId != null) {
            return currentContextId;
        }
        return this.defaultPresentationContextId();
    }

    private int defaultPresentationContextId() {
        if (this.presentContextCount() <= 1) {
            return this.controlledContextId();
        }
        if (this.appliedPresentationContextId != null && this.isPresentationContextAvailable(this.appliedPresentationContextId)) {
            return this.appliedPresentationContextId;
        }
        return ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
    }

    private boolean isPresentationContextAvailable(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return false;
        }
        if (clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            return true;
        }
        return this.sessionsByContextId[clientContextId] != null;
    }

    private int defaultAmbientContextId() {
        return ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
    }

    private void handleSplitToggleInput(Minecraft minecraft) {
        if (SplitScreenKeys.consumeCycleSplit()) {
            this.cycleSplitPlayersAndLayout(minecraft);
        }
    }

    private void handleControlCycleInput(Minecraft minecraft) {
        if (SplitScreenKeys.consumeCycleControlContext()) {
            this.cycleControlledContext(minecraft);
        }
    }

    private void syncMouseForControlledContext(Minecraft minecraft) {
        Screen controlledScreen = this.screenForContext(this.controlledContextId());
        if (controlledScreen != null) {
            minecraft.mouseHandler.releaseMouse();
            KeyMapping.releaseAll();
            return;
        }

        ClientContext context = this.clientContextManager.getOrCreateContext(this.controlledContextId());
        if (context.player() != null && context.level() != null && context.gameMode() != null) {
            minecraft.mouseHandler.grabMouse();
        }
    }

    private void resetToPrimary() {
        for (int clientContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID + 1; clientContextId < ClientContextManager.MAX_CLIENT_CONTEXTS; clientContextId++) {
            ClientContextSession session = this.sessionsByContextId[clientContextId];
            this.sessionsByContextId[clientContextId] = null;
            if (session != null) {
                session.disconnect(this);
            }
            ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
            context.clearWorldBinding();
            context.bindScreen(null);
            context.renderContext().clear();
        }

        this.activeContext().bindScreen(null);
        this.clientContextManager.setActiveClientContextId(ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID);
        this.manualViewportLayout = null;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            this.appliedPresentationContextId = null;
            this.refreshLayoutSensitiveRenderState(minecraft);
            this.activatePresentationContext(minecraft, ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID);
        } else {
            this.appliedPresentationContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
        }
    }

    private void refreshLayoutSensitiveRenderState(Minecraft minecraft) {
        ViewportRenderContext.endGuiPass();
        ViewportRenderContext.end();
        int width = this.currentMainTargetWidth(minecraft);
        int height = this.currentMainTargetHeight(minecraft);
        Map<LevelRenderer, Boolean> resizedTerrainRenderers = new IdentityHashMap<>();
        for (int clientContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID; clientContextId < ClientContextManager.MAX_CLIENT_CONTEXTS; clientContextId++) {
            if (this.sessionsByContextId[clientContextId] == null) {
                continue;
            }
            this.ensureRenderStateForContext(minecraft, clientContextId);
            ClientRenderContext renderContext = this.clientContextManager.getOrCreateContext(clientContextId).renderContext();
            GameRenderer gameRenderer = renderContext.gameRenderer();
            if (gameRenderer != null) {
                gameRenderer.resize(width, height);
            }
            LevelRenderer levelRenderer = renderContext.levelRenderer();
            if (levelRenderer != null && resizedTerrainRenderers.put(levelRenderer, Boolean.TRUE) == null) {
                levelRenderer.resize(width, height);
                levelRenderer.needsUpdate();
            }
        }
        this.restorePrimaryTerrainRendererLevel();
    }

    private int currentMainTargetWidth(Minecraft minecraft) {
        int width = minecraft.getMainRenderTarget().viewWidth;
        return width > 0 ? width : minecraft.getWindow().getWidth();
    }

    private int currentMainTargetHeight(Minecraft minecraft) {
        int height = minecraft.getMainRenderTarget().viewHeight;
        return height > 0 ? height : minecraft.getWindow().getHeight();
    }

    public void handleWindowResize(Minecraft minecraft) {
        int visibleContextCount = this.visibleContextCount();
        ClientContextFlags.VISIBLE_CONTEXT_COUNT = visibleContextCount;
        this.refreshLayoutSensitiveRenderState(minecraft);
    }

    private int presentContextCount() {
        int present = 0;
        for (int clientContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID; clientContextId < ClientContextManager.MAX_CLIENT_CONTEXTS; clientContextId++) {
            if (this.sessionsByContextId[clientContextId] == null) {
                continue;
            }
            if (this.isVisibleContext(clientContextId)) {
                present++;
            }
        }
        return Math.max(1, present);
    }

    private void recompactLayoutAfterSecondaryRemoval() {
        this.manualViewportLayout = this.defaultLayoutForSessionCount(this.activeSessionCount());
    }

    private boolean isVisibleContext(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return false;
        }
        if (clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            return true;
        }

        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        ClientContextSession session = this.sessionsByContextId[clientContextId];
        return this.isContextRenderable(clientContextId)
            || (session != null && session.connection() != null)
            || context.screen() != null;
    }

    private boolean isContextControllable(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return false;
        }
        ClientContext context = this.clientContextManager.getOrCreateContext(clientContextId);
        return clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID
            || context.player() != null
            || context.screen() != null;
    }

    private int activeSessionCount() {
        int count = 0;
        for (int clientContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID; clientContextId < ClientContextManager.MAX_CLIENT_CONTEXTS; clientContextId++) {
            if (this.sessionsByContextId[clientContextId] != null) {
                count++;
            }
        }
        return count;
    }

    private int secondarySessionCount() {
        int count = 0;
        for (int clientContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID + 1; clientContextId < ClientContextManager.MAX_CLIENT_CONTEXTS; clientContextId++) {
            ClientContextSession session = this.sessionsByContextId[clientContextId];
            if (session != null && session.isSecondary()) {
                count++;
            }
        }
        return count;
    }

    @Nullable
    private ViewportLayout defaultLayoutForSessionCount(int sessionCount) {
        return sessionCount <= 1 ? null : ViewportLayout.forContextCount(sessionCount);
    }

    private int collectVisibleContextIds(int[] visibleContextIds) {
        ViewportLayout layout = this.layout();
        if (layout == ViewportLayout.SINGLE) {
            int activeClientContextId = this.clientContextManager.getActiveClientContextId();
            visibleContextIds[0] = this.isVisibleContext(activeClientContextId)
                ? activeClientContextId
                : ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
            return 1;
        }

        int visibleCount = 0;
        int maxVisibleSlots = Math.min(layout.slots(), ClientContextManager.MAX_CLIENT_CONTEXTS);
        for (int clientContextId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID; clientContextId < ClientContextManager.MAX_CLIENT_CONTEXTS; clientContextId++) {
            if (this.sessionsByContextId[clientContextId] == null) {
                continue;
            }
            if (!this.isVisibleContext(clientContextId)) {
                continue;
            }
            visibleContextIds[visibleCount++] = clientContextId;
            if (visibleCount >= maxVisibleSlots) {
                break;
            }
        }

        if (visibleCount == 0) {
            visibleContextIds[0] = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
            return 1;
        }
        return visibleCount;
    }

    private ClientContextSession ensureSession(int clientContextId, @Nullable com.mojang.authlib.GameProfile profile) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            throw new IllegalArgumentException("Invalid client context id: " + clientContextId);
        }

        ClientContextSession session = this.sessionsByContextId[clientContextId];
        if (session == null) {
            session = new ClientContextSession(clientContextId, profile);
            this.sessionsByContextId[clientContextId] = session;
        }
        return session;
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

    private static String describeScreen(@Nullable Screen screen) {
        return screen != null ? screen.getClass().getSimpleName() : "null";
    }

    private static String describeHitResult(@Nullable HitResult hitResult) {
        return hitResult != null ? hitResult.getType().name() : "null";
    }

    private static String describeRotation(@Nullable Entity entity) {
        if (entity == null) {
            return "null";
        }
        return String.format(Locale.ROOT, "yaw=%.2f,pitch=%.2f", entity.getYRot(), entity.getXRot());
    }

    private static String describeObject(@Nullable Object object) {
        return object != null ? object.getClass().getSimpleName() + "@" + Integer.toHexString(System.identityHashCode(object)) : "null";
    }

    private static boolean samePlayer(@Nullable LocalPlayer first, @Nullable LocalPlayer second) {
        return first == second;
    }

    private static boolean sameLevel(@Nullable ClientLevel first, @Nullable ClientLevel second) {
        return first == second;
    }

    private static boolean sameEntity(@Nullable Entity first, @Nullable Entity second) {
        return first == second;
    }

    private static boolean sameScreen(@Nullable Screen first, @Nullable Screen second) {
        return first == second;
    }

    private static boolean sameHitResult(@Nullable HitResult first, @Nullable HitResult second) {
        if (first == second) {
            return true;
        }
        return first != null && second != null && first.getType() == second.getType();
    }
}
