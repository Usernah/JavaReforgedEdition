package net.alnv.javareforged.API.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.alnv.javareforged.API.utils.ResLoader;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;

/**
 * Implementación del Builder Pattern para renderizado de imágenes.
 * Lógica de renderizado autocontenida (no depende de Render.java).
 */
public class Draw {

    /**
     * Modos de renderizado para el centro del NineSlice.
     */
    public enum CenterMode {
        STRETCH, // Estira la textura central para llenar el espacio
        REPEAT   // Repite la textura central en mosaico
    }

    /**
     * Punto de entrada para empezar a dibujar una textura.
     * @param texture La textura a dibujar.
     * @param x Posición X en pantalla.
     * @param y Posición Y en pantalla.
     * @param width Ancho en pantalla.
     * @param height Alto en pantalla.
     * @return Un ImageBuilder configurado.
     */
    public static ImageBuilder image(ResLoader texture, float x, float y, float width, float height) {
        return new ImageBuilder(texture, x, y, width, height);
    }

    /**
     * Punto de entrada para dibujar texto (Component).
     */
    public static TextBuilder text(Component text, int x, int y) {
        return new TextBuilder(text, x, y);
    }

    /**
     * Punto de entrada para dibujar texto (FormattedCharSequence).
     */
    public static TextBuilder text(FormattedCharSequence text, int x, int y) {
        return new TextBuilder(text, x, y);
    }

    public static class ImageBuilder {
        private final ResLoader texture;
        private final float x, y, width, height;

        // Opcionales con valores por defecto
        private int u = 0, v = 0;
        private float uWidth = -1;      // -1 significa "usar width"
        private float vHeight = -1;     // -1 significa "usar height"
        private float atlasWidth = -1;  // -1 significa "usar uWidth (o width)"
        private float atlasHeight = -1; // -1 significa "usar vHeight (o height)"

        private int color = 0xFFFFFFFF;
        private float rotation = 0.0f;
        private float alpha = 1.0f;

        // Propiedades de NineSlice
        private boolean isNineSlice = false;
        private int nsTop, nsBottom, nsLeft, nsRight;
        private CenterMode nsCenterMode = CenterMode.STRETCH;

        // Propiedades de Animación
        private boolean isAnimated = false;
        private int animFrames = 1;
        private int animDuration = 0;
        private boolean animInterpolate = false;

