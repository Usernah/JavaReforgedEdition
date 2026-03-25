package net.alnv.javareforged.mixin.multiLocalPLayer;

import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.Collections;
import java.util.Map;
import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientRuntimeStateAccess;
import net.alnv.javareforged.LocalPLayerAPI.context.terrain.SharedTerrainSection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection")
public abstract class RenderSectionSharedTerrainMixin {
    @Shadow
    @Final
    public java.util.concurrent.atomic.AtomicReference<SectionRenderDispatcher.CompiledSection> compiled;

    @Unique
    private boolean tsw$sharedBuffersDetached;

    @Shadow
    public abstract BlockPos getOrigin();

    @Inject(method = "<init>", at = @At("TAIL"))
    private void tsw$detachLocalBuffers(
        SectionRenderDispatcher dispatcher,
        int index,
        int originX,
        int originY,
        int originZ,
        CallbackInfo ci
    ) {
        if (!this.tsw$usesSharedTerrainBackend()) {
            return;
        }

        this.tsw$ensureSharedFacade();
    }

    @Inject(method = "setOrigin", at = @At("TAIL"))
    private void tsw$syncFacadeAfterOriginMove(int x, int y, int z, CallbackInfo ci) {
        if (!this.tsw$usesSharedTerrainBackend()) {
            return;
        }

        this.tsw$ensureSharedFacade();
    }

    @Inject(method = "reset", at = @At("TAIL"))
    private void tsw$resyncFacadeAfterReset(CallbackInfo ci) {
        if (!this.tsw$usesSharedTerrainBackend()) {
            return;
        }

        this.tsw$ensureSharedFacade();
    }

    @Inject(method = "setDirty", at = @At("TAIL"))
    private void tsw$resyncFacadeAfterDirtyChange(boolean playerChanged, CallbackInfo ci) {
        if (!this.tsw$usesSharedTerrainBackend()) {
            return;
        }

        this.tsw$ensureSharedFacade();
    }

    @Inject(method = "setNotDirty", at = @At("TAIL"))
    private void tsw$resyncFacadeAfterClearDirty(CallbackInfo ci) {
        if (!this.tsw$usesSharedTerrainBackend()) {
            return;
        }

        this.tsw$ensureSharedFacade();
    }

    @Inject(method = "getBuffer", at = @At("HEAD"), cancellable = true)
    private void tsw$useSharedBuffers(RenderType renderType, CallbackInfoReturnable<VertexBuffer> cir) {
        this.tsw$ensureSharedFacade();
        SharedTerrainSection sharedSection = this.tsw$ensureSharedSection();
        if (sharedSection != null) {
            cir.setReturnValue(sharedSection.buffer(renderType));
        }
    }

    @Inject(method = "getCompiled", at = @At("HEAD"), cancellable = true)
    private void tsw$useSharedCompiled(CallbackInfoReturnable<SectionRenderDispatcher.CompiledSection> cir) {
        this.tsw$ensureSharedFacade();
        SharedTerrainSection sharedSection = this.tsw$findSharedSection();
        if (sharedSection != null) {
            cir.setReturnValue(sharedSection.compiledSection());
        }
    }

    @Inject(method = "isDirty", at = @At("HEAD"), cancellable = true)
    private void tsw$useSharedDirtyState(CallbackInfoReturnable<Boolean> cir) {
        this.tsw$ensureSharedFacade();
        SharedTerrainSection sharedSection = this.tsw$findSharedSection();
        cir.setReturnValue(sharedSection == null || sharedSection.isDirty());
    }

    @Inject(method = "isDirtyFromPlayer", at = @At("HEAD"), cancellable = true)
    private void tsw$useSharedPlayerDirtyState(CallbackInfoReturnable<Boolean> cir) {
        this.tsw$ensureSharedFacade();
        SharedTerrainSection sharedSection = this.tsw$findSharedSection();
        cir.setReturnValue(sharedSection != null && sharedSection.isDirtyFromPlayer());
    }

    @Unique
    @Nullable
    private SharedTerrainSection tsw$findSharedSection() {
        if (!this.tsw$usesSharedTerrainBackend()) {
            return null;
        }

        ClientHostRuntime runtime = ClientRuntimeStateAccess.runtime(Minecraft.getInstance());
        if (runtime == null) {
            return null;
        }

        return runtime.sharedTerrainBackend().find(this.tsw$sectionKey(this.getOrigin()));
    }

    @Unique
    @Nullable
    private SharedTerrainSection tsw$ensureSharedSection() {
        if (!this.tsw$usesSharedTerrainBackend()) {
            return null;
        }

        ClientHostRuntime runtime = ClientRuntimeStateAccess.runtime(Minecraft.getInstance());
        if (runtime == null) {
            return null;
        }

        return runtime.sharedTerrainBackend().section(this.tsw$sectionKey(this.getOrigin()));
    }

    @Unique
    private boolean tsw$usesSharedTerrainBackend() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientHostRuntime runtime = ClientRuntimeStateAccess.runtime(minecraft);
        if (runtime == null) {
            return false;
        }

        SectionRenderDispatcher dispatcher = ((RenderSectionStateAccessor)this).tsw$getDispatcher();
        LevelRenderer levelRenderer = ((SectionRenderDispatcherStateAccessor)dispatcher).tsw$getRenderer();
        return runtime.shouldUseSharedTerrainCompileScheduler(levelRenderer);
    }

    @Unique
    private void tsw$ensureSharedFacade() {
        if (!this.tsw$usesSharedTerrainBackend()) {
            return;
        }

        if (!this.tsw$sharedBuffersDetached) {
            RenderSectionStateAccessor accessor = (RenderSectionStateAccessor)this;
            Map<RenderType, VertexBuffer> localBuffers = accessor.tsw$getBuffers();
            localBuffers.values().forEach(VertexBuffer::close);
            accessor.tsw$setBuffers(Collections.emptyMap());
            this.tsw$sharedBuffersDetached = true;
        }

        this.tsw$syncLocalCompiled();
    }

    @Unique
    private void tsw$syncLocalCompiled() {
        SharedTerrainSection sharedSection = this.tsw$findSharedSection();
        if (sharedSection == null) {
            return;
        }

        this.compiled.set(sharedSection.compiledSection());
        RenderSectionStateAccessor accessor = (RenderSectionStateAccessor)this;
        accessor.tsw$setDirtyFlag(sharedSection.isDirty());
        accessor.tsw$setPlayerChanged(sharedSection.isDirtyFromPlayer());
    }

    @Unique
    private long tsw$sectionKey(BlockPos origin) {
        return SectionPos.asLong(
            SectionPos.blockToSectionCoord(origin.getX()),
            SectionPos.blockToSectionCoord(origin.getY()),
            SectionPos.blockToSectionCoord(origin.getZ())
        );
    }
}
