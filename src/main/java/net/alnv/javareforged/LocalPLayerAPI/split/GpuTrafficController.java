package net.alnv.javareforged.LocalPLayerAPI.split;

import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextManager;

public final class GpuTrafficController {
    private static final SlotQueues[] SLOT_QUEUES = new SlotQueues[ClientContextManager.MAX_CLIENT_CONTEXTS];
    private static final ConcurrentLinkedQueue<QueuedCommand> SHARED_TERRAIN_UPLOAD_QUEUE = new ConcurrentLinkedQueue<>();
    private static final AtomicInteger[] PENDING_STAGE_COUNTS = new AtomicInteger[GpuTrafficStage.values().length];
    private static final boolean[] VISIBLE_SLOTS = new boolean[ClientContextManager.MAX_CLIENT_CONTEXTS];
    private static final ThreadLocal<Integer> ACTIVE_SLOT = new ThreadLocal<>();
    private static final ThreadLocal<Integer> EXECUTING_SLOT = new ThreadLocal<>();
    private static final ThreadLocal<GpuTrafficStage> EXECUTING_STAGE = new ThreadLocal<>();
    private static volatile boolean frameActive;
    private static int compileSlotForFrame = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
    private static int nextCompileSlot = ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;

    static {
        for (int slot = 0; slot < SLOT_QUEUES.length; slot++) {
            SLOT_QUEUES[slot] = new SlotQueues();
        }
        for (int stage = 0; stage < PENDING_STAGE_COUNTS.length; stage++) {
            PENDING_STAGE_COUNTS[stage] = new AtomicInteger();
        }
    }

    private GpuTrafficController() {
    }

    public static void beginFrame(int[] visibleSlots) {
        ACTIVE_SLOT.remove();
        Arrays.fill(VISIBLE_SLOTS, false);
        frameActive = visibleSlots != null && visibleSlots.length > 1;
        if (visibleSlots != null) {
            for (int clientContextId : visibleSlots) {
                if (!ClientContextManager.isValidClientContextId(clientContextId)) {
                    continue;
                }
                VISIBLE_SLOTS[clientContextId] = true;
            }
        }
        compileSlotForFrame = selectCompileSlotForFrame();
    }

    public static void endFrame() {
        ACTIVE_SLOT.remove();
        Arrays.fill(VISIBLE_SLOTS, false);
        frameActive = false;
    }