        public ImageBuilder(ResLoader texture, float x, float y, float width, float height) {
            this.texture = texture;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        public ImageBuilder uvCord(int u, int v) {
            this.u = u;
            this.v = v;
            return this;
        }

        public ImageBuilder uvSize(float uWidth, float vHeight) {
            this.uWidth = uWidth;
            this.vHeight = vHeight;
            return this;
        }

        public ImageBuilder atlasSize(float atlasWidth, float atlasHeight) {
            this.atlasWidth = atlasWidth;
            this.atlasHeight = atlasHeight;
            return this;
        }

        public ImageBuilder color(int color) {
            this.color = color;
            // Extraemos el alpha del color por si acaso, pero el método alpha() tiene prioridad
            this.alpha = ((color >> 24) & 0xFF) / 255.0f;
            return this;
        }

        public ImageBuilder alpha(float alpha) {
            this.alpha = alpha;
            return this;
        }

        public ImageBuilder rotation(float degrees) {
            this.rotation = degrees;
            return this;
        }

        /**
         * Activa NineSlice con el mismo borde para todos los lados y modo STRETCH.
         */
        public ImageBuilder nineSlice(int border) {
            return nineSlice(border, border, border, border, CenterMode.STRETCH);
        }

        /**
         * Activa NineSlice con bordes personalizados y modo STRETCH.
         */
        public ImageBuilder nineSlice(int top, int bottom, int left, int right) {
            return nineSlice(top, bottom, left, right, CenterMode.STRETCH);
        }

        /**
         * Activa NineSlice con configuración completa.
         */
        public ImageBuilder nineSlice(int top, int bottom, int left, int right, CenterMode centerMode) {
            this.isNineSlice = true;
            this.nsTop = top;
            this.nsBottom = bottom;
            this.nsLeft = left;
            this.nsRight = right;
            this.nsCenterMode = centerMode;
            return this;
        }

        public ImageBuilder animate(int frames, int duration, boolean interpolate) {
            this.isAnimated = true;
            this.animFrames = frames;
            this.animDuration = duration;
            this.animInterpolate = interpolate;
            return this;
        }

        // Sobrecarga inteligente: Calcula los frames automáticamente
        public ImageBuilder animate(int duration, boolean interpolate) {
            return animate(-1, duration, interpolate);
        }

        public void draw(GuiGraphics gui) {
            float finalUWidth = (uWidth == -1) ? atlasWidth : uWidth;
            float finalVHeight = (vHeight == -1) ? atlasHeight : vHeight;

            float finalAtlasWidth = (atlasWidth == -1) ? finalUWidth : atlasWidth;
            float finalAtlasHeight = (atlasHeight == -1) ? finalVHeight : atlasHeight;

            PoseStack pose = gui.pose();
            pose.pushPose();

            // 2. Rotación
            if (rotation != 0.0f) {
                float centerX = x + width / 2.0f;
                float centerY = y + height / 2.0f;
                pose.translate(centerX, centerY, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(rotation));
                pose.translate(-centerX, -centerY, 0);
            }

            // 3. Color y Alpha
            float r = ((color >> 16) & 0xFF) / 255.0f;
            float g = ((color >> 8) & 0xFF) / 255.0f;
            float b = (color & 0xFF) / 255.0f;

            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            // FIX: No sobrescribimos setShaderColor. Dejamos que HomeLayout controle la opacidad global.
            // El color local (this.color) se aplica en los vértices (setColor).

            // 4. Lógica de Renderizado
            if (isNineSlice) {
                drawNineSliceInternal(gui , finalUWidth, finalVHeight, finalAtlasWidth, finalAtlasHeight);
            } else if (isAnimated) {
                // Cálculo automático de frames si no se especificaron (o son <= 0)
                int framesToUse = animFrames;
                if (framesToUse <= 0) {
                    // Frames = Altura Total / Altura de un Frame
                    framesToUse = (finalVHeight > 0) ? (int) (finalAtlasHeight / finalVHeight) : 1;
                }
                drawAnimatedInternal(gui, finalUWidth, finalVHeight, finalAtlasWidth, finalAtlasHeight, r, g, b, framesToUse);
            } else {
                blit(gui, x, y, width, height, u, v, finalUWidth, finalVHeight, finalAtlasWidth, finalAtlasHeight);
            }

            RenderSystem.disableBlend();
            pose.popPose();
        }

        // Agregamos uW y vH (que serían tus uvSize finales)
        private void drawNineSliceInternal(GuiGraphics gui, float uW, float vH, float atlasW, float atlasH) {
            // 1. IMPORTANTE: El centro se calcula sobre el RECORTE (uW), NO sobre el ATLAS
            float centerW = uW - nsLeft - nsRight;
            float centerH = vH - nsTop - nsBottom;

            // --- ESQUINAS (CORNERS) ---
            // Top-Left
            blit(gui, x, y, nsLeft, nsTop, u, v, nsLeft, nsTop, atlasW, atlasH);
            // Top-Right: Ahora el salto es relativo a uW (u + nsLeft + centerW)
            blit(gui, x + width - nsRight, y, nsRight, nsTop, u + nsLeft + centerW, v, nsRight, nsTop, atlasW, atlasH);
            // Bottom-Left
            blit(gui, x, y + height - nsBottom, nsLeft, nsBottom, u, v + nsTop + centerH, nsLeft, nsBottom, atlasW, atlasH);
            // Bottom-Right
            blit(gui, x + width - nsRight, y + height - nsBottom, nsRight, nsBottom, u + nsLeft + centerW, v + nsTop + centerH, nsRight, nsBottom, atlasW, atlasH);

            // --- BORDES (EDGES) ---
            // Superior
            blit(gui, x + nsLeft, y, width - nsLeft - nsRight, nsTop, u + nsLeft, v, centerW, nsTop, atlasW, atlasH);
            // Inferior
            blit(gui, x + nsLeft, y + height - nsBottom, width - nsLeft - nsRight, nsBottom, u + nsLeft, v + nsTop + centerH, centerW, nsBottom, atlasW, atlasH);
            // Izquierdo
            blit(gui, x, y + nsTop, nsLeft, height - nsTop - nsBottom, u, v + nsTop, nsLeft, centerH, atlasW, atlasH);
            // Derecho
            blit(gui, x + width - nsRight, y + nsTop, nsRight, height - nsTop - nsBottom, u + nsLeft + centerW, v + nsTop, nsRight, centerH, atlasW, atlasH);

            // --- CENTRO (BODY) ---
            float centerRenderWidth = width - nsLeft - nsRight;
            float centerRenderHeight = height - nsTop - nsBottom;
            if (centerRenderWidth > 0 && centerRenderHeight > 0) {
                if (nsCenterMode == CenterMode.REPEAT) {
                    // Tu bucle de REPEAT usando u+nsLeft y v+nsTop
                } else { // STRETCH
                    blit(gui, x + nsLeft, y + nsTop, centerRenderWidth, centerRenderHeight, u + nsLeft, v + nsTop, centerW, centerH, atlasW, atlasH);
                }
            }
        }

        private void drawAnimatedInternal(GuiGraphics gui, float frameW, float frameH, float atlasW, float atlasH, float r, float g, float b, int frames) {
            if (frames <= 0 || animDuration <= 0) return;
            long currentTime = Util.getMillis();

            if (!animInterpolate || frames <= 1) {
                int frameIndex = (int) ((currentTime / animDuration) % frames);
                float currentV = v + frameIndex * frameH;
                blit(gui, x, y, width, height, u, currentV, frameW, frameH, atlasW, atlasH);
            } else {
                long totalDuration = (long) animDuration * frames;
                long timeInAnim = currentTime % totalDuration;
                int frameIndex = (int) (timeInAnim / animDuration);
                int nextFrameIndex = (frameIndex + 1) % frames;
                float progress = (timeInAnim % animDuration) / (float) animDuration;

                // Calculamos UVs del frame actual
                float uMin = u / atlasW;
                float uMax = (u + frameW) / atlasW;
                float vMin = (v + frameIndex * frameH) / atlasH;
                float vMax = (v + frameIndex * frameH + frameH) / atlasH;

                // Calculamos el offset UV para el siguiente frame
                // Offset = (V_next - V_current) / AlturaTotal
                float vOffset = ((v + nextFrameIndex * frameH) - (v + frameIndex * frameH)) / atlasH;

                // Configuramos el Shader
                RenderSystem.setShader(GenXShaders::getAnimatedTexShader);
                if (GenXShaders.getAnimatedTexShader() != null) {
                    GenXShaders.getAnimatedTexShader().safeGetUniform("Progress").set(progress);
                    GenXShaders.getAnimatedTexShader().safeGetUniform("FrameOffset").set(0.0f, vOffset);
                }

                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.setShaderTexture(0, texture.res());

                // Dibujamos el QUAD manualmente
                Tesselator tesselator = Tesselator.getInstance();
                BufferBuilder buffer = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                Matrix4f matrix = gui.pose().last().pose();

                buffer.addVertex(matrix, x, y + height, 0).setUv(uMin, vMax).setColor(r, g, b, alpha);
                buffer.addVertex(matrix, x + width, y + height, 0).setUv(uMax, vMax).setColor(r, g, b, alpha);
                buffer.addVertex(matrix, x + width, y, 0).setUv(uMax, vMin).setColor(r, g, b, alpha);
                buffer.addVertex(matrix, x, y, 0).setUv(uMin, vMin).setColor(r, g, b, alpha);

                BufferUploader.drawWithShader(buffer.buildOrThrow());
            }
        }

        // Nuevo blit que soporta coordenadas FLOAT para suavidad total
        private void blit(GuiGraphics gui, float x, float y, float destW, float destH, float u, float v, float sourceW, float sourceH, float atlasW, float atlasH) {
            float uMin = u / atlasW;
            float uMax = (u + sourceW) / atlasW;
            float vMin = v / atlasH;
            float vMax = (v + sourceH) / atlasH;

            RenderSystem.setShaderTexture(0, texture.res());
            RenderSystem.setShader(GameRenderer::getPositionTexShader);

            Matrix4f matrix = gui.pose().last().pose();

            // 1. Obtenemos el Tesselator y el Buffer
            Tesselator tesselator = Tesselator.getInstance();
            BufferBuilder buffer = tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);

            // 2. Añadimos los vértices (Sintaxis 1.21.x)
            buffer.addVertex(matrix, x, y + destH, 0).setUv(uMin, vMax);
            buffer.addVertex(matrix, x + destW, y + destH, 0).setUv(uMax, vMax);
            buffer.addVertex(matrix, x + destW, y, 0).setUv(uMax, vMin);
            buffer.addVertex(matrix, x, y, 0).setUv(uMin, vMin);

            // 3. CAMBIO CLAVE: Construimos el MeshData y lo subimos
            MeshData meshData = buffer.build();
            if (meshData != null) {
                BufferUploader.drawWithShader(meshData);
            }
        }

    }


