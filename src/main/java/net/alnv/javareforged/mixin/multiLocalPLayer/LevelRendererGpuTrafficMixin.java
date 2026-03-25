package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficController;
import net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficContextResolver;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.culling.Frustum;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererGpuTrafficMixin {
    @Inject(method = "compileSections", at = @At("HEAD"), cancellable = true)
    private void tsw$routeCompileSections(Camera camera, CallbackInfo ci) {
        int clientContextId = this.tsw$slotId();
        LevelRenderer levelRenderer = (LevelRenderer)(Object)this;
        ClientHostRuntime runtime = ((MinecraftHostBridge)Minecraft.getInstance()).tsw$getClientHostRuntime();
        boolean useSharedScheduler = runtime != null && runtime.shouldUseSharedTerrainCompileScheduler(levelRenderer);

        if (GpuTrafficController.shouldSkipPreparedTerrainSetup(clientContextId)) {
            ci.cancel();
            return;
        }

        if (GpuTrafficController.isPreparationPhase()) {
            if (useSharedScheduler) {
                runtime.compileSharedTerrainSections(levelRenderer);
                ci.cancel();
            }
            return;
        }

        if (useSharedScheduler) {
            runtime.compileSharedTerrainSections(levelRenderer);
            ci.cancel();
        }
    }

    @Inject(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;compileSections(Lnet/minecraft/client/Camera;)V"
        )
    )
    private void tsw$ensureVisibleTerrainBeforeCompile(
        DeltaTracker deltaTracker,
        boolean renderBlockOutline,
        Camera camera,
        GameRenderer gameRenderer,
        LightTexture lightTexture,
        Matrix4f frustumMatrix,
        Matrix4f projectionMatrix,
        CallbackInfo ci
    ) {
        if (GpuTrafficController.shouldSkipPreparedTerrainSetup(this.tsw$slotId())) {
            return;
        }

        ClientHostRuntime runtime = ((MinecraftHostBridge)Minecraft.getInstance()).tsw$getClientHostRuntime();
        if (runtime != null) {
            runtime.ensureSharedTerrainVisibleSections((LevelRenderer)(Object)this, this.tsw$slotId());
        }
    }

    @Redirect(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;compileSections(Lnet/minecraft/client/Camera;)V"
        )
    )
    private void tsw$skipPreparedCompileSections(LevelRenderer levelRenderer, Camera camera) {
        if (GpuTrafficController.shouldSkipPreparedTerrainSetup(this.tsw$slotId())) {
            return;
        }

        ((LevelRendererGpuTrafficInvoker)levelRenderer).tsw$invokeCompileSections(camera);
    }

    @Redirect(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;setupRender(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/culling/Frustum;ZZ)V"
        )
    )
    private void tsw$skipPreparedSetupRender(
        LevelRenderer levelRenderer,
        Camera camera,
        Frustum frustum,
        boolean hasCapturedFrustum,
        boolean isSpectator
    ) {
        if (GpuTrafficController.shouldSkipPreparedTerrainSetup(this.tsw$slotId())) {
            return;
        }

        ((LevelRendererGpuTrafficInvoker)levelRenderer).tsw$invokeSetupRender(camera, frustum, hasCapturedFrustum, isSpectator);
    }

    @Unique
    private int tsw$slotId() {
        return GpuTrafficContextResolver.resolveClientContextId(this);
    }
}
