package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LevelRenderer.class)
public interface LevelRendererGpuTrafficInvoker {
    @Invoker("setupRender")
    void tsw$invokeSetupRender(Camera camera, Frustum frustum, boolean hasCapturedFrustum, boolean isSpectator);

    @Invoker("compileSections")
    void tsw$invokeCompileSections(Camera camera);

    @Invoker("renderSectionLayer")
    void tsw$invokeRenderSectionLayer(RenderType renderType, double x, double y, double z, Matrix4f frustumMatrix, Matrix4f projectionMatrix);

    @Invoker("renderSnowAndRain")
    void tsw$invokeRenderSnowAndRain(LightTexture lightTexture, float partialTick, double camX, double camY, double camZ);

    @Invoker("renderWorldBorder")
    void tsw$invokeRenderWorldBorder(Camera camera);
}
