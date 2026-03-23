package net.alnv.javareforged.util;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.alnv.javareforged.API.render.Render;
import net.alnv.javareforged.API.utils.ResLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static net.alnv.javareforged.Javareforged.MODID;

public class VideoRenderer {
    private static final boolean DISABLED = false;
    private static final Object EXTRACTION_LOCK = new Object();
    private static final int DEFAULT_LOOP_FADE_MS = 280;

    private final String resourcePath;
    private final boolean loopEnabled;
    private final int loopFadeMillis;
    private final boolean forceExtractOnCreate;

    private DynamicTexture dynamicTexture;
    private ResLoader textureLoader;
    private final ResourceLocation textureLocation;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private final AtomicBoolean hasFrame = new AtomicBoolean(false);
    private final AtomicReference<NativeImage> frameToUpload = new AtomicReference<>();

    private int videoWidth;
    private int videoHeight;
    private File videoFile;
    private NativeImage firstFrameSnapshot;
    private NativeImage lastFrameSnapshot;

    static {
        if (!DISABLED) {
            try {
                Class.forName("org.bytedeco.ffmpeg.global.avutil");
                Class.forName("org.bytedeco.ffmpeg.global.avcodec");
                Class.forName("org.bytedeco.ffmpeg.global.avformat");
                Class.forName("org.bytedeco.ffmpeg.global.swscale");
                FFmpegFrameGrabber.tryLoad();
            } catch (Throwable t) {
                System.err.println("Error fatal al precargar las librerias nativas de FFmpeg.");
                t.printStackTrace();
            }
        }
    }

    public VideoRenderer(String resourcePath) {
        this(new Builder(resourcePath));
    }

    private VideoRenderer(Builder builder) {
        this.resourcePath = builder.resourcePath;
        this.loopEnabled = builder.loopEnabled;
        this.loopFadeMillis = builder.loopFadeMillis;
        this.forceExtractOnCreate = builder.forceExtractOnCreate;
        this.textureLocation = ResourceLocation.fromNamespaceAndPath(
                MODID,
                "video_" + Integer.toUnsignedString(this.resourcePath.hashCode()) + "_" + System.nanoTime()
        );

        if (DISABLED) {
            this.isRunning.set(false);
            this.hasFrame.set(false);
            return;
        }

        this.isRunning.set(true);
        executor.submit(() -> {
            this.videoFile = extractVideo(this.resourcePath);
            if (this.videoFile != null) {
                initGrabber();
            } else {
                System.err.println("VideoRenderer: No se pudo cargar el video: " + this.resourcePath);
                isRunning.set(false);
            }
        });
    }

    public static Builder builder(String resourcePath) {
        return new Builder(resourcePath);
    }

