package net.alnv.javareforged.LocalPLayerAPI.context;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;

public final class ClientContextExecution {
    private static final ThreadLocal<Integer> SCHEDULING_CONTEXT_ID = new ThreadLocal<>();
    private static final ThreadLocal<Integer> RUNNING_CONTEXT_ID = new ThreadLocal<>();
    private static final ThreadLocal<Deque<Integer>> INPUT_CONTEXT_IDS = ThreadLocal.withInitial(ArrayDeque::new);
    private static final ThreadLocal<Deque<ContextScope>> INPUT_CONTEXT_SCOPES = ThreadLocal.withInitial(ArrayDeque::new);

    private ClientContextExecution() {
    }

    public static void beginScheduling(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }
        SCHEDULING_CONTEXT_ID.set(clientContextId);
    }

    public static void endScheduling() {
        SCHEDULING_CONTEXT_ID.remove();
    }

    @Nullable
    public static Integer schedulingContextId() {
        return SCHEDULING_CONTEXT_ID.get();
    }

    @Nullable
    public static Integer currentContextId() {
        return RUNNING_CONTEXT_ID.get();
    }

    public static void beginInput(Minecraft minecraft, int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }
        INPUT_CONTEXT_IDS.get().push(clientContextId);
        INPUT_CONTEXT_SCOPES.get().push(enterExecutionContext(minecraft, clientContextId));
    }

    public static void endInput() {
        Deque<ContextScope> inputScopes = INPUT_CONTEXT_SCOPES.get();
        if (!inputScopes.isEmpty()) {
            inputScopes.pop().close();
        }
        if (inputScopes.isEmpty()) {
            INPUT_CONTEXT_SCOPES.remove();
        }

        Deque<Integer> inputContextIds = INPUT_CONTEXT_IDS.get();
        if (!inputContextIds.isEmpty()) {
            inputContextIds.pop();
        }
        if (inputContextIds.isEmpty()) {
            INPUT_CONTEXT_IDS.remove();
        }
    }

    @Nullable
    public static Integer inputContextId() {
        Deque<Integer> inputContextIds = INPUT_CONTEXT_IDS.get();
        return inputContextIds.isEmpty() ? null : inputContextIds.peek();
    }

    public static Runnable wrapRunnable(Minecraft minecraft, int clientContextId, Runnable runnable) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return () -> {};
        }
        return () -> {
            if (!isRunnableContextAvailable(minecraft, clientContextId)) {
                return;
            }
            runWithExecutionContext(minecraft, clientContextId, runnable);
        };
    }

    public static void replaceContext(int fromClientContextId, int toClientContextId) {
        if (!ClientContextManager.isValidClientContextId(fromClientContextId) || !ClientContextManager.isValidClientContextId(toClientContextId)) {
            return;
        }
        Integer runningContextId = RUNNING_CONTEXT_ID.get();
        if (runningContextId != null && runningContextId == fromClientContextId) {
            RUNNING_CONTEXT_ID.set(toClientContextId);
        }

        Integer schedulingContextId = SCHEDULING_CONTEXT_ID.get();
        if (schedulingContextId != null && schedulingContextId == fromClientContextId) {
            SCHEDULING_CONTEXT_ID.set(toClientContextId);
        }

        Deque<Integer> inputContextIds = INPUT_CONTEXT_IDS.get();
        if (!inputContextIds.isEmpty()) {
            Deque<Integer> replaced = new ArrayDeque<>();
            while (!inputContextIds.isEmpty()) {
                int current = inputContextIds.removeLast();
                replaced.addFirst(current == fromClientContextId ? toClientContextId : current);
            }
            INPUT_CONTEXT_IDS.set(replaced);
        }
    }

    public static void runWithExecutionContext(Minecraft minecraft, int clientContextId, Runnable runnable) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }
        try (ContextScope ignored = enterExecutionContext(minecraft, clientContextId)) {
            runnable.run();
        }
    }

    public static void runWithPresentationContext(Minecraft minecraft, int clientContextId, Runnable runnable) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }
        try (ContextScope ignored = enterPresentationContext(minecraft, clientContextId)) {
            runnable.run();
        }
    }

    public static ContextScope enterExecutionContext(Minecraft minecraft, int clientContextId) {
        return enterContext(minecraft, clientContextId, false);
    }

    public static ContextScope enterPresentationContext(Minecraft minecraft, int clientContextId) {
        return enterContext(minecraft, clientContextId, true);
    }

    private static ContextScope enterContext(Minecraft minecraft, int clientContextId, boolean applyPresentationContext) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return ContextScope.noop();
        }
        if (!(minecraft instanceof MinecraftHostBridge hostBridge)) {
            return ContextScope.noop();
        }

        ClientHostRuntime runtime = hostBridge.tsw$getClientHostRuntime();
        if (runtime == null) {
            return ContextScope.noop();
        }

        Integer previousRunningContextId = RUNNING_CONTEXT_ID.get();
        Integer previousPresentationContextId = applyPresentationContext ? runtime.appliedPresentationContextId() : null;
        boolean runningChanged = !Objects.equals(previousRunningContextId, clientContextId);
        boolean presentationChanged = applyPresentationContext && !Objects.equals(previousPresentationContextId, clientContextId);
        if (!runningChanged && !presentationChanged) {
            return ContextScope.noop();
        }

        if (presentationChanged) {
            runtime.activatePresentationContext(minecraft, clientContextId);
        }
        RUNNING_CONTEXT_ID.set(clientContextId);
        return new ContextScope(minecraft, runtime, previousRunningContextId, previousPresentationContextId, runningChanged, presentationChanged);
    }

    private static boolean isRunnableContextAvailable(Minecraft minecraft, int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return false;
        }
        if (!(minecraft instanceof MinecraftHostBridge hostBridge)) {
            return true;
        }

        ClientHostRuntime runtime = hostBridge.tsw$getClientHostRuntime();
        if (runtime == null) {
            return true;
        }

        ClientContextSession session = runtime.sessionForContext(clientContextId);
        return session == null || !session.isSecondary() || session.isConnected();
    }

    public static final class ContextScope implements AutoCloseable {
        @Nullable
        private final Minecraft minecraft;
        @Nullable
        private final ClientHostRuntime runtime;
        @Nullable
        private final Integer previousRunningContextId;
        @Nullable
        private final Integer previousPresentationContextId;
        private final boolean runningChanged;
        private final boolean presentationChanged;

        private ContextScope(
            @Nullable Minecraft minecraft,
            @Nullable ClientHostRuntime runtime,
            @Nullable Integer previousRunningContextId,
            @Nullable Integer previousPresentationContextId,
            boolean runningChanged,
            boolean presentationChanged
        ) {
            this.minecraft = minecraft;
            this.runtime = runtime;
            this.previousRunningContextId = previousRunningContextId;
            this.previousPresentationContextId = previousPresentationContextId;
            this.runningChanged = runningChanged;
            this.presentationChanged = presentationChanged;
        }

        private static ContextScope noop() {
            return new ContextScope(null, null, null, null, false, false);
        }

        @Override
        public void close() {
            if (this.presentationChanged && this.minecraft != null && this.runtime != null) {
                this.runtime.restorePresentationContext(this.minecraft, this.previousPresentationContextId);
            }
            if (this.runningChanged) {
                if (this.previousRunningContextId != null) {
                    RUNNING_CONTEXT_ID.set(this.previousRunningContextId);
                } else {
                    RUNNING_CONTEXT_ID.remove();
                }
            }
        }
    }
}
