package net.alnv.javareforged.API.utils;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.alnv.javareforged.API.utils.PostEffectBuilder.PostEffectConfig;
import net.alnv.javareforged.API.utils.PostEffectBuilder.PostEffectType;
import net.alnv.javareforged.Javareforged;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientContextExecution;
import net.alnv.javareforged.LocalPLayerAPI.split.ViewportRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30C;
import org.slf4j.Logger;

@OnlyIn(Dist.CLIENT)
public class EffectManager {
    private static final boolean DISABLED = false;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new Gson();
    private static final String API_MODID = Javareforged.MODID;

    private final Map<Integer, RuntimeChain> runtimes = new HashMap<>();
    private final String id;
    private final boolean isolated;
    private List<PostEffectConfig> configuredEffects = List.of();

    public EffectManager(String id) {
        this(id, false);
    }

    public EffectManager(String id, boolean isolated) {
        this.id = id;
        this.isolated = isolated;
    }

    public void loadEffects(List<PostEffectConfig> effects) {
        if (DISABLED) {
            closeRuntimes();
            configuredEffects = List.of();
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Runnable loadTask = () -> {
            closeRuntimes();
            configuredEffects = List.copyOf(effects);
            if (configuredEffects.isEmpty()) {
                return;
            }
            LOGGER.info("EffectManager[{}]: configurando pipeline dinamico.", id);
        };

        if (RenderSystem.isOnRenderThread()) {
            loadTask.run();
        } else {
            mc.execute(loadTask);
        }
    }

    public void renderIsolated(GuiGraphics gui, Runnable renderAction) {
        if (DISABLED) {
            renderAction.run();
            return;
        }
        renderIsolated(gui, 0.0F, 0.0F, currentGuiWidth(Minecraft.getInstance()), currentGuiHeight(Minecraft.getInstance()), renderAction);
    }

    public void renderIsolated(GuiGraphics gui, float x, float y, float w, float h, Runnable renderAction) {
        if (DISABLED) {
            renderAction.run();
            return;
        }
        if (!isActive() || !isolated) {
            renderAction.run();
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        RuntimeChain runtime = runtimeForCurrentContext(mc);
        if (runtime == null) {
            renderAction.run();
            return;
        }

        gui.flush();
        runtime.screenTarget().clear(Minecraft.ON_OSX);
        runtime.screenTarget().bindWrite(true);
        renderAction.run();
        gui.flush();

        processRuntime(runtime, mc.getTimer().getGameTimeDeltaPartialTick(true));
        bindMainTarget(mc);

        float guiWidth = currentGuiWidth(mc);
        float guiHeight = currentGuiHeight(mc);
        float uMin = x / Math.max(1.0F, guiWidth);
        float vMin = (guiHeight - (y + h)) / Math.max(1.0F, guiHeight);
        float uMax = (x + w) / Math.max(1.0F, guiWidth);
        float vMax = (guiHeight - y) / Math.max(1.0F, guiHeight);
        drawTexture(gui, runtime.screenTarget().getColorTextureId(), x, y, w, h, uMin, vMin, uMax, vMax);
    }

    public void process(GuiGraphics gui, float partialTick) {
        if (DISABLED) {
            return;
        }
        if (!isActive()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        RuntimeChain runtime = runtimeForCurrentContext(mc);
        if (runtime == null) {
            return;
        }

        gui.flush();
        captureCurrentViewport(mc.getMainRenderTarget(), runtime.screenTarget(), currentPhysicalWidth(mc), currentPhysicalHeight(mc));
        processRuntime(runtime, partialTick);
        bindMainTarget(mc);
        drawTexture(gui, runtime.screenTarget().getColorTextureId(), 0.0F, 0.0F, currentGuiWidth(mc), currentGuiHeight(mc), 0.0F, 0.0F, 1.0F, 1.0F);
    }

    public void process(float partialTick) {
        if (DISABLED) {
            return;
        }
        if (!isActive()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        RuntimeChain runtime = runtimeForCurrentContext(mc);
        if (runtime == null) {
            return;
        }

        captureCurrentViewport(mc.getMainRenderTarget(), runtime.screenTarget(), currentPhysicalWidth(mc), currentPhysicalHeight(mc));
        processRuntime(runtime, partialTick);
        bindMainTarget(mc);
    }

    public void resize(int width, int height) {
        // The runtime chain is sized from the active viewport/context when rendered.
    }

    public void close() {
        closeRuntimes();
        configuredEffects = List.of();
    }

    public boolean isActive() {
        if (DISABLED) {
            return false;
        }
        return !configuredEffects.isEmpty();
    }

    private RuntimeChain runtimeForCurrentContext(Minecraft mc) {
        if (configuredEffects.isEmpty()) {
            return null;
        }

        int contextId = currentContextId();
        int width = currentPhysicalWidth(mc);
        int height = currentPhysicalHeight(mc);
        RuntimeChain runtime = runtimes.get(contextId);
        if (runtime != null && runtime.width() == width && runtime.height() == height) {
            return runtime;
        }

        if (runtime != null) {
            runtime.close();
        }

        RuntimeChain rebuilt = buildRuntime(mc, contextId, width, height);
        runtimes.put(contextId, rebuilt);
        return rebuilt;
    }

    private RuntimeChain buildRuntime(Minecraft mc, int contextId, int width, int height) {
        String runtimePrefix = id + "_ctx_" + contextId;
        ResourceLocation chainId = ResourceLocation.fromNamespaceAndPath(
                API_MODID,
                "shaders/post/dynamic_chain_" + runtimePrefix + ".json"
        );
        String jsonString = GSON.toJson(generateChainJson(configuredEffects, runtimePrefix, width, height));
        ResourceProvider customProvider = location -> {
            if (location.equals(chainId)) {
                return Optional.of(new Resource(
                        mc.getResourceManager().listPacks().findFirst().orElseThrow(),
                        () -> new ByteArrayInputStream(jsonString.getBytes(StandardCharsets.UTF_8))
                ));
            }
            return mc.getResourceManager().getResource(location);
        };

        RenderTarget screenTarget = new TextureTarget(width, height, true, Minecraft.ON_OSX);
        screenTarget.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);

        try {
            PostChain chain = new PostChain(mc.getTextureManager(), customProvider, screenTarget, chainId);
            chain.resize(width, height);
            updateUniforms(chain, configuredEffects);
            return new RuntimeChain(width, height, screenTarget, chain);
        } catch (Exception e) {
            screenTarget.destroyBuffers();
            throw new IllegalStateException("EffectManager[" + id + "]: no se pudo crear la cadena para el contexto " + contextId, e);
        }
    }

    private void processRuntime(RuntimeChain runtime, float partialTick) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        try {
            runtime.chain().process(partialTick);
        } catch (Exception e) {
            LOGGER.warn("EffectManager[{}]: error en procesamiento.", id, e);
        }
    }

    private void closeRuntimes() {
        for (RuntimeChain runtime : runtimes.values()) {
            runtime.close();
        }
        runtimes.clear();
    }

    private static void captureCurrentViewport(RenderTarget source, RenderTarget target, int targetWidth, int targetHeight) {
        if (ViewportRenderContext.isAnyPassActive()) {
            return;
        }

        int previousReadFramebuffer = GL30C.glGetInteger(GL30C.GL_READ_FRAMEBUFFER_BINDING);
        int previousDrawFramebuffer = GL30C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING);

        int sourceX0 = 0;
        int sourceY0 = 0;
        int sourceX1 = Math.max(1, source.viewWidth);
        int sourceY1 = Math.max(1, source.viewHeight);

        GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, source.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, target.frameBufferId);
        GL30C.glBlitFramebuffer(
                sourceX0,
                sourceY0,
                sourceX1,
                sourceY1,
                0,
                0,
                Math.max(1, targetWidth),
                Math.max(1, targetHeight),
                GL11.GL_COLOR_BUFFER_BIT,
                GL11.GL_LINEAR
        );
        GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, previousReadFramebuffer);
        GlStateManager._glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, previousDrawFramebuffer);
    }

    private static void bindMainTarget(Minecraft mc) {
        mc.getMainRenderTarget().bindWrite(true);
    }

    private static void drawTexture(
            GuiGraphics gui,
            int textureId,
            float x,
            float y,
            float width,
            float height,
            float uMin,
            float vMin,
            float uMax,
            float vMax
    ) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderTexture(0, textureId);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);

        Matrix4f matrix = gui.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(matrix, x, y + height, 0.0F).setUv(uMin, vMin);
        buffer.addVertex(matrix, x + width, y + height, 0.0F).setUv(uMax, vMin);
        buffer.addVertex(matrix, x + width, y, 0.0F).setUv(uMax, vMax);
        buffer.addVertex(matrix, x, y, 0.0F).setUv(uMin, vMax);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private static int currentContextId() {
        Integer viewportContextId = ViewportRenderContext.clientContextId();
        if (viewportContextId != null) {
            return viewportContextId;
        }

        Integer executionContextId = ClientContextExecution.currentContextId();
        return executionContextId != null ? executionContextId : 0;
    }

    private static int currentPhysicalWidth(Minecraft mc) {
        if (ViewportRenderContext.isAnyPassActive()) {
            return Math.max(1, ViewportRenderContext.viewportWidth());
        }
        return Math.max(1, mc.getMainRenderTarget().viewWidth);
    }

    private static int currentPhysicalHeight(Minecraft mc) {
        if (ViewportRenderContext.isAnyPassActive()) {
            return Math.max(1, ViewportRenderContext.viewportHeight());
        }
        return Math.max(1, mc.getMainRenderTarget().viewHeight);
    }

    private static float currentGuiWidth(Minecraft mc) {
        if (ViewportRenderContext.isGuiPassActive()) {
            return Math.max(1, ViewportRenderContext.guiWidth());
        }
        return Math.max(1, mc.getWindow().getGuiScaledWidth());
    }

    private static float currentGuiHeight(Minecraft mc) {
        if (ViewportRenderContext.isGuiPassActive()) {
            return Math.max(1, ViewportRenderContext.guiHeight());
        }
        return Math.max(1, mc.getWindow().getGuiScaledHeight());
    }

    private static void updateUniforms(PostChain chain, List<PostEffectConfig> effects) {
        for (PostEffectConfig effect : effects) {
            for (Map.Entry<String, Float> entry : effect.getUniforms().entrySet()) {
                try {
                    chain.setUniform(entry.getKey(), entry.getValue());
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static JsonObject generateChainJson(List<PostEffectConfig> effects, String prefix, float width, float height) {
        JsonObject root = new JsonObject();
        JsonArray targets = new JsonArray();
        JsonArray passes = new JsonArray();

        String swapA = prefix + "_swap_a";
        String swapB = prefix + "_swap_b";
        String bright = prefix + "_bright";

        targets.add(createTargetObject(swapA));
        targets.add(createTargetObject(swapB));
        targets.add(createTargetObject(bright));
        targets.add(createTargetObject(prefix + "_blur_temp"));
        for (int i = 1; i <= 6; i++) {
            targets.add(createTargetObject(prefix + "_blur_" + i));
        }

        String currentInput = "minecraft:main";
        String currentOutput = swapA;

        for (PostEffectConfig effect : effects) {
            currentInput = addEffectPasses(passes, currentInput, currentOutput, effect, prefix, width, height);
            currentOutput = currentOutput.equals(swapA) ? swapB : swapA;
        }

        if (!currentInput.equals("minecraft:main")) {
            JsonObject blitPass = new JsonObject();
            blitPass.addProperty("name", "blit");
            blitPass.addProperty("intarget", currentInput);
            blitPass.addProperty("outtarget", "minecraft:main");
            passes.add(blitPass);
        }

        root.add("targets", targets);
        root.add("passes", passes);
        return root;
    }

    private static String addEffectPasses(
            JsonArray passes,
            String input,
            String output,
            PostEffectConfig config,
            String prefix,
            float width,
            float height
    ) {
        PostEffectType type = config.getType();
        if (type == PostEffectType.BLOOM) {
            return addBloomPasses(passes, input, output, config, prefix, width, height);
        }
        if (type == PostEffectType.BLUR) {
            return addBlurPasses(passes, input, output, config, prefix, width, height);
        }

        addGenericPass(passes, input, output, getProgramName(type), config, width, height);
        return output;
    }

    private static String addBlurPasses(
            JsonArray passes,
            String input,
            String output,
            PostEffectConfig config,
            String prefix,
            float width,
            float height
    ) {
        float radius = config.getUniforms().getOrDefault("Radius", 10.0F);
        String intermediate = prefix + "_blur_temp";

        addBlurStep(passes, input, intermediate, 1.0F, 0.0F, radius, width, height);
        addBlurStep(passes, intermediate, output, 0.0F, 1.0F, radius, width, height);

        for (int i = 0; i < 2; i++) {
            addBlurStep(passes, output, intermediate, 1.0F, 0.0F, radius, width, height);
            addBlurStep(passes, intermediate, output, 0.0F, 1.0F, radius, width, height);
        }

        return output;
    }

    private static void addGenericPass(
            JsonArray passes,
            String input,
            String output,
            String programName,
            PostEffectConfig config,
            float width,
            float height
    ) {
        JsonObject pass = new JsonObject();
        pass.addProperty("name", programName);
        pass.addProperty("intarget", input);
        pass.addProperty("outtarget", output);
        pass.addProperty("use_linear_filter", true);

        JsonArray uniforms = new JsonArray();
        uniforms.add(createUniform("OutSize", width, height));
        for (Map.Entry<String, Float> entry : config.getUniforms().entrySet()) {
            uniforms.add(createUniform(entry.getKey(), entry.getValue()));
        }
        pass.add("uniforms", uniforms);
        passes.add(pass);
    }

    private static String addBloomPasses(
            JsonArray passes,
            String input,
            String output,
            PostEffectConfig config,
            String prefix,
            float width,
            float height
    ) {
        String brightTarget = prefix + "_bright";

        JsonObject threshold = new JsonObject();
        threshold.addProperty("name", API_MODID + ":bloom_threshold");
        threshold.addProperty("intarget", input);
        threshold.addProperty("outtarget", brightTarget);
        JsonArray thresholdUniforms = new JsonArray();
        thresholdUniforms.add(createUniform("Threshold", config.getUniforms().getOrDefault("Threshold", 0.7F)));
        thresholdUniforms.add(createUniform("OutSize", width, height));
        threshold.add("uniforms", thresholdUniforms);
        passes.add(threshold);

        String[] blurTargets = new String[7];
        for (int i = 1; i <= 6; i++) {
            blurTargets[i] = prefix + "_blur_" + i;
        }

        addBlurStep(passes, brightTarget, blurTargets[1], 1.0F, 0.0F, 6.0F, width, height);
        addBlurStep(passes, blurTargets[1], blurTargets[2], 0.0F, 1.0F, 6.0F, width, height);
        addBlurStep(passes, blurTargets[2], blurTargets[3], 1.0F, 0.0F, 4.0F, width, height);
        addBlurStep(passes, blurTargets[3], blurTargets[4], 0.0F, 1.0F, 4.0F, width, height);
        addBlurStep(passes, blurTargets[4], blurTargets[5], 1.0F, 0.0F, 2.0F, width, height);
        addBlurStep(passes, blurTargets[5], blurTargets[6], 0.0F, 1.0F, 2.0F, width, height);

        JsonObject combine = new JsonObject();
        combine.addProperty("name", API_MODID + ":bloom_combine");
        combine.addProperty("intarget", input);
        combine.addProperty("outtarget", output);
        combine.addProperty("use_linear_filter", true);
        JsonArray combineUniforms = new JsonArray();
        combineUniforms.add(createUniform("Intensity", config.getUniforms().getOrDefault("Intensity", 1.0F)));
        combineUniforms.add(createUniform("OutSize", width, height));
        combine.add("uniforms", combineUniforms);

        JsonArray samplers = new JsonArray();
        JsonObject bloomSampler = new JsonObject();
        bloomSampler.addProperty("name", "BloomSampler");
        bloomSampler.addProperty("target", blurTargets[6]);
        samplers.add(bloomSampler);
        combine.add("samplers", samplers);
        passes.add(combine);

        return output;
    }

    private static void addBlurStep(
            JsonArray passes,
            String input,
            String output,
            float dirX,
            float dirY,
            float radius,
            float width,
            float height
    ) {
        JsonObject blur = new JsonObject();
        blur.addProperty("name", API_MODID + ":blur_vignette");
        blur.addProperty("intarget", input);
        blur.addProperty("outtarget", output);
        blur.addProperty("use_linear_filter", true);

        JsonArray uniforms = new JsonArray();
        uniforms.add(createUniform("BlurDir", dirX, dirY));
        uniforms.add(createUniform("Radius", radius));
        uniforms.add(createUniform("OutSize", width, height));
        blur.add("uniforms", uniforms);
        passes.add(blur);
    }

    private static JsonObject createTargetObject(String name) {
        JsonObject target = new JsonObject();
        target.addProperty("name", name);
        target.addProperty("bilinear", true);
        return target;
    }

    private static JsonObject createUniform(String name, float... values) {
        JsonObject uniform = new JsonObject();
        uniform.addProperty("name", name);
        JsonArray valArray = new JsonArray();
        for (float value : values) {
            valArray.add(value);
        }
        uniform.add("values", valArray);
        return uniform;
    }

    private static String getProgramName(PostEffectType type) {
        return switch (type) {
            case BLUR -> API_MODID + ":blur_vignette";
            case WARP -> API_MODID + ":warp";
            case CHROMATIC_ABERRATION -> API_MODID + ":chromatic_aberration";
            default -> "blit";
        };
    }

    private record RuntimeChain(int width, int height, RenderTarget screenTarget, PostChain chain) {
        private void close() {
            chain.close();
            screenTarget.destroyBuffers();
        }
    }
}
