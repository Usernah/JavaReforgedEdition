package net.alnv.javareforged.bootstrap;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class EarlyWindowVideoPlayer implements Closeable {
    private static final Logger LOGGER = LoggerFactory.getLogger("JAVAREFORGED_EARLYWINDOW_VIDEO");
    private static final Object EXTRACTION_LOCK = new Object();
    private static final boolean FFmpeg_AVAILABLE = initializeFFmpeg();

    private final String resourcePath;
    private final boolean loopEnabled;
    private final int loopFadeMillis;
    private final boolean forceExtractOnCreate;
    private final ExecutorService executor;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicReference<DecodedFrame> pendingFrame = new AtomicReference<>();

    private volatile int videoWidth;
    private volatile int videoHeight;
    private volatile boolean ready;
    private File videoFile;
    private @Nullable DecodedFrame firstFrameSnapshot;
    private @Nullable DecodedFrame lastFrameSnapshot;

    EarlyWindowVideoPlayer(String resourcePath, boolean loopEnabled, int loopFadeMillis, boolean forceExtractOnCreate) {
        if (!FFmpeg_AVAILABLE) {
            throw new IllegalStateException("FFmpeg is not available for the JavaReforged early window");
        }
        this.resourcePath = resourcePath;
        this.loopEnabled = loopEnabled;
        this.loopFadeMillis = Math.max(0, loopFadeMillis);
        this.forceExtractOnCreate = forceExtractOnCreate;
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread thread = Executors.defaultThreadFactory().newThread(r);
            thread.setDaemon(true);
            thread.setName("javareforged-earlywindow-video");
            return thread;
        });
        this.executor.submit(this::decodeLoop);
    }

    private static boolean initializeFFmpeg() {
        try {
            FFmpegFrameGrabber.tryLoad();
            return true;
        } catch (Throwable throwable) {
            LOGGER.warn("FFmpeg is unavailable for the JavaReforged early-window video background", throwable);
            return false;
        }
    }

    private void decodeLoop() {
        try {
            this.videoFile = extractVideo();
            if (this.videoFile == null) {
                LOGGER.warn("Unable to resolve the early-window video resource {}", this.resourcePath);
                this.running.set(false);
                return;
            }
            runGrabber();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (Throwable throwable) {
            if (this.running.get()) {
                LOGGER.warn("Failed to decode the JavaReforged early-window video background", throwable);
            }
        } finally {
            this.ready = false;
            this.running.set(false);
        }
    }

    private void runGrabber() throws Exception {
        FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(this.videoFile);
        try {
            grabber.setPixelFormat(avutil.AV_PIX_FMT_RGBA);
            grabber.start();

            this.videoWidth = grabber.getImageWidth();
            this.videoHeight = grabber.getImageHeight();
            this.ready = this.videoWidth > 0 && this.videoHeight > 0;
            double frameRate = grabber.getFrameRate() > 0.0D ? grabber.getFrameRate() : 30.0D;

            while (this.running.get()) {
                long frameStart = System.nanoTime();
                Frame frame = grabber.grabImage();
                if (frame == null) {
                    if (!this.loopEnabled) {
                        return;
                    }
                    playLoopFade(frameRate);
                    grabber.setTimestamp(0);
                    continue;
                }

                if (frame.image == null || frame.image.length == 0 || !(frame.image[0] instanceof ByteBuffer source)) {
                    sleepForFrameBudget(frameStart, frameRate);
                    continue;
                }

                DecodedFrame decodedFrame = copyFrame(source, this.videoWidth, this.videoHeight);
                cacheLoopFrames(decodedFrame);
                publishFrame(decodedFrame);
                sleepForFrameBudget(frameStart, frameRate);
            }
        } finally {
            try {
                grabber.stop();
            } catch (Exception exception) {
                LOGGER.debug("Failed to stop the early-window video grabber cleanly", exception);
            }
            try {
                grabber.close();
            } catch (Exception exception) {
                LOGGER.debug("Failed to close the early-window video grabber cleanly", exception);
            }
        }
    }

    private void sleepForFrameBudget(long frameStart, double frameRate) throws InterruptedException {
        if (frameRate <= 0.0D) {
            return;
        }
        long targetFrameTime = Math.max(1L, Math.round(1000.0D / frameRate));
        long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - frameStart);
        if (targetFrameTime > elapsed) {
            Thread.sleep(targetFrameTime - elapsed);
        }
    }

    private @Nullable File extractVideo() throws IOException {
        Path cacheDirectory = Path.of(System.getProperty("java.io.tmpdir"), "javareforged-earlywindow-video");
        Files.createDirectories(cacheDirectory);
        String fileName = Path.of(this.resourcePath).getFileName().toString();
        Path target = cacheDirectory.resolve(Integer.toUnsignedString(this.resourcePath.hashCode()) + "_" + fileName);

        synchronized (EXTRACTION_LOCK) {
            if (this.forceExtractOnCreate || Files.notExists(target)) {
                try (InputStream inputStream = Objects.requireNonNull(
                        EarlyWindowVideoPlayer.class.getClassLoader().getResourceAsStream(this.resourcePath),
                        "Unable to find video resource " + this.resourcePath)) {
                    Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        return target.toFile();
    }

    private void cacheLoopFrames(DecodedFrame decodedFrame) {
        if (this.loopFadeMillis <= 0) {
            return;
        }
        if (this.firstFrameSnapshot == null) {
            this.firstFrameSnapshot = decodedFrame.copy();
        }

        DecodedFrame replacement = decodedFrame.copy();
        DecodedFrame old = this.lastFrameSnapshot;
        this.lastFrameSnapshot = replacement;
        if (old != null) {
            old.close();
        }
    }

    private void playLoopFade(double frameRate) throws InterruptedException {
        if (this.loopFadeMillis <= 0 || this.firstFrameSnapshot == null || this.lastFrameSnapshot == null) {
            return;
        }

        int steps = Math.max(2, (int) Math.round((this.loopFadeMillis / 1000.0D) * frameRate));
        long frameDelay = Math.max(1L, Math.round(1000.0D / (frameRate > 0.0D ? frameRate : 30.0D)));
        for (int index = 1; index <= steps && this.running.get(); index++) {
            float alpha = index / (float) steps;
            publishFrame(this.lastFrameSnapshot.blendTo(this.firstFrameSnapshot, alpha));
            Thread.sleep(frameDelay);
        }
    }

    private void publishFrame(DecodedFrame decodedFrame) {
        DecodedFrame previous = this.pendingFrame.getAndSet(decodedFrame);
        if (previous != null) {
            previous.close();
        }
    }

    private static DecodedFrame copyFrame(ByteBuffer source, int width, int height) {
        ByteBuffer copy = MemoryUtil.memAlloc(source.remaining());
        ByteBuffer duplicate = source.duplicate();
        duplicate.rewind();
        copy.put(duplicate);
        copy.flip();
        return new DecodedFrame(width, height, copy);
    }

    @Nullable
    DecodedFrame drainFrame() {
        return this.pendingFrame.getAndSet(null);
    }

    boolean isReady() {
        return this.ready;
    }

    int videoWidth() {
        return this.videoWidth;
    }

    int videoHeight() {
        return this.videoHeight;
    }

    @Override
    public void close() {
        this.ready = false;
        this.running.set(false);
        this.executor.shutdownNow();
        try {
            this.executor.awaitTermination(500L, TimeUnit.MILLISECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }

        DecodedFrame frame = this.pendingFrame.getAndSet(null);
        if (frame != null) {
            frame.close();
        }
        closeSnapshot(this.firstFrameSnapshot);
        this.firstFrameSnapshot = null;
        closeSnapshot(this.lastFrameSnapshot);
        this.lastFrameSnapshot = null;
    }

    private void closeSnapshot(@Nullable DecodedFrame frame) {
        if (frame != null) {
            frame.close();
        }
    }

    static final class DecodedFrame implements Closeable {
        private final int width;
        private final int height;
        private final ByteBuffer pixels;

        private DecodedFrame(int width, int height, ByteBuffer pixels) {
            this.width = width;
            this.height = height;
            this.pixels = pixels;
        }

        int width() {
            return this.width;
        }

        int height() {
            return this.height;
        }

        ByteBuffer pixels() {
            return this.pixels.duplicate();
        }

        DecodedFrame copy() {
            ByteBuffer copy = MemoryUtil.memAlloc(this.pixels.capacity());
            ByteBuffer duplicate = this.pixels.duplicate();
            duplicate.clear();
            copy.put(duplicate);
            copy.flip();
            return new DecodedFrame(this.width, this.height, copy);
        }

        DecodedFrame blendTo(DecodedFrame nextFrame, float alpha) {
            ByteBuffer blended = MemoryUtil.memAlloc(this.pixels.capacity());
            for (int index = 0; index < this.pixels.capacity(); index += 4) {
                int r = lerp(this.pixels.get(index) & 0xFF, nextFrame.pixels.get(index) & 0xFF, alpha);
                int g = lerp(this.pixels.get(index + 1) & 0xFF, nextFrame.pixels.get(index + 1) & 0xFF, alpha);
                int b = lerp(this.pixels.get(index + 2) & 0xFF, nextFrame.pixels.get(index + 2) & 0xFF, alpha);
                int a = lerp(this.pixels.get(index + 3) & 0xFF, nextFrame.pixels.get(index + 3) & 0xFF, alpha);
                blended.put(index, (byte) r);
                blended.put(index + 1, (byte) g);
                blended.put(index + 2, (byte) b);
                blended.put(index + 3, (byte) a);
            }
            return new DecodedFrame(this.width, this.height, blended);
        }

        private static int lerp(int from, int to, float alpha) {
            return from + Math.round((to - from) * alpha);
        }

        @Override
        public void close() {
            MemoryUtil.memFree(this.pixels);
        }
    }
}