    private File extractVideo(String resourcePath) {
        try {
            ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(MODID, resourcePath);
            Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(loc);

            if (resource.isPresent()) {
                File tempDir = new File(Minecraft.getInstance().gameDirectory, "temp_videos");
                if (!tempDir.exists()) {
                    tempDir.mkdirs();
                    try {
                        Path path = tempDir.toPath();
                        Files.setAttribute(path, "dos:hidden", true);
                        Files.setAttribute(path, "dos:system", true);
                    } catch (Exception ignored) {
                    }
                }

                String fileName = new File(resourcePath).getName();
                String cacheName = Integer.toUnsignedString(resourcePath.hashCode()) + "_" + fileName;
                File targetFile = new File(tempDir, cacheName);

                synchronized (EXTRACTION_LOCK) {
                    if (this.forceExtractOnCreate || !targetFile.exists()) {
                        try (InputStream in = resource.get().open();
                             FileOutputStream out = new FileOutputStream(targetFile, false)) {
                            byte[] buffer = new byte[8192];
                            int read;
                            while ((read = in.read(buffer)) != -1) {
                                out.write(buffer, 0, read);
                            }
                        }
                    }
                }
                return targetFile;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private void initGrabber() {
        try {
            FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(videoFile);
            try {
                grabber.setPixelFormat(org.bytedeco.ffmpeg.global.avutil.AV_PIX_FMT_RGBA);
                grabber.start();

                this.videoWidth = grabber.getImageWidth();
                this.videoHeight = grabber.getImageHeight();

                double frameRate = grabber.getFrameRate() > 0 ? grabber.getFrameRate() : 30;

                while (isRunning.get()) {
                    long startTime = System.currentTimeMillis();
                    Frame frame = grabber.grabImage();

                    if (frame == null) {
                        if (!loopEnabled) {
                            isRunning.set(false);
                            break;
                        }
                        playLoopFade(frameRate);
                        grabber.setTimestamp(0);
                        continue;
                    }

                    if (frame.image != null && frame.image.length > 0) {
                        ByteBuffer buffer = (ByteBuffer) frame.image[0];
                        buffer.rewind();

                        NativeImage decoded = decodeFrame(buffer, videoWidth, videoHeight);
                        cacheLoopFrames(decoded);
                        this.hasFrame.set(true);

                        NativeImage old = frameToUpload.getAndSet(decoded);
                        if (old != null) old.close();
                    }

                    long delay = (long) (1000 / frameRate);
                    long diff = System.currentTimeMillis() - startTime;
                    if (delay > diff) Thread.sleep(delay - diff);
                }

                grabber.stop();
            } catch (Exception e) {
                System.err.println("Error durante el procesamiento del video. Deteniendo el grabber.");
                e.printStackTrace();
                try {
                    grabber.stop();
                } catch (Exception ex) {
                    System.err.println("Error al detener el grabber despues de una excepcion.");
                    ex.printStackTrace();
                }
            }
        } catch (Throwable t) {
            System.err.println("ERROR GRAVE: No se pudo inicializar FFmpegFrameGrabber.");
            t.printStackTrace();
        }
    }

    private NativeImage decodeFrame(ByteBuffer buffer, int width, int height) {
        NativeImage img = new NativeImage(width, height, false);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int r = buffer.get() & 0xFF;
                int g = buffer.get() & 0xFF;
                int b = buffer.get() & 0xFF;
                int a = buffer.get() & 0xFF;
                img.setPixelRGBA(x, y, (a << 24) | (b << 16) | (g << 8) | r);
            }
        }
        return img;
    }

    private void cacheLoopFrames(NativeImage decodedFrame) {
        if (loopFadeMillis <= 0) {
            return;
        }

        if (firstFrameSnapshot == null) {
            firstFrameSnapshot = cloneImage(decodedFrame);
        }

        NativeImage newLast = cloneImage(decodedFrame);
        NativeImage oldLast = lastFrameSnapshot;
        lastFrameSnapshot = newLast;
        if (oldLast != null) {
            oldLast.close();
        }
    }

    private NativeImage cloneImage(NativeImage source) {
        NativeImage copy = new NativeImage(source.getWidth(), source.getHeight(), false);
        copy.copyFrom(source);
        return copy;
    }

    private void playLoopFade(double frameRate) throws InterruptedException {
        if (loopFadeMillis <= 0 || firstFrameSnapshot == null || lastFrameSnapshot == null) {
            return;
        }

        int steps = Math.max(2, (int) Math.round((loopFadeMillis / 1000.0D) * frameRate));
        long frameDelay = Math.max(1L, (long) (1000.0D / (frameRate > 0 ? frameRate : 30.0D)));

        for (int i = 1; i <= steps && isRunning.get(); i++) {
            float alpha = i / (float) steps;
            NativeImage blended = blendFrames(lastFrameSnapshot, firstFrameSnapshot, alpha);
            NativeImage old = frameToUpload.getAndSet(blended);
            if (old != null) {
                old.close();
            }
            Thread.sleep(frameDelay);
        }
    }

    private NativeImage blendFrames(NativeImage from, NativeImage to, float alpha) {
        int w = from.getWidth();
        int h = from.getHeight();
        NativeImage blended = new NativeImage(w, h, false);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int cFrom = from.getPixelRGBA(x, y);
                int cTo = to.getPixelRGBA(x, y);

                int r = lerp(cFrom & 0xFF, cTo & 0xFF, alpha);
                int g = lerp((cFrom >> 8) & 0xFF, (cTo >> 8) & 0xFF, alpha);
                int b = lerp((cFrom >> 16) & 0xFF, (cTo >> 16) & 0xFF, alpha);
                int a = lerp((cFrom >>> 24) & 0xFF, (cTo >>> 24) & 0xFF, alpha);

                blended.setPixelRGBA(x, y, (a << 24) | (b << 16) | (g << 8) | r);
            }
        }

