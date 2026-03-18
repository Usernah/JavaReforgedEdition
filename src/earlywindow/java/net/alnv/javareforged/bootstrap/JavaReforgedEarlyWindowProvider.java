package net.alnv.javareforged.bootstrap;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL.createCapabilities;
import static org.lwjgl.opengl.GL32C.*;
import static org.lwjgl.stb.STBImage.*;
import static org.lwjgl.stb.STBTruetype.*;
import static org.lwjgl.system.MemoryUtil.NULL;

import java.awt.Desktop;
import java.io.Closeable;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.channels.Channels;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import joptsimple.OptionParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.fml.loading.ImmediateWindowHandler;
import net.neoforged.fml.loading.progress.ProgressMeter;
import net.neoforged.fml.loading.progress.StartupNotificationManager;
import net.neoforged.neoforgespi.earlywindow.ImmediateWindowProvider;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.BufferUtils;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.stb.STBTTAlignedQuad;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTTPackContext;
import org.lwjgl.stb.STBTTPackRange;
import org.lwjgl.stb.STBTTPackedchar;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.tinyfd.TinyFileDialogs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class JavaReforgedEarlyWindowProvider implements ImmediateWindowProvider {
    public static final String PROVIDER_NAME = "javareforged_earlywindow";

    private static final Logger LOGGER = LoggerFactory.getLogger("JAVAREFORGED_EARLYWINDOW");
    private static final String ERROR_URL = "https://links.neoforged.net/early-display-errors";
    private static final int LOGICAL_WIDTH = 950;
    private static final int LOGICAL_HEIGHT = 534;
    private static final float LAYOUT_REFERENCE_WIDTH = 950.0F;
    private static final float LAYOUT_REFERENCE_HEIGHT = 534.0F;
    private static final int SPINNER_FRAMES = 8;
    private static final long MIN_FRAME_TIME = TimeUnit.MILLISECONDS.toNanos(10);
    private static final long ANIMATION_FRAME_TIME = TimeUnit.MILLISECONDS.toNanos(60);
    private static final int[][] GL_VERSIONS = new int[][] {
            { 4, 6 }, { 4, 5 }, { 4, 4 }, { 4, 3 }, { 4, 2 }, { 4, 1 }, { 4, 0 }, { 3, 3 }, { 3, 2 }
    };
    private static final Palette PALETTE = new Palette(
            new Colour(22, 22, 23),
            new Colour(244, 239, 231),
            new Colour(247, 194, 96),
            new Colour(18, 27, 39),
            new Colour(43, 63, 84),
            new Colour(118, 136, 158),
            new Colour(6, 10, 16));
    private static final int TEX_LOGO = 0;
    private static final int TEX_EDITION = 1;
    private static final int TEX_SPINNER = 2;
    private static final int TEX_HEADLINE_FONT = 3;
    private static final int TEX_BODY_FONT = 4;

    private final Semaphore renderLock = new Semaphore(1);
    private final ReentrantLock crashLock = new ReentrantLock();
    private final AtomicBoolean initializationComplete = new AtomicBoolean(false);

    private ScheduledExecutorService renderScheduler;
    private ScheduledFuture<?> windowTick;
    private ScheduledFuture<?> initializationFuture;
    private Texture logoTexture;
    private Texture editionTexture;
    private Texture spinnerTexture;
    private ElementShader elementShader;
    private SimpleBufferBuilder buffer;
    private SimpleFont headlineFont;
    private SimpleFont bodyFont;
    private EarlyFramebuffer framebuffer;
    private long window;
    private int fbScale;
    private int fbWidth;
    private int fbHeight;
    private int winWidth;
    private int winHeight;
    private int winX;
    private int winY;
    private boolean maximized;
    private String glVersion = "3.2";
    private String minecraftVersion = "Minecraft";
    private String neoForgeVersion = "NeoForge";
    private Runnable repaintTick = () -> {};
    private long nextFrameTime;
    private long lastAnimationTick;
    private int frameCounter;
    @Override
    public String name() {
        return PROVIDER_NAME;
    }

    @Override
    public Runnable initialize(String[] arguments) {
        OptionParser parser = new OptionParser();
        var mcVersionOpt = parser.accepts("fml.mcVersion").withRequiredArg().ofType(String.class);
        var neoForgeVersionOpt = parser.accepts("fml.neoForgeVersion").withRequiredArg().ofType(String.class);
        var widthOpt = parser.accepts("width").withRequiredArg().ofType(Integer.class).defaultsTo(FMLConfig.getIntConfigValue(FMLConfig.ConfigValue.EARLY_WINDOW_WIDTH));
        var heightOpt = parser.accepts("height").withRequiredArg().ofType(Integer.class).defaultsTo(FMLConfig.getIntConfigValue(FMLConfig.ConfigValue.EARLY_WINDOW_HEIGHT));
        var maximizedOpt = parser.accepts("earlywindow.maximized");
        parser.allowsUnrecognizedOptions();
        var parsed = parser.parse(arguments);

        this.minecraftVersion = asciiOrDefault(parsed.valueOf(mcVersionOpt), "Minecraft");
        this.neoForgeVersion = asciiOrDefault(parsed.valueOf(neoForgeVersionOpt), "NeoForge").split("-")[0];
        this.winWidth = parsed.valueOf(widthOpt);
        this.winHeight = parsed.valueOf(heightOpt);
        this.maximized = parsed.has(maximizedOpt) || FMLConfig.getBoolConfigValue(FMLConfig.ConfigValue.EARLY_WINDOW_MAXIMIZED);
        this.fbScale = FMLConfig.getIntConfigValue(FMLConfig.ConfigValue.EARLY_WINDOW_FBSCALE);

        FMLConfig.updateConfig(FMLConfig.ConfigValue.EARLY_WINDOW_WIDTH, this.winWidth);
        FMLConfig.updateConfig(FMLConfig.ConfigValue.EARLY_WINDOW_HEIGHT, this.winHeight);
        FMLConfig.updateConfig(FMLConfig.ConfigValue.EARLY_WINDOW_CONTROL, Boolean.TRUE);
        FMLConfig.updateConfig(FMLConfig.ConfigValue.EARLY_WINDOW_PROVIDER, PROVIDER_NAME);
        StartupNotificationManager.modLoaderConsumer().ifPresent(c -> c.accept("JavaReforged loading " + this.neoForgeVersion));
        return start();
    }

    private Runnable start() {
        this.renderScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = Executors.defaultThreadFactory().newThread(r);
            thread.setDaemon(true);
            thread.setName("javareforged-earlywindow");
            return thread;
        });
        initWindow(this.minecraftVersion);
        this.initializationFuture = this.renderScheduler.schedule(this::initRender, 1, TimeUnit.MILLISECONDS);
        return this::periodicTick;
    }

    private void initWindow(@Nullable String mcVersion) {
        if (!glfwInit()) {
            crashElegantly("Unable to initialize GLFW for the JavaReforged loader window.");
            throw new IllegalStateException("Unable to initialize GLFW");
        }
        handleLastGlfwError((error, description) -> LOGGER.error("Suppressing last GLFW error [0x{}] {}", Integer.toHexString(error), description));
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_CLIENT_API, GLFW_OPENGL_API);
        glfwWindowHint(GLFW_CONTEXT_CREATION_API, GLFW_NATIVE_CONTEXT_API);
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
        if (mcVersion != null) {
            String vanillaTitle = "Minecraft* " + mcVersion;
            glfwWindowHintString(GLFW_X11_CLASS_NAME, vanillaTitle);
            glfwWindowHintString(GLFW_X11_INSTANCE_NAME, vanillaTitle);
        }

        long primaryMonitor = glfwGetPrimaryMonitor();
        GLFWVidMode videoMode = glfwGetVideoMode(primaryMonitor);
        if (primaryMonitor == 0L || videoMode == null) {
            crashElegantly("Unable to query the current desktop state for the JavaReforged loader window.");
            throw new IllegalStateException("Unable to query desktop state");
        }

        long createdWindow = 0L;
        int versionIndex = 0;
        List<String> skippedVersions = FMLConfig.getListConfigValue(FMLConfig.ConfigValue.EARLY_WINDOW_SKIP_GL_VERSIONS);
        String[] errors = new String[GL_VERSIONS.length];
        while (createdWindow == 0L && versionIndex < GL_VERSIONS.length) {
            int[] version = GL_VERSIONS[versionIndex];
            String versionString = version[0] + "." + version[1];
            if (skippedVersions.contains(versionString)) {
                versionIndex++;
                continue;
            }
            glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, version[0]);
            glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, version[1]);
            glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
            glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GL_TRUE);
            createdWindow = glfwCreateWindow(this.winWidth, this.winHeight, "Minecraft: JavaReforged Loading...", 0L, 0L);
            int errorSlot = versionIndex;
            handleLastGlfwError((error, description) -> errors[errorSlot] = "GL " + versionString + ": [0x" + Integer.toHexString(error) + "] " + description);
            versionIndex++;
        }
        if (createdWindow == 0L) {
            crashElegantly("Failed to create the JavaReforged loader window.\n" + Arrays.stream(errors).filter(Objects::nonNull).collect(Collectors.joining("\n")));
            throw new IllegalStateException("Unable to create early window");
        }

        this.window = createdWindow;
        this.glVersion = glfwGetWindowAttrib(this.window, GLFW_CONTEXT_VERSION_MAJOR) + "." + glfwGetWindowAttrib(this.window, GLFW_CONTEXT_VERSION_MINOR);

        int[] monitorX = new int[1];
        int[] monitorY = new int[1];
        glfwGetMonitorPos(primaryMonitor, monitorX, monitorY);
        if (this.maximized) {
            glfwMaximizeWindow(this.window);
        }
        int[] windowSizeX = new int[1];
        int[] windowSizeY = new int[1];
        glfwGetWindowSize(this.window, windowSizeX, windowSizeY);
        this.winWidth = windowSizeX[0];
        this.winHeight = windowSizeY[0];
        glfwSetWindowPos(this.window, (videoMode.width() - this.winWidth) / 2 + monitorX[0], (videoMode.height() - this.winHeight) / 2 + monitorY[0]);
        glfwSetFramebufferSizeCallback(this.window, this::onFramebufferResize);
        glfwSetWindowSizeCallback(this.window, this::onWindowResize);
        glfwSetWindowPosCallback(this.window, this::onWindowMove);
        glfwShowWindow(this.window);
        glfwGetWindowPos(this.window, windowSizeX, windowSizeY);
        this.winX = windowSizeX[0];
        this.winY = windowSizeY[0];
        glfwGetFramebufferSize(this.window, windowSizeX, windowSizeY);
        this.fbWidth = windowSizeX[0];
        this.fbHeight = windowSizeY[0];
        glfwPollEvents();
    }

    private void initRender() {
        glfwMakeContextCurrent(this.window);
        glfwSwapInterval(1);
        createCapabilities();

        this.elementShader = new ElementShader();
        this.elementShader.init();
        this.buffer = new SimpleBufferBuilder(8 * 1024);
        this.headlineFont = new SimpleFont("assets/javareforged/font/minecraft_ten.ttf", 400_000, TEX_HEADLINE_FONT, 20);
        this.bodyFont = new SimpleFont("assets/javareforged/font/minecraft_ten.ttf", 400_000, TEX_BODY_FONT, 17);
        this.logoTexture = loadTexture("assets/javareforged/textures/titles/minecraft.png", 300_000, TEX_LOGO);
        this.editionTexture = loadTexture("assets/javareforged/textures/titles/edition_reforged.png", 100_000, TEX_EDITION);
        this.spinnerTexture = loadTexture("assets/javareforged/textures/menus/load_icon_anim.png", 8_192, TEX_SPINNER);
        this.framebuffer = new EarlyFramebuffer(LOGICAL_WIDTH, LOGICAL_HEIGHT, this.fbScale, PALETTE.background());
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glfwMakeContextCurrent(0L);
        this.windowTick = this.renderScheduler.scheduleAtFixedRate(this::renderThreadFunc, 50L, 50L, TimeUnit.MILLISECONDS);
        this.initializationComplete.set(true);
    }

    private Texture loadTexture(String path, int initialSize, int textureUnit) {
        int[] width = new int[1];
        int[] height = new int[1];
        int[] channels = new int[1];
        ByteBuffer image = StbHelper.loadImageFromClasspath(path, initialSize, width, height, channels);
        if (image == null) {
            throw new IllegalStateException("Unable to load early-window texture " + path);
        }
        int textureId = glGenTextures();
        glActiveTexture(GL_TEXTURE0 + textureUnit);
        glBindTexture(GL_TEXTURE_2D, textureId);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width[0], height[0], 0, GL_RGBA, GL_UNSIGNED_BYTE, image);
        glActiveTexture(GL_TEXTURE0);
        stbi_image_free(image);
        return new Texture(textureId, textureUnit, width[0], height[0]);
    }

    private void renderThreadFunc() {
        if (!this.initializationComplete.get() || !this.renderLock.tryAcquire()) {
            return;
        }
        try {
            long now = System.nanoTime();
            if (now < this.nextFrameTime) {
                return;
            }
            this.nextFrameTime = now + MIN_FRAME_TIME;
            glfwMakeContextCurrent(this.window);
            this.framebuffer.activate();
            glViewport(0, 0, LOGICAL_WIDTH * this.fbScale, LOGICAL_HEIGHT * this.fbScale);
            this.elementShader.activate();
            this.elementShader.updateScreenSizeUniform(LOGICAL_WIDTH * this.fbScale, LOGICAL_HEIGHT * this.fbScale);
            paintFramebuffer(255);
            this.elementShader.clear();
            this.framebuffer.deactivate();
            glViewport(0, 0, this.fbWidth, this.fbHeight);
            this.framebuffer.draw(this.fbWidth, this.fbHeight);
            glfwSwapBuffers(this.window);
        } catch (Throwable throwable) {
            LOGGER.error("Failed to render the JavaReforged early window", throwable);
        } finally {
            if (this.windowTick != null) {
                glfwMakeContextCurrent(0L);
            }
            this.renderLock.release();
        }
    }

    private void paintFramebuffer(int alpha) {
        maybeAdvanceAnimationFrame();
        glClearColor(PALETTE.background().redf(), PALETTE.background().greenf(), PALETTE.background().bluef(), 1.0F);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        drawBackground(alpha);
        drawBrand(alpha);
        drawBottomStatus(alpha);
    }

    private void drawBackground(int alpha) {
        drawSolidRect(0, LOGICAL_WIDTH, 0, LOGICAL_HEIGHT, PALETTE.background(), 255);
    }

    private void drawBrand(int alpha) {
        float logoWidth = 431.0F;
        float logoHeight = 110.0F;
        float logoX = anchoredCenterX(260.0F, logoWidth);
        float logoY = 45.0F;
        drawTexture(this.logoTexture, logoX, logoX + logoWidth, logoY, logoY + logoHeight, 0.0F, 1.0F, 0.0F, 1.0F, alpha);

        float editionWidth = 431.0F;
        float editionHeight = 26.0F;
        float editionX = anchoredCenterX(260.0F, editionWidth);
        float editionY = 106.0F;
        drawTexture(this.editionTexture, editionX, editionX + editionWidth, editionY, editionY + editionHeight, 0.0F, 1.0F, 0.0F, 1.0F, alpha);
    }

    private void drawBottomStatus(int alpha) {
        String primaryStatus = currentStatusText();
        int textX = anchoredCenterLeft(70.0F);
        int primaryY = anchoredBottomTextY(436.0F, this.headlineFont);
        int availableWidth = Math.max(0, LOGICAL_WIDTH - textX - 70);
        drawText(this.headlineFont, textX, primaryY, trimToWidth(this.headlineFont, primaryStatus, availableWidth), PALETTE.foreground().pack(alpha));

        String secondaryStatus = secondaryStatusText();
        if (!secondaryStatus.isEmpty()) {
            drawText(
                    this.bodyFont,
                    textX,
                    anchoredBottomTextY(457.0F, this.bodyFont),
                    trimToWidth(this.bodyFont, secondaryStatus, availableWidth),
                    PALETTE.foreground().pack(Math.round(alpha * 0.3F)));
        }
        drawSpinner(
                anchoredCenterX(26.0F, 37.0F),
                anchoredBottomY(436.0F, 37.0F),
                37.0F,
                37.0F,
                alpha);
    }

    private void drawSpinner(float x, float y, float width, float height, int alpha) {
        int frameIndex = this.frameCounter % SPINNER_FRAMES;
        float step = 1.0F / SPINNER_FRAMES;
        drawTexture(this.spinnerTexture, x, x + width, y, y + height, 0.0F, 1.0F, frameIndex * step, (frameIndex + 1) * step, alpha);
    }

    private void drawFramedPanel(float x0, float x1, float y0, float y1, int alpha) {
        drawSolidRect(x0, x1, y0, y1, PALETTE.border(), Math.min(alpha, 180));
        drawSolidRect(x0 + 2, x1 - 2, y0 + 2, y1 - 2, PALETTE.panel(), Math.min(alpha + 8, 210));
    }

    private void drawSolidRect(float x0, float x1, float y0, float y1, Colour colour, int alpha) {
        this.elementShader.updateTextureUniform(0);
        this.elementShader.updateRenderTypeUniform(ElementShader.RenderType.BAR);
        this.buffer.begin(SimpleBufferBuilder.Format.POS_TEX_COLOR, SimpleBufferBuilder.Mode.QUADS);
        QuadHelper.loadQuad(this.buffer, x0, x1, y0, y1, 0.0F, 0.0F, 0.0F, 0.0F, colour.pack(alpha));
        this.buffer.draw();
    }

    private void drawTexture(Texture texture, float x0, float x1, float y0, float y1, float u0, float u1, float v0, float v1, int alpha) {
        this.elementShader.updateTextureUniform(texture.textureUnit());
        this.elementShader.updateRenderTypeUniform(ElementShader.RenderType.TEXTURE);
        glActiveTexture(GL_TEXTURE0 + texture.textureUnit());
        glBindTexture(GL_TEXTURE_2D, texture.textureId());
        this.buffer.begin(SimpleBufferBuilder.Format.POS_TEX_COLOR, SimpleBufferBuilder.Mode.QUADS);
        QuadHelper.loadQuad(this.buffer, x0, x1, y0, y1, u0, u1, v0, v1, white(alpha));
        this.buffer.draw();
        glActiveTexture(GL_TEXTURE0);
    }

    private void drawCoverTexture(Texture texture, float viewportWidth, float viewportHeight, int alpha) {
        float scale = Math.max(viewportWidth / texture.width(), viewportHeight / texture.height());
        float renderWidth = texture.width() * scale;
        float renderHeight = texture.height() * scale;
        float x = (viewportWidth - renderWidth) / 2.0F;
        float y = (viewportHeight - renderHeight) / 2.0F;
        drawTexture(texture, x, x + renderWidth, y, y + renderHeight, 0.0F, 1.0F, 0.0F, 1.0F, alpha);
    }

    private void drawText(SimpleFont font, int x, int y, String text, int colour) {
        this.elementShader.updateTextureUniform(font.textureUnit());
        this.elementShader.updateRenderTypeUniform(ElementShader.RenderType.FONT);
        this.buffer.begin(SimpleBufferBuilder.Format.POS_TEX_COLOR, SimpleBufferBuilder.Mode.QUADS);
        font.generateVertices(x, y, this.buffer, new SimpleFont.DisplayText(text, colour));
        this.buffer.draw();
    }

    private void maybeAdvanceAnimationFrame() {
        long now = System.nanoTime();
        if (now - this.lastAnimationTick >= ANIMATION_FRAME_TIME) {
            this.frameCounter++;
            this.lastAnimationTick = now;
        }
    }

    private String currentStatusText() {
        List<ProgressMeter> meters = StartupNotificationManager.getCurrentProgress();
        return meters.isEmpty() ? "Cargando JavaReforged..." : asciiOrDefault(meters.get(0).label().getText(), "Cargando JavaReforged...");
    }

    private String secondaryStatusText() {
        List<StartupNotificationManager.AgeMessage> messages = StartupNotificationManager.getMessages();
        if (!messages.isEmpty()) {
            return asciiOrDefault(messages.get(messages.size() - 1).message().getText(), "");
        }
        List<ProgressMeter> meters = StartupNotificationManager.getCurrentProgress();
        return meters.size() > 1 ? asciiOrDefault(meters.get(1).label().getText(), "") : "";
    }

    @Override
    public void updateFramebufferSize(IntConsumer width, IntConsumer height) {
        width.accept(this.fbWidth);
        height.accept(this.fbHeight);
    }

    @Override
    public long setupMinecraftWindow(IntSupplier width, IntSupplier height, Supplier<String> title, LongSupplier monitor) {
        try {
            if (this.initializationFuture != null) {
                this.initializationFuture.get(30L, TimeUnit.SECONDS);
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(interrupted);
        } catch (ExecutionException execution) {
            throw new RuntimeException(execution);
        } catch (TimeoutException timeout) {
            crashElegantly("Timed out while initializing the JavaReforged early window.");
        }
        ImmediateWindowHandler.updateProgress("Initializing game graphics");
        if (this.windowTick != null) {
            while (!this.windowTick.isDone()) {
                this.windowTick.cancel(false);
            }
        }
        int attempts = 0;
        boolean acquired;
        do {
            try {
                acquired = this.renderLock.tryAcquire(100L, TimeUnit.MILLISECONDS);
                if (++attempts > 10) {
                    crashElegantly("Unable to hand the JavaReforged early window over to Minecraft.");
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                acquired = false;
            }
        } while (!acquired);
        this.renderLock.release();

        glfwMakeContextCurrent(this.window);
        glfwSetWindowTitle(this.window, title.get());
        glfwSwapInterval(0);
        glfwSetFramebufferSizeCallback(this.window, null).free();
        glfwSetWindowSizeCallback(this.window, null).free();
        glfwSetWindowPosCallback(this.window, null).free();
        this.repaintTick = () -> paintIntoFramebuffer(255);
        this.windowTick = null;
        return this.window;
    }

    @Override
    public boolean positionWindow(Optional<Object> monitor, IntConsumer widthSetter, IntConsumer heightSetter, IntConsumer xSetter, IntConsumer ySetter) {
        widthSetter.accept(this.winWidth);
        heightSetter.accept(this.winHeight);
        xSetter.accept(this.winX);
        ySetter.accept(this.winY);
        return true;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> Supplier<T> loadingOverlay(Supplier<?> mc, Supplier<?> ri, Consumer<Optional<Throwable>> ex, boolean fade) {
        return () -> (T) new LoadingOverlay((Minecraft) mc.get(), (ReloadInstance) ri.get(), ex, fade);
    }

    @Override
    public void updateModuleReads(ModuleLayer layer) {
        // Intentionally no-op while the custom loading overlay is disabled.
    }

    @Override
    public void periodicTick() {
        glfwPollEvents();
        this.repaintTick.run();
    }

    @Override
    public String getGLVersion() {
        return this.glVersion;
    }

    @Override
    public void crash(String message) {
        crashElegantly(message);
    }

    public void render(int alpha) {
        int currentVertexArray = glGetInteger(GL_VERTEX_ARRAY_BINDING);
        int currentFramebuffer = glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        glViewport(0, 0, LOGICAL_WIDTH * this.fbScale, LOGICAL_HEIGHT * this.fbScale);
        this.framebuffer.activate();
        this.elementShader.activate();
        this.elementShader.updateScreenSizeUniform(LOGICAL_WIDTH * this.fbScale, LOGICAL_HEIGHT * this.fbScale);
        paintFramebuffer(alpha);
        this.elementShader.clear();
        this.framebuffer.deactivate();
        glBindVertexArray(currentVertexArray);
        glBindFramebuffer(GL_FRAMEBUFFER, currentFramebuffer);
    }

    public int framebufferTextureId() {
        return this.framebuffer.textureId();
    }

    public int logicalWidth() {
        return LOGICAL_WIDTH;
    }

    public int logicalHeight() {
        return LOGICAL_HEIGHT;
    }

    public int framebufferScale() {
        return this.fbScale;
    }

    public float backgroundRed() {
        return PALETTE.background().redf();
    }

    public float backgroundGreen() {
        return PALETTE.background().greenf();
    }

    public float backgroundBlue() {
        return PALETTE.background().bluef();
    }

    public void close() {
        if (this.renderScheduler != null) {
            this.renderScheduler.shutdown();
        }
        if (this.framebuffer != null) {
            this.framebuffer.close();
        }
        if (this.buffer != null) {
            this.buffer.close();
        }
        if (this.headlineFont != null) {
            this.headlineFont.close();
        }
        if (this.bodyFont != null) {
            this.bodyFont.close();
        }
        if (this.elementShader != null) {
            this.elementShader.close();
        }
        deleteTexture(this.logoTexture);
        deleteTexture(this.editionTexture);
        deleteTexture(this.spinnerTexture);
        SimpleBufferBuilder.destroy();
    }

    private void deleteTexture(@Nullable Texture texture) {
        if (texture != null) {
            glDeleteTextures(texture.textureId());
        }
    }

    private void paintIntoFramebuffer(int alpha) {
        this.framebuffer.activate();
        this.elementShader.activate();
        this.elementShader.updateScreenSizeUniform(LOGICAL_WIDTH * this.fbScale, LOGICAL_HEIGHT * this.fbScale);
        paintFramebuffer(alpha);
        this.elementShader.clear();
        this.framebuffer.deactivate();
    }

    private void onWindowResize(long handle, int width, int height) {
        if (handle == this.window && width > 0 && height > 0) {
            this.winWidth = width;
            this.winHeight = height;
        }
    }

    private void onFramebufferResize(long handle, int width, int height) {
        if (handle == this.window && width > 0 && height > 0) {
            this.fbWidth = width;
            this.fbHeight = height;
        }
    }

    private void onWindowMove(long handle, int x, int y) {
        if (handle == this.window) {
            this.winX = x;
            this.winY = y;
        }
    }

    private void handleLastGlfwError(BiConsumer<Integer, String> handler) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer pointerBuffer = stack.mallocPointer(1);
            int error = glfwGetError(pointerBuffer);
            if (error != GLFW_NO_ERROR) {
                long descriptionPointer = pointerBuffer.get();
                handler.accept(error, descriptionPointer == 0L ? "" : MemoryUtil.memUTF8(descriptionPointer));
            }
        }
    }

    private void crashElegantly(String details) {
        this.crashLock.lock();
        try {
            String message = "JavaReforged failed to initialize its early loading window.\n\n" + details + "\n\nOpen support page: " + ERROR_URL;
            LOGGER.error("EARLY WINDOW CRASH\n{}", message);
            Thread thread = new Thread(() -> {
                boolean openHelp = TinyFileDialogs.tinyfd_messageBox("Minecraft: JavaReforged", message, "yesno", "error", false);
                if (openHelp) {
                    try {
                        Desktop.getDesktop().browse(URI.create(ERROR_URL));
                    } catch (IOException ioException) {
                        TinyFileDialogs.tinyfd_messageBox("Minecraft: JavaReforged", "Unable to open the browser.\nVisit " + ERROR_URL, "ok", "error", false);
                    }
                }
            }, "javareforged-earlywindow-crash");
            thread.setDaemon(true);
            thread.start();
            try {
                thread.join();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        } finally {
            this.crashLock.unlock();
        }
        System.exit(1);
    }

    private static int white(int alpha) {
        return ((alpha & 0xFF) << 24) | 0x00FFFFFF;
    }

    private static String trimAscii(String text, int maxLength) {
        String sanitized = asciiOrDefault(text, "");
        return sanitized.length() <= maxLength ? sanitized : sanitized.substring(0, Math.max(0, maxLength - 3)) + "...";
    }

    private static String trimToWidth(SimpleFont font, String text, int maxWidth) {
        String sanitized = asciiOrDefault(text, "");
        if (font.stringWidth(sanitized) <= maxWidth) {
            return sanitized;
        }
        String ellipsis = "...";
        int maxTextLength = sanitized.length();
        while (maxTextLength > 0) {
            String candidate = sanitized.substring(0, maxTextLength) + ellipsis;
            if (font.stringWidth(candidate) <= maxWidth) {
                return candidate;
            }
            maxTextLength--;
        }
        return ellipsis;
    }

    private static float anchoredCenterX(float designX, float width) {
        float designCenter = designX + width / 2.0F;
        float offsetFromCenter = designCenter - LAYOUT_REFERENCE_WIDTH / 2.0F;
        return LOGICAL_WIDTH / 2.0F + offsetFromCenter - width / 2.0F;
    }

    private static int anchoredCenterLeft(float designX) {
        return Math.round(LOGICAL_WIDTH / 2.0F + (designX - LAYOUT_REFERENCE_WIDTH / 2.0F));
    }

    private static float anchoredBottomY(float designY, float height) {
        float bottomMargin = LAYOUT_REFERENCE_HEIGHT - (designY + height);
        return LOGICAL_HEIGHT - bottomMargin - height;
    }

    private static int anchoredBottomTextY(float designY, SimpleFont font) {
        return Math.round(anchoredBottomY(designY, font.lineSpacing()));
    }

    private static String asciiOrDefault(@Nullable String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        StringBuilder builder = new StringBuilder(value.length());
        value.chars().filter(ch -> ch >= 32 && ch < 127).forEach(ch -> builder.append((char) ch));
        String sanitized = builder.toString().trim();
        return sanitized.isEmpty() ? fallback : sanitized;
    }

    private static float clamp(float value, float min, float max) {
        return value < min ? min : Math.min(value, max);
    }

    private static int clamp(int value, int min, int max) {
        return value < min ? min : Math.min(value, max);
    }

    private record Texture(int textureId, int textureUnit, int width, int height) {}

    private record Palette(Colour background, Colour foreground, Colour accent, Colour panel, Colour border, Colour subdued, Colour shadow) {}

    private record Colour(int red, int green, int blue) {
        float redf() { return this.red / 255.0F; }
        float greenf() { return this.green / 255.0F; }
        float bluef() { return this.blue / 255.0F; }
        int pack(int alpha) { return ((alpha & 0xFF) << 24) | ((this.blue & 0xFF) << 16) | ((this.green & 0xFF) << 8) | (this.red & 0xFF); }
    }

    private static final class EarlyFramebuffer {
        private final int framebufferId;
        private final int textureId;
        private final int logicalWidth;
        private final int logicalHeight;
        private final int scale;
        private final Colour clearColour;

        private EarlyFramebuffer(int logicalWidth, int logicalHeight, int scale, Colour clearColour) {
            this.logicalWidth = logicalWidth;
            this.logicalHeight = logicalHeight;
            this.scale = scale;
            this.clearColour = clearColour;
            this.framebufferId = glGenFramebuffers();
            this.textureId = glGenTextures();
            glBindFramebuffer(GL_FRAMEBUFFER, this.framebufferId);
            glActiveTexture(GL_TEXTURE0);
            glBindTexture(GL_TEXTURE_2D, this.textureId);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, logicalWidth * scale, logicalHeight * scale, 0, GL_RGBA, GL_UNSIGNED_BYTE, (IntBuffer) null);
            glTexParameterIi(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
            glTexParameterIi(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, this.textureId, 0);
            glBindFramebuffer(GL_FRAMEBUFFER, 0);
        }

        private void activate() {
            glBindFramebuffer(GL_FRAMEBUFFER, this.framebufferId);
        }

        private void deactivate() {
            glBindFramebuffer(GL_FRAMEBUFFER, 0);
        }

        private void draw(int windowFramebufferWidth, int windowFramebufferHeight) {
            float widthScale = windowFramebufferWidth / (float) this.logicalWidth;
            float heightScale = windowFramebufferHeight / (float) this.logicalHeight;
            float effectiveScale = this.scale * Math.min(widthScale, heightScale) / 2.0F;
            int left = (int) (windowFramebufferWidth * 0.5F - effectiveScale * this.logicalWidth);
            int top = (int) (windowFramebufferHeight * 0.5F - effectiveScale * this.logicalHeight);
            int right = (int) (windowFramebufferWidth * 0.5F + effectiveScale * this.logicalWidth);
            int bottom = (int) (windowFramebufferHeight * 0.5F + effectiveScale * this.logicalHeight);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, 0);
            glBindFramebuffer(GL_READ_FRAMEBUFFER, this.framebufferId);
            glClearColor(this.clearColour.redf(), this.clearColour.greenf(), this.clearColour.bluef(), 1.0F);
            glClear(GL_COLOR_BUFFER_BIT);
            glBlitFramebuffer(0, this.logicalHeight * this.scale, this.logicalWidth * this.scale, 0, clamp(left, 0, windowFramebufferWidth), clamp(top, 0, windowFramebufferHeight), clamp(right, 0, windowFramebufferWidth), clamp(bottom, 0, windowFramebufferHeight), GL_COLOR_BUFFER_BIT, GL_NEAREST);
            glBindFramebuffer(GL_FRAMEBUFFER, 0);
        }

        private int textureId() {
            return this.textureId;
        }

        private void close() {
            glDeleteTextures(this.textureId);
            glDeleteFramebuffers(this.framebufferId);
        }
    }

    private static final class ElementShader {
        private int programId;
        private int textureUniform;
        private int screenSizeUniform;
        private int renderTypeUniform;

        private void init() {
            int vertexShaderId = glCreateShader(GL_VERTEX_SHADER);
            int fragmentShaderId = glCreateShader(GL_FRAGMENT_SHADER);
            glShaderSource(vertexShaderId, """
                    #version 150 core
                    in vec2 position;
                    in vec2 tex;
                    in vec4 colour;
                    uniform vec2 screenSize;
                    out vec2 fTex;
                    out vec4 fColour;

                    void main() {
                        fTex = tex;
                        fColour = colour;
                        gl_Position = vec4((position / screenSize) * 2.0 - 1.0, 0.0, 1.0);
                    }
                    """);
            glShaderSource(fragmentShaderId, """
                    #version 150 core
                    uniform sampler2D tex;
                    uniform int rendertype;
                    in vec2 fTex;
                    in vec4 fColour;
                    out vec4 fragColor;

                    void main() {
                        if (rendertype == 0) fragColor = vec4(1.0, 1.0, 1.0, texture(tex, fTex).r) * fColour;
                        if (rendertype == 1) fragColor = texture(tex, fTex) * fColour;
                        if (rendertype == 2) fragColor = fColour;
                    }
                    """);
            glCompileShader(vertexShaderId);
            if (glGetShaderi(vertexShaderId, GL_COMPILE_STATUS) == GLFW_FALSE) {
                throw new IllegalStateException("Vertex shader compilation failed:\n" + glGetShaderInfoLog(vertexShaderId));
            }
            glCompileShader(fragmentShaderId);
            if (glGetShaderi(fragmentShaderId, GL_COMPILE_STATUS) == GLFW_FALSE) {
                throw new IllegalStateException("Fragment shader compilation failed:\n" + glGetShaderInfoLog(fragmentShaderId));
            }
            this.programId = glCreateProgram();
            glBindAttribLocation(this.programId, 0, "position");
            glBindAttribLocation(this.programId, 1, "tex");
            glBindAttribLocation(this.programId, 2, "colour");
            glAttachShader(this.programId, vertexShaderId);
            glAttachShader(this.programId, fragmentShaderId);
            glLinkProgram(this.programId);
            if (glGetProgrami(this.programId, GL_LINK_STATUS) == GLFW_FALSE) {
                throw new IllegalStateException("Shader program link failed:\n" + glGetProgramInfoLog(this.programId));
            }
            glDetachShader(this.programId, vertexShaderId);
            glDetachShader(this.programId, fragmentShaderId);
            glDeleteShader(vertexShaderId);
            glDeleteShader(fragmentShaderId);
            this.textureUniform = glGetUniformLocation(this.programId, "tex");
            this.screenSizeUniform = glGetUniformLocation(this.programId, "screenSize");
            this.renderTypeUniform = glGetUniformLocation(this.programId, "rendertype");
        }

        private void activate() {
            glUseProgram(this.programId);
        }

        private void updateTextureUniform(int textureUnit) {
            glUniform1i(this.textureUniform, textureUnit);
        }

        private void updateScreenSizeUniform(int width, int height) {
            glUniform2f(this.screenSizeUniform, width, height);
        }

        private void updateRenderTypeUniform(RenderType renderType) {
            glUniform1i(this.renderTypeUniform, renderType.ordinal());
        }

        private void clear() {
            glUseProgram(0);
        }

        private void close() {
            glDeleteProgram(this.programId);
        }

        private enum RenderType {
            FONT,
            TEXTURE,
            BAR
        }
    }

    private static final class QuadHelper {
        private static void loadQuad(SimpleBufferBuilder buffer, float x0, float x1, float y0, float y1, float u0, float u1, float v0, float v1, int colour) {
            buffer.pos(x0, y0).tex(u0, v0).colour(colour).endVertex();
            buffer.pos(x1, y0).tex(u1, v0).colour(colour).endVertex();
            buffer.pos(x0, y1).tex(u0, v1).colour(colour).endVertex();
            buffer.pos(x1, y1).tex(u1, v1).colour(colour).endVertex();
        }
    }

    private static final class SimpleBufferBuilder implements Closeable {
        private static final MemoryUtil.MemoryAllocator ALLOCATOR = MemoryUtil.getAllocator(false);
        private static final int[] VERTEX_ARRAYS = new int[Format.values().length];
        private static final int[] VERTEX_BUFFERS = new int[Format.values().length];
        private static final int[] VERTEX_BUFFER_LENGTHS = new int[Format.values().length];
        private static int elementBufferId;
        private static int elementBufferVertexLength;

        private long bufferAddress;
        private ByteBuffer buffer;
        private Format format;
        private Mode mode;
        private boolean building;
        private int elementIndex;
        private int writeIndex;
        private int vertices;

        private SimpleBufferBuilder(int initialCapacity) {
            this.bufferAddress = ALLOCATOR.malloc(initialCapacity);
            this.buffer = MemoryUtil.memByteBuffer(this.bufferAddress, initialCapacity);
        }

        private static void destroy() {
            glDeleteBuffers(VERTEX_BUFFERS);
            glDeleteBuffers(elementBufferId);
            glDeleteVertexArrays(VERTEX_ARRAYS);
        }

        private static void ensureElementBufferLength(int vertices) {
            if (elementBufferVertexLength >= vertices) {
                return;
            }
            int newElementBufferId = glGenBuffers();
            int newLength = Math.max(1024, elementBufferVertexLength);
            while (newLength < vertices) {
                newLength *= 2;
            }

            int oldIndexCount = elementBufferVertexLength + elementBufferVertexLength / 2;
            int newIndexCount = newLength + newLength / 2;
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, newElementBufferId);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, newIndexCount * 4L, GL_STATIC_DRAW);

            int mappingOffset = oldIndexCount * 4;
            int mappingSize = (newIndexCount - oldIndexCount) * 4;
            ByteBuffer mappedBuffer = glMapBufferRange(GL_ELEMENT_ARRAY_BUFFER, mappingOffset, mappingSize, GL_MAP_WRITE_BIT | GL_MAP_UNSYNCHRONIZED_BIT | GL_MAP_INVALIDATE_BUFFER_BIT);
            if (mappedBuffer == null) {
                throw new NullPointerException("Unable to map element buffer");
            }

            int oldQuads = elementBufferVertexLength / 4;
            int newQuads = newLength / 4;
            for (int quadIndex = oldQuads; quadIndex < newQuads; quadIndex++) {
                mappedBuffer.putInt(quadIndex * 4 + 0).putInt(quadIndex * 4 + 1).putInt(quadIndex * 4 + 2);
                mappedBuffer.putInt(quadIndex * 4 + 1).putInt(quadIndex * 4 + 3).putInt(quadIndex * 4 + 2);
            }
            glUnmapBuffer(GL_ELEMENT_ARRAY_BUFFER);

            if (elementBufferId != 0) {
                glBindBuffer(GL_COPY_READ_BUFFER, elementBufferId);
                glCopyBufferSubData(GL_COPY_READ_BUFFER, GL_ELEMENT_ARRAY_BUFFER, 0, 0, mappingOffset);
                glBindBuffer(GL_COPY_READ_BUFFER, 0);
            }
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
            glDeleteBuffers(elementBufferId);
            elementBufferId = newElementBufferId;
            elementBufferVertexLength = newLength;
        }

        private SimpleBufferBuilder begin(Format format, Mode mode) {
            if (this.bufferAddress == NULL) {
                throw new IllegalStateException("Attempted to reuse a destroyed buffer");
            }
            if (this.building) {
                throw new IllegalStateException("Already building");
            }
            this.format = format;
            this.mode = mode;
            this.building = true;
            this.elementIndex = 0;
            this.writeIndex = 0;
            this.vertices = 0;
            ensureSpace(format.stride);
            this.buffer.rewind();
            this.buffer.limit(this.buffer.capacity());
            return this;
        }

        private SimpleBufferBuilder pos(float x, float y) {
            requireElement(Element.POS);
            this.buffer.putFloat(this.writeIndex, x);
            this.buffer.putFloat(this.writeIndex + 4, y);
            this.writeIndex += this.format.types[this.elementIndex].width;
            this.elementIndex++;
            return this;
        }

        private SimpleBufferBuilder tex(float u, float v) {
            requireElement(Element.TEX);
            this.buffer.putFloat(this.writeIndex, u);
            this.buffer.putFloat(this.writeIndex + 4, v);
            this.writeIndex += this.format.types[this.elementIndex].width;
            this.elementIndex++;
            return this;
        }

        private SimpleBufferBuilder colour(int packedColour) {
            requireElement(Element.COLOR);
            this.buffer.putInt(this.writeIndex, packedColour);
            this.writeIndex += this.format.types[this.elementIndex].width;
            this.elementIndex++;
            return this;
        }

        private SimpleBufferBuilder endVertex() {
            if (!this.building) {
                throw new IllegalStateException("Not building");
            }
            if (this.elementIndex != this.format.types.length) {
                throw new IllegalStateException("Incomplete vertex");
            }
            this.elementIndex = 0;
            this.vertices++;
            ensureSpace(this.format.stride);
            return this;
        }

        private void draw() {
            if (!this.building) {
                throw new IllegalStateException("Not building");
            }
            int vao = VERTEX_ARRAYS[this.format.ordinal()];
            int vbo = VERTEX_BUFFERS[this.format.ordinal()];
            if (vao == 0) {
                vao = glGenVertexArrays();
                vbo = glGenBuffers();
                VERTEX_ARRAYS[this.format.ordinal()] = vao;
                VERTEX_BUFFERS[this.format.ordinal()] = vbo;
                glBindVertexArray(vao);
                glBindBuffer(GL_ARRAY_BUFFER, vbo);
                this.format.bind();
                this.format.enable();
            }
            glBindVertexArray(vao);
            int indices = finishAndUpload();
            if (this.mode == Mode.QUADS) {
                glDrawElements(GL_TRIANGLES, indices, GL_UNSIGNED_INT, 0);
            } else {
                glDrawArrays(GL_TRIANGLES, 0, indices);
            }
            glBindVertexArray(0);
        }

        private int finishAndUpload() {
            try {
                if (this.elementIndex != 0) {
                    throw new IllegalStateException("Vertex still open");
                }
                if (this.vertices == 0) {
                    return 0;
                }
                if (this.vertices % this.mode.vertices != 0) {
                    throw new IllegalStateException("Vertex count is not aligned to " + this.mode);
                }
                this.buffer.position(0);
                this.buffer.limit(this.writeIndex);
                int vbo = VERTEX_BUFFERS[this.format.ordinal()];
                int currentBufferLength = VERTEX_BUFFER_LENGTHS[this.format.ordinal()];
                glBindBuffer(GL_ARRAY_BUFFER, vbo);
                if (currentBufferLength < this.writeIndex) {
                    int newBufferLength = Math.max(1024, currentBufferLength);
                    while (newBufferLength < this.writeIndex) {
                        newBufferLength *= 2;
                    }
                    glBufferData(GL_ARRAY_BUFFER, newBufferLength, GL_DYNAMIC_DRAW);
                    VERTEX_BUFFER_LENGTHS[this.format.ordinal()] = newBufferLength;
                }
                glBufferSubData(GL_ARRAY_BUFFER, 0, this.buffer);
                int indices = this.mode == Mode.TRIANGLES ? this.vertices : this.vertices + this.vertices / 2;
                if (this.mode == Mode.QUADS) {
                    ensureElementBufferLength(this.vertices);
                    glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, elementBufferId);
                }
                return indices;
            } finally {
                this.building = false;
                this.vertices = 0;
                this.writeIndex = 0;
            }
        }

        private void requireElement(Element expected) {
            if (!this.building) {
                throw new IllegalStateException("Not building");
            }
            if (this.elementIndex == this.format.types.length) {
                throw new IllegalStateException("Expected endVertex");
            }
            if (this.format.types[this.elementIndex] != expected) {
                throw new IllegalArgumentException("Expected " + this.format.types[this.elementIndex] + " but received " + expected);
            }
        }

        private void ensureSpace(int bytes) {
            if (this.writeIndex + bytes <= this.buffer.capacity()) {
                return;
            }
            int newCapacity = Math.max(this.buffer.capacity() * 3 / 2, this.buffer.capacity() + bytes * 2);
            this.bufferAddress = ALLOCATOR.realloc(this.bufferAddress, newCapacity);
            this.buffer = MemoryUtil.memByteBuffer(this.bufferAddress, newCapacity);
        }

        @Override
        public void close() {
            ALLOCATOR.free(this.bufferAddress);
            this.bufferAddress = NULL;
        }

        private enum Mode {
            TRIANGLES(3),
            QUADS(4);

            private final int vertices;

            Mode(int vertices) {
                this.vertices = vertices;
            }
        }

        private enum Element {
            POS(GL_FLOAT, 2, 8),
            TEX(GL_FLOAT, 2, 8),
            COLOR(GL_UNSIGNED_BYTE, 4, 4);

            private final int glType;
            private final int count;
            private final int width;

            Element(int glType, int count, int width) {
                this.glType = glType;
                this.count = count;
                this.width = width;
            }
        }

        private enum Format {
            POS(Element.POS),
            POS_TEX(Element.POS, Element.TEX),
            POS_COLOR(Element.POS, Element.COLOR),
            POS_TEX_COLOR(Element.POS, Element.TEX, Element.COLOR);

            private final Element[] types;
            private final int stride;

            Format(Element... types) {
                this.types = types;
                this.stride = Arrays.stream(types).mapToInt(element -> element.width).sum();
            }

            private void bind() {
                int offset = 0;
                for (int attributeIndex = 0; attributeIndex < this.types.length; attributeIndex++) {
                    Element element = this.types[attributeIndex];
                    switch (element.glType) {
                        case GL_FLOAT -> glVertexAttribPointer(attributeIndex, element.count, GL_FLOAT, false, this.stride, offset);
                        case GL_UNSIGNED_BYTE -> glVertexAttribPointer(attributeIndex, element.count, GL_UNSIGNED_BYTE, true, this.stride, offset);
                        default -> throw new IllegalStateException("Unsupported GL type " + element.glType);
                    }
                    offset += element.width;
                }
            }

            private void enable() {
                for (int attributeIndex = 0; attributeIndex < this.types.length; attributeIndex++) {
                    glEnableVertexAttribArray(attributeIndex);
                }
            }
        }
    }

    private static final class SimpleFont implements Closeable {
        private final Glyph[] glyphs;
        private final int textureId;
        private final int textureUnit;
        private final int lineSpacing;
        private final int descent;

        private SimpleFont(String fontPath, int initialBufferSize, int textureUnit, int fontSize) {
            ByteBuffer fontBuffer = StbHelper.readFromClasspath(fontPath, initialBufferSize);
            STBTTFontinfo fontInfo = STBTTFontinfo.create();
            if (!stbtt_InitFont(fontInfo, fontBuffer)) {
                throw new IllegalStateException("Unable to initialize font " + fontPath);
            }
            float[] ascent = new float[1];
            float[] descent = new float[1];
            float[] lineGap = new float[1];
            stbtt_GetScaledFontVMetrics(fontBuffer, 0, fontSize, ascent, descent, lineGap);
            this.lineSpacing = (int) (ascent[0] - descent[0] + lineGap[0]);
            this.descent = (int) Math.floor(descent[0]);
            this.textureUnit = textureUnit;
            this.textureId = glGenTextures();

            glActiveTexture(GL_TEXTURE0 + textureUnit);
            glBindTexture(GL_TEXTURE_2D, this.textureId);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);

            final int glyphCount = 127 - 32;
            this.glyphs = new Glyph[glyphCount];
            try (STBTTPackedchar.Buffer packedChars = STBTTPackedchar.malloc(glyphCount)) {
                int textureWidth = 512;
                int textureHeight = 256;
                ByteBuffer bitmap = BufferUtils.createByteBuffer(textureWidth * textureHeight);
                try (STBTTPackRange.Buffer packRanges = STBTTPackRange.malloc(1);
                     STBTTPackRange packRange = STBTTPackRange.malloc();
                     STBTTPackContext packContext = STBTTPackContext.malloc()) {
                    packRanges.put(packRange.set(fontSize, 32, null, glyphCount, packedChars, (byte) 1, (byte) 1));
                    packRanges.flip();
                    stbtt_PackBegin(packContext, bitmap, textureWidth, textureHeight, 0, 1, NULL);
                    stbtt_PackSetOversampling(packContext, 1, 1);
                    stbtt_PackSetSkipMissingCodepoints(packContext, true);
                    stbtt_PackFontRanges(packContext, fontBuffer, 0, packRanges);
                    stbtt_PackEnd(packContext);
                    glTexImage2D(GL_TEXTURE_2D, 0, GL_RED, textureWidth, textureHeight, 0, GL_RED, GL_UNSIGNED_BYTE, bitmap);
                }

                try (STBTTAlignedQuad quad = STBTTAlignedQuad.malloc()) {
                    float[] cursorX = new float[1];
                    float[] cursorY = new float[1];
                    for (int glyphIndex = 0; glyphIndex < glyphCount; glyphIndex++) {
                        cursorX[0] = 0.0F;
                        cursorY[0] = fontSize;
                        stbtt_GetPackedQuad(packedChars, textureWidth, textureHeight, glyphIndex, cursorX, cursorY, quad, true);
                        this.glyphs[glyphIndex] = new Glyph((char) (glyphIndex + 32), (int) cursorX[0], new int[] { (int) quad.x0(), (int) quad.y0(), (int) quad.x1(), (int) quad.y1() }, new float[] { quad.s0(), quad.t0(), quad.s1(), quad.t1() });
                    }
                }
            }
            glActiveTexture(GL_TEXTURE0);
        }

        private void generateVertices(int x, int y, SimpleBufferBuilder buffer, DisplayText... texts) {
            Position position = new Position(x, y, x);
            for (DisplayText text : texts) {
                position = text.write(this, position, buffer);
            }
        }

        private int stringWidth(String text) {
            byte[] bytes = text.getBytes(StandardCharsets.US_ASCII);
            int width = 0;
            for (byte current : bytes) {
                switch (current) {
                    case '\n', '\t' -> {
                    }
                    case ' ' -> width += this.glyphs[0].characterWidth();
                    default -> {
                        if (current > 32 && current - 32 < this.glyphs.length) {
                            width += this.glyphs[current - 32].characterWidth();
                        }
                    }
                }
            }
            return width;
        }

        private int textureUnit() {
            return this.textureUnit;
        }

        private int lineSpacing() {
            return this.lineSpacing;
        }

        @Override
        public void close() {
            glDeleteTextures(this.textureId);
        }

        private record Glyph(char character, int characterWidth, int[] position, float[] uv) {
            private Position write(Position position, int colour, SimpleBufferBuilder buffer) {
                int x0 = position.x() + this.position[0];
                int y0 = position.y() + this.position[1];
                int x1 = position.x() + this.position[2];
                int y1 = position.y() + this.position[3];
                buffer.pos(x0, y0).tex(this.uv[0], this.uv[1]).colour(colour).endVertex();
                buffer.pos(x1, y0).tex(this.uv[2], this.uv[1]).colour(colour).endVertex();
                buffer.pos(x0, y1).tex(this.uv[0], this.uv[3]).colour(colour).endVertex();
                buffer.pos(x1, y1).tex(this.uv[2], this.uv[3]).colour(colour).endVertex();
                return new Position(position.x() + this.characterWidth, position.y(), position.minX());
            }
        }

        private record Position(int x, int y, int minX) {}

        private record DisplayText(String text, int colour) {
            private Position write(SimpleFont font, Position position, SimpleBufferBuilder buffer) {
                byte[] bytes = this.text.getBytes(StandardCharsets.US_ASCII);
                Position currentPosition = position;
                for (byte current : bytes) {
                    currentPosition = switch (current) {
                        case '\n' -> new Position(currentPosition.minX(), currentPosition.y() + font.lineSpacing, currentPosition.minX());
                        case '\t' -> new Position(currentPosition.x() + font.glyphs[0].characterWidth() * 4, currentPosition.y(), currentPosition.minX());
                        case ' ' -> new Position(currentPosition.x() + font.glyphs[0].characterWidth(), currentPosition.y(), currentPosition.minX());
                        default -> {
                            if (current > 32 && current - 32 < font.glyphs.length) {
                                yield font.glyphs[current - 32].write(currentPosition, this.colour, buffer);
                            }
                            yield currentPosition;
                        }
                    };
                }
                return currentPosition;
            }
        }
    }

    private static final class StbHelper {
        private static ByteBuffer readFromClasspath(String name, int initialCapacity) {
            ByteBuffer output;
            try (var channel = Channels.newChannel(Objects.requireNonNull(StbHelper.class.getClassLoader().getResourceAsStream(name), "Unable to find resource " + name))) {
                output = BufferUtils.createByteBuffer(initialCapacity);
                while (true) {
                    int read = channel.read(output);
                    if (read == -1) {
                        break;
                    }
                    if (output.remaining() == 0) {
                        ByteBuffer expanded = BufferUtils.createByteBuffer(output.capacity() * 3 / 2);
                        output.flip();
                        expanded.put(output);
                        output = expanded;
                    }
                }
            } catch (IOException ioException) {
                throw new UncheckedIOException(ioException);
            }
            output.flip();
            return MemoryUtil.memSlice(output);
        }

        private static ByteBuffer loadImageFromClasspath(String name, int initialCapacity, int[] width, int[] height, int[] channels) {
            return stbi_load_from_memory(readFromClasspath(name, initialCapacity), width, height, channels, 4);
        }
    }
}
