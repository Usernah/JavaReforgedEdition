package net.alnv.javareforged.client.components.RenderLayers;

import net.alnv.javareforged.API.utils.WidgetAnimator;
import net.alnv.javareforged.client.components.SamplesLayers.Button_Layer;
import net.alnv.javareforged.API.components.widgets.JavaBaseWidget;
import net.alnv.javareforged.API.components.widgets.Slider;
import net.alnv.javareforged.API.render.Draw;
import net.alnv.javareforged.API.render.Render;
import net.alnv.javareforged.API.utils.ResLoader;
import net.alnv.javareforged.API.utils.FactorCalculator;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelSummary;
import net.neoforged.fml.ModList;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static net.alnv.javareforged.Javareforged.MODID;
import static net.alnv.javareforged.client.components.UIComponents.BTN_H_SMALL;

public class Button_Renders {

    private static AbstractWidget selectedWidget = null;
    private static long selectionTime = 0;
    private static final int TRANSLUCENT_HEADER_H = BTN_H_SMALL;

    private static final ResLoader SLIDER_THUMB = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/slider_base.png");

    private static final ResLoader ICON_ADD_MS = ResLoader.NameSpaceAndPatch(MODID, "textures/icons/add_microsoft.png");
    private static final ResLoader ICON_ADD_LOCAL = ResLoader.NameSpaceAndPatch(MODID, "textures/icons/add_local.png");
    private static final ResLoader ICON_STEVE = ResLoader.NameSpaceAndPatch("minecraft", "textures/entity/steve.png");
    private static final ResLoader DEFAULT_PACK_ICON = ResLoader.NameSpaceAndPatch("minecraft", "textures/misc/unknown_pack.png");

    private static String cachedPackSignature = "";
    private static ResLoader cachedPackIcon = DEFAULT_PACK_ICON;
    private static long nextPackIconRefreshAt = 0L;

    public static void startSelection(AbstractWidget widget) {
        selectedWidget = widget;
        selectionTime = Util.getMillis();
    }

    public static void resetSelection() {
        selectedWidget = null;
        selectionTime = 0;
    }

    public static boolean isTransitioning() {
        return selectedWidget != null;
    }

    public static float getGlobalAlpha() {
        if (selectedWidget == null) return 1.0f;
        float fadeProgress = (float)(Util.getMillis() - selectionTime) / 350.0f;
        return Mth.clamp(1.0f - fadeProgress, 0.0f, 1.0f);
    }

    private static ResLoader getCurrentResourcePackIcon() {
        long now = Util.getMillis();
        if (now < nextPackIconRefreshAt && cachedPackIcon != null) {
            return cachedPackIcon;
        }
        nextPackIconRefreshAt = now + 1000L;

        Object repository = invokeNoArg(Minecraft.getInstance(), "getResourcePackRepository");
        if (repository == null) {
            cachedPackIcon = DEFAULT_PACK_ICON;
            return cachedPackIcon;
        }

        Object selectedObj = invokeNoArg(repository, "getSelectedPacks");
        if (!(selectedObj instanceof Iterable<?> selectedPacks)) {
            cachedPackIcon = DEFAULT_PACK_ICON;
            return cachedPackIcon;
        }

        List<String> ids = new ArrayList<>();
        List<Object> regularCandidates = new ArrayList<>();
        List<Object> fallbackCandidates = new ArrayList<>();
        Object vanillaCandidate = null;

        for (Object pack : selectedPacks) {
            String id = getPackId(pack);
            if (id != null) {
                ids.add(id);
                if ("vanilla".equals(id)) {
                    vanillaCandidate = pack;
                } else if (id.startsWith("mod/")) {
                    fallbackCandidates.add(pack);
                } else {
                    regularCandidates.add(pack);
                }
            } else {
                fallbackCandidates.add(pack);
            }
        }

        String signature = String.join("|", ids);
        if (signature.equals(cachedPackSignature) && cachedPackIcon != null) {
            return cachedPackIcon;
        }
        cachedPackSignature = signature;

        ResLoader dynamicIcon = null;

        for (Object pack : regularCandidates) {
            dynamicIcon = loadPackIcon(pack, getPackId(pack));
            if (dynamicIcon != null) break;
        }

        if (dynamicIcon == null && vanillaCandidate != null) {
            dynamicIcon = loadPackIcon(vanillaCandidate, "vanilla");
        }

        if (dynamicIcon == null) {
            for (Object pack : fallbackCandidates) {
                dynamicIcon = loadPackIcon(pack, getPackId(pack));
                if (dynamicIcon != null) break;
            }
        }

        cachedPackIcon = (dynamicIcon != null) ? dynamicIcon : DEFAULT_PACK_ICON;
        return cachedPackIcon;
    }

