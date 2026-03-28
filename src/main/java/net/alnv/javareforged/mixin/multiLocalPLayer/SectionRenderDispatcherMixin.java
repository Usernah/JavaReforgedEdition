package net.alnv.javareforged.mixin.multiLocalPLayer;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.LockSupport;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficController;
import net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficContextResolver;
import net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficStage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.SectionBufferBuilderPool;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SectionRenderDispatcher.class)
public abstract class SectionRenderDispatcherMixin {
    @Shadow
    private volatile boolean closed;

    @Shadow
    private volatile int toBatchCount;

    @Shadow
    @Final
    private SectionBufferBuilderPool bufferPool;

    @Redirect(
        method = "runTask",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SectionBufferBuilderPool;acquire()Lnet/minecraft/client/renderer/SectionBufferBuilderPack;"
        )
    )
    private SectionBufferBuilderPack tsw$waitForAvailableBufferPack(SectionBufferBuilderPool pool) {
        SectionBufferBuilderPack bufferPack = pool.acquire();
        while (bufferPack == null && !this.closed) {
            LockSupport.parkNanos(this, 250_000L);
            bufferPack = pool.acquire();
        }
        return bufferPack;
    }

    /**
     * @author Codex
     * @reason Route chunk uploads through the global GPU traffic controller instead of draining per-dispatcher queues out of order.
     */
    @Overwrite
    public void uploadAllPendingUploads() {
        if (this.tsw$usesSharedTerrainUploadQueue()) {
            return;
        }

        if (GpuTrafficController.isPreparationPhase()) {
            return;
        }

        if (GpuTrafficController.shouldDeferChunkUploads()) {
            return;
        }

        GpuTrafficController.drainUploadsForSlot(this.tsw$slotId());
    }

    /**
     * @author Codex
     * @reason Queue section layer uploads through the global GPU traffic controller.
     */
    @Overwrite
    public CompletableFuture<Void> uploadSectionLayer(MeshData meshData, VertexBuffer vertexBuffer) {
        if (this.closed) {
            return CompletableFuture.completedFuture(null);
        }

        if (this.tsw$usesSharedTerrainUploadQueue()) {
            return GpuTrafficController.enqueueSharedTerrainUpload(
                GpuTrafficStage.SECTION_UPLOAD,
                this,
                () -> {
                    if (vertexBuffer.isInvalid()) {
                        meshData.close();
                        return;
                    }

                    vertexBuffer.bind();
                    vertexBuffer.upload(meshData);
                    VertexBuffer.unbind();
                },
                () -> true,
                meshData::close
            );
        }

        return GpuTrafficController.enqueueFuture(
            this.tsw$slotId(),
            GpuTrafficStage.SECTION_UPLOAD,
            this,
            () -> {
                if (vertexBuffer.isInvalid()) {
                    meshData.close();
                    return;
                }

                vertexBuffer.bind();
                vertexBuffer.upload(meshData);
                VertexBuffer.unbind();
            },
            () -> true,
            meshData::close
        );
    }

    /**
     * @author Codex
     * @reason Queue index uploads in the same global GPU traffic controller as section layers.
     */
    @Overwrite
    public CompletableFuture<Void> uploadSectionIndexBuffer(ByteBufferBuilder.Result result, VertexBuffer vertexBuffer) {
        if (this.closed) {
            return CompletableFuture.completedFuture(null);
        }

        if (this.tsw$usesSharedTerrainUploadQueue()) {
            return GpuTrafficController.enqueueSharedTerrainUpload(
                GpuTrafficStage.SECTION_INDEX_UPLOAD,
                this,
                () -> {
                    if (vertexBuffer.isInvalid()) {
                        result.close();
                        return;
                    }

                    vertexBuffer.bind();
                    vertexBuffer.uploadIndexBuffer(result);
                    VertexBuffer.unbind();
                },
                () -> true,
                result::close
            );
        }

        return GpuTrafficController.enqueueFuture(
            this.tsw$slotId(),
            GpuTrafficStage.SECTION_INDEX_UPLOAD,
            this,
            () -> {
                if (vertexBuffer.isInvalid()) {
                    result.close();
                    return;
                }

                vertexBuffer.bind();
                vertexBuffer.uploadIndexBuffer(result);
                VertexBuffer.unbind();
            },
            () -> true,
            result::close
        );
    }

    /**
     * @author Codex
     * @reason Reflect queued uploads for this dispatcher in renderer stats.
     */
    @Overwrite
    public String getStats() {
        return String.format(
            Locale.ROOT,
            "pC: %03d, pU: %02d, aB: %02d",
            this.toBatchCount,
            GpuTrafficController.pendingUploadsForOwner(this),
            this.bufferPool.getFreeBufferCount()
        );
    }

    /**
     * @author Codex
     * @reason Expose queued upload count for this dispatcher instead of the now-unused per-dispatcher queue.
     */
    @Overwrite
    public int getToUpload() {
        return GpuTrafficController.pendingUploadsForOwner(this);
    }

    /**
     * @author Codex
     * @reason Keep "all sections rendered" false while this dispatcher still has queued uploads.
     */
    @Overwrite
    public boolean isQueueEmpty() {
        return this.toBatchCount == 0 && GpuTrafficController.hasNoPendingUploadsForOwner(this);
    }

    @Inject(method = "dispose", at = @At("HEAD"))
    private void tsw$cancelSharedUploads(CallbackInfo ci) {
        GpuTrafficController.cancelOwner(this);
    }

    private int tsw$slotId() {
        LevelRenderer levelRenderer = ((SectionRenderDispatcherStateAccessor)this).tsw$getRenderer();
        return GpuTrafficContextResolver.resolveClientContextId(levelRenderer);
    }

    private boolean tsw$usesSharedTerrainUploadQueue() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft instanceof MinecraftHostBridge hostBridge)) {
            return false;
        }

        ClientHostRuntime runtime = hostBridge.tsw$getClientHostRuntime();
        if (runtime == null) {
            return false;
        }

        LevelRenderer levelRenderer = ((SectionRenderDispatcherStateAccessor)this).tsw$getRenderer();
        return runtime.shouldUseSharedTerrainCompileScheduler(levelRenderer);
    }
}