    public static void beginSlotTurn(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }
        ACTIVE_SLOT.set(clientContextId);
    }

    public static void endSlotTurn(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            ACTIVE_SLOT.remove();
            return;
        }

        ACTIVE_SLOT.set(clientContextId);
        drainSlot(clientContextId);
        ACTIVE_SLOT.remove();
    }

    public static boolean shouldExecuteNow(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return true;
        }
        if (!isArbiterActive()) {
            return true;
        }

        Integer activeSlot = ACTIVE_SLOT.get();
        return activeSlot != null && activeSlot == clientContextId;
    }

    public static boolean shouldDeferChunkUploads() {
        return isArbiterActive() && ACTIVE_SLOT.get() != null;
    }

    public static boolean shouldThrottleTerrainCompilation(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return false;
        }
        if (!isArbiterActive()) {
            return false;
        }

        return pendingUploadsForSlot(clientContextId) > 0 || clientContextId != compileSlotForFrame;
    }

    public static void enqueue(int clientContextId, GpuTrafficStage stage, Object owner, Runnable action) {
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(action, "action");
        int slotId = normalizeSlotId(clientContextId);
        if (alwaysQueuedStage(stage)) {
            if (isExecutingStage(slotId, stage)) {
                action.run();
                return;
            }
            enqueueInternal(slotId, stage, new QueuedCommand(stage, owner, action, null));
            return;
        }

        if (!isArbiterActive()) {
            action.run();
            return;
        }

        enqueueInternal(slotId, stage, new QueuedCommand(stage, owner, action, null));
    }

    public static CompletableFuture<Void> enqueueFuture(int clientContextId, GpuTrafficStage stage, Object owner, Runnable action) {
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(action, "action");
        int slotId = normalizeSlotId(clientContextId);
        CompletableFuture<Void> future = new CompletableFuture<>();

        if (alwaysQueuedStage(stage)) {
            if (isExecutingStage(slotId, stage)) {
                try {
                    action.run();
                    future.complete(null);
                } catch (Throwable throwable) {
                    future.completeExceptionally(throwable);
                    sneakyThrow(throwable);
                }
                return future;
            }
            enqueueInternal(slotId, stage, new QueuedCommand(stage, owner, action, future));
            return future;
        }

        if (!isArbiterActive()) {
            try {
                action.run();
                future.complete(null);
            } catch (Throwable throwable) {
                future.completeExceptionally(throwable);
                sneakyThrow(throwable);
            }
            return future;
        }

        enqueueInternal(slotId, stage, new QueuedCommand(stage, owner, action, future));
        return future;
    }

    public static CompletableFuture<Void> enqueueSharedTerrainUpload(GpuTrafficStage stage, Object owner, Runnable action) {
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(action, "action");
        if (!isUploadStage(stage)) {
            throw new IllegalArgumentException("Shared terrain queue only supports upload stages: " + stage);
        }

        CompletableFuture<Void> future = new CompletableFuture<>();
        SHARED_TERRAIN_UPLOAD_QUEUE.add(new QueuedCommand(stage, owner, action, future));
        incrementStage(stage);
        return future;
    }

    public static void drainCurrentSlotUploads() {
        Integer activeSlot = ACTIVE_SLOT.get();
        if (activeSlot == null) {
            return;
        }

        drainUploadsForSlot(activeSlot);
    }

    public static void drainCurrentSlotStage(GpuTrafficStage stage) {
        Objects.requireNonNull(stage, "stage");

        Integer activeSlot = ACTIVE_SLOT.get();
        if (activeSlot == null) {
            return;
        }

        if (isUploadStage(stage)) {
            drainUploadsForSlot(activeSlot);
            return;
        }

        drainStage(activeSlot, stage);
    }

    public static void drainUploadsForSlot(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }

        ConcurrentLinkedQueue<QueuedCommand> queue = SLOT_QUEUES[clientContextId].uploadQueue();
        QueuedCommand command;
        while ((command = queue.poll()) != null) {
            decrementStage(command.stage);
            runCommand(clientContextId, command.stage, command);
        }
    }

    public static void drainSharedTerrainUploads() {
        QueuedCommand command;
        while ((command = SHARED_TERRAIN_UPLOAD_QUEUE.poll()) != null) {
            decrementStage(command.stage);
            runCommand(ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID, command.stage, command);
        }
    }

    public static void cancelOwner(Object owner) {
        if (owner == null) {
            return;
        }

        SHARED_TERRAIN_UPLOAD_QUEUE.removeIf(command -> {
            if (command.owner != owner) {
                return false;
            }

            decrementStage(command.stage);
            if (command.future != null) {
                command.future.complete(null);
            }
            return true;
        });

        for (SlotQueues slotQueues : SLOT_QUEUES) {
            ConcurrentLinkedQueue<QueuedCommand> uploadQueue = slotQueues.uploadQueue();
            uploadQueue.removeIf(command -> {
                if (command.owner != owner) {
                    return false;
                }

                decrementStage(command.stage);
                if (command.future != null) {
                    command.future.complete(null);
                }
                return true;
            });

            for (GpuTrafficStage stage : GpuTrafficStage.values()) {
                if (isUploadStage(stage)) {
                    continue;
                }
                ConcurrentLinkedQueue<QueuedCommand> queue = slotQueues.queue(stage);
                queue.removeIf(command -> {
                    if (command.owner != owner) {
                        return false;
                    }

                    decrementStage(command.stage);
                    if (command.future != null) {
                        command.future.complete(null);
                    }
                    return true;
                });
            }
        }
    }

    public static int pendingUploads() {
        return pendingStageCount(GpuTrafficStage.SECTION_UPLOAD) + pendingStageCount(GpuTrafficStage.SECTION_INDEX_UPLOAD);
    }

    public static int pendingUploadsForSlot(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return 0;
        }

        return SLOT_QUEUES[clientContextId].uploadQueue().size();
    }

    public static int pendingUploadsForOwner(Object owner) {
        return pendingCommandsForOwner(owner, GpuTrafficStage.SECTION_UPLOAD, GpuTrafficStage.SECTION_INDEX_UPLOAD);
    }

    public static boolean hasNoPendingUploadsForOwner(Object owner) {
        return pendingUploadsForOwner(owner) == 0;
    }

    private static void enqueueInternal(int clientContextId, GpuTrafficStage stage, QueuedCommand command) {
        if (isUploadStage(stage)) {
            SLOT_QUEUES[clientContextId].uploadQueue().add(command);
        } else {
            SLOT_QUEUES[clientContextId].queue(stage).add(command);
        }
        incrementStage(stage);
    }

    private static boolean alwaysQueuedStage(GpuTrafficStage stage) {
        return stage == GpuTrafficStage.SECTION_UPLOAD
            || stage == GpuTrafficStage.SECTION_INDEX_UPLOAD
            || stage == GpuTrafficStage.BUFFER_BATCH;
    }

    private static boolean isArbiterActive() {
        return frameActive && ClientContextFlags.VISIBLE_CONTEXT_COUNT > 1;
    }

    private static int normalizeSlotId(int clientContextId) {
        return ClientContextManager.isValidClientContextId(clientContextId)
            ? clientContextId
            : ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
    }

    private static void drainSlot(int clientContextId) {
        for (GpuTrafficStage stage : GpuTrafficStage.values()) {
            if (isUploadStage(stage)) {
                continue;
            }
            drainStage(clientContextId, stage);
        }
        drainUploadsForSlot(clientContextId);
    }

    private static int selectCompileSlotForFrame() {
        if (!isArbiterActive()) {
            return ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
        }

        for (int offset = 0; offset < ClientContextManager.MAX_CLIENT_CONTEXTS; offset++) {
            int candidate = (nextCompileSlot + offset) % ClientContextManager.MAX_CLIENT_CONTEXTS;
            if (!VISIBLE_SLOTS[candidate]) {
                continue;
            }

            nextCompileSlot = (candidate + 1) % ClientContextManager.MAX_CLIENT_CONTEXTS;
            return candidate;
        }

        return ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
    }

    private static void drainStage(int clientContextId, GpuTrafficStage stage) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }

        ConcurrentLinkedQueue<QueuedCommand> queue = SLOT_QUEUES[clientContextId].queue(stage);
        QueuedCommand command;
        while ((command = queue.poll()) != null) {
            decrementStage(stage);
            runCommand(clientContextId, stage, command);
        }
    }

    private static void runCommand(int clientContextId, GpuTrafficStage stage, QueuedCommand command) {
        Integer previousExecutingSlot = EXECUTING_SLOT.get();
        GpuTrafficStage previousExecutingStage = EXECUTING_STAGE.get();
        EXECUTING_SLOT.set(clientContextId);
        EXECUTING_STAGE.set(stage);
        try {
            command.action.run();
            if (command.future != null) {
                command.future.complete(null);
            }
        } catch (Throwable throwable) {
            if (command.future != null) {
                command.future.completeExceptionally(throwable);
            }
            sneakyThrow(throwable);
        } finally {
            if (previousExecutingSlot != null) {
                EXECUTING_SLOT.set(previousExecutingSlot);
            } else {
                EXECUTING_SLOT.remove();
            }

            if (previousExecutingStage != null) {
                EXECUTING_STAGE.set(previousExecutingStage);
            } else {
                EXECUTING_STAGE.remove();
            }
        }
    }

    private static boolean isExecutingStage(int clientContextId, GpuTrafficStage stage) {
        Integer executingSlot = EXECUTING_SLOT.get();
        GpuTrafficStage executingStage = EXECUTING_STAGE.get();
        return executingSlot != null && executingStage != null && executingSlot == clientContextId && executingStage == stage;
    }

    private static int pendingCommandsForOwner(Object owner, GpuTrafficStage... stages) {
        if (owner == null) {
            return 0;
        }

        int pending = 0;
        if (containsUploadStage(stages)) {
            for (QueuedCommand command : SHARED_TERRAIN_UPLOAD_QUEUE) {
                if (command.owner == owner && matchesAnyStage(command.stage, stages)) {
                    pending++;
                }
            }
        }

        for (SlotQueues slotQueues : SLOT_QUEUES) {
            if (containsUploadStage(stages)) {
                for (QueuedCommand command : slotQueues.uploadQueue()) {
                    if (command.owner == owner && matchesAnyStage(command.stage, stages)) {
                        pending++;
                    }
                }
            }

            for (GpuTrafficStage stage : stages) {
                if (isUploadStage(stage)) {
                    continue;
                }
                for (QueuedCommand command : slotQueues.queue(stage)) {
                    if (command.owner == owner) {
                        pending++;
                    }
                }
            }
        }
        return pending;
    }

    private static int pendingStageCount(GpuTrafficStage stage) {
        return Math.max(0, PENDING_STAGE_COUNTS[stage.ordinal()].get());
    }

    private static boolean isUploadStage(GpuTrafficStage stage) {
        return stage == GpuTrafficStage.SECTION_UPLOAD || stage == GpuTrafficStage.SECTION_INDEX_UPLOAD;
    }

    private static boolean containsUploadStage(GpuTrafficStage... stages) {
        for (GpuTrafficStage stage : stages) {
            if (isUploadStage(stage)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesAnyStage(GpuTrafficStage candidate, GpuTrafficStage... stages) {
        for (GpuTrafficStage stage : stages) {
            if (candidate == stage) {
                return true;
            }
        }
        return false;
    }

    private static void incrementStage(GpuTrafficStage stage) {
        PENDING_STAGE_COUNTS[stage.ordinal()].incrementAndGet();
    }

    private static void decrementStage(GpuTrafficStage stage) {
        PENDING_STAGE_COUNTS[stage.ordinal()].decrementAndGet();
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void sneakyThrow(Throwable throwable) throws T {
        throw (T)throwable;
    }

    private record QueuedCommand(GpuTrafficStage stage, Object owner, Runnable action, CompletableFuture<Void> future) {
    }

    private static final class SlotQueues {
        private final ConcurrentLinkedQueue<QueuedCommand>[] queues;
        private final ConcurrentLinkedQueue<QueuedCommand> uploadQueue;

        private SlotQueues() {
            this.queues = Arrays.stream(GpuTrafficStage.values())
                .map(stage -> new ConcurrentLinkedQueue<QueuedCommand>())
                .toArray(ConcurrentLinkedQueue[]::new);
            this.uploadQueue = new ConcurrentLinkedQueue<>();
        }

        private ConcurrentLinkedQueue<QueuedCommand> queue(GpuTrafficStage stage) {
            return this.queues[stage.ordinal()];
        }

        private ConcurrentLinkedQueue<QueuedCommand> uploadQueue() {
            return this.uploadQueue;
        }
    }
}
