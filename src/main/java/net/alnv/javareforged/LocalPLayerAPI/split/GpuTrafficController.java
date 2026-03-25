package net.alnv.javareforged.LocalPLayerAPI.split;

import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextManager;

public final class GpuTrafficController {
    private static final int MAX_UPLOADS_PER_SLOT_PER_FRAME = 8;
    private static final int MAX_SHARED_TERRAIN_UPLOADS_PER_FRAME = 16;
    private static final SlotQueues[] SLOT_QUEUES = new SlotQueues[ClientContextManager.MAX_CLIENT_CONTEXTS];
    private static final ConcurrentLinkedQueue<QueuedCommand> SHARED_TERRAIN_UPLOAD_QUEUE = new ConcurrentLinkedQueue<>();
    private static final AtomicInteger[] PENDING_STAGE_COUNTS = new AtomicInteger[GpuTrafficStage.values().length];
    private static final boolean[] PREPARED_SLOTS = new boolean[ClientContextManager.MAX_CLIENT_CONTEXTS];
    private static final int[] REMAINING_SLOT_UPLOAD_BUDGETS = new int[ClientContextManager.MAX_CLIENT_CONTEXTS];
    private static final ThreadLocal<Integer> ACTIVE_SLOT = new ThreadLocal<>();
    private static final ThreadLocal<Integer> EXECUTING_SLOT = new ThreadLocal<>();
    private static final ThreadLocal<GpuTrafficStage> EXECUTING_STAGE = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> PREPARATION_PHASE = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static volatile boolean frameActive;
    private static int remainingSharedTerrainUploadBudget;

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
        Arrays.fill(PREPARED_SLOTS, false);
        Arrays.fill(REMAINING_SLOT_UPLOAD_BUDGETS, MAX_UPLOADS_PER_SLOT_PER_FRAME);
        PREPARATION_PHASE.remove();
        remainingSharedTerrainUploadBudget = MAX_SHARED_TERRAIN_UPLOADS_PER_FRAME;
        frameActive = visibleSlots != null && visibleSlots.length > 1;
    }

    public static void endFrame() {
        ACTIVE_SLOT.remove();
        Arrays.fill(PREPARED_SLOTS, false);
        Arrays.fill(REMAINING_SLOT_UPLOAD_BUDGETS, 0);
        PREPARATION_PHASE.remove();
        remainingSharedTerrainUploadBudget = 0;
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
        drainBufferBatchesForSlot(clientContextId);
        drainUploadsForSlot(clientContextId);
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

    public static void beginPreparationPhase(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            PREPARATION_PHASE.remove();
            return;
        }

        PREPARATION_PHASE.set(Boolean.TRUE);
    }

    public static void endPreparationPhase(int clientContextId) {
        PREPARATION_PHASE.remove();
        if (ClientContextManager.isValidClientContextId(clientContextId)) {
            PREPARED_SLOTS[clientContextId] = true;
        }
    }

    public static boolean isPreparationPhase() {
        return Boolean.TRUE.equals(PREPARATION_PHASE.get());
    }

    public static boolean shouldSkipPreparedTerrainSetup(int clientContextId) {
        return ClientContextManager.isValidClientContextId(clientContextId)
            && isArbiterActive()
            && !isPreparationPhase()
            && PREPARED_SLOTS[clientContextId];
    }

    public static boolean shouldDeferChunkUploads() {
        return isArbiterActive() && ACTIVE_SLOT.get() != null;
    }

    public static void enqueue(int clientContextId, GpuTrafficStage stage, Object owner, Runnable action) {
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(action, "action");
        if (stage != GpuTrafficStage.BUFFER_BATCH) {
            throw new IllegalArgumentException("GpuTrafficController.enqueue only supports BUFFER_BATCH: " + stage);
        }

        int slotId = normalizeSlotId(clientContextId);
        if (!isArbiterActive() || isExecutingStage(slotId, stage)) {
            action.run();
            return;
        }

        SLOT_QUEUES[slotId].bufferBatchQueue().add(new QueuedCommand(stage, owner, action, null, () -> true, () -> {}));
        incrementStage(stage);
    }

    public static CompletableFuture<Void> enqueueFuture(int clientContextId, GpuTrafficStage stage, Object owner, Runnable action) {
        return enqueueFuture(clientContextId, stage, owner, action, () -> true, () -> {});
    }

    public static CompletableFuture<Void> enqueueFuture(
        int clientContextId,
        GpuTrafficStage stage,
        Object owner,
        Runnable action,
        CommandValidator validator,
        Runnable discardAction
    ) {
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(validator, "validator");
        Objects.requireNonNull(discardAction, "discardAction");
        if (!isUploadStage(stage)) {
            throw new IllegalArgumentException("GpuTrafficController.enqueueFuture only supports upload stages: " + stage);
        }

        int slotId = normalizeSlotId(clientContextId);
        CompletableFuture<Void> future = new CompletableFuture<>();
        if (!isArbiterActive() || isExecutingStage(slotId, stage)) {
            try {
                action.run();
                future.complete(null);
            } catch (Throwable throwable) {
                future.completeExceptionally(throwable);
                sneakyThrow(throwable);
            }
            return future;
        }

        SLOT_QUEUES[slotId].uploadQueue().add(new QueuedCommand(stage, owner, action, future, validator, discardAction));
        incrementStage(stage);
        return future;
    }

    public static CompletableFuture<Void> enqueueSharedTerrainUpload(GpuTrafficStage stage, Object owner, Runnable action) {
        return enqueueSharedTerrainUpload(stage, owner, action, () -> true, () -> {});
    }

    public static CompletableFuture<Void> enqueueSharedTerrainUpload(
        GpuTrafficStage stage,
        Object owner,
        Runnable action,
        CommandValidator validator,
        Runnable discardAction
    ) {
        Objects.requireNonNull(stage, "stage");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(validator, "validator");
        Objects.requireNonNull(discardAction, "discardAction");
        if (!isUploadStage(stage)) {
            throw new IllegalArgumentException("Shared terrain queue only supports upload stages: " + stage);
        }

        CompletableFuture<Void> future = new CompletableFuture<>();
        SHARED_TERRAIN_UPLOAD_QUEUE.add(new QueuedCommand(stage, owner, action, future, validator, discardAction));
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

    public static void drainUploadsForSlot(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }

        ConcurrentLinkedQueue<QueuedCommand> queue = SLOT_QUEUES[clientContextId].uploadQueue();
        int remainingBudget = isArbiterActive() ? REMAINING_SLOT_UPLOAD_BUDGETS[clientContextId] : Integer.MAX_VALUE;
        while (remainingBudget > 0) {
            QueuedCommand command = queue.peek();
            if (command == null) {
                break;
            }

            if (!command.validator.shouldRun()) {
                queue.poll();
                decrementStage(command.stage);
                discardCommand(command);
                continue;
            }

            queue.poll();
            decrementStage(command.stage);
            runCommand(clientContextId, command.stage, command);
            remainingBudget--;
        }

        if (isArbiterActive()) {
            REMAINING_SLOT_UPLOAD_BUDGETS[clientContextId] = remainingBudget;
        }
    }

    public static void drainSharedTerrainUploads() {
        int remainingBudget = isArbiterActive() ? remainingSharedTerrainUploadBudget : Integer.MAX_VALUE;
        while (remainingBudget > 0) {
            QueuedCommand command = SHARED_TERRAIN_UPLOAD_QUEUE.peek();
            if (command == null) {
                break;
            }

            if (!command.validator.shouldRun()) {
                SHARED_TERRAIN_UPLOAD_QUEUE.poll();
                decrementStage(command.stage);
                discardCommand(command);
                continue;
            }

            SHARED_TERRAIN_UPLOAD_QUEUE.poll();
            decrementStage(command.stage);
            runCommand(ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID, command.stage, command);
            remainingBudget--;
        }

        if (isArbiterActive()) {
            remainingSharedTerrainUploadBudget = remainingBudget;
        }
    }

    public static void cancelOwner(Object owner) {
        if (owner == null) {
            return;
        }

        SHARED_TERRAIN_UPLOAD_QUEUE.removeIf(command -> cancelCommand(owner, command));
        for (SlotQueues slotQueues : SLOT_QUEUES) {
            slotQueues.bufferBatchQueue().removeIf(command -> cancelCommand(owner, command));
            slotQueues.uploadQueue().removeIf(command -> cancelCommand(owner, command));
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

    private static boolean cancelCommand(Object owner, QueuedCommand command) {
        if (command.owner != owner) {
            return false;
        }

        decrementStage(command.stage);
        discardCommand(command);
        return true;
    }

    private static void drainBufferBatchesForSlot(int clientContextId) {
        if (!ClientContextManager.isValidClientContextId(clientContextId)) {
            return;
        }

        ConcurrentLinkedQueue<QueuedCommand> queue = SLOT_QUEUES[clientContextId].bufferBatchQueue();
        QueuedCommand command;
        while ((command = queue.poll()) != null) {
            decrementStage(command.stage);
            runCommand(clientContextId, command.stage, command);
        }
    }

    private static boolean isArbiterActive() {
        return frameActive && ClientContextFlags.VISIBLE_CONTEXT_COUNT > 1;
    }

    private static int normalizeSlotId(int clientContextId) {
        return ClientContextManager.isValidClientContextId(clientContextId)
            ? clientContextId
            : ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID;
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

    private static void discardCommand(QueuedCommand command) {
        try {
            command.discardAction.run();
            if (command.future != null) {
                command.future.complete(null);
            }
        } catch (Throwable throwable) {
            if (command.future != null) {
                command.future.completeExceptionally(throwable);
            }
            sneakyThrow(throwable);
        }
    }

    private static int pendingCommandsForOwner(Object owner, GpuTrafficStage... stages) {
        if (owner == null) {
            return 0;
        }

        int pending = 0;
        for (GpuTrafficStage stage : stages) {
            if (stage == GpuTrafficStage.BUFFER_BATCH) {
                for (SlotQueues slotQueues : SLOT_QUEUES) {
                    for (QueuedCommand command : slotQueues.bufferBatchQueue()) {
                        if (command.owner == owner) {
                            pending++;
                        }
                    }
                }
                continue;
            }

            if (isUploadStage(stage)) {
                for (QueuedCommand command : SHARED_TERRAIN_UPLOAD_QUEUE) {
                    if (command.owner == owner && command.stage == stage) {
                        pending++;
                    }
                }

                for (SlotQueues slotQueues : SLOT_QUEUES) {
                    for (QueuedCommand command : slotQueues.uploadQueue()) {
                        if (command.owner == owner && command.stage == stage) {
                            pending++;
                        }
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

    @FunctionalInterface
    public interface CommandValidator {
        boolean shouldRun();
    }

    private record QueuedCommand(
        GpuTrafficStage stage,
        Object owner,
        Runnable action,
        CompletableFuture<Void> future,
        CommandValidator validator,
        Runnable discardAction
    ) {
    }

    private static final class SlotQueues {
        private final ConcurrentLinkedQueue<QueuedCommand> bufferBatchQueue = new ConcurrentLinkedQueue<>();
        private final ConcurrentLinkedQueue<QueuedCommand> uploadQueue = new ConcurrentLinkedQueue<>();

        private ConcurrentLinkedQueue<QueuedCommand> bufferBatchQueue() {
            return this.bufferBatchQueue;
        }

        private ConcurrentLinkedQueue<QueuedCommand> uploadQueue() {
            return this.uploadQueue;
        }
    }
}
