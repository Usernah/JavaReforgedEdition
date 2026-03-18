package net.alnv.javareforged.LocalPLayerAPI.context;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ClientContextManager {
    public static final int PRIMARY_CLIENT_CONTEXT_ID = 0;

    private final Map<Integer, ClientContext> clientContexts = new LinkedHashMap<>();
    private int activeClientContextId = PRIMARY_CLIENT_CONTEXT_ID;

    public ClientContext getOrCreateContext(int clientContextId) {
        return this.clientContexts.computeIfAbsent(clientContextId, ClientContext::new);
    }

    public ClientContext getActiveContext() {
        return this.getOrCreateContext(this.activeClientContextId);
    }

    public int getActiveClientContextId() {
        return this.activeClientContextId;
    }

    public void setActiveClientContextId(int clientContextId) {
        this.activeClientContextId = clientContextId;
        this.getOrCreateContext(clientContextId);
    }
}
