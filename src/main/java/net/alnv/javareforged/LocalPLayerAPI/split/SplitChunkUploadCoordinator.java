package net.alnv.javareforged.LocalPLayerAPI.split;

import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextExecution;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextManager;

public final class SplitChunkUploadCoordinator {
    private static final Queue<UploadJob> PENDING_UPLOADS = new ConcurrentLinkedQueue<>();
    private static final AtomicInteger PENDING_UPLOAD_COUNT = new AtomicInteger();
    private static final long SPLIT_UPLOAD_BUDGET_NANOS = TimeUnit.MILLISECONDS.toNanos(3L);
    private static final int SPLIT_MAX_UPLOADS_PER_DRAIN = 48;

    private SplitChunkUploadCoordinator() {
    }

    public static CompletableFuture<Void> enqueueUpload(Object owner, Runnable action) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(action, "action");

        CompletableFuture<Void> future = new CompletableFuture<>();
        PENDING_UPLOADS.add(new UploadJob(owner, action, future));
        PENDING_UPLOAD_COUNT.incrementAndGet();
        return future;
    }

    public static void drainUploadsForCurrentPass() {
        if (PENDING_UPLOAD_COUNT.get() <= 0) {
            return;
        }

        if (!isSplitActive()) {
            drainAll();
            return;
        }

        Integer currentContextId = ClientContextExecution.currentContextId();
        if (currentContextId == null || currentContextId != ClientContextManager.PRIMARY_CLIENT_CONTEXT_ID) {
            return;
        }

        long start = System.nanoTime();
        int drained = 0;
        while (drained < SPLIT_MAX_UPLOADS_PER_DRAIN && System.nanoTime() - start < SPLIT_UPLOAD_BUDGET_NANOS) {
            UploadJob job = pollJob();
            if (job == null) {
                return;
            }

            runJob(job);
            drained++;
        }
    }

    public static void cancelDispatcher(Object owner) {
        if (PENDING_UPLOAD_COUNT.get() <= 0) {
            return;
        }

        PENDING_UPLOADS.removeIf(job -> {
            if (job.owner != owner) {
                return false;
            }

            if (job.future.complete(null)) {
                PENDING_UPLOAD_COUNT.decrementAndGet();
            }
            return true;
        });
    }

    public static int pendingUploads() {
        return Math.max(0, PENDING_UPLOAD_COUNT.get());
    }

    public static boolean hasNoPendingUploads() {
        return pendingUploads() == 0;
    }

    private static boolean isSplitActive() {
        return ClientContextFlags.VISIBLE_CONTEXT_COUNT > 1;
    }

    private static void drainAll() {
        UploadJob job;
        while ((job = pollJob()) != null) {
            runJob(job);
        }
    }

    private static UploadJob pollJob() {
        UploadJob job = PENDING_UPLOADS.poll();
        if (job != null) {
            PENDING_UPLOAD_COUNT.decrementAndGet();
        }
        return job;
    }

    private static void runJob(UploadJob job) {
        try {
            job.action.run();
            job.future.complete(null);
        } catch (Throwable throwable) {
            job.future.completeExceptionally(throwable);
        }
    }

    private record UploadJob(Object owner, Runnable action, CompletableFuture<Void> future) {
    }
}
