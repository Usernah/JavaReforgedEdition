package net.alnv.javareforged.utils;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.alnv.reforgedapi.API.render.Render;
import net.alnv.reforgedapi.API.utils.ResLoader;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static net.alnv.javareforged.Javareforged.MODID;

public class VideoRenderer {

    private DynamicTexture dynamicTexture;
    private ResLoader textureLoader;
    private final ResourceLocation textureLocation;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private final AtomicReference<NativeImage> frameToUpload = new AtomicReference<>();

    private int videoWidth;
    private int videoHeight;
    private File videoFile;

    // Bloque estático para forzar la carga de las clases de FFmpeg
    static {
        try {
            // Esto fuerza al ClassLoader a cargar las clases y sus dependencias nativas
            Class.forName("org.bytedeco.ffmpeg.global.avutil");
            Class.forName("org.bytedeco.ffmpeg.global.avcodec");
            Class.forName("org.bytedeco.ffmpeg.global.avformat");
            Class.forName("org.bytedeco.ffmpeg.global.swscale");
            FFmpegFrameGrabber.tryLoad();
        } catch (Throwable t) {
            System.err.println("Error fatal al precargar las librerías nativas de FFmpeg.");
            t.printStackTrace();
        }
    }


    public VideoRenderer(String resourcePath) {
        // Nombre único para evitar colisiones en el TextureManager
        this.textureLocation = ResourceLocation.fromNamespaceAndPath("javareforged", "video_" + System.currentTimeMillis());
        this.isRunning.set(true);
        // Iniciamos la extracción y carga en segundo plano
        executor.submit(() -> {
            this.videoFile = extractVideo(resourcePath);
            if (this.videoFile != null) {
                initGrabber();
            } else {
                System.err.println("VideoRenderer: No se pudo cargar el video: " + resourcePath);
                isRunning.set(false);
            }
        });
    }

    private File extractVideo(String resourcePath) {
        try {
            ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(MODID, resourcePath);
            Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(loc);

            if (resource.isPresent()) {
                File tempDir = new File(Minecraft.getInstance().gameDirectory, "temp_videos");
                if (!tempDir.exists()) {
                    tempDir.mkdirs();
                    // Ocultar carpeta en Windows para que no moleste
                    try {
                        Path path = tempDir.toPath();
                        Files.setAttribute(path, "dos:hidden", true);
                        Files.setAttribute(path, "dos:system", true);
                    } catch (Exception ignored) {}
                }

                // Usamos el nombre del archivo original
                String fileName = new File(resourcePath).getName();
                File targetFile = new File(tempDir, fileName);

                // Solo extraer si no existe (caché simple)
                if (!targetFile.exists()) {
                    try (InputStream in = resource.get().open();
                         FileOutputStream out = new FileOutputStream(targetFile)) {
                        byte[] buffer = new byte[4096];
                        int read;
                        while ((read = in.read(buffer)) != -1) {
                            out.write(buffer, 0, read);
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
            // El grabber se manejará manualmente para tener control sobre stop() en el catch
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
                        grabber.setTimestamp(0);
                        continue;
                    }

                    if (frame.image != null && frame.image.length > 0) {
                        java.nio.ByteBuffer buffer = (java.nio.ByteBuffer) frame.image[0];
                        buffer.rewind();

                        NativeImage img = new NativeImage(videoWidth, videoHeight, false);
                        // Copia directa de memoria (Más rápido que el loop for)
                        // Si prefieres tu loop for, ponlo aquí, pero img.setPixelRGBA es lento.
                        for (int y = 0; y < videoHeight; y++) {
                            for (int x = 0; x < videoWidth; x++) {
                                int r = buffer.get() & 0xFF;
                                int g = buffer.get() & 0xFF;
                                int b = buffer.get() & 0xFF;
                                int a = buffer.get() & 0xFF;
                                img.setPixelRGBA(x, y, (a << 24) | (b << 16) | (g << 8) | r);
                            }
                        }

                        NativeImage old = frameToUpload.getAndSet(img);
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
                if (grabber != null) {
                    try {
                        grabber.stop();
                    } catch (Exception ex) {
                        System.err.println("Error al intentar detener el grabber después de una excepción.");
                        ex.printStackTrace();
                    }
                }
            }
        } catch (Throwable t) {
            // Este es el catch importante. Capturará errores de enlace (UnsatisfiedLinkError)
            System.err.println("¡¡¡ERROR GRAVE!!! No se pudo inicializar FFmpegFrameGrabber.");
            System.err.println("Esto usualmente significa que las librerías nativas (.dll, .so) no se encontraron o no son compatibles.");
            t.printStackTrace();
        }
    }

    public void render(GuiGraphics gui, int screenWidth, int screenHeight) {
        if (!isRunning.get()) return;

        NativeImage img = frameToUpload.getAndSet(null);

        if (img != null) {
            // Sincronización con el hilo de renderizado
            if (dynamicTexture == null) {
                dynamicTexture = new DynamicTexture(img);
                Minecraft.getInstance().getTextureManager().register(textureLocation, dynamicTexture);
                textureLoader = new ResLoader(textureLocation);
            } else {
                // Si la textura existe pero fue invalidada (por el error GL), la recreamos
                try {
                    dynamicTexture.setPixels(img);
                    dynamicTexture.upload();
                } catch (Exception e) {
                    // Si falla el upload, forzamos recreación total en el siguiente frame
                    dynamicTexture.close();
                    dynamicTexture = null;
                }
            }
            // MUY IMPORTANTE: En 1.21.1, setPixels NO cierra la imagen que le pasas.
            // Debes cerrarla tú para liberar la memoria nativa después del upload.
            img.close();
        }

        if (textureLoader != null && dynamicTexture != null && dynamicTexture.getPixels() != null) {
            float scale = Math.max((float)screenWidth / videoWidth, (float)screenHeight / videoHeight);
            int rw = (int)(videoWidth * scale);
            int rh = (int)(videoHeight * scale);
            int x = (screenWidth - rw) / 2;
            int y = (screenHeight - rh) / 2;

            RenderSystem.enableBlend();
            // Forzar el bind de la textura para evitar que se pierda al cambiar de GUI
            RenderSystem.setShaderTexture(0, textureLocation);
            Render.Texture(gui, textureLoader, x, y, rw, rh);
        }
    }

    public void close() {
        // Solo llamamos a esto cuando REALMENTE queremos destruir el video,
        // no solo cuando la pantalla se oculta momentáneamente.
        isRunning.set(false);
        executor.shutdown();

        // Ejecutar la limpieza en el hilo de renderizado para evitar errores de GL
        RenderSystem.recordRenderCall(() -> {
            if (dynamicTexture != null) {
                dynamicTexture.close();
                Minecraft.getInstance().getTextureManager().release(textureLocation);
                dynamicTexture = null;
            }
            NativeImage pending = frameToUpload.getAndSet(null);
            if (pending != null) pending.close();
        });
    }
}
