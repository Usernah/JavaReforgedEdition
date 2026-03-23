package net.alnv.javareforged.mixin.multiLocalPLayer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficController;
import net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficContextResolver;
import net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficStage;
import net.alnv.javareforged.LocalPLayerAPI.split.ClientContextFlags;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererGpuTrafficMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"), cancellable = true)
    private void tsw$routeRenderLevel(
        DeltaTracker deltaTracker,
        boolean renderBlockOutline,
        Camera camera,
        GameRenderer gameRenderer,
        LightTexture lightTexture,
        Matrix4f frustumMatrix,
        Matrix4f projectionMatrix,
        CallbackInfo ci
    ) {
        int clientContextId = this.tsw$slotId();
        if (GpuTrafficController.shouldExecuteNow(clientContextId)) {
            return;
        }

        LevelRenderer levelRenderer = (LevelRenderer)(Object)this;
        GpuTrafficController.enqueue(
            clientContextId,
            GpuTrafficStage.LEVEL_RENDER,
            levelRenderer,
            () -> levelRenderer.renderLevel(deltaTracker, renderBlockOutline, camera, gameRenderer, lightTexture, frustumMatrix, projectionMatrix)
        );
        ci.cancel();
    }

    @Inject(method = "compileSections", at = @At("HEAD"), cancellable = true)
    private void tsw$routeCompileSections(Camera camera, CallbackInfo ci) {
        int clientContextId = this.tsw$slotId();
        LevelRenderer levelRenderer = (LevelRenderer)(Object)this;
        ClientHostRuntime runtime = ((MinecraftHostBridge)Minecraft.getInstance()).tsw$getClientHostRuntime();
        boolean useSharedScheduler = runtime != null && runtime.shouldUseSharedTerrainCompileScheduler(levelRenderer);

        if (!useSharedScheduler && GpuTrafficController.shouldThrottleTerrainCompilation(clientContextId)) {
            ci.cancel();
            return;
        }
        if (GpuTrafficController.shouldExecuteNow(clientContextId)) {
            if (useSharedScheduler) {
                runtime.compileSharedTerrainSections(levelRenderer);
                ci.cancel();
            }
            return;
        }

        LevelRendererGpuTrafficInvoker invoker = (LevelRendererGpuTrafficInvoker)this;
        Runnable compileAction = useSharedScheduler
            ? () -> runtime.compileSharedTerrainSections(levelRenderer)
            : () -> invoker.tsw$invokeCompileSections(camera);
        GpuTrafficController.enqueue(clientContextId, GpuTrafficStage.COMPILE_SECTIONS, levelRenderer, compileAction);
        ci.cancel();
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
        ClientHostRuntime runtime = ((MinecraftHostBridge)Minecraft.getInstance()).tsw$getClientHostRuntime();
        if (runtime != null) {
            runtime.ensureSharedTerrainVisibleSections((LevelRenderer)(Object)this, this.tsw$slotId());
        }
    }

    @Inject(method = "renderSectionLayer", at = @At("HEAD"), cancellable = true)
    private void tsw$routeRenderSectionLayer(
        RenderType renderType,
        double x,
        double y,
        double z,
        Matrix4f frustumMatrix,
        Matrix4f projectionMatrix,
        CallbackInfo ci
    ) {
        int clientContextId = this.tsw$slotId();
        if (GpuTrafficController.shouldExecuteNow(clientContextId)) {
            return;
        }

        LevelRenderer levelRenderer = (LevelRenderer)(Object)this;
        LevelRendererGpuTrafficInvoker invoker = (LevelRendererGpuTrafficInvoker)this;
        GpuTrafficController.enqueue(
            clientContextId,
            GpuTrafficStage.SECTION_LAYER,
            levelRenderer,
            () -> invoker.tsw$invokeRenderSectionLayer(renderType, x, y, z, frustumMatrix, projectionMatrix)
        );
        ci.cancel();
    }

    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void tsw$routeRenderSky(
        Matrix4f frustumMatrix,
        Matrix4f projectionMatrix,
        float partialTick,
        Camera camera,
        boolean isFoggy,
        Runnable skyFogSetup,
        CallbackInfo ci
    ) {
        int clientContextId = this.tsw$slotId();
        if (GpuTrafficController.shouldExecuteNow(clientContextId)) {
            return;
        }

        LevelRenderer levelRenderer = (LevelRenderer)(Object)this;
        GpuTrafficController.enqueue(
            clientContextId,
            GpuTrafficStage.SKY,
            levelRenderer,
            () -> levelRenderer.renderSky(frustumMatrix, projectionMatrix, partialTick, camera, isFoggy, skyFogSetup)
        );
        ci.cancel();
    }

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void tsw$routeRenderClouds(
        PoseStack poseStack,
        Matrix4f frustumMatrix,
        Matrix4f projectionMatrix,
        float partialTick,
        double camX,
        double camY,
        double camZ,
        CallbackInfo ci
    ) {
        int clientContextId = this.tsw$slotId();
        if (GpuTrafficController.shouldExecuteNow(clientContextId)) {
            return;
        }

        LevelRenderer levelRenderer = (LevelRenderer)(Object)this;
        GpuTrafficController.enqueue(
            clientContextId,
            GpuTrafficStage.CLOUDS,
            levelRenderer,
            () -> levelRenderer.renderClouds(poseStack, frustumMatrix, projectionMatrix, partialTick, camX, camY, camZ)
        );
        ci.cancel();
    }

    @Redirect(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderClouds(Lcom/mojang/blaze3d/vertex/PoseStack;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;FDDD)V"
        )
    )
    private void tsw$routeRenderCloudsThroughTrafficController(
        LevelRenderer levelRenderer,
        PoseStack poseStack,
        Matrix4f frustumMatrix,
        Matrix4f projectionMatrix,
        float partialTick,
        double camX,
        double camY,
        double camZ
    ) {
        int clientContextId = this.tsw$slotId();
        if (ClientContextFlags.VISIBLE_CONTEXT_COUNT <= 1) {
            levelRenderer.renderClouds(poseStack, frustumMatrix, projectionMatrix, partialTick, camX, camY, camZ);
            return;
        }

        GpuTrafficController.enqueue(
            clientContextId,
            GpuTrafficStage.CLOUDS,
            levelRenderer,
            () -> levelRenderer.renderClouds(poseStack, frustumMatrix, projectionMatrix, partialTick, camX, camY, camZ)
        );
        GpuTrafficController.drainCurrentSlotStage(GpuTrafficStage.CLOUDS);
    }

    @Inject(method = "renderSnowAndRain", at = @At("HEAD"), cancellable = true)
    private void tsw$routeRenderSnowAndRain(
        LightTexture lightTexture,
        float partialTick,
        double camX,
        double camY,
        double camZ,
        CallbackInfo ci
    ) {
        int clientContextId = this.tsw$slotId();
        if (GpuTrafficController.shouldExecuteNow(clientContextId)) {
            return;
        }

        LevelRenderer levelRenderer = (LevelRenderer)(Object)this;
        LevelRendererGpuTrafficInvoker invoker = (LevelRendererGpuTrafficInvoker)this;
        GpuTrafficController.enqueue(
            clientContextId,
            GpuTrafficStage.WEATHER,
            levelRenderer,
            () -> invoker.tsw$invokeRenderSnowAndRain(lightTexture, partialTick, camX, camY, camZ)
        );
        ci.cancel();
    }

    @Inject(method = "renderWorldBorder", at = @At("HEAD"), cancellable = true)
    private void tsw$routeRenderWorldBorder(Camera camera, CallbackInfo ci) {
        int clientContextId = this.tsw$slotId();
        if (GpuTrafficController.shouldExecuteNow(clientContextId)) {
            return;
        }

        LevelRenderer levelRenderer = (LevelRenderer)(Object)this;
        LevelRendererGpuTrafficInvoker invoker = (LevelRendererGpuTrafficInvoker)this;
        GpuTrafficController.enqueue(clientContextId, GpuTrafficStage.WORLD_BORDER, levelRenderer, () -> invoker.tsw$invokeRenderWorldBorder(camera));
        ci.cancel();
    }

    @Unique
    private int tsw$slotId() {
        return GpuTrafficContextResolver.resolveClientContextId(this);
    }
}
