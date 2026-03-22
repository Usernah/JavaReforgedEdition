package net.alnv.javareforged.mixin.multiLocalPLayer;

import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextExecution;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextManager;
import net.alnv.javareforged.LocalPLayerAPI.split.ClientContextFlags;
import net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficController;
import net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficStage;
import net.alnv.javareforged.LocalPLayerAPI.split.ViewportRenderContext;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiBufferSource.BufferSource.class)
public abstract class MultiBufferSourceBufferSourceMixin {
    @Unique
    private static final ThreadLocal<Boolean> tsw$batchBypass = ThreadLocal.withInitial(() -> false);

    @Inject(method = "endLastBatch", at = @At("HEAD"), cancellable = true)
    private void tsw$routeEndLastBatch(CallbackInfo ci) {
        this.tsw$routeBatchCall(ci, null, () -> ((MultiBufferSource.BufferSource)(Object)this).endLastBatch());
    }

    @Inject(method = "endBatch()V", at = @At("HEAD"), cancellable = true)
    private void tsw$routeEndBatchAll(CallbackInfo ci) {
        this.tsw$routeBatchCall(ci, null, () -> ((MultiBufferSource.BufferSource)(Object)this).endBatch());
    }

    @Inject(method = "endBatch(Lnet/minecraft/client/renderer/RenderType;)V", at = @At("HEAD"), cancellable = true)
    private void tsw$routeEndBatch(RenderType renderType, CallbackInfo ci) {
        this.tsw$routeBatchCall(ci, renderType, () -> ((MultiBufferSource.BufferSource)(Object)this).endBatch(renderType));
    }

    @Unique
    private void tsw$routeBatchCall(CallbackInfo ci, @Nullable Object ownerSuffix, Runnable action) {
        if (Boolean.TRUE.equals(tsw$batchBypass.get())) {
            return;
        }

        int clientContextId = this.tsw$slotId();
        if (ClientContextFlags.VISIBLE_CONTEXT_COUNT <= 1 || GpuTrafficController.shouldExecuteNow(clientContextId)) {
            return;
        }

        Object owner = ownerSuffix == null ? this : new BatchOwner(this, ownerSuffix);
        GpuTrafficController.enqueue(clientContextId, GpuTrafficStage.BUFFER_BATCH, owner, () -> this.tsw$runBypassed(action));
        ci.cancel();
    }

    @Unique
    private void tsw$runBypassed(Runnable action) {
        tsw$batchBypass.set(true);
        try {
            action.run();
        } finally {
            tsw$batchBypass.remove();
        }
    }

    @Unique
    private int tsw$slotId() {
        Integer currentContextId = ClientContextExecution.currentContextId();
        if (currentContextId != null && ClientContextManager.isValidClientContextId(currentContextId)) {
            return currentContextId;
        }

        Integer viewportContextId = ViewportRenderContext.clientContextId();
        if (viewportContextId != null && ClientContextManager.isValidClientContextId(viewportContextId)) {
            return viewportContextId;
        }

        return ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
    }

    @Unique
    private record BatchOwner(Object bufferSource, Object suffix) {
    }
}
