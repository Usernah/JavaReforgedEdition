package net.alnv.javareforged.LocalPLayerAPI.context;

import java.util.List;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.input.GameplayKeyStateOverride;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.network.Connection;

final class ClientSessionRunner {
    private final ClientHostRuntime runtime;

    ClientSessionRunner(ClientHostRuntime runtime) {
        this.runtime = runtime;
    }

    void tickAllSessions(Minecraft minecraft) {
        List<ClientContextSession> sessions = this.runtime.sessionsSnapshot();
        for (ClientContextSession session : sessions) {
            this.tickSession(minecraft, session);
        }
    }

    private void tickSession(Minecraft minecraft, ClientContextSession session) {
        int clientContextId = session.clientContextId();
        session.ensureConnected(minecraft, this.runtime);
        this.runtime.ensureRenderStateForContext(minecraft, clientContextId);

        ClientContext context = this.runtime.contextManager().getOrCreateContext(clientContextId);
        Connection connection = session.connection();
        if (connection != null && !connection.isConnected()) {
            connection = this.handleDisconnectedConnection(session, connection);
        }

        if (session.isSecondary() && connection != null) {
            this.tickConnection(minecraft, session);
            if (!session.isConnected()) {
                this.disconnectSession(session);
                connection = session.connection();
            }
        }

        Connection finalConnection = connection;
        ClientContextExecution.runWithPresentationContext(minecraft, clientContextId, () -> {
            this.ensureRendererInitialized(session, context);
            session.setJoining(session.isSecondary() && !this.isWorldTickReady(context));
            session.screenLifecycle().syncAutomaticScreens(minecraft, this.runtime, context);
            if (session.isSecondary() && finalConnection == null) {
                return;
            }
            this.tickSessionPipeline(minecraft, session, context);
            session.setJoining(session.isSecondary() && !this.isWorldTickReady(context));
        });

        if (session.isSecondary() && !session.isConnected()) {
            this.disconnectSession(session);
        }
    }

    private void tickConnection(Minecraft minecraft, ClientContextSession session) {
        Connection connection = session.connection();
        if (connection == null) {
            return;
        }

        ClientContextExecution.runWithExecutionContext(minecraft, session.clientContextId(), connection::tick);
    }

    private void tickSessionPipeline(Minecraft minecraft, ClientContextSession session, ClientContext context) {
        try (GameplayKeyStateOverride.Scope ignored = GameplayKeyStateOverride.suppressIfNotControlling(minecraft, session.clientContextId())) {
            this.tickGui(minecraft, context);
            this.tickPick(context);
            this.tickGameMode(minecraft, context);
            this.tickScreen(session, context);

            if (!this.isWorldTickReady(context)) {
                return;
            }

            ClientLevel level = context.level();
            LevelRenderer levelRenderer = context.renderContext().levelRenderer();
            if (level == null || levelRenderer == null) {
                return;
            }

            if (!minecraft.isPaused()) {
                level.tickRateManager().tick();
            }

            level.pollLightUpdates();
            if (minecraft.isPaused()) {
                return;
            }

            this.tickPresentationState(context);
            if (!this.runtime.isSharedTerrainRenderer(session.clientContextId(), levelRenderer)) {
                this.runtime.prepareTerrainRendererForContext(session.clientContextId());
                levelRenderer.tick();
            }
            level.tickEntities();

            BooleanSupplier hasTimeLeft = () -> true;
            level.tick(hasTimeLeft);

            if (level.tickRateManager().runsNormally() && context.player() != null) {
                level.animateTick(context.player().getBlockX(), context.player().getBlockY(), context.player().getBlockZ());
                ParticleEngine particleEngine = context.renderContext().particleEngine();
                if (particleEngine != null) {
                    particleEngine.tick();
                }
            }
        }
    }

    private void tickGui(Minecraft minecraft, ClientContext context) {
        Gui gui = context.renderContext().gui();
        if (gui != null) {
            gui.tick(minecraft.isPaused());
        }
    }

    private void tickPick(ClientContext context) {
        GameRenderer gameRenderer = context.renderContext().gameRenderer();
        if (gameRenderer != null) {
            gameRenderer.pick(1.0F);
        }
    }

    private void tickGameMode(Minecraft minecraft, ClientContext context) {
        if (!minecraft.isPaused() && context.level() != null && context.gameMode() != null) {
            context.gameMode().tick();
        }
    }

    private void tickScreen(ClientContextSession session, ClientContext context) {
        Screen screen = session.screenLifecycle().currentScreen(context);
        if (screen != null) {
            Screen.wrapScreenError(screen::tick, "tick", screen.getClass().getCanonicalName());
        }
    }

    private void tickPresentationState(ClientContext context) {
        GameRenderer gameRenderer = context.renderContext().gameRenderer();
        if (gameRenderer != null) {
            gameRenderer.tick();
        }
    }

    private boolean isWorldTickReady(ClientContext context) {
        return context.level() != null
            && context.player() != null
            && context.gameMode() != null
            && context.player().level() == context.level()
            && !context.player().isRemoved()
            && context.renderContext().levelRenderer() != null;
    }

    private void ensureRendererInitialized(ClientContextSession session, ClientContext context) {
        LevelRenderer levelRenderer = context.renderContext().levelRenderer();
        ClientLevel level = context.level();
        if (levelRenderer == null) {
            session.bindRenderLevel(null);
            session.setRendererInitialized(false);
            return;
        }

        if (this.runtime.isSharedTerrainRenderer(session.clientContextId(), levelRenderer)) {
            session.bindRenderLevel(level);
            session.setRendererInitialized(level != null);
            return;
        }

        if (session.boundRenderLevel() != level) {
            levelRenderer.setLevel(level);
            session.bindRenderLevel(level);
            session.setRendererInitialized(false);
        }

        if (!session.rendererInitialized() && level != null) {
            levelRenderer.allChanged();
            levelRenderer.needsUpdate();
            session.setRendererInitialized(true);
        }
    }

    private void disconnectSession(ClientContextSession session) {
        session.disconnect(this.runtime);
        this.runtime.clearContextRuntimeState(session.clientContextId());
    }

    @Nullable
    private Connection handleDisconnectedConnection(ClientContextSession session, Connection connection) {
        if (session.isSecondary()) {
            this.disconnectSession(session);
            return session.connection();
        }

        this.runtime.unbindConnection(connection);
        session.setConnection(null);
        session.setJoining(false);
        return null;
    }
}
