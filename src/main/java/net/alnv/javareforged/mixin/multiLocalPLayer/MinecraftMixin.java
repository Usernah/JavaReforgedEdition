package net.alnv.javareforged.mixin.multiLocalPLayer;

import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContext;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextExecution;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextManager;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientRuntimeStateAccess;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.main.GameConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin implements MinecraftHostBridge {
    @Shadow
    @Nullable
    public MultiPlayerGameMode gameMode;

    @Shadow
    @Nullable
    public ClientLevel level;

    @Shadow
    @Nullable
    public LocalPlayer player;

    @Shadow
    @Nullable
    public Entity cameraEntity;

    @Shadow
    @Nullable
    public Screen screen;

    @Shadow
    @Final
    @Mutable
    public Gui gui;

    @Shadow
    @Final
    @Mutable
    public GameRenderer gameRenderer;

    @Shadow
    @Final
    @Mutable
    public LevelRenderer levelRenderer;

    @Shadow
    @Final
    @Mutable
    public ParticleEngine particleEngine;

    @Shadow
    @Final
    private ToastComponent toast;

    @Unique
    private ClientHostRuntime tsw$clientHostRuntime;
    @Unique
    @Nullable
    private ClientContextExecution.ContextScope tsw$tickExecutionScope;
    @Unique
    @Nullable
    private ClientContextExecution.ContextScope tsw$runTickExecutionScope;

    @Inject(
        method = "<init>",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/Minecraft;instance:Lnet/minecraft/client/Minecraft;",
            opcode = Opcodes.PUTSTATIC,
            shift = At.Shift.AFTER
        )
    )
    private void tsw$createClientRuntime(GameConfig gameConfig, CallbackInfo ci) {
        if (this.tsw$clientHostRuntime == null) {
            this.tsw$clientHostRuntime = new ClientHostRuntime();
        }
    }

    @Inject(
        method = "<init>",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/Minecraft;gui:Lnet/minecraft/client/gui/Gui;",
            opcode = Opcodes.PUTFIELD,
            shift = At.Shift.AFTER
        )
    )
    private void tsw$bootstrapPrimaryRenderContextBeforeResize(GameConfig gameConfig, CallbackInfo ci) {
        if (this.tsw$clientHostRuntime == null) {
            this.tsw$clientHostRuntime = new ClientHostRuntime();
        }
        this.tsw$clientHostRuntime.bootstrapPrimaryRenderContext(
            this.gui,
            this.gameRenderer,
            this.levelRenderer,
            this.particleEngine,
            null,
            ((GameRendererMainCameraAccessor)this.gameRenderer).tsw$getMainCamera(),
            ((GameRendererItemInHandAccessor)this.gameRenderer).tsw$getItemInHandRenderer()
        );
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void tsw$bootstrapClientContexts(GameConfig gameConfig, CallbackInfo ci) {
        if (this.tsw$clientHostRuntime == null) {
            this.tsw$clientHostRuntime = new ClientHostRuntime();
        }
        this.tsw$clientHostRuntime.finalizePrimaryPresentationState((Minecraft)(Object)this, this.toast);
        this.tsw$clientHostRuntime.bindScreenToActiveContext(this.screen);
        this.tsw$clientHostRuntime.applyPlayerOwnershipToVanilla((Minecraft)(Object)this);
        this.tsw$clientHostRuntime.applyRenderOwnershipToVanilla((Minecraft)(Object)this);
    }

    @Inject(method = "resizeDisplay", at = @At("TAIL"))
    private void tsw$refreshSplitStateAfterWindowResize(CallbackInfo ci) {
        if (this.tsw$clientHostRuntime != null) {
            this.tsw$clientHostRuntime.handleWindowResize((Minecraft)(Object)this);
        }
    }

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void tsw$handleScreenOwnership(@Nullable Screen guiScreen, CallbackInfo ci) {
        Integer currentContextId = ClientContextExecution.currentContextId();
        if (currentContextId != null
            && currentContextId != ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID
            && guiScreen instanceof ReceivingLevelScreen) {
            ci.cancel();
            return;
        }

        if (this.tsw$clientHostRuntime != null) {
            this.tsw$clientHostRuntime.tagScreenOwner(guiScreen);
        }
    }

    @Override
    public ClientHostRuntime tsw$getClientHostRuntime() {
        return this.tsw$clientHostRuntime;
    }

    @Override
    public void tsw$setVanillaRenderState(
        @Nullable Gui gui,
        @Nullable GameRenderer gameRenderer,
        @Nullable LevelRenderer levelRenderer,
        @Nullable ParticleEngine particleEngine
    ) {
        this.gui = gui;
        this.gameRenderer = gameRenderer;
        this.levelRenderer = levelRenderer;
        this.particleEngine = particleEngine;
    }

    @Redirect(
        method = "setScreen",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;screen:Lnet/minecraft/client/gui/screens/Screen;", opcode = Opcodes.PUTFIELD)
    )
    private void tsw$redirectScreenWrite(Minecraft minecraft, @Nullable Screen screen) {
        if (this.tsw$clientHostRuntime == null) {
            minecraft.screen = screen;
            return;
        }

        this.tsw$clientHostRuntime.bindScreenToActiveContext(screen);
        minecraft.screen = null;
    }

    @Redirect(
        method = {"setLevel", "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", "clearClientLevel"},
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;level:Lnet/minecraft/client/multiplayer/ClientLevel;", opcode = Opcodes.PUTFIELD)
    )
    private void tsw$redirectLevelWrite(Minecraft minecraft, @Nullable ClientLevel level) {
        if (this.tsw$clientHostRuntime == null) {
            minecraft.level = level;
            return;
        }

        this.tsw$clientHostRuntime.bindLevelToActiveContext(level);
        minecraft.level = null;
    }

    @Redirect(
        method = {"disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", "clearClientLevel"},
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;player:Lnet/minecraft/client/player/LocalPlayer;", opcode = Opcodes.PUTFIELD)
    )
    private void tsw$redirectPlayerWrite(Minecraft minecraft, @Nullable LocalPlayer player) {
        if (this.tsw$clientHostRuntime == null) {
            minecraft.player = player;
            return;
        }

        this.tsw$clientHostRuntime.bindPlayerToActiveContext(player);
        minecraft.player = null;
    }

    @Redirect(
        method = {"disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", "clearClientLevel"},
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;gameMode:Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;", opcode = Opcodes.PUTFIELD)
    )
    private void tsw$redirectGameModeWrite(Minecraft minecraft, @Nullable MultiPlayerGameMode gameMode) {
        if (this.tsw$clientHostRuntime == null) {
            minecraft.gameMode = gameMode;
            return;
        }

        this.tsw$clientHostRuntime.bindGameModeToActiveContext(gameMode);
        minecraft.gameMode = null;
    }

    @Redirect(
        method = {"setCameraEntity", "updateScreenAndTick"},
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;cameraEntity:Lnet/minecraft/world/entity/Entity;", opcode = Opcodes.PUTFIELD)
    )
    private void tsw$redirectCameraEntityWrite(Minecraft minecraft, @Nullable Entity cameraEntity) {
        if (this.tsw$clientHostRuntime == null) {
            minecraft.cameraEntity = cameraEntity;
            return;
        }

        this.tsw$clientHostRuntime.bindCameraEntityToActiveContext(cameraEntity);
        minecraft.cameraEntity = null;
    }

    @Redirect(
        method = {
            "runTick",
            "setScreen",
            "tick",
            "pauseGame",
            "handleKeybinds",
            "continueAttack",
            "startAttack",
            "startUseItem",
            "pickBlock",
            "shouldEntityAppearGlowing",
            "isReducedDebugInfo",
            "getSituationalMusic",
            "showOnlyReducedInfo",
            "getConnection",
            "grabPanoramixScreenshot"
        },
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;player:Lnet/minecraft/client/player/LocalPlayer;", opcode = Opcodes.GETFIELD)
    )
    private LocalPlayer tsw$redirectPlayerReads(Minecraft minecraft) {
        return ClientRuntimeStateAccess.player(minecraft);
    }

    @Redirect(
        method = {"destroy", "runTick", "setScreen", "tick", "continueAttack", "startAttack", "startUseItem", "pickBlock", "isLevelRunningNormally", "getSituationalMusic"},
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;level:Lnet/minecraft/client/multiplayer/ClientLevel;", opcode = Opcodes.GETFIELD)
    )
    private ClientLevel tsw$redirectLevelReads(Minecraft minecraft) {
        return ClientRuntimeStateAccess.level(minecraft);
    }

    @Redirect(
        method = {"tick", "handleKeybinds", "continueAttack", "startAttack", "startUseItem", "pickBlock", "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V"},
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;gameMode:Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;", opcode = Opcodes.GETFIELD)
    )
    private MultiPlayerGameMode tsw$redirectGameModeReads(Minecraft minecraft) {
        return ClientRuntimeStateAccess.gameMode(minecraft);
    }

    @Redirect(
        method = {"destroy", "runTick", "setScreen", "tick", "handleKeybinds", "resizeDisplay", "getFramerateLimit", "pauseGame", "getSituationalMusic"},
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;screen:Lnet/minecraft/client/gui/screens/Screen;", opcode = Opcodes.GETFIELD)
    )
    private Screen tsw$redirectScreenReads(Minecraft minecraft) {
        return ClientRuntimeStateAccess.screen(minecraft);
    }

    @Redirect(
        method = {"tick", "continueAttack", "startAttack", "startUseItem", "pickBlock"},
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;hitResult:Lnet/minecraft/world/phys/HitResult;", opcode = Opcodes.GETFIELD)
    )
    private HitResult tsw$redirectHitResultReads(Minecraft minecraft) {
        return ClientRuntimeStateAccess.hitResult(minecraft);
    }

    @Redirect(
        method = {"runTick", "setScreen", "tick", "handleKeybinds", "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", "clearClientLevel", "getSituationalMusic", "getDebugOverlay"},
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;gui:Lnet/minecraft/client/gui/Gui;", opcode = Opcodes.GETFIELD)
    )
    private Gui tsw$redirectGuiReads(Minecraft minecraft) {
        return ClientRuntimeStateAccess.gui(minecraft);
    }

    @Redirect(
        method = {
            "close",
            "runTick",
            "resizeDisplay",
            "startUseItem",
            "tick",
            "handleKeybinds",
            "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V",
            "clearClientLevel",
            "getSituationalMusic",
            "setCameraEntity",
            "grabPanoramixScreenshot",
            "grabHugeScreenshot"
        },
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;gameRenderer:Lnet/minecraft/client/renderer/GameRenderer;", opcode = Opcodes.GETFIELD)
    )
    private GameRenderer tsw$redirectGameRendererReads(Minecraft minecraft) {
        return ClientRuntimeStateAccess.gameRenderer(minecraft);
    }

    @Redirect(
        method = {"close", "resizeDisplay", "emergencySave", "tick", "handleKeybinds", "updateLevelInEngines", "grabPanoramixScreenshot"},
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;levelRenderer:Lnet/minecraft/client/renderer/LevelRenderer;", opcode = Opcodes.GETFIELD)
    )
    private LevelRenderer tsw$redirectLevelRendererReads(Minecraft minecraft) {
        return ClientRuntimeStateAccess.levelRenderer(minecraft);
    }

    @Redirect(
        method = {"close", "continueAttack", "tick", "updateLevelInEngines"},
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;particleEngine:Lnet/minecraft/client/particle/ParticleEngine;", opcode = Opcodes.GETFIELD)
    )
    private ParticleEngine tsw$redirectParticleEngineReads(Minecraft minecraft) {
        return ClientRuntimeStateAccess.particleEngine(minecraft);
    }

    @Inject(
        method = "runTick",
        at = @At("HEAD")
    )
    private void tsw$enterPrimaryRunTickExecutionContext(boolean renderLevel, CallbackInfo ci) {
        if (this.tsw$clientHostRuntime == null || this.tsw$runTickExecutionScope != null) {
            return;
        }
        this.tsw$runTickExecutionScope = ClientContextExecution.enterExecutionContext(
            (Minecraft)(Object)this,
            ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID
        );
    }

    @Inject(method = "runTick", at = @At("RETURN"))
    private void tsw$exitPrimaryRunTickExecutionContext(boolean renderLevel, CallbackInfo ci) {
        if (this.tsw$runTickExecutionScope != null) {
            this.tsw$runTickExecutionScope.close();
            this.tsw$runTickExecutionScope = null;
        }
    }

    @Inject(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/neoforged/neoforge/client/ClientHooks;fireClientTickPre()V",
            shift = At.Shift.AFTER
        )
    )
    private void tsw$enterPrimaryTickExecutionContext(CallbackInfo ci) {
        if (this.tsw$clientHostRuntime == null || this.tsw$tickExecutionScope != null) {
            return;
        }
        this.tsw$tickExecutionScope = ClientContextExecution.enterExecutionContext(
            (Minecraft)(Object)this,
            ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID
        );
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void tsw$exitPrimaryTickExecutionContext(CallbackInfo ci) {
        if (this.tsw$tickExecutionScope != null) {
            this.tsw$tickExecutionScope.close();
            this.tsw$tickExecutionScope = null;
        }
    }

    @Inject(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/neoforged/neoforge/client/ClientHooks;fireClientTickPre()V",
            shift = At.Shift.AFTER
        )
    )
    private void tsw$tickManagedClientContexts(CallbackInfo ci) {
        if (this.tsw$clientHostRuntime != null) {
            this.tsw$clientHostRuntime.tickManagedSessions((Minecraft)(Object)this);
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/TickRateManager;tick()V"))
    private void tsw$skipVanillaTickRateManager(TickRateManager tickRateManager) {
        if (this.tsw$clientHostRuntime == null) {
            tickRateManager.tick();
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;tick(Z)V"))
    private void tsw$skipVanillaGuiTick(Gui gui, boolean paused) {
        if (this.tsw$clientHostRuntime == null) {
            gui.tick(paused);
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;pick(F)V"))
    private void tsw$skipVanillaPick(GameRenderer gameRenderer, float partialTick) {
        if (this.tsw$clientHostRuntime == null) {
            gameRenderer.pick(partialTick);
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;tick()V"))
    private void tsw$skipVanillaGameModeTick(MultiPlayerGameMode gameMode) {
        if (this.tsw$clientHostRuntime == null) {
            gameMode.tick();
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;tick()V"))
    private void tsw$skipVanillaGameRendererTick(GameRenderer gameRenderer) {
        if (this.tsw$clientHostRuntime == null) {
            gameRenderer.tick();
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;tick()V"))
    private void tsw$skipVanillaLevelRendererTick(LevelRenderer levelRenderer) {
        if (this.tsw$clientHostRuntime == null) {
            levelRenderer.tick();
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;tickEntities()V"))
    private void tsw$skipVanillaLevelEntityTick(ClientLevel level) {
        if (this.tsw$clientHostRuntime == null) {
            level.tickEntities();
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;tick(Ljava/util/function/BooleanSupplier;)V"))
    private void tsw$skipVanillaLevelTick(ClientLevel level, java.util.function.BooleanSupplier hasTimeLeft) {
        if (this.tsw$clientHostRuntime == null) {
            level.tick(hasTimeLeft);
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;animateTick(III)V"))
    private void tsw$skipVanillaAnimateTick(ClientLevel level, int x, int y, int z) {
        if (this.tsw$clientHostRuntime == null) {
            level.animateTick(x, y, z);
        }
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/ParticleEngine;tick()V"))
    private void tsw$skipVanillaParticleTick(ParticleEngine particleEngine) {
        if (this.tsw$clientHostRuntime == null) {
            particleEngine.tick();
        }
    }

    @Inject(method = {"handleKeybinds", "startUseItem", "pickBlock"}, at = @At("HEAD"))
    private void tsw$enterControlledInputContext(CallbackInfo ci) {
        this.tsw$beginControlledInputContext();
    }

    @Inject(method = "handleKeybinds", at = @At("HEAD"), cancellable = true)
    private void tsw$cancelKeybindsWithoutGameplayTarget(CallbackInfo ci) {
        if (!this.tsw$hasControlledGameplayTarget()) {
            ci.cancel();
        }
    }

    @Inject(method = {"startUseItem", "pickBlock"}, at = @At("HEAD"), cancellable = true)
    private void tsw$cancelGameplayInputWithoutTarget(CallbackInfo ci) {
        if (!this.tsw$hasControlledGameplayTarget()) {
            ci.cancel();
        }
    }

    @Inject(method = {"handleKeybinds", "startUseItem", "pickBlock"}, at = @At("RETURN"))
    private void tsw$exitControlledInputContext(CallbackInfo ci) {
        this.tsw$endControlledInputContext();
    }

    @Inject(method = "continueAttack", at = @At("HEAD"))
    private void tsw$enterControlledInputContextForContinueAttack(boolean leftClick, CallbackInfo ci) {
        this.tsw$beginControlledInputContext();
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void tsw$cancelContinueAttackWithoutTarget(boolean leftClick, CallbackInfo ci) {
        if (!this.tsw$hasControlledGameplayTarget()) {
            ci.cancel();
        }
    }

    @Inject(method = "continueAttack", at = @At("RETURN"))
    private void tsw$exitControlledInputContextForContinueAttack(boolean leftClick, CallbackInfo ci) {
        this.tsw$endControlledInputContext();
    }

    @Inject(method = "startAttack", at = @At("HEAD"))
    private void tsw$enterControlledInputContextForStartAttack(CallbackInfoReturnable<Boolean> cir) {
        this.tsw$beginControlledInputContext();
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void tsw$cancelStartAttackWithoutTarget(CallbackInfoReturnable<Boolean> cir) {
        if (!this.tsw$hasControlledGameplayTarget()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "startAttack", at = @At("RETURN"))
    private void tsw$exitControlledInputContextForStartAttack(CallbackInfoReturnable<Boolean> cir) {
        this.tsw$endControlledInputContext();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void tsw$logPrimaryContextDrift(CallbackInfo ci) {
        if (this.tsw$clientHostRuntime != null) {
            this.tsw$clientHostRuntime.logActiveContextDriftIfAny((Minecraft)(Object)this);
        }
    }

    @Redirect(
        method = "tick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;wrapScreenError(Ljava/lang/Runnable;Ljava/lang/String;Ljava/lang/String;)V")
    )
    private void tsw$tickRuntimeOwnedScreen(Runnable runnable, String taskName, String screenName) {
        if (this.tsw$clientHostRuntime == null) {
            Screen.wrapScreenError(runnable, taskName, screenName);
        }
    }

    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", at = @At("HEAD"))
    private void tsw$shutdownSecondaryContextsBeforeDisconnect(@Nullable Screen guiScreen, boolean keepResourcePacks, CallbackInfo ci) {
        if (this.tsw$clientHostRuntime != null) {
            this.tsw$clientHostRuntime.shutdownSecondaryContexts((Minecraft)(Object)this);
        }
    }

    @Inject(method = "clearClientLevel", at = @At("HEAD"))
    private void tsw$shutdownSecondaryContextsBeforeLevelClear(CallbackInfo ci) {
        if (this.tsw$clientHostRuntime != null) {
            this.tsw$clientHostRuntime.shutdownSecondaryContexts((Minecraft)(Object)this);
        }
    }

    @Inject(method = "setLevel", at = @At("HEAD"), cancellable = true)
    private void tsw$setSecondaryClientLevel(@Nullable ClientLevel level, ReceivingLevelScreen.Reason reason, CallbackInfo ci) {
        Integer currentContextId = ClientContextExecution.currentContextId();
        if (this.tsw$clientHostRuntime == null
            || currentContextId == null
            || currentContextId == ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            return;
        }

        this.tsw$clientHostRuntime.bindLevelToActiveContext(level);
        ci.cancel();
    }

    @Inject(method = "wrapRunnable", at = @At("HEAD"), cancellable = true)
    private void tsw$wrapRunnableWithClientContext(Runnable runnable, CallbackInfoReturnable<Runnable> cir) {
        Integer schedulingContextId = ClientContextExecution.schedulingContextId();
        if (schedulingContextId == null) {
            return;
        }
        cir.setReturnValue(ClientContextExecution.wrapRunnable((Minecraft)(Object)this, schedulingContextId, runnable));
    }

    @Inject(method = "getCameraEntity", at = @At("HEAD"), cancellable = true)
    private void tsw$getCameraEntityFromContext(CallbackInfoReturnable<Entity> cir) {
        if (this.tsw$clientHostRuntime == null) {
            return;
        }
        ClientContext activeContext = this.tsw$clientHostRuntime.activeContext();
        Entity cameraEntity = ClientRuntimeStateAccess.cameraEntity((Minecraft)(Object)this);
        if (cameraEntity != null || activeContext.player() != null) {
            cir.setReturnValue(cameraEntity != null ? cameraEntity : activeContext.player());
        }
    }

    @Inject(method = "getToasts", at = @At("HEAD"), cancellable = true)
    private void tsw$getToastsFromContext(CallbackInfoReturnable<ToastComponent> cir) {
        if (this.tsw$clientHostRuntime == null) {
            return;
        }
        if (this.tsw$clientHostRuntime.activeRenderContext().toast() == null) {
            return;
        }
        cir.setReturnValue(ClientRuntimeStateAccess.toast((Minecraft)(Object)this));
    }

    @Inject(method = "getConnection", at = @At("HEAD"), cancellable = true)
    private void tsw$getPrimarySessionConnection(CallbackInfoReturnable<net.minecraft.client.multiplayer.ClientPacketListener> cir) {
        if (this.tsw$clientHostRuntime == null) {
            return;
        }
        cir.setReturnValue(this.tsw$clientHostRuntime.primaryPacketListener());
    }

    @Inject(method = "useShaderTransparency", at = @At("HEAD"), cancellable = true)
    private static void tsw$useRuntimeGameRendererForShaderTransparency(CallbackInfoReturnable<Boolean> cir) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return;
        }

        GameRenderer runtimeGameRenderer = ClientRuntimeStateAccess.gameRenderer(minecraft);
        cir.setReturnValue(!runtimeGameRenderer.isPanoramicMode() && minecraft.options.graphicsMode().get().getId() >= GraphicsStatus.FABULOUS.getId());
    }

    @Inject(method = "pauseGame", at = @At("HEAD"), cancellable = true)
    private void tsw$cancelPauseWithoutGameplayTarget(boolean pauseOnly, CallbackInfo ci) {
        if (this.tsw$clientHostRuntime != null && this.tsw$clientHostRuntime.openSplitPauseScreen((Minecraft)(Object)this, pauseOnly)) {
            ci.cancel();
            return;
        }
        if (!this.tsw$hasControlledGameplayTarget()) {
            ci.cancel();
        }
    }

    @Unique
    private void tsw$beginControlledInputContext() {
        if (this.tsw$clientHostRuntime != null) {
            ClientContextExecution.beginInput((Minecraft)(Object)this, this.tsw$clientHostRuntime.controlledContextId());
        }
    }

    @Unique
    private void tsw$endControlledInputContext() {
        if (this.tsw$clientHostRuntime != null) {
            ClientContextExecution.endInput();
        }
    }

    @Unique
    private boolean tsw$hasControlledGameplayTarget() {
        if (this.tsw$clientHostRuntime == null) {
            return true;
        }

        int clientContextId = this.tsw$clientHostRuntime.controlledContextId();
        ClientContext context = this.tsw$clientHostRuntime.contextManager().getOrCreateContext(clientContextId);
        LocalPlayer player = context.player();
        ClientLevel level = context.level();
        MultiPlayerGameMode gameMode = context.gameMode();
        return player != null
            && level != null
            && gameMode != null
            && !player.isRemoved()
            && player.level() == level;
    }
}
