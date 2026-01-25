package net.alnv.javareforged.components.SamplesLayers;

import net.alnv.reforgedapi.API.components.widgets.JavaBaseWidget;
import net.alnv.reforgedapi.API.render.Draw;
import net.alnv.reforgedapi.API.render.Render;
import net.alnv.reforgedapi.API.utils.ResLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import static net.alnv.javareforged.Javareforged.MODID;

public class Button_Layer {

    private final GuiGraphics gui;
    private final JavaBaseWidget widget;

    public static final ResLoader MI_FUENTE_TEN = ResLoader.NameSpaceAndPatch("javareforged", "minecraft_ten");

    public Button_Layer(GuiGraphics gui, JavaBaseWidget widget) {
        this.gui = gui;
        this.widget = widget;
    }

    private static final ResLoader MAIN_CARD = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/main_card.png");
    private static final ResLoader BASE_WITHE = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/base.png");
    private static final ResLoader BASE_WITHE_HOVER = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/base_hov.png");
    private static final ResLoader BASE_TRANS = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/base_trans.png");
    private static final ResLoader BASE_TRANS_INFO = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/base_trans_info.png");
    private static final ResLoader BASE_HOVER = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/base_hover.png");


    public void BaseTrans(float x, float y, float w, float h) {
            Draw.image(BASE_TRANS, x, y, w, h)
                    .nineSlice(2) // Bordes de 6px
                    .atlasSize(5, 5) // Tamaño del atlas
                    .draw(gui);
    }

    public void BaseInfoTrans(float x, float y, float w, float h) {
        Draw.image(BASE_TRANS_INFO, x, y, w, h)
                .nineSlice(2) // Bordes de 6px
                .atlasSize(5, 5) // Tamaño del atlas
                .draw(gui);
    }

    public void BaseHover(float x, float y, float w, float h) {
        Draw.image(BASE_HOVER, x, y, w, h)
                .nineSlice(1) // Bordes de 6px
                .atlasSize(3, 3) // Tamaño del atlas
                .draw(gui);
    }

    public void DefaulButton(float x, float y, float w, float h) {

        if (widget.isHoveredOrFocused()) {
            Draw.image(BASE_WITHE_HOVER, x, y, w, h)
                    .nineSlice(3) // Bordes de 6px
                    .atlasSize(7, 7) // Tamaño del atlas
                    .draw(gui);
        } else {
            Draw.image(BASE_WITHE, x, y, w, h)
                    .nineSlice(2) // Bordes de 6px
                    .atlasSize(5, 5) // Tamaño del atlas
                    .draw(gui);
        }
    }

    public void DefaulIcon(ResLoader img, float x, float y, float w, float h) {
        Draw.image(img, x, y, w, h).draw(gui);

    }

    public void CardDefault(float x, float y, float w, float h){
        Draw.image(MAIN_CARD, x, y, w, h)
                .nineSlice(4) // Bordes de 6px
                .atlasSize(11, 11) // Tamaño del atlas
                .draw(gui);
    }

    public void CardIcon(ResLoader res, float x, float y, float w, float h, float imgW, float imgH) {

        Render.Scissor(gui, (int)x + 4, (int)y + 4, (int)w - 8, (int)h - 8); // Scissor sigue necesitando ints
        Draw.image(res, x, y , imgW, imgH)
                .uvCord(51,51)
                .uvSize(325, 325)
                .atlasSize(400, 400)
                .draw(gui);
        Render.ScissorClose(gui);

    }

    public void CardText(Component Text, float x, float y, float size, int R, int G, int B) {
        Draw.text(Text, (int)x, (int)y)
                .color(255,R,G,B)
                .align(Render.TextAlign.CENTER)
                .font(MI_FUENTE_TEN)
                .scale(size)
                .shadow(false)
                .draw(gui);
    }
}
