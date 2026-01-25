package net.alnv.javareforged.components;

import net.alnv.reforgedapi.API.components.widgets.Button;
import net.alnv.reforgedapi.API.render.Render;
import net.alnv.reforgedapi.API.utils.Anchor;
import net.alnv.reforgedapi.API.utils.ResLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

import static net.alnv.javareforged.Javareforged.MODID;

/**
 * Clase de ayuda que contiene una colección de "recetas" o "plantillas"
 * para renderizar widgets de formas predefinidas.
 */
public class WidgetsLayersSamples {

    // --- Campos para almacenar el contexto ---
    private final int x, y, w, h;
    private final GuiGraphics gui;
    private final AbstractWidget widget;

    private WidgetsLayersSamples(GuiGraphics gui, AbstractWidget widget, int x, int y, int w, int h) {
        this.gui = gui;
        this.widget = widget;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    public WidgetsLayersSamples(GuiGraphics gui, AbstractWidget widget) {
        this(gui, widget, widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight());
    }

    public static final ResLoader BTN_BASE = ResLoader.NameSpaceAndPatch(MODID,"textures/buttons/base_default.png");
    public static final ResLoader BTN_BASE_PRESS = ResLoader.NameSpaceAndPatch(MODID,"textures/buttons/base_default_press.png");
    public static final ResLoader BTN_HOVER = ResLoader.NameSpaceAndPatch(MODID,"textures/buttons/base_default_hover.png");
    public static final ResLoader BTN_HOVER_PRESS = ResLoader.NameSpaceAndPatch(MODID,"textures/buttons/base_default_hover_press.png");
    public static final ResLoader BTN_BACKGROUND = ResLoader.NameSpaceAndPatch(MODID,"textures/buttons/mc_pat_atlas.png");

    int Base_btn_ux = 0;
    int Base_btn_vy = 0;
    int Base_btn_uw = 0;
    int Base_btn_vh = 0;
    int Base_btn_bor_t = 2;
    int Base_btn_bor_b = 4;
    int Base_btn_bor_l = 2;
    int Base_btn_bor_r = 2;
    int Base_btn_atl_w = 5;
    int Base_btn_atl_h = 7;
    float border_factor = 1.0F;

    public static final ResLoader MI_FUENTE_TEN = ResLoader.NameSpaceAndPatch("javareforged", "minecraft_ten");

    public void TextBaseBtn(Component Text,int x, int y, int color, float scale, boolean shadow, Render.TextAlign align) {
        if (!(widget instanceof Button button)) {
            return;
        }
        Render.TEXT(this.gui, Text, x, y - 2, scale, color, shadow, align, MI_FUENTE_TEN);
    }

    public void IconButonBase(ResLoader Texture, int x, int y, int w, int h) {
        if (!(widget instanceof Button button)) {
            return;
        }
        Render.Texture(gui, Texture, widget.getX() + x, widget.getY() + y, 0, 0, w, h,w, h);
    }

    public void BaseButton() {
        if (!(widget instanceof Button button)) {
            return;
        }

        if (button.isPressed()) {
            Render.NineSliceAtlas(
                    this.gui, BTN_BASE_PRESS, widget.getWidth(),widget.getHeight(),widget.getX(),widget.getY(),
                    0, 0, Base_btn_atl_w, Base_btn_atl_w,
                    Base_btn_bor_t, Base_btn_bor_t, Base_btn_bor_l, Base_btn_bor_r,
                    Base_btn_atl_w, Base_btn_atl_w,
                    "stretch"
            );
        } else {
            Render.NineSliceAtlas(
                    this.gui, BTN_BASE, widget.getWidth(),widget.getHeight(),widget.getX(),widget.getY(),
                    0, 0, Base_btn_atl_w, Base_btn_atl_h,
                    Base_btn_bor_t,Base_btn_bor_b, Base_btn_bor_l, Base_btn_bor_r,
                    Base_btn_atl_w, Base_btn_atl_h,
                    "stretch"
            );
        }
    }

    public void HoverBaseButton() {
        Button button = null;
        if (widget instanceof Button) {
            button = (Button) widget;
        }

        if (button != null && button.isHovered()) {
            Render.NineSliceAtlas(
                    this.gui, BTN_HOVER, button.getWidth(),button.getHeight(), button.getX(), button.getY(),
                    button.isPressed() ? (35) : 21, Base_btn_vy, Base_btn_uw, button.isPressed() ? (7) : Base_btn_vh,
                    Base_btn_bor_t, button.isPressed() ? (3) : Base_btn_bor_b, Base_btn_bor_l, Base_btn_bor_r,
                    Base_btn_atl_w, Base_btn_atl_h,
                    "stretch"

            );
        }
    }


    public enum BackgroundColor {
        Withe(0, 0),
        Green(16, 0),
        DarkGray(32, 0),
        Red(0, 16),
        Purple(16, 16),
        Blue(32, 16),
        Yellow(0, 32),
        LightGray(16, 32),
        Dark(32, 32);


        public final int u;
        public final int v;

        BackgroundColor(int u, int v) {
            this.u = u;
            this.v = v;
        }

        public int getU() {
            return u;
        }
        public int getV() {
            return v;
        }
    }

    public void renderBackground(BackgroundColor color) {
        Button button = null;
        if (widget instanceof Button) {
            button = (Button) widget;
        }
        int back_w = 80 / 2;
        int back_h = 80 / 2;
        gui.pose().pushPose();
        gui.pose().translate(widget.getX(), widget.getY(), 0);
        Render.Scissor(gui, widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight());
        for (int y = 0; y < widget.getHeight(); y += back_h) {
            for (int x = 0; x < widget.getWidth(); x += back_w) {
                Render.DrawImageAtlas(gui, BTN_BACKGROUND, x, y, back_w, back_h, color.getU(), color.getV(), 16, 16, 50, 50);
            }
        }
        gui.pose().popPose();
        Render.ScissorClose(gui);
    }

}