    private static ResLoader loadPackIcon(Object pack, String packId) {
        if (pack == null) return null;

        Object packResources = invokeNoArg(pack, "open");
        if (packResources == null) return null;

        String resolvedId = (packId == null || packId.isEmpty()) ? "unknown" : packId;
        String cacheKey = "resource_pack_icon/" + resolvedId;
        InputStream iconStream = null;

        try {
            iconStream = openPackIconStream(packResources);
            if (iconStream == null) return null;

            byte[] iconBytes = iconStream.readAllBytes();
            if (iconBytes.length == 0) return null;

            return ResLoader.fromStream(cacheKey, cacheKey, () -> new ByteArrayInputStream(iconBytes));
        } catch (Exception ignored) {
            return null;
        } finally {
            closeQuietly(iconStream);
            closeQuietly(packResources);
        }
    }

    private static InputStream openPackIconStream(Object packResources) {
        InputStream stream = tryOpenRootResource(packResources, "openRoot");
        if (stream != null) return stream;
        return tryOpenRootResource(packResources, "getRootResource");
    }

    private static InputStream tryOpenRootResource(Object target, String methodName) {
        for (Method method : target.getClass().getMethods()) {
            if (!method.getName().equals(methodName)) continue;

            try {
                Class<?>[] params = method.getParameterTypes();
                Object rawResult;

                if (params.length == 1 && params[0].isArray() && params[0].getComponentType() == String.class) {
                    rawResult = method.invoke(target, (Object) new String[]{"pack.png"});
                } else if (params.length == 1 && params[0] == String.class) {
                    rawResult = method.invoke(target, "pack.png");
                } else {
                    continue;
                }

                InputStream stream = unwrapToStream(rawResult);
                if (stream != null) return stream;
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static InputStream unwrapToStream(Object raw) {
        if (raw == null) return null;
        if (raw instanceof InputStream stream) return stream;
        if (raw instanceof Optional<?> optional) return unwrapToStream(optional.orElse(null));
        if (raw instanceof java.util.function.Supplier<?> supplier) return unwrapToStream(supplier.get());

        Object getResult = invokeNoArg(raw, "get");
        if (getResult != null && getResult != raw) return unwrapToStream(getResult);
        return null;
    }

    private static Object invokeNoArg(Object target, String methodName) {
        if (target == null) return null;
        try {
            Method method = target.getClass().getMethod(methodName);
            return method.invoke(target);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String asString(Object value) {
        return value != null ? String.valueOf(value) : null;
    }

    private static String getPackId(Object pack) {
        return asString(invokeNoArg(pack, "getId"));
    }

    private static void closeQuietly(Object value) {
        if (value instanceof AutoCloseable closeable) {
            try {
                closeable.close();
            } catch (Exception ignored) {
            }
        }
    }

    public static void MiniSquareButton(GuiGraphics gui, JavaBaseWidget widget, ResLoader img) {
        // 1. EL DISPARO: Disparamos la animación del tamaño físico
        // Si tiene el mouse, le decimos que se expanda 1.0f píxel desde su base.
        float targetPadding = widget.isHoveredOrFocused() ? 1.0f : 0.0f;

        WidgetAnimator.widget(widget)
                .time(150) // Antes tenías 0, le damos 150ms para ver la magia del Easing
                .expand(targetPadding)
                .start();

        // 2. EL DIBUJO: Tomamos los valores ACTUALES (ya modificados por el motor)
        float currentX = widget.getX();
        float currentY = widget.getY();
        float currentW = widget.getWidth();
        float currentH = widget.getHeight();

        Button_Layer layer = new Button_Layer(gui, widget);

        // 3. Dibujamos el fondo del botón con los valores animados
        layer.DefaulButton(currentX, currentY, currentW, currentH);

        // 4. Centramos el icono matemáticamente usando el tamaño actual del botón
        // El tamaño del icono se mantiene fijo en 12x12 (24/2)
        float iconSize = 12.0f;
        float iconX = currentX + (currentW / 2.0f) - (iconSize / 2.0f);
        float iconY = currentY + (currentH / 2.0f) - (iconSize / 2.0f);

        layer.DefaulIcon(img, iconX, iconY, iconSize, iconSize);
    }

    public static void CardRenderBase(GuiGraphics gui, JavaBaseWidget widget) {
        Button_Layer layer = new Button_Layer(gui, widget);
        layer.CardDefault(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight());
    }

    public static void CardHoverEffect(GuiGraphics gui, JavaBaseWidget widget, int size, int time) {
        float target = widget.isHovered() ? 1.0f : 0.0f;
        float progress = FactorCalculator.animate(widget, target, time);
        float expansion = size * progress;
        float halfExpansion = expansion / 2.0f;

        float newX = widget.getX() - halfExpansion;
        float newY = widget.getY() - halfExpansion;
        float newW = widget.getWidth() + expansion;
        float newH = widget.getHeight() + expansion;

        Button_Layer layer = new Button_Layer(gui, widget);
        layer.CardDefault(newX, newY, newW, newH);
    }

    public static void CardBaseButton(GuiGraphics gui, JavaBaseWidget widget, ResLoader icon, Component Text, ResLoader icon2, int size, int time) {
        Button_Layer layer = new Button_Layer(gui, widget);
        boolean isSelected = (widget == selectedWidget);
        boolean isTransitioning = (selectedWidget != null);
        boolean shouldExpand = isSelected || (!isTransitioning && widget.isHoveredOrFocused());

        float targetValue = 0.0f;
        if (shouldExpand) {
            targetValue = isSelected ? 1.5f : 1.0f;
        }

        float progress = FactorCalculator.animate(widget, targetValue, time);
        float expansion = size * progress;
        float halfExpansion = expansion / 2.0f;

        float newX = widget.getX() - halfExpansion;
        float newY = widget.getY() - halfExpansion;
        float newTextY = newY + expansion;
        float newW = widget.getWidth() + expansion;
        float newH = widget.getHeight() + expansion;
        float newIcoW = 113 + expansion;
        float newIcoH = 113 + expansion;
        float TextSize = 1.0F + (expansion * 0.015F );

        layer.CardDefault(newX, newY, newW, newH);

        if (shouldExpand) {
            layer.CardIcon(icon, newX, newY, newW, newH, newIcoW, newIcoH);
        } else {
            layer.CardIcon(icon2, newX, newY, newW, newH, newIcoW, newIcoH);
        }

        layer.CardText(Text, newX + (newIcoW / 2) - 4,newTextY + 80, TextSize, 255, 255, 255);
    }

    private static Button_Layer prepareTranslucentBase(GuiGraphics gui, JavaBaseWidget widget) {
        Button_Layer layer = new Button_Layer(gui, widget);

        float target = widget.active && widget.isHoveredOrFocused() ? 1.0f : 0.0f;
        float progress = FactorCalculator.animate(widget, target, 0);
        float expansion = 1.0f * progress;

        int headerH = TRANSLUCENT_HEADER_H;
        boolean isSmallButton = widget.getHeight() <= headerH;

        float newX = widget.getX() - expansion;
        float newY = widget.getY() - expansion;
        float newW = widget.getWidth() + (expansion * 2);
        float newH = widget.getHeight() + (expansion * 2);

        layer.BaseTrans(widget.getX(), widget.getY(), widget.getWidth(), headerH);

        if (!isSmallButton) {
            layer.BaseInfoTrans(widget.getX(), widget.getY() + headerH, widget.getWidth(), widget.getHeight() - headerH);
        }

        if (widget.active && widget.isHoveredOrFocused()) {
            layer.BaseHover(newX, newY, newW, newH);
        }
        return layer;
    }

    public static void RenderGenericButton(GuiGraphics gui, JavaBaseWidget widget, String text) {
        prepareTranslucentBase(gui, widget);
        int x = widget.getX();
        int y = widget.getY();
        int w = widget.getWidth();

        int textY = y + (TRANSLUCENT_HEADER_H / 2) - 4;

        // FIX: Protección contra null
        String safeText = text != null ? text : "???";

        Draw.text(Component.literal(safeText), x + w / 2, textY)
                .align(Render.TextAlign.CENTER)
                .color(0xFFFFFFFF)
                .scale(0.8F)
                .shadow(false)
                .draw(gui);
    }

    public static void RenderGenericCycleButton(GuiGraphics gui, JavaBaseWidget widget, String keyText, String valueText) {
        prepareTranslucentBase(gui, widget);

        int x = widget.getX();
        int y = widget.getY();
        int w = widget.getWidth();
        int textY = y + (TRANSLUCENT_HEADER_H / 2) - 4;
        int textColor = widget.active ? 0xFFFFFFFF : 0xFF8D6A6A;

        String safeKey = keyText != null ? keyText : "";
        String safeValue = valueText != null ? valueText : "";

        Draw.text(Component.literal(safeKey), x + 4, textY)
                .align(Render.TextAlign.LEFT)
                .color(textColor)
                .scale(0.8F)
                .shadow(false)
                .draw(gui);

        Draw.text(Component.literal(safeValue), x + w - 4, textY)
                .align(Render.TextAlign.RIGHT)
                .color(textColor)
                .scale(0.8F)
                .shadow(false)
                .draw(gui);
    }

    public static void RenderVideoSettings(GuiGraphics gui, JavaBaseWidget widget) {
        prepareTranslucentBase(gui, widget);

        int x = widget.getX();
        int y = widget.getY();
        int w = widget.getWidth();
        int titleH = TRANSLUCENT_HEADER_H;

        Draw.text(Component.literal("Video y Graficos"), x + w / 2, y + (titleH / 2) - 4)
                .align(Render.TextAlign.CENTER)
                .color(0xFFFFFFFF)
                .scale(0.8F)
                .shadow(false)
                .draw(gui);

        int centerX = x;
        int gap = 5;
        float scale = 0.6f;
        int lineHeight = 8;
        int startY = y + titleH + 4;

        Options opts = Minecraft.getInstance().options;
        String[] keys = {"Render D.", "Graficos", "Resolucion", "Brillo", "Shaders"};
        String[] values = {
                opts.renderDistance().get() + " Chunks",
                opts.graphicsMode().get().toString(),
                Minecraft.getInstance().getWindow().getWidth() + "x" + Minecraft.getInstance().getWindow().getHeight(),
                (int)(opts.gamma().get() * 100) + "%",
                "No Compat."
        };

        for (int i = 0; i < 5; i++) {
            int rowY = startY + (i * lineHeight);
            Draw.text(Component.literal(keys[i]), centerX + gap, rowY)
                    .align(Render.TextAlign.LEFT).scale(scale).shadow(false).color(0xFFAAAAAA).draw(gui);
            Draw.text(Component.literal(values[i]), centerX - gap + w, rowY)
                    .align(Render.TextAlign.RIGHT).scale(scale).shadow(false).color(0xFFAAAAAA).draw(gui);
        }
    }

    public static void RenderResourcePacks(GuiGraphics gui, JavaBaseWidget widget) {
        prepareTranslucentBase(gui, widget);

        int x = widget.getX();
        int y = widget.getY();
        int w = widget.getWidth();
        int titleH = TRANSLUCENT_HEADER_H;

        Draw.text(Component.literal("Paquetes de Recursos"), x + w / 2, y + (titleH / 2) - 4)
                .align(Render.TextAlign.CENTER)
                .color(0xFFFFFFFF)
                .shadow(false)
                .scale(0.8F)
                .draw(gui);

        ResLoader currentPackIcon = getCurrentResourcePackIcon();
        int infoX = x;
        int infoY = y + titleH;
        int infoW = w;
        int infoH = widget.getHeight() - titleH;

        if (infoW > 0 && infoH > 0) {
            float previewSize = 275.0f / 2.0f;
            Render.Scissor(gui, infoX, infoY, infoW, infoH);
            Draw.image(currentPackIcon, infoX, infoY, previewSize, previewSize).draw(gui);
            Render.ScissorClose(gui);
        }
    }

    public static void RenderInfoButton(GuiGraphics gui, JavaBaseWidget widget) {
        prepareTranslucentBase(gui, widget);

        int x = widget.getX();
        int y = widget.getY();
        int w = widget.getWidth();
        int titleH = TRANSLUCENT_HEADER_H;

        Draw.text(Component.literal("Informacion"), x + w / 2, y + (titleH / 2) - 4)
                .align(Render.TextAlign.CENTER)
                .color(0xFFFFFFFF)
                .scale(0.8F)
                .shadow(false)
                .draw(gui);

        int centerX = x;
        int gap = 5;
        float scale = 0.6f;
        int lineHeight = 8;
        int startY = y + titleH + 4;

        String mcVer = SharedConstants.getCurrentVersion().getName();
        String forgeVer = getModVersion("neoforge");
        String javaReforgedVer = getModVersion("javareforged");
        String apiVer = getModVersion("javareforged");

        String[] keys = {"Minecraft", "NeoForge", "JavaReforged", "javareforged", "Extra"};
        String[] values = {
                mcVer,
                forgeVer,
                javaReforgedVer,
                apiVer,
                "Sin Info"
        };

        for (int i = 0; i < 5; i++) {
            int rowY = startY + (i * lineHeight);
            Draw.text(Component.literal(keys[i]), centerX + gap, rowY)
                    .align(Render.TextAlign.LEFT).scale(scale).shadow(false).color(0xFFAAAAAA).draw(gui);
            Draw.text(Component.literal(values[i]), centerX - gap + w, rowY)
                    .align(Render.TextAlign.RIGHT).scale(scale).shadow(false).color(0xFFAAAAAA).draw(gui);
        }
    }

    public static void RenderGenericSlider(GuiGraphics gui, JavaBaseWidget widget, String label) {
        if (widget instanceof Slider) {
            RenderGenericSlider(gui, widget, label, ((Slider<?>) widget).getValue().toString());
        }
    }

    public static void RenderGenericSlider(GuiGraphics gui, JavaBaseWidget widget, String label, String valueText) {
        Button_Layer layer = prepareTranslucentBase(gui, widget);

        int x = widget.getX();
        int y = widget.getY();
        int w = widget.getWidth();
        int h = widget.getHeight();

        layer.BaseDef2(x, y, w, h);

        if (widget instanceof Slider) {
            Slider<?> slider = (Slider<?>) widget;
            double progress = slider.getProgress();

            float thumbW = 11 / 2f;
            float thumbH = 26 / 2f;
            float padding = 3.0f;

            float trackWidth = w - (padding * 2) - thumbW;
            float thumbX = x + padding + (float)(progress * trackWidth);
            float thumbY = y + (h - thumbH) / 2f;

            Draw.image(SLIDER_THUMB, thumbX, thumbY, thumbW, thumbH)
                    .nineSlice(1)
                    .atlasSize(3, 3)
                    .draw(gui);

            float textY = y - 8.0f;
            float textScale = 0.8f;

            // FIX: Protección contra null
            String safeLabel = label != null ? label : "";
            String safeValue = valueText != null ? valueText : "";

            Draw.text(Component.literal(safeLabel), x, (int)textY)
                    .align(Render.TextAlign.LEFT)
                    .scale(textScale)
                    .color(0xFFFFFFFF)
                    .shadow(false)
                    .draw(gui);

            Draw.text(Component.literal(safeValue), x + w, (int)textY)
                    .align(Render.TextAlign.RIGHT)
                    .scale(textScale)
                    .color(0xFFFFFFFF)
                    .shadow(false)
                    .draw(gui);
        }
    }

    public static void RenderAccountButton(GuiGraphics gui, JavaBaseWidget widget, String playerName, boolean isLocal, ResLoader skin) {
        int x = widget.getX();
        int y = widget.getY();
        int w = widget.getWidth();
        int h = widget.getHeight();

        int bgAlpha = (int)(255 * 0.35f);
        gui.fill(x, y, x + w, y + h, (bgAlpha << 24) | 0x161717);

        int lineAlpha = (int)(255 * 0.50f);
        gui.fill(x, y + h - 1, x + w, y + h, (lineAlpha << 24) | 0x161717);

        int iconBoxSize = 36 / 2;
        int iconBoxX = x + (6 / 2);
        int iconBoxY = y + (6 / 2);
        gui.fill(iconBoxX, iconBoxY, iconBoxX + iconBoxSize, iconBoxY + iconBoxSize, 0xFF161717);

        ResLoader iconToDraw = (skin != null) ? skin : ICON_STEVE;
        Draw.image(iconToDraw, iconBoxX + 1, iconBoxY + 1, iconBoxSize - 2, iconBoxSize - 2).draw(gui);

        int textX = x + (50 / 2);
        int textY = y + (18 / 2);

        // FIX: Protección contra null en playerName
        String safeName = playerName != null ? playerName : "Desconocido";

        Draw.text(Component.literal(safeName), textX, textY)
                .align(Render.TextAlign.LEFT)
                .color(0xFFFFFFFF)
                .shadow(false)
                .draw(gui);

        if (isLocal) {
            Draw.text(Component.literal("usuario local"), textX, textY + 10)
                    .align(Render.TextAlign.LEFT)
                    .scale(0.7f)
                    .color(0xFFD83F3F)
                    .shadow(false)
                    .draw(gui);
        }

        if (widget.isHoveredOrFocused()) {
            gui.fill(x, y, x + w, y + h, 0x20FFFFFF);
        }
    }

    public static void RenderAddAccountButton(GuiGraphics gui, JavaBaseWidget widget, String text, boolean isMicrosoft) {
        int x = widget.getX();
        int y = widget.getY();
        int w = widget.getWidth();
        int h = widget.getHeight();

        int lineAlpha = (int)(255 * 0.50f);
        gui.fill(x, y + h - 1, x + w, y + h, (lineAlpha << 24) | 0x161717);

        int iconBoxSize = 36 / 2;
        int iconBoxX = x + (6 / 2);
        int iconBoxY = y + (6 / 2);
        gui.fill(iconBoxX, iconBoxY, iconBoxX + iconBoxSize, iconBoxY + iconBoxSize, 0xFF161717);

        ResLoader icon = isMicrosoft ? ICON_ADD_MS : ICON_ADD_LOCAL;
        Draw.image(icon, iconBoxX + 1, iconBoxY + 1, iconBoxSize - 2, iconBoxSize - 2).draw(gui);

        int textX = x + (50 / 2);
        int textY = y + (18 / 2);

        // FIX: Protección contra null
        String safeText = text != null ? text : "";

        Draw.text(Component.literal(safeText), textX, textY)
                .align(Render.TextAlign.LEFT)
                .color(0xFF47474C)
                .shadow(false)
                .draw(gui);

        if (widget.isHoveredOrFocused()) {
            gui.fill(x, y, x + w, y + h, 0x10000000);
        }
    }

    public static void RenderWorldButton(GuiGraphics gui, JavaBaseWidget widget, ResLoader icon, LevelSummary summary) {
        Button_Layer layer = new Button_Layer(gui, widget);
        int x = widget.getX();
        int y = widget.getY();
        int w = widget.getWidth();
        int h = widget.getHeight();

        // 1. Datos
        String worldName = summary.getLevelName();
        GameType gameMode = summary.getGameMode();
        boolean cheats = summary.hasCommands();
        String version = summary.getWorldVersionName().getString();
        String date = java.text.DateFormat.getDateInstance().format(new java.util.Date(summary.getLastPlayed()));

        // 2. Colores
        int gameModeColor = switch (gameMode) {
            case CREATIVE -> 0xFF8e2bb8;
            case SURVIVAL -> 0xFF30b568;
            case ADVENTURE -> 0xFF820F0F;
            case SPECTATOR -> 0xFFAAAAAA;
            default -> 0xFFFFFFFF;
        };

        // 3. Render Fondo
        if (icon != null) Draw.image(icon, x, y, w, h).draw(gui);
        layer.MapButton(x, y, w, h);

        // 4. Nombre del mundo
        Draw.text(Component.literal(worldName), x + 3, y + 42)
                .align(Render.TextAlign.LEFT).scale(0.7F).color(0xFF161717).shadow(false).draw(gui);

        // --- LÓGICA DE ETIQUETAS DINÁMICAS (Línea de abajo) ---
        float labelScale = 0.5f;
        int labelY = y + 59;
        int cursorX = x + 3; // Nuestro "puntero" que se mueve a la derecha

        // A. Modo de Juego
        String gmText = gameMode.getName().toUpperCase();
        Draw.text(Component.literal(gmText), cursorX, labelY)
                .font(Button_Layer.MI_FUENTE_TEN).scale(labelScale).color(gameModeColor).shadow(false).draw(gui);

        // Movemos el cursor: posición actual + ancho del texto escalado + 2px de margen
        cursorX += (int)(Minecraft.getInstance().font.width(gmText) * labelScale) + 2;

        // B. Trucos (Solo si existen, añadimos el punto antes)
        if (cheats) {
            // Dibujamos el punto separador
            Draw.text(Component.literal("•"), cursorX, labelY)
                    .font(Button_Layer.MI_FUENTE_TEN).scale(labelScale).color(0xFF161717).shadow(false).draw(gui);

            cursorX += (int)(Minecraft.getInstance().font.width("•") * labelScale) + 3;

            // Dibujamos TRUCOS
            Draw.text(Component.literal("TRUCOS"), cursorX, labelY)
                    .font(Button_Layer.MI_FUENTE_TEN).scale(labelScale).color(0xFF0d99b2).shadow(false).draw(gui);

            cursorX += (int)(Minecraft.getInstance().font.width("TRUCOS") * labelScale) + 2;
        }

        // --- LÓGICA DE FECHA Y VERSIÓN (Línea del medio) ---
        int infoY = y + 51; // y + 50 + 1 como pediste
        int infoX = x + 3;

        // Dibujamos Fecha
        Draw.text(Component.literal(date), infoX, infoY)
                .font(Button_Layer.MI_FUENTE_TEN).scale(labelScale).color(0xFFAAAAAA).shadow(false).draw(gui);

        infoX += (int)(Minecraft.getInstance().font.width(date) * labelScale) + 1;

        // Punto separador para la versión
        Draw.text(Component.literal("•"), infoX, infoY)
                .font(Button_Layer.MI_FUENTE_TEN).scale(labelScale).color(0xFFAAAAAA).shadow(false).draw(gui);

        infoX += (int)(Minecraft.getInstance().font.width("•") * labelScale) + 3;

        // Dibujamos Versión (Ahora sigue a la fecha)
        Draw.text(Component.literal(version), infoX, infoY)
                .font(Button_Layer.MI_FUENTE_TEN).scale(labelScale).color(0xFFAAAAAA).shadow(false).draw(gui);
    }


    private static String getModVersion(String modId) {
        return ModList.get().getModFileById(modId) != null
                ? ModList.get().getModFileById(modId).versionString()
                : "N/A";
    }
}