        return blended;
    }

    private int lerp(int from, int to, float alpha) {
        return from + Math.round((to - from) * alpha);
    }

    public void render(GuiGraphics gui, int screenWidth, int screenHeight) {
        if (DISABLED) {
            return;
        }
        if (!isRunning.get()) return;

        NativeImage img = frameToUpload.getAndSet(null);

        if (img != null) {
            if (dynamicTexture == null) {
                dynamicTexture = new DynamicTexture(img);
                Minecraft.getInstance().getTextureManager().register(textureLocation, dynamicTexture);
                textureLoader = new ResLoader(textureLocation);
            } else {
                try {
                    dynamicTexture.setPixels(img);
                    dynamicTexture.upload();
                } catch (Exception e) {
                    dynamicTexture.close();
                    Minecraft.getInstance().getTextureManager().release(textureLocation);
                    dynamicTexture = null;
                    textureLoader = null;
                }
            }
            img.close();
        }

        if (textureLoader != null && dynamicTexture != null && dynamicTexture.getPixels() != null) {
            float scale = Math.max((float) screenWidth / videoWidth, (float) screenHeight / videoHeight);
            int rw = (int) (videoWidth * scale);
            int rh = (int) (videoHeight * scale);
            int x = (screenWidth - rw) / 2;
            int y = (screenHeight - rh) / 2;

            RenderSystem.enableBlend();
            RenderSystem.setShaderTexture(0, textureLocation);
            Render.Texture(gui, textureLoader, x, y, rw, rh);
        }
    }

    public boolean hasFrame() {
        if (DISABLED) {
            return false;
        }
        return this.hasFrame.get();
    }

    public void close() {
        isRunning.set(false);
        this.hasFrame.set(false);
        executor.shutdownNow();
        try {
            executor.awaitTermination(500, TimeUnit.MILLISECONDS);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }

        NativeImage first = firstFrameSnapshot;
        firstFrameSnapshot = null;
        if (first != null) first.close();

        NativeImage last = lastFrameSnapshot;
        lastFrameSnapshot = null;
        if (last != null) last.close();

        RenderSystem.recordRenderCall(() -> {
            if (dynamicTexture != null) {
                dynamicTexture.close();
                Minecraft.getInstance().getTextureManager().release(textureLocation);
                dynamicTexture = null;
                textureLoader = null;
            }
            NativeImage pending = frameToUpload.getAndSet(null);
            if (pending != null) pending.close();
        });
    }

    public static final class Builder {
        private final String resourcePath;
        private boolean loopEnabled = true;
        private int loopFadeMillis = 0;
        private boolean forceExtractOnCreate = true;

        public Builder(String resourcePath) {
            this.resourcePath = resourcePath;
        }

        public Builder loop(boolean enabled) {
            this.loopEnabled = enabled;
            return this;
        }

        public Builder loopFade() {
            return loopFade(DEFAULT_LOOP_FADE_MS);
        }

        public Builder loopFade(int milliseconds) {
            this.loopFadeMillis = Math.max(0, milliseconds);
            this.loopEnabled = true;
            return this;
        }

        public Builder forceExtract(boolean forceExtractOnCreate) {
            this.forceExtractOnCreate = forceExtractOnCreate;
            return this;
        }

        public VideoRenderer build() {
            return new VideoRenderer(this);
        }
    }
}
