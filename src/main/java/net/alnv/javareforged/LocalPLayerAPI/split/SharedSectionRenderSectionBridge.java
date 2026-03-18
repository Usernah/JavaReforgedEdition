package net.alnv.javareforged.LocalPLayerAPI.split;

import javax.annotation.Nullable;

public interface SharedSectionRenderSectionBridge extends SharedSectionAttachment {
    @Nullable
    SharedSectionBackendStore.SharedSectionBackend tsw$getSharedBackend();
}
