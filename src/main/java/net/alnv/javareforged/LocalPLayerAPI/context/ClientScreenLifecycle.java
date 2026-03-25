package net.alnv.javareforged.LocalPLayerAPI.context;

import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.screen.SplitContextJoiningScreen;
import net.alnv.javareforged.LocalPLayerAPI.screen.SplitSecondaryDeathScreen;
import net.alnv.javareforged.LocalPLayerAPI.split.Viewport;
import net.alnv.javareforged.LocalPLayerAPI.split.ViewportRenderContext;
import net.alnv.javareforged.mixin.multiLocalPLayer.ScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

final class ClientScreenLifecycle {
    private final int clientContextId;

    ClientScreenLifecycle(int clientContextId) {
        this.clientContextId = clientContextId;
    }

    @Nullable
    Screen currentScreen(ClientContext context) {
        return context.screen();
    }

    void bindScreenFromVanilla(Minecraft minecraft, ClientHostRuntime runtime, ClientContext context, @Nullable Screen requestedScreen) {
        Screen nextScreen = this.resolveRequestedScreen(context, requestedScreen);
        Screen currentScreen = this.currentScreen(context);
        if (currentScreen == nextScreen) {
            this.ensureScreenReady(minecraft, runtime, nextScreen);
            return;
        }

        context.bindScreen(nextScreen);
        if (nextScreen != null) {
            nextScreen.added();
            this.ensureScreenReady(minecraft, runtime, nextScreen);
        }
    }

    void bindScreen(Minecraft minecraft, ClientHostRuntime runtime, ClientContext context, @Nullable Screen requestedScreen) {
        Screen currentScreen = this.currentScreen(context);
        Screen nextScreen = this.resolveRequestedScreen(context, requestedScreen);
        if (nextScreen != null) {
            ScreenEvent.Opening openingEvent = new ScreenEvent.Opening(currentScreen, nextScreen);
            if (NeoForge.EVENT_BUS.post(openingEvent).isCanceled()) {
                return;
            }
            nextScreen = openingEvent.getNewScreen();
        }

        if (currentScreen == nextScreen) {
            this.ensureScreenReady(minecraft, runtime, nextScreen);
            return;
        }

        if (currentScreen != null) {
            NeoForge.EVENT_BUS.post(new ScreenEvent.Closing(currentScreen));
            currentScreen.removed();
        }

        context.bindScreen(nextScreen);
        if (nextScreen != null) {
            nextScreen.added();
            this.ensureScreenReady(minecraft, runtime, nextScreen);
        }
    }

    void clearScreen(ClientContext context) {
        Screen currentScreen = this.currentScreen(context);
        if (currentScreen != null) {
            NeoForge.EVENT_BUS.post(new ScreenEvent.Closing(currentScreen));
            currentScreen.removed();
        }
        context.bindScreen(null);
    }

    void tagScreenOwner(@Nullable Screen screen) {
        if (screen instanceof ContextOwnedScreen ownedScreen) {
            ownedScreen.tsw$setClientContextId(this.clientContextId);
        }
    }

    void syncAutomaticScreens(Minecraft minecraft, ClientHostRuntime runtime, ClientContext context) {
        Screen screen = this.currentScreen(context);
        if (this.shouldShowJoiningScreen(runtime)) {
            if (!(screen instanceof SplitContextJoiningScreen)) {
                this.bindScreen(minecraft, runtime, context, this.createJoiningScreen(runtime));
            } else {
                this.ensureScreenReady(minecraft, runtime, screen);
            }
            return;
        }

        LocalPlayer player = context.player();
        if (player == null) {
            return;
        }

        if (screen instanceof SplitContextJoiningScreen) {
            this.bindScreen(minecraft, runtime, context, null);
            screen = this.currentScreen(context);
        }

        if (screen instanceof InBedChatScreen inBedChatScreen && !player.isSleeping()) {
            inBedChatScreen.onPlayerWokeUp();
            this.bindScreen(minecraft, runtime, context, null);
            return;
        }

        if (screen instanceof DeathScreen && !player.isDeadOrDying()) {
            this.bindScreen(minecraft, runtime, context, null);
            return;
        }

        if (screen == null) {
            if (player.isDeadOrDying()) {
                if (player.shouldShowDeathScreen()) {
                    this.bindScreen(minecraft, runtime, context, this.createDeathScreen(context, player));
                } else {
                    player.respawn();
                }
            } else if (player.isSleeping() && context.level() != null) {
                this.bindScreen(minecraft, runtime, context, new InBedChatScreen());
            }
        }
    }

