package net.alnv.javareforged.mixin.multiLocalPLayer;

import com.mojang.blaze3d.Blaze3D;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextExecution;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientRuntimeStateAccess;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.alnv.javareforged.LocalPLayerAPI.split.Viewport;
import net.alnv.javareforged.LocalPLayerAPI.split.ViewportRenderContext;
import net.minecraft.client.InputType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private double accumulatedDX;

    @Shadow
    private double accumulatedDY;

    @Shadow
    private boolean mouseGrabbed;

    @Shadow
    private boolean ignoreFirstMove;

    @Shadow
    private double xpos;

    @Shadow
    private double ypos;

    @Shadow
    private int fakeRightMouse;

    @Shadow
    private int activeButton;

    @Shadow
    private int clickDepth;

    @Shadow
    private double mousePressedTime;

    @Shadow
    private double lastHandleMovementTime;

    @Unique
    private double tsw$preTurnDX;

    @Unique
    private double tsw$preTurnDY;

    @Unique
    private LocalPlayer tsw$preTurnPlayer;

    @Unique
    private net.minecraft.world.entity.Entity tsw$preTurnCameraEntity;

    @Unique
    private String tsw$preTurnPlayerRotation;

    @Unique
    private String tsw$preTurnCameraRotation;

    @Inject(method = "onPress", at = @At("HEAD"))
    private void tsw$enterControlledInputContextForPress(long windowPointer, int button, int action, int modifiers, CallbackInfo ci) {
        this.tsw$beginControlledInputContext();
    }

    @Inject(method = "onPress", at = @At("RETURN"))
    private void tsw$exitControlledInputContextForPress(long windowPointer, int button, int action, int modifiers, CallbackInfo ci) {
        this.tsw$endControlledInputContext();
    }

    @Inject(method = "onScroll", at = @At("HEAD"))
    private void tsw$enterControlledInputContextForScroll(long windowPointer, double xOffset, double yOffset, CallbackInfo ci) {
        this.tsw$beginControlledInputContext();
    }

    @Inject(method = "onScroll", at = @At("RETURN"))
    private void tsw$exitControlledInputContextForScroll(long windowPointer, double xOffset, double yOffset, CallbackInfo ci) {
        this.tsw$endControlledInputContext();
    }

    @Inject(method = {"handleAccumulatedMovement", "turnPlayer"}, at = @At("HEAD"))
    private void tsw$enterControlledInputContextForMovement(CallbackInfo ci) {
        this.tsw$beginControlledInputContext();
    }

    @Inject(method = {"handleAccumulatedMovement", "turnPlayer"}, at = @At("RETURN"))
    private void tsw$exitControlledInputContextForMovement(CallbackInfo ci) {
        this.tsw$endControlledInputContext();
    }

    @Inject(method = "xpos", at = @At("HEAD"), cancellable = true)
    private void tsw$useViewportLocalMouseX(CallbackInfoReturnable<Double> cir) {
        Viewport viewport = this.tsw$activeInputViewport();
        if (viewport == null) {
            return;
        }
        cir.setReturnValue(ViewportRenderContext.rawMouseToLocalViewportXDouble(this.minecraft, viewport, this.xpos));
    }

    @Inject(method = "ypos", at = @At("HEAD"), cancellable = true)
    private void tsw$useViewportLocalMouseY(CallbackInfoReturnable<Double> cir) {
        Viewport viewport = this.tsw$activeInputViewport();
        if (viewport == null) {
            return;
        }
        cir.setReturnValue(ViewportRenderContext.rawMouseToLocalViewportYDouble(this.minecraft, viewport, this.ypos));
    }

    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void tsw$cancelMousePressWithoutControlledTarget(long windowPointer, int button, int action, int modifiers, CallbackInfo ci) {
        if (windowPointer != this.minecraft.getWindow().getWindow()) {
            return;
        }
        if (ClientRuntimeStateAccess.player(this.minecraft) == null && ClientRuntimeStateAccess.screen(this.minecraft) == null) {
            ci.cancel();
        }
    }

    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void tsw$routeViewportScreenPress(long windowPointer, int button, int action, int modifiers, CallbackInfo ci) {
        if (windowPointer != this.minecraft.getWindow().getWindow()) {
            return;
        }

        Screen screen = ClientRuntimeStateAccess.screen(this.minecraft);
        Viewport viewport = this.tsw$activeInputViewport();
        if (screen == null || viewport == null || this.minecraft.getOverlay() != null) {
            return;
        }

        this.minecraft.setLastInputType(InputType.MOUSE);
        boolean pressed = action == 1;
        int mappedButton = button;
        if (Minecraft.ON_OSX && button == 0) {
            if (pressed) {
                if ((modifiers & 2) == 2) {
                    mappedButton = 1;
                    this.fakeRightMouse++;
                }
            } else if (this.fakeRightMouse > 0) {
                mappedButton = 1;
                this.fakeRightMouse--;
            }
        }

        if (pressed) {
            if (this.minecraft.options.touchscreen().get() && this.clickDepth++ > 0) {
                ci.cancel();
                return;
            }

            this.activeButton = mappedButton;
            this.mousePressedTime = Blaze3D.getTime();
        } else if (this.activeButton != -1) {
            if (this.minecraft.options.touchscreen().get() && --this.clickDepth > 0) {
                ci.cancel();
                return;
            }

            this.activeButton = -1;
        }

        if (net.neoforged.neoforge.client.ClientHooks.onMouseButtonPre(mappedButton, action, modifiers)) {
            ci.cancel();
            return;
        }

        double localGuiX = ViewportRenderContext.rawMouseToLocalGuiXDouble(this.minecraft, viewport, this.xpos);
        double localGuiY = ViewportRenderContext.rawMouseToLocalGuiYDouble(this.minecraft, viewport, this.ypos);
        int finalMappedButton = mappedButton;
        if (pressed) {
            screen.afterMouseAction();
            Screen.wrapScreenError(() -> {
                if (net.neoforged.neoforge.client.ClientHooks.onScreenMouseClickedPre(screen, localGuiX, localGuiY, finalMappedButton)) {
                    return;
                }
                boolean handled = screen.mouseClicked(localGuiX, localGuiY, finalMappedButton);
                net.neoforged.neoforge.client.ClientHooks.onScreenMouseClickedPost(screen, localGuiX, localGuiY, finalMappedButton, handled);
            }, "mouseClicked event handler", screen.getClass().getCanonicalName());
        } else {
            Screen.wrapScreenError(() -> {
                if (net.neoforged.neoforge.client.ClientHooks.onScreenMouseReleasedPre(screen, localGuiX, localGuiY, finalMappedButton)) {
                    return;
                }
                boolean handled = screen.mouseReleased(localGuiX, localGuiY, finalMappedButton);
                net.neoforged.neoforge.client.ClientHooks.onScreenMouseReleasedPost(screen, localGuiX, localGuiY, finalMappedButton, handled);
            }, "mouseReleased event handler", screen.getClass().getCanonicalName());
        }

        net.neoforged.neoforge.client.ClientHooks.onMouseButtonPost(finalMappedButton, action, modifiers);
        ci.cancel();
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void tsw$cancelMouseScrollWithoutControlledTarget(long windowPointer, double xOffset, double yOffset, CallbackInfo ci) {
        if (windowPointer != this.minecraft.getWindow().getWindow()) {
            return;
        }
        if (ClientRuntimeStateAccess.player(this.minecraft) == null && ClientRuntimeStateAccess.screen(this.minecraft) == null) {
            ci.cancel();
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void tsw$routeViewportScreenScroll(long windowPointer, double xOffset, double yOffset, CallbackInfo ci) {
        if (windowPointer != this.minecraft.getWindow().getWindow()) {
            return;
        }

        Screen screen = ClientRuntimeStateAccess.screen(this.minecraft);
        Viewport viewport = this.tsw$activeInputViewport();
        if (screen == null || viewport == null || this.minecraft.getOverlay() != null) {
            return;
        }

        boolean discrete = this.minecraft.options.discreteMouseScroll().get();
        double sensitivity = this.minecraft.options.mouseWheelSensitivity().get();
        double scrollX = (discrete ? Math.signum(xOffset) : xOffset) * sensitivity;
        double scrollY = (discrete ? Math.signum(yOffset) : yOffset) * sensitivity;
        double localGuiX = ViewportRenderContext.rawMouseToLocalGuiXDouble(this.minecraft, viewport, this.xpos);
        double localGuiY = ViewportRenderContext.rawMouseToLocalGuiYDouble(this.minecraft, viewport, this.ypos);

        if (!net.neoforged.neoforge.client.ClientHooks.onScreenMouseScrollPre((MouseHandler)(Object)this, screen, scrollX, scrollY)) {
            if (!screen.mouseScrolled(localGuiX, localGuiY, scrollX, scrollY)) {
                net.neoforged.neoforge.client.ClientHooks.onScreenMouseScrollPost((MouseHandler)(Object)this, screen, scrollX, scrollY);
            }
        }
        screen.afterMouseAction();
        ci.cancel();
    }

    @Inject(method = "handleAccumulatedMovement", at = @At("HEAD"), cancellable = true)
    private void tsw$routeViewportScreenMovement(CallbackInfo ci) {
        Screen screen = ClientRuntimeStateAccess.screen(this.minecraft);
        Viewport viewport = this.tsw$activeInputViewport();
        if (screen == null || viewport == null || this.minecraft.getOverlay() != null) {
            return;
        }

        this.lastHandleMovementTime = Blaze3D.getTime();
        if (this.minecraft.isWindowActive() && (this.accumulatedDX != 0.0D || this.accumulatedDY != 0.0D)) {
            double localGuiX = ViewportRenderContext.rawMouseToLocalGuiXDouble(this.minecraft, viewport, this.xpos);
            double localGuiY = ViewportRenderContext.rawMouseToLocalGuiYDouble(this.minecraft, viewport, this.ypos);
            double previousLocalGuiX = ViewportRenderContext.rawMouseToLocalGuiXDouble(this.minecraft, viewport, this.xpos - this.accumulatedDX);
            double previousLocalGuiY = ViewportRenderContext.rawMouseToLocalGuiYDouble(this.minecraft, viewport, this.ypos - this.accumulatedDY);
            double localDeltaX = localGuiX - previousLocalGuiX;
            double localDeltaY = localGuiY - previousLocalGuiY;

            Screen.wrapScreenError(() -> screen.mouseMoved(localGuiX, localGuiY), "mouseMoved event handler", screen.getClass().getCanonicalName());
            if (this.activeButton != -1 && this.mousePressedTime > 0.0D) {
                Screen.wrapScreenError(() -> {
                    if (net.neoforged.neoforge.client.ClientHooks.onScreenMouseDragPre(screen, localGuiX, localGuiY, this.activeButton, localDeltaX, localDeltaY)) {
                        return;
                    }
                    if (screen.mouseDragged(localGuiX, localGuiY, this.activeButton, localDeltaX, localDeltaY)) {
                        return;
                    }
                    net.neoforged.neoforge.client.ClientHooks.onScreenMouseDragPost(screen, localGuiX, localGuiY, this.activeButton, localDeltaX, localDeltaY);
                }, "mouseDragged event handler", screen.getClass().getCanonicalName());
            }

            screen.afterMouseMove();
        }

        this.accumulatedDX = 0.0D;
        this.accumulatedDY = 0.0D;
        ci.cancel();
    }

    @Inject(method = "turnPlayer", at = @At("HEAD"))
    private void tsw$captureWorldMouseState(CallbackInfo ci) {
        if (ClientRuntimeStateAccess.screen(this.minecraft) != null) {
            return;
        }

        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        if (runtime == null) {
            return;
        }

        runtime.captureWorldMouseState(
            this.mouseGrabbed,
            this.minecraft.isWindowActive(),
            this.ignoreFirstMove,
            this.accumulatedDX,
            this.accumulatedDY,
            ClientRuntimeStateAccess.cameraEntity(this.minecraft),
            ClientRuntimeStateAccess.player(this.minecraft),
            ClientRuntimeStateAccess.screen(this.minecraft)
        );

        this.tsw$preTurnDX = this.accumulatedDX;
        this.tsw$preTurnDY = this.accumulatedDY;
        this.tsw$preTurnPlayer = ClientRuntimeStateAccess.player(this.minecraft);
        this.tsw$preTurnCameraEntity = ClientRuntimeStateAccess.cameraEntity(this.minecraft);
        this.tsw$preTurnPlayerRotation = this.tsw$describeRotation(this.tsw$preTurnPlayer);
        this.tsw$preTurnCameraRotation = this.tsw$describeRotation(this.tsw$preTurnCameraEntity);
    }

    @Inject(method = "turnPlayer", at = @At("RETURN"))
    private void tsw$captureWorldMouseTurnResult(CallbackInfo ci) {
        if (ClientRuntimeStateAccess.screen(this.minecraft) != null) {
            return;
        }

        if (this.tsw$preTurnDX == 0.0D && this.tsw$preTurnDY == 0.0D) {
            return;
        }

        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        if (runtime == null) {
            return;
        }

        runtime.captureLastNonZeroWorldTurn(
            this.tsw$preTurnDX,
            this.tsw$preTurnDY,
            this.tsw$preTurnCameraRotation,
            ClientRuntimeStateAccess.cameraEntity(this.minecraft),
            this.tsw$preTurnPlayerRotation,
            ClientRuntimeStateAccess.player(this.minecraft)
        );
    }

    @Redirect(
        method = "turnPlayer",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isScoping()Z")
    )
    private boolean tsw$redirectIsScoping(LocalPlayer player) {
        LocalPlayer runtimePlayer = ClientRuntimeStateAccess.player(this.minecraft);
        return runtimePlayer != null && runtimePlayer.isScoping();
    }

    @Redirect(
        method = "turnPlayer",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V")
    )
    private void tsw$redirectTurn(LocalPlayer player, double yawDelta, double pitchDelta) {
        LocalPlayer runtimePlayer = ClientRuntimeStateAccess.player(this.minecraft);
        if (runtimePlayer != null) {
            Viewport viewport = this.tsw$activeInputViewport();
            if (viewport != null && ClientRuntimeStateAccess.screen(this.minecraft) == null) {
                yawDelta *= ViewportRenderContext.viewportMouseScaleX(this.minecraft, viewport);
                pitchDelta *= ViewportRenderContext.viewportMouseScaleY(this.minecraft, viewport);
            }
            runtimePlayer.turn(yawDelta, pitchDelta);
        }
    }

    @Unique
    private String tsw$describeRotation(net.minecraft.world.entity.Entity entity) {
        return entity != null ? "yaw=%.2f,pitch=%.2f".formatted(entity.getYRot(), entity.getXRot()) : "null";
    }

    @Unique
    private Viewport tsw$activeInputViewport() {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        if (runtime == null || runtime.visibleContextIds().size() <= 1) {
            return null;
        }

        int activeClientContextId = runtime.controlledContextId();
        return runtime.viewportForContext(
            activeClientContextId,
            this.minecraft.getMainRenderTarget().viewWidth,
            this.minecraft.getMainRenderTarget().viewHeight
        );
    }

    @Unique
    private void tsw$beginControlledInputContext() {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        if (runtime != null) {
            ClientContextExecution.beginInput(this.minecraft, runtime.controlledContextId());
        }
    }

    @Unique
    private void tsw$endControlledInputContext() {
        if (((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime() != null) {
            ClientContextExecution.endInput();
        }
    }
}
