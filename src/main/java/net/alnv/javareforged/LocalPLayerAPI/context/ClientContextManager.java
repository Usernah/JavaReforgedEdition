package net.alnv.javareforged.LocalPLayerAPI.context;

public final class ClientContextManager {
    public static final int PRIMARY_CLIENT_CONTEXT_ID = 0;
    public static final int MAX_CLIENT_CONTEXTS = 4;

    private final ClientContext[] clientContexts = new ClientContext[MAX_CLIENT_CONTEXTS];
    private int activeClientContextId = PRIMARY_CLIENT_CONTEXT_ID;

    public ClientContextManager() {
        for (int clientContextId = 0; clientContextId < MAX_CLIENT_CONTEXTS; clientContextId++) {
            this.clientContexts[clientContextId] = new ClientContext(clientContextId);
        }
    }

    public static boolean isValidClientContextId(int clientContextId) {
        return clientContextId >= PRIMARY_CLIENT_CONTEXT_ID && clientContextId < MAX_CLIENT_CONTEXTS;
    }

    public ClientContext getOrCreateContext(int clientContextId) {
        if (!isValidClientContextId(clientContextId)) {
            throw new IllegalArgumentException("Invalid client context id: " + clientContextId);
        }
        return this.clientContexts[clientContextId];
    }

    public ClientContext getActiveContext() {
        return this.getOrCreateContext(this.activeClientContextId);
    }

    public int getActiveClientContextId() {
        return this.activeClientContextId;
    }

    public void setActiveClientContextId(int clientContextId) {
        if (!isValidClientContextId(clientContextId)) {
            throw new IllegalArgumentException("Invalid active client context id: " + clientContextId);
        }
        this.activeClientContextId = clientContextId;
    }
}
