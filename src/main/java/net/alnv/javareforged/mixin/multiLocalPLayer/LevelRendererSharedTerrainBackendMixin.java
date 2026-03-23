package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererSharedTerrainBackendMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "addRecentlyCompiledSection", at = @At("TAIL"))
    private void tsw$publishCompiledSection(SectionRenderDispatcher.RenderSection renderSection, CallbackInfo ci) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        if (runtime != null) {
            runtime.onSharedTerrainSectionCompiled((LevelRenderer)(Object)this, renderSection);
        }
    }

    @Inject(method = "setSectionDirty(IIIZ)V", at = @At("TAIL"))
    private void tsw$publishDirtySection(int sectionX, int sectionY, int sectionZ, boolean reRenderOnMainThread, CallbackInfo ci) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        if (runtime != null) {
            runtime.onSharedTerrainSectionDirty((LevelRenderer)(Object)this, sectionX, sectionY, sectionZ, reRenderOnMainThread);
        }
    }

    @Inject(method = "onChunkLoaded", at = @At("TAIL"))
    private void tsw$notifyChunkLoaded(ChunkPos chunkPos, CallbackInfo ci) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        if (runtime != null) {
            runtime.onSharedTerrainChunkLoaded((LevelRenderer)(Object)this, chunkPos);
        }
    }

    @Inject(method = "needsUpdate", at = @At("TAIL"))
    private void tsw$invalidateSharedViews(CallbackInfo ci) {
        ClientHostRuntime runtime = ((MinecraftHostBridge)this.minecraft).tsw$getClientHostRuntime();
        if (runtime != null) {
            runtime.invalidateSharedTerrainViews((LevelRenderer)(Object)this);
        }
    }
}
