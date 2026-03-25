package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextManager;
import net.alnv.javareforged.LocalPLayerAPI.split.GpuTrafficSlotOwner;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererGpuStateMixin implements GpuTrafficSlotOwner {
    @Unique
    private int tsw$gpuTrafficSlotId = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;

    @Override
    public int tsw$getGpuTrafficSlotId() {
        return this.tsw$gpuTrafficSlotId;
    }

    @Override
    public void tsw$setGpuTrafficSlotId(int clientContextId) {
        this.tsw$gpuTrafficSlotId = ClientContextManager.isValidClientContextId(clientContextId)
            ? clientContextId
            : ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
    }
}
