package net.alnv.javareforged.mixin.multiLocalPLayer;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.alnv.javareforged.LocalPLayerAPI.split.SplitChunkUploadCoordinator;
import net.minecraft.client.renderer.SectionBufferBuilderPool;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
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

    /**
     * @author Codex
     * @reason Route chunk uploads through a shared queue so split-screen contexts do not burst VBO uploads simultaneously.
     */
    @Overwrite
    public void uploadAllPendingUploads() {
        SplitChunkUploadCoordinator.drainUploadsForCurrentPass();
    }

    /**
     * @author Codex
     * @reason Queue section layer uploads in a shared coordinator to smooth GPU pressure across viewports.
     */
    @Overwrite
    public CompletableFuture<Void> uploadSectionLayer(MeshData meshData, VertexBuffer vertexBuffer) {
        if (this.closed) {
            return CompletableFuture.completedFuture(null);
        }

        return SplitChunkUploadCoordinator.enqueueUpload(this, () -> {
            if (vertexBuffer.isInvalid()) {
                meshData.close();
                return;
            }

            vertexBuffer.bind();
            vertexBuffer.upload(meshData);
            VertexBuffer.unbind();
        });
    }

    /**
     * @author Codex
     * @reason Queue index uploads in the same shared coordinator as section layers.
     */
    @Overwrite
    public CompletableFuture<Void> uploadSectionIndexBuffer(ByteBufferBuilder.Result result, VertexBuffer vertexBuffer) {
        if (this.closed) {
            return CompletableFuture.completedFuture(null);
        }

        return SplitChunkUploadCoordinator.enqueueUpload(this, () -> {
            if (vertexBuffer.isInvalid()) {
                result.close();
                return;
            }

            vertexBuffer.bind();
            vertexBuffer.uploadIndexBuffer(result);
            VertexBuffer.unbind();
        });
    }

    /**
     * @author Codex
     * @reason Reflect shared pending uploads in renderer stats.
     */
    @Overwrite
    public String getStats() {
        return String.format(
            Locale.ROOT,
            "pC: %03d, pU: %02d, aB: %02d",
            this.toBatchCount,
            SplitChunkUploadCoordinator.pendingUploads(),
            this.bufferPool.getFreeBufferCount()
        );
    }

    /**
     * @author Codex
     * @reason Expose shared pending upload count instead of the now-unused per-dispatcher queue.
     */
    @Overwrite
    public int getToUpload() {
        return SplitChunkUploadCoordinator.pendingUploads();
    }

    /**
     * @author Codex
     * @reason Keep "all sections rendered" false while shared uploads are still pending.
     */
    @Overwrite
    public boolean isQueueEmpty() {
        return this.toBatchCount == 0 && SplitChunkUploadCoordinator.hasNoPendingUploads();
    }

    @Inject(method = "dispose", at = @At("HEAD"))
    private void tsw$cancelSharedUploads(CallbackInfo ci) {
        SplitChunkUploadCoordinator.cancelDispatcher(this);
    }
}