    public static class TextBuilder {
        private final Component componentText;
        private final FormattedCharSequence charSequenceText;
        private final int x, y;

        private float scale = 1.0f;
        private int color = 0xFFFFFFFF;
        private boolean shadow = false;
        private Render.TextAlign align = Render.TextAlign.LEFT;
        private ResLoader fontLocation = null;

        public TextBuilder(Component text, int x, int y) {
            this.componentText = text;
            this.charSequenceText = null;
            this.x = x;
            this.y = y;
        }

        public TextBuilder(FormattedCharSequence text, int x, int y) {
            this.componentText = null;
            this.charSequenceText = text;
            this.x = x;
            this.y = y;
        }

        public TextBuilder scale(float scale) {
            this.scale = scale;
            return this;
        }

        /**
         * Define el color usando componentes RGBA (0-255).
         */
        public TextBuilder color(int a, int r, int g, int b) {
            this.color = ((a & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
            return this;
        }

        /**
         * Define el color usando un entero hexadecimal (0xAARRGGBB).
         */
        public TextBuilder color(int color) {
            this.color = color;
            return this;
        }

        public TextBuilder shadow(boolean shadow) {
            this.shadow = shadow;
            return this;
        }

        public TextBuilder align(Render.TextAlign align) {
            this.align = align;
            return this;
        }

        public TextBuilder font(ResLoader font) {
            this.fontLocation = font;
            return this;
        }

        public void draw(GuiGraphics gui) {
            Font font = Minecraft.getInstance().font;
            PoseStack poseStack = gui.pose();
            poseStack.pushPose();
            poseStack.translate(x, y, 0);
            poseStack.scale(scale, scale, 1.0f);

            if (componentText != null) {
                // Lógica para Component con soporte de fuente personalizada
                Component textToDraw = (fontLocation == null) ? componentText :
                        componentText.copy().withStyle(style -> style.withFont(fontLocation.res()));

                List<Component> lines = splitComponentByLines(textToDraw);
                for (int i = 0; i < lines.size(); i++) {
                    Component line = lines.get(i);
                    int lineWidth = font.width(line);
                    float offsetX = getOffsetX(lineWidth);
                    gui.drawString(font, line, (int) offsetX, i * font.lineHeight, color, shadow);
                }
            } else if (charSequenceText != null) {
                // Lógica para FormattedCharSequence
                int lineWidth = font.width(charSequenceText);
                float offsetX = getOffsetX(lineWidth);
                gui.drawString(font, charSequenceText, (int) offsetX, 0, color, shadow);
            }

            poseStack.popPose();
        }

        private float getOffsetX(int lineWidth) {
            return switch (align) {
                case CENTER -> -lineWidth / 2f;
                case RIGHT -> -lineWidth;
                case LEFT -> 0;
            };
        }

        private List<Component> splitComponentByLines(Component text) {
            List<Component> lines = new ArrayList<>();
            String[] stringLines = text.getString().split("\\n");
            if (stringLines.length == 0) return lines;
            for (String line : stringLines) {
                lines.add(Component.literal(line).setStyle(text.getStyle()));
            }
            return lines;
        }
    }
}