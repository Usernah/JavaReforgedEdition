package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameRenderer.class)
public interface GameRendererMainCameraAccessor {
    @Accessor("mainCamera")
    Camera tsw$getMainCamera();
}