    void ensureScreenReady(Minecraft minecraft, ClientHostRuntime runtime, @Nullable Screen screen) {
        if (screen == null) {
            return;
        }

        int framebufferWidth = Math.max(
            1,
            minecraft.getMainRenderTarget().viewWidth > 0 ? minecraft.getMainRenderTarget().viewWidth : minecraft.getWindow().getWidth()
        );
        int framebufferHeight = Math.max(
            1,
            minecraft.getMainRenderTarget().viewHeight > 0 ? minecraft.getMainRenderTarget().viewHeight : minecraft.getWindow().getHeight()
        );
        Viewport viewport = runtime.viewportForContext(this.clientContextId, framebufferWidth, framebufferHeight);
        if (viewport.isEmpty()) {
            viewport = Viewport.full(framebufferWidth, framebufferHeight);
        }

        ViewportRenderContext.GuiMetrics metrics = ViewportRenderContext.computeGuiMetrics(minecraft, viewport);
        ScreenAccessor accessor = (ScreenAccessor)screen;
        if (accessor.tsw$getMinecraft() == null) {
            screen.init(minecraft, metrics.width(), metrics.height());
            return;
        }

        if (accessor.tsw$getWidth() != metrics.width() || accessor.tsw$getHeight() != metrics.height()) {
            screen.resize(minecraft, metrics.width(), metrics.height());
        }
    }

    private Screen resolveRequestedScreen(ClientContext context, @Nullable Screen requestedScreen) {
        if (requestedScreen != null) {
            this.tagScreenOwner(requestedScreen);
            return requestedScreen;
        }

        if (this.clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID && context.level() == null) {
            Screen titleScreen = new TitleScreen();
            this.tagScreenOwner(titleScreen);
            return titleScreen;
        }

        LocalPlayer player = context.player();
        if (player == null) {
            return null;
        }

        if (player.isDeadOrDying()) {
            if (!player.shouldShowDeathScreen()) {
                player.respawn();
                return null;
            }

            Screen deathScreen = this.createDeathScreen(context, player);
            this.tagScreenOwner(deathScreen);
            return deathScreen;
        }

        if (player.isSleeping() && context.level() != null) {
            Screen inBedChatScreen = new InBedChatScreen();
            this.tagScreenOwner(inBedChatScreen);
            return inBedChatScreen;
        }

        return null;
    }

    private boolean shouldShowJoiningScreen(ClientHostRuntime runtime) {
        ClientContextSession session = runtime.sessionForContext(this.clientContextId);
        return session != null && session.isSecondary() && session.isJoining();
    }

    private Screen createJoiningScreen(ClientHostRuntime runtime) {
        ClientContextSession session = runtime.sessionForContext(this.clientContextId);
        String playerName = session != null && session.profile() != null ? session.profile().getName() : "Player";
        Screen screen = new SplitContextJoiningScreen(Component.literal(playerName));
        this.tagScreenOwner(screen);
        return screen;
    }

    private Screen createDeathScreen(ClientContext context, LocalPlayer player) {
        if (this.clientContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            return new DeathScreen(
                player.getCombatTracker().getDeathMessage(),
                context.level() != null && context.level().getLevelData().isHardcore()
            );
        }
        return new SplitSecondaryDeathScreen(
            this.clientContextId,
            player.getCombatTracker().getDeathMessage(),
            context.level() != null && context.level().getLevelData().isHardcore()
        );
    }
}
