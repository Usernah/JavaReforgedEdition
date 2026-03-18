package net.alnv.javareforged.LocalPLayerAPI.context;

public interface ContextOwnedScreen {
    int HOST_CONTEXT_ID = -1;

    int tsw$getClientContextId();

    void tsw$setClientContextId(int clientContextId);
}
