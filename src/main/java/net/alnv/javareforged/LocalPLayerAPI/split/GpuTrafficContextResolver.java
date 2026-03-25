package net.alnv.javareforged.LocalPLayerAPI.split;

import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextExecution;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextManager;

public final class GpuTrafficContextResolver {
    private GpuTrafficContextResolver() {
    }

    public static int resolveClientContextId(@Nullable Object fallbackOwner) {
        Integer currentContextId = ClientContextExecution.currentContextId();
        if (currentContextId != null && ClientContextManager.isValidClientContextId(currentContextId)) {
            return currentContextId;
        }

        Integer viewportContextId = ViewportRenderContext.clientContextId();
        if (viewportContextId != null && ClientContextManager.isValidClientContextId(viewportContextId)) {
            return viewportContextId;
        }

        if (fallbackOwner instanceof GpuTrafficSlotOwner slotOwner) {
            int slotId = slotOwner.tsw$getGpuTrafficSlotId();
            if (ClientContextManager.isValidClientContextId(slotId)) {
                return slotId;
            }
        }

        return ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
    }
}
