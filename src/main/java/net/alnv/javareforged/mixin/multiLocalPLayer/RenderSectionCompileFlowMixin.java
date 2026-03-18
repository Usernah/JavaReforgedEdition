package net.alnv.javareforged.mixin.multiLocalPLayer;

import java.util.concurrent.atomic.AtomicReference;
import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.split.SharedSectionBackendStore;
import net.alnv.javareforged.LocalPLayerAPI.split.SharedSectionRenderSectionBridge;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.CompiledSection;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SectionRenderDispatcher.RenderSection.class)
public abstract class RenderSectionCompileFlowMixin {
    @Shadow
    @Final
    public AtomicReference<CompiledSection> compiled;

    @Shadow(aliases = "this$0")
    @Final
    private SectionRenderDispatcher tsw$owner;

    @Inject(method = "rebuildSectionAsync", at = @At("HEAD"), cancellable = true)
    private void tsw$skipDuplicateAsyncCompile(SectionRenderDispatcher sectionRenderDispatcher, RenderRegionCache regionCache, CallbackInfo ci) {
        SharedSectionBackendStore.SharedSectionBackend backend = ((SharedSectionRenderSectionBridge)this).tsw$getSharedBackend();
        if (backend != null && !backend.beginCompile()) {
            ci.cancel();
        }
    }

    @Inject(method = "compileSync", at = @At("HEAD"), cancellable = true)
    private void tsw$skipDuplicateSyncCompile(RenderRegionCache regionCache, CallbackInfo ci) {
        SharedSectionBackendStore.SharedSectionBackend backend = ((SharedSectionRenderSectionBridge)this).tsw$getSharedBackend();
        if (backend != null && !backend.beginCompile()) {
            ci.cancel();
        }
    }

    @Redirect(
        method = "createCompileTask",
        at = @At(value = "INVOKE", target = "Ljava/util/concurrent/atomic/AtomicReference;get()Ljava/lang/Object;")
    )
    private Object tsw$readSharedCompiledState(AtomicReference<?> compiledRef) {
        SharedSectionBackendStore.SharedSectionBackend backend = ((SharedSectionRenderSectionBridge)this).tsw$getSharedBackend();
        return backend != null ? backend.compiled() : compiledRef.get();
    }
}
