package net.alnv.javareforged.multilocalplayer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import net.alnv.javareforged.multilocalplayer.MultiLocalPlayerLayout.ViewportRect;
import net.alnv.javareforged.multilocalplayer.MultiLocalPlayerProcessLauncher.LaunchedChildProcess;
import net.alnv.javareforged.multilocalplayer.MultiLocalPlayerShellWindow.SlotViewport;
import net.alnv.javareforged.multilocalplayer.platform.WindowEmbedBackend;
import net.alnv.javareforged.multilocalplayer.platform.WindowEmbedBackend.HostWindow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MultiLocalPlayerCoordinator {
    private static final Logger LOGGER = LoggerFactory.getLogger(MultiLocalPlayerCoordinator.class);
    private static final AtomicBoolean STARTED = new AtomicBoolean(false);

    private final MultiLocalPlayerConfig config;
    private final WindowEmbedBackend embedBackend;
    private final MultiLocalPlayerProcessLauncher processLauncher;
    private final List<TrackedChild> children = new ArrayList<>();
    private final long hostPid;
    private MultiLocalPlayerShellWindow shellWindow;
    private long hostWindowHandle;
    private boolean hostEmbedded;
    private ScheduledExecutorService executor;

    private MultiLocalPlayerCoordinator(MultiLocalPlayerConfig config) {
        this.config = config;
        this.embedBackend = WindowEmbedBackend.create();
        this.processLauncher = new MultiLocalPlayerProcessLauncher();
        this.hostPid = ProcessHandle.current().pid();
    }

    public static void startIfConfigured() {
        MultiLocalPlayerConfig config = MultiLocalPlayerConfig.fromSystemProperties();
        if (!config.enabled()) {
            return;
        }
        if (!STARTED.compareAndSet(false, true)) {
            return;
        }
        new MultiLocalPlayerCoordinator(config).start();
    }

    private void start() {
        if (!this.embedBackend.isSupported()) {
            LOGGER.warn("MultiLocalPlayer coordinator is enabled but no window embedding backend is available for this OS");
            return;
        }

        HostWindow hostWindow = this.embedBackend.findHostWindow(this.hostPid);
        if (hostWindow == null) {
            LOGGER.warn("MultiLocalPlayer coordinator could not locate the host Minecraft window");
            return;
        }

        this.hostWindowHandle = hostWindow.handle();
        this.shellWindow = MultiLocalPlayerShellWindow.create(
                this.config.totalInstances(),
                hostWindow.x(),
                hostWindow.y(),
                hostWindow.width(),
                hostWindow.height()
        );

        for (LaunchedChildProcess child : this.processLauncher.launchChildren(this.config)) {
            this.children.add(new TrackedChild(child.slot(), child.process()));
        }

        this.executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "javareforged-multilocalplayer");
            thread.setDaemon(true);
            return thread;
        });
        this.executor.scheduleWithFixedDelay(this::tick, this.config.pollIntervalMs(), this.config.pollIntervalMs(), TimeUnit.MILLISECONDS);
    }

    private void tick() {
        try {
            if (this.shellWindow == null) {
                return;
            }

            this.updateHostSlot();

            for (TrackedChild child : this.children) {
                if (!child.process.isAlive()) {
                    if (!child.exitedLogged) {
                        child.exitedLogged = true;
                        LOGGER.warn("Split child JVM {} exited before it could be embedded", child.slot);
                    }
                    continue;
                }

                if (child.windowHandle == 0L) {
                    Long windowHandle = this.embedBackend.findTopLevelWindow(child.process.pid());
                    if (windowHandle != null) {
                        child.windowHandle = windowHandle;
                        this.attachToSlot(child.slot, child.windowHandle);
                        child.embedded = true;
                        LOGGER.info("Embedded split child JVM {} into shell window", child.slot);
                    }
                }

                if (child.windowHandle != 0L) {
                    if (!child.embedded) {
                        this.attachToSlot(child.slot, child.windowHandle);
                        child.embedded = true;
                        LOGGER.info("Embedded split child JVM {} into shell window", child.slot);
                    } else {
                        this.moveWithinSlot(child.slot, child.windowHandle);
                    }
                }
            }
        } catch (Exception exception) {
            LOGGER.error("Failed to update embedded split child windows", exception);
        }
    }

    private void updateHostSlot() {
        if (this.hostWindowHandle == 0L) {
            return;
        }

        if (!this.hostEmbedded) {
            this.attachToSlot(0, this.hostWindowHandle);
            this.hostEmbedded = true;
            LOGGER.info("Embedded host Minecraft window into shell window");
            return;
        }

        this.moveWithinSlot(0, this.hostWindowHandle);
    }

    private void attachToSlot(int slot, long childWindowHandle) {
        SlotViewport slotViewport = this.shellWindow.slotViewport(slot);
        if (slotViewport == null) {
            return;
        }

        ViewportRect bounds = new ViewportRect(0, 0, slotViewport.width(), slotViewport.height());
        this.embedBackend.attachChild(slotViewport.handle(), childWindowHandle, bounds);
    }

    private void moveWithinSlot(int slot, long childWindowHandle) {
        SlotViewport slotViewport = this.shellWindow.slotViewport(slot);
        if (slotViewport == null) {
            return;
        }

        ViewportRect bounds = new ViewportRect(0, 0, slotViewport.width(), slotViewport.height());
        this.embedBackend.moveChild(childWindowHandle, bounds);
    }

    private static final class TrackedChild {
        private final int slot;
        private final Process process;
        private long windowHandle;
        private boolean embedded;
        private boolean exitedLogged;

        private TrackedChild(int slot, Process process) {
            this.slot = slot;
            this.process = process;
        }
    }
}
