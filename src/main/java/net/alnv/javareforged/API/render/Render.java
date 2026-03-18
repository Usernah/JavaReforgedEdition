package net.alnv.javareforged.API.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.alnv.javareforged.API.components.meta.AnimationData;
import net.alnv.javareforged.API.components.meta.GenXMeta;
import net.alnv.javareforged.API.components.meta.GenXMetaManager;
import net.alnv.javareforged.API.components.meta.NineSliceData;
import net.alnv.javareforged.API.utils.Anchor;
import net.alnv.javareforged.API.utils.ResLoader;
import net.alnv.javareforged.API.utils.Scale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class Render {

    // --- MÉTODOS ANTIGUOS ---
    public Render() { }

    public static Draw.ImageBuilder image(ResLoader texture, float x, float y, float width, float height) {
        return Draw.image(texture, x, y, width, height);
    }

    public static void DrawImageCubic(GuiGraphics gui, ResLoader texture, int x, int y, int u, int v, int destWidth, int destHeight, int atlasWidth, int atlasHeight) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.blit(texture.res(), x, y, u, v, destWidth, destHeight, atlasWidth, atlasHeight);
        RenderSystem.disableBlend();
    }
    public static void Texture(GuiGraphics gui, ResLoader texture, int x, int y, int u, int v, int width, int height, int atlasWidth, int atlasHeight) {
        DrawImageCubic(gui, texture, x, y, u, v, width, height, atlasWidth, atlasHeight);
    }
    public static void Texture(GuiGraphics gui, ResLoader texture, int x, int y, int width, int height) {
        DrawImageCubic(gui, texture, x, y, 0, 0, width, height, width, height);
    }
    public static void DrawImageAtlas(GuiGraphics gui, ResLoader texture, int x, int y, int width, int height, int u, int v, int sourceWidth, int sourceHeight, int atlasWidth, int atlasHeight) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.blit(texture.res(), x, y, width, height, u, v, sourceWidth, sourceHeight, atlasWidth, atlasHeight);
        RenderSystem.disableBlend();
    }
    public static void Atlas(GuiGraphics gui, ResLoader texture, int x, int y, int width, int height, int u, int v, int regionWidth, int regionHeight, int atlasWidth, int atlasHeight) {
        DrawImageAtlas(gui, texture, x, y, width, height, u, v, regionWidth, regionHeight, atlasWidth, atlasHeight);
    }
    public static void DrawFillCubicGradiant(GuiGraphics gui, int x, int y, int x1, int y1, int colorFrom, int colorTo, boolean vertical) {
        Matrix4f matrix4f = gui.pose().last().pose();
        RenderType renderType = RenderType.gui();
        VertexConsumer vertexconsumer = gui.bufferSource().getBuffer(renderType);
        int c1 = vertical ? colorFrom : colorFrom;
        int c2 = vertical ? colorTo   : colorFrom;
        int c3 = vertical ? colorTo   : colorTo;
        int c4 = vertical ? colorFrom : colorTo;
        vertexconsumer.addVertex(matrix4f, x, y, 0.0f).setColor(c1);
        vertexconsumer.addVertex(matrix4f, x, y1, 0.0f).setColor(c2);
        vertexconsumer.addVertex(matrix4f, x1, y1, 0.0f).setColor(c3);
        vertexconsumer.addVertex(matrix4f, x1, y, 0.0f).setColor(c4);
        gui.flush();
    }
    public static void FillGradiant(GuiGraphics gui, int x, int y, int w, int h,boolean vertical, int colorFrom, int colorTo) {
        DrawFillCubicGradiant(gui,x,y,w + x,h + y,colorFrom,colorTo,vertical);
    }
    public static void Fill(GuiGraphics gui, int x, int y, int w, int h, int color) {
        FillGradiant(gui,x,y,w,h,false,color,color);
    }
    public enum AnimUnit {
        TICKS, MILLISECONDS, SECONDS, MINUTES;
        public int toMillis(int value) {
            return switch (this) {
                case TICKS -> value * 50;
                case MILLISECONDS -> value;
                case SECONDS -> value * 1000;
                case MINUTES -> value * 60000;
            };
        }
    }
    private static final ResLoader DITHER_NOISE_TEXTURE = ResLoader.MOD("textures/gui/noise.png");
    public static void ANIMATED_TEXTURE(GuiGraphics gui, ResLoader texture, int x, int y, int width, int height, int atlasWidth, int atlasHeight, int frameDurationValue, AnimUnit unit, boolean interpolate) {
        int frameHeight = atlasWidth;
        if (atlasWidth <= 0) return;
        int totalFrames = atlasHeight / atlasWidth;
        if (totalFrames <= 0) return;
        long currentTime = Util.getMillis();
        int durationPerFrame = unit.toMillis(frameDurationValue);
        if (durationPerFrame <= 0) return;
        if (!interpolate || totalFrames <= 1) {
            int frameIndex = (int)((currentTime / durationPerFrame) % totalFrames);
            int v = frameIndex * frameHeight;
            Render.DrawImageAtlas(gui, texture, x, y, width, height, 0, v, atlasWidth, atlasWidth, atlasWidth, atlasHeight);
        } else {
            long totalAnimationDuration = (long)durationPerFrame * totalFrames;
            long timeInAnimation = currentTime % totalAnimationDuration;
            int frameIndex = (int)(timeInAnimation / durationPerFrame);
            int nextFrameIndex = (frameIndex + 1) % totalFrames;
            float progress = (timeInAnimation % durationPerFrame) / (float)durationPerFrame;
            int v1 = frameIndex * frameHeight;
            int v2 = nextFrameIndex * frameHeight;
            PoseStack poseStack = gui.pose();
            poseStack.pushPose();
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f - progress);
            DrawImageAtlas(gui, texture, x, y, width, height, 0, v1, atlasWidth, atlasWidth, atlasWidth, atlasHeight);
            RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, progress);
            DrawImageAtlas(gui, texture, x, y, width, height, 0, v2, atlasWidth, atlasWidth, atlasWidth, atlasHeight);
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            poseStack.popPose();
        }
    }
    public static void ANIMATED_TEXTURE_ATLAS(GuiGraphics gui, ResLoader texture, int x, int y, int width, int height, int u0, int v0, int frameW, int frameH, int frames, int atlasW, int atlasH, int frameDurationValue, AnimUnit unit, boolean interpolate) {
        if (frameW <= 0 || frameH <= 0 || frames <= 0 || atlasW <= 0 || atlasH <= 0) return;
        long currentTime = Util.getMillis();
        int durationPerFrame = unit.toMillis(frameDurationValue);
        if (durationPerFrame <= 0) return;
        if (!interpolate || frames <= 1) {
            int frameIndex = (int) ((currentTime / durationPerFrame) % frames);
            int u = u0;
            int v = v0 + frameIndex * frameH;
            DrawImageAtlas(gui, texture, x, y, width, height, u, v, frameW, frameH, atlasW, atlasH);
            return;
        }
        long totalAnimationDuration = (long) durationPerFrame * frames;
        long timeInAnimation = currentTime % totalAnimationDuration;
        int frameIndex = (int) (timeInAnimation / durationPerFrame);
        int nextFrameIndex = (frameIndex + 1) % frames;
        float progress = (timeInAnimation % durationPerFrame) / (float) durationPerFrame;
        int u1 = u0;
        int v1 = v0 + frameIndex * frameH;
        int u2 = u0;
        int v2 = v0 + nextFrameIndex * frameH;
        PoseStack poseStack = gui.pose();
        poseStack.pushPose();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f - progress);
        DrawImageAtlas(gui, texture, x, y, width, height, u1, v1, frameW, frameH, atlasW, atlasH);
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, progress);
        DrawImageAtlas(gui, texture, x, y, width, height, u2, v2, frameW, frameH, atlasW, atlasH);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        poseStack.popPose();
    }
    public static void DrawNineAtlas(GuiGraphics gui, ResLoader tex, int ninW, int ninH, int x, int y, int xU, int yV, int wU, int hV, int top, int bottom, int left, int right, int atlasW, int atlasH, String centerMode) {
            int centerW = atlasW - left - right;
            int centerH = atlasH - top - bottom;
            DrawImageCubic(gui, tex, x, y, 0, 0, left, top, atlasW, atlasH);
            DrawImageAtlas(gui, tex, x + left, y, ninW - left - right, top, left, 0, centerW, top, atlasW, atlasH);
            DrawImageCubic(gui, tex, x + ninW - right, y, left + centerW, 0, right, top, atlasW, atlasH);
            DrawImageAtlas(gui, tex, x, y + top, left, ninH - top - bottom, 0, top, left, centerH, atlasW, atlasH);
            DrawImageAtlas(gui, tex, x + ninW - right, y + top, right, ninH - top - bottom, left + centerW, top, right, centerH, atlasW, atlasH);
            DrawImageCubic(gui, tex, x, y + ninH - bottom, 0, top + centerH, left, bottom, atlasW, atlasH);
            DrawImageAtlas(gui, tex, x + left, y + ninH - bottom, ninW - left - right, bottom, left, top + centerH, centerW, bottom, atlasW, atlasH);
            DrawImageCubic(gui, tex, x + ninW - right, y + ninH - bottom, left + centerW, top + centerH, right, bottom, atlasW, atlasH);
            int centerRenderWidth = ninW - left - right;
            int centerRenderHeight = ninH - top - bottom;
            if (centerRenderWidth > 0 && centerRenderHeight > 0) {
                if ("repeat".equalsIgnoreCase(centerMode)) {
                    for (int tileX = 0; tileX < centerRenderWidth; tileX += centerW) {
                        for (int tileY = 0; tileY < centerRenderHeight; tileY += centerH) {
                            int blitWidth = Math.min(centerW, centerRenderWidth - tileX);
                            int blitHeight = Math.min(centerH, centerRenderHeight - tileY);
                            DrawImageCubic(gui, tex, x + left + tileX, y + top + tileY, left, top, blitWidth, blitHeight, atlasW, atlasH);
                        }
                    }
                } else {
                    DrawImageAtlas(gui, tex, x + left, y + top, centerRenderWidth, centerRenderHeight, left, top, centerW, centerH, atlasW, atlasH);
                }
            }
    }
    public static void NineSliceAtlas(GuiGraphics gui, ResLoader tex, int ninW, int ninH, int x, int y, int xU, int yV, int wU, int hV, int top, int bottom, int left, int right, int atlasW, int atlasH, String centerMode) {
        DrawNineAtlas(gui, tex, ninW, ninH, x, y, xU, yV, wU, hV, top, bottom, left, right, atlasW, atlasH, centerMode);
    }
    public static void NineSlice(GuiGraphics gui, ResLoader tex, int ninW, int ninH, int x, int y, int top, int bottom, int left, int right, int atlasW, int atlasH, String centerMode) {
        DrawNineAtlas(gui, tex, ninW, ninH, x, y, 0, 0, atlasW, atlasH, top, bottom, left, right, atlasW, atlasH, centerMode);
    }
    public enum TextAlign { LEFT, CENTER, RIGHT }

    // --- MÉTODO DE TEXTO PRINCIPAL (PARA COMPONENT) ---
    public static void TEXT(GuiGraphics guiGraphics, Component text, int x, int y, float scale, int color, boolean shadow, TextAlign align) {
        final Font font = Minecraft.getInstance().font;
        final List<Component> lines = splitComponentByLines(text);
        if (lines.isEmpty()) return;
        PoseStack poseStack = guiGraphics.pose();
        poseStack.pushPose();
        poseStack.translate(x, y, 0);
        poseStack.scale(scale, scale, 1.0f);
        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            int lineWidth = font.width(line);
            float offsetX = switch (align) {
                case CENTER -> -lineWidth / 2f;
                case RIGHT -> -lineWidth;
                case LEFT -> 0;
            };
            guiGraphics.drawString(font, line, (int) offsetX, i * font.lineHeight, color, shadow);
        }
        poseStack.popPose();
    }

    // --- ¡NUEVA SOBRECARGA PARA FormattedCharSequence! ---
    public static void TEXT(GuiGraphics guiGraphics, FormattedCharSequence text, int x, int y, float scale, int color, boolean shadow, TextAlign align) {
        final Font font = Minecraft.getInstance().font;
        PoseStack poseStack = guiGraphics.pose();
        poseStack.pushPose();
        poseStack.translate(x, y, 0);
        poseStack.scale(scale, scale, 1.0f);
        int lineWidth = font.width(text);
        float offsetX = switch (align) {
            case CENTER -> -lineWidth / 2f;
            case RIGHT -> -lineWidth;
            case LEFT -> 0;
        };
        guiGraphics.drawString(font, text, (int) offsetX, 0, color, shadow);
        poseStack.popPose();
    }

    public static void TEXT(GuiGraphics guiGraphics, Component text, int x, int y, float scale, int color, boolean shadow, TextAlign align, ResLoader fontLocation) {

        // 1. Si pasamos una fuente, se la aplicamos al estilo del Componente
        Component textWithFont = (fontLocation == null) ? text :
                text.copy().withStyle(style -> style.withFont(fontLocation.res()));

        // 2. Usamos la fuente normal de Minecraft como "base",
        // pero el drawString interno detectará la fuente personalizada del Component
        final Font font = Minecraft.getInstance().font;

        final List<Component> lines = splitComponentByLines(textWithFont);
        if (lines.isEmpty()) return;

        PoseStack poseStack = guiGraphics.pose();
        poseStack.pushPose();
        poseStack.translate(x, y, 0);
        poseStack.scale(scale, scale, 1.0f);

        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);

            // El width ahora calculará correctamente según la fuente del estilo
            int lineWidth = font.width(line);

            float offsetX = switch (align) {
                case CENTER -> -lineWidth / 2f;
                case RIGHT -> -lineWidth;
                case LEFT -> 0;
            };

            // Al pasar el Component con el estilo .withFont(), guiGraphics hace la magia solo
            guiGraphics.drawString(font, line, (int) offsetX, i * font.lineHeight, color, shadow);
        }
        poseStack.popPose();
    }



    private static List<Component> splitComponentByLines(Component text) {
        List<Component> lines = new ArrayList<>();
        String[] stringLines = text.getString().split("\\n");
        if (stringLines.length == 0) return lines;
        for (String line : stringLines) {
            lines.add(Component.literal(line).setStyle(text.getStyle()));
        }
        return lines;
    }
    public static void SPLASHTEXT(GuiGraphics gui, Component text, int baseX, int baseY, float scale, int color) {
        Font font = Minecraft.getInstance().font;
        float uniformScale = Scale.getUniformScale();
        float finalScale = uniformScale * scale;
        gui.pose().pushPose();
        float t = (float) (Util.getMillis() % 1000L) / 1000.0F;
        float pulse = 1.0F + Mth.abs(Mth.sin(t * (float) Math.PI * 2F)) * 0.1F;
        gui.pose().translate(baseX, baseY, 0);
        gui.pose().scale(pulse, pulse, 1.0F);
        gui.pose().mulPose(Axis.ZP.rotationDegrees(-20.0F));
        gui.pose().translate(-baseX, -baseY, 0);
        Render.TEXT(gui, text, baseX, baseY, scale, color, true, TextAlign.CENTER);
        gui.pose().popPose();
    }
    public static void LOGO(GuiGraphics gui, int xTitle, int yTitle, int wTitle, int hTitle, int xVer, int yVer, int wVer, int hVer) {
        ResLoader TITLE_MINECRAFT = ResLoader.MOD("textures/titles/minecraft.png");
        ResLoader TITLE_EDITION = ResLoader.MOD("textures/titles/edition_reforged.png");
        Render.DrawImageCubic(gui, TITLE_MINECRAFT, xTitle, yTitle, 0, 0, wTitle, hTitle, wTitle, hTitle);
        Render.DrawImageCubic(gui, TITLE_EDITION, xVer, yVer, 0, 0, wVer, hVer, wVer, hVer);
    }
    String langCode = Minecraft.getInstance().options.languageCode;
    static String getLangGroup(String langCode) {
        if(langCode.startsWith("es")) return "es";
        if(langCode.startsWith("en")) return "en";
        return "default";
    };
    static String Lang = getLangGroup(Minecraft.getInstance().options.languageCode);
    private static ResLoader PLAY = ResLoader.MOD("textures/gui/text/"+ Lang +"/play.png");
    private static ResLoader MULTIPLAYER = ResLoader.MOD("textures/gui/text/"+ Lang +"/multiplayer.png");
    private static ResLoader RESOURCES = ResLoader.MOD("textures/gui/text/"+ Lang +"/resources.png");
    private static ResLoader OPTIONS = ResLoader.MOD("textures/gui/text/"+ Lang +"/options.png");
    private static ResLoader EXIT = ResLoader.MOD("textures/gui/text/"+ Lang +"/exit.png");
    public enum textureLang {
        Play(PLAY), Multiplayer(MULTIPLAYER), Resources(RESOURCES), Options(OPTIONS), Exit(EXIT);
        private final ResLoader texture;
        textureLang(ResLoader texture) { this.texture = texture; }
        public ResLoader getTexture() { return texture; }
    }
    public static void TEXTURE(GuiGraphics gui, ResLoader texture, int x, int y, int width, int height) {
        if (texture == null) return;
        GenXMeta metaFromLoader = texture.getMetadata(GenXMeta.class);
        GenXMeta finalMeta = null;
        if (metaFromLoader != null) {
            finalMeta = metaFromLoader;
        } else {
            Optional<GenXMeta> metaFromManager = GenXMetaManager.getInstance().getMeta(texture);
            if (metaFromManager.isPresent()) {
                finalMeta = metaFromManager.get();
            }
        }
        if (finalMeta != null) {
            switch (finalMeta.type) {
                case "NineSlice":
                    if (finalMeta.data == null) {
                        System.err.println("ERROR: NineSlice meta requires a 'data' object for " + texture.res());
                        gui.fill(x, y, x + width, y + height, 0xFFFF00FF);
                        return;
                    }
                    NineSliceData nineSliceData = NineSliceData.fromMap(finalMeta.data);
                    NineSliceAtlas(gui, texture, width, height, x, y, 0, 0, finalMeta.atlasWidth, finalMeta.atlasHeight, nineSliceData.borderTop, nineSliceData.borderBottom, nineSliceData.borderLeft, nineSliceData.borderRight, finalMeta.atlasWidth, finalMeta.atlasHeight, nineSliceData.centerMode);
                    break;
                case "Animation":
                    if (finalMeta.data == null) {
                        System.err.println("ERROR: Animation meta requires a 'data' object for " + texture.res());
                        gui.fill(x, y, x + width, y + height, 0xFFFF00FF);
                        return;
                    }
                    AnimationData animData = AnimationData.fromMap(finalMeta.data);
                    ANIMATED_TEXTURE(gui, texture, x, y, width, height, finalMeta.atlasWidth, finalMeta.atlasHeight, animData.frameDuration, AnimUnit.MILLISECONDS, animData.interpolate);
                    break;
                default:
                    DrawImageCubic(gui, texture, x, y, 0, 0, width, height, width, height);
                    break;
            }
        } else {
            DrawImageCubic(gui, texture, x, y, 0, 0, width, height, width, height);
        }
    }
    public static void PoseStackScale(GuiGraphics Gui, int x, int Y, int W, int H, Anchor Anchor) {
        PoseStack poseStack = Gui.pose();
        int finalX;
        int finalY;
        switch (Anchor) {
            case TOP_LEFT: finalX = Scale.X_rawLeft(x); finalY = Scale.Y_rawTop(Y); break;
            case TOP: finalX = Scale.X(x); finalY = Scale.Y_rawTop(Y); break;
            case TOP_RIGHT: finalX = Scale.X_rawRight(x, W); finalY = Scale.Y_rawTop(Y); break;
            case LEFT: finalX = Scale.X_rawLeft(x); finalY = Scale.Y(Y); break;
            case RIGHT: finalX = Scale.X_rawRight(x, W); finalY = Scale.Y(Y); break;
            case BOTTOM_LEFT: finalX = Scale.X_rawLeft(x); finalY = Scale.Y_rawBottom(Y, H); break;
            case BOTTOM: finalX = Scale.X(x); finalY = Scale.Y_rawBottom(Y, H); break;
            case BOTTOM_RIGHT: finalX = Scale.X_rawRight(x, W); finalY = Scale.Y_rawBottom(Y, H); break;
            case CENTER: default: finalX = Scale.X(x); finalY = Scale.Y(Y); break;
        }
        poseStack.pushPose();
        poseStack.translate(finalX, finalY, 1.0f);
        float scale = Scale.getUniformScale();
        poseStack.scale(scale, scale, 1.0f);
    }
    public static void PoseStackScaleClose(GuiGraphics Gui) {
        PoseStack poseStack = Gui.pose();
        poseStack.popPose();
    }
    public static void Scissor(GuiGraphics gui, int x, int y, int w, int h)  {
        // FIX: Obtener la traslación del PoseStack para que funcione dentro de contenedores (ContainerWidget)
        Matrix4f matrix = gui.pose().last().pose();
        float tx = matrix.m30();
        float ty = matrix.m31();
        
        int finalX = (int) (x + tx);
        int finalY = (int) (y + ty);
        gui.enableScissor(finalX, finalY, finalX + w, finalY + h);
    }
    public static void ScissorClose(GuiGraphics gui) {
        gui.disableScissor();
    }
}