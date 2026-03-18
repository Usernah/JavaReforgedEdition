package net.alnv.javareforged.client.components.SamplesLayers;

import net.alnv.javareforged.API.components.widgets.JavaBaseWidget;
import net.alnv.javareforged.API.render.Draw;
import net.alnv.javareforged.API.render.Render;
import net.alnv.javareforged.API.utils.ResLoader;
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
    private static final ResLoader BASE_HOVER = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/base_hov.png");
    private static final ResLoader TRANS_BASE = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/base_trans.png");
    private static final ResLoader TRANS_BASE_INFO = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/base_trans_info.png");
    private static final ResLoader TRANS_BASE_HOVER = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/base_hover.png");
    
    // Nueva textura para el Slider
    private static final ResLoader BASE_DEF_2 = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/base2.png");

    // Texturas para el botón de mapa
    private static final ResLoader MAP_BASE_UP = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/base_map_up.png");


    public void BaseTrans(float x, float y, float w, float h) {
            Draw.image(TRANS_BASE, x, y, w, h)
                    .nineSlice(2) // Bordes de 6px
                    .atlasSize(5, 5) // Tamaño del atlas
                    .draw(gui);
    }

    public void BaseInfoTrans(float x, float y, float w, float h) {
        Draw.image(TRANS_BASE_INFO, x, y, w, h)
                .nineSlice(2) // Bordes de 6px
                .atlasSize(5, 5) // Tamaño del atlas
                .draw(gui);
    }

    public void BaseHover(float x, float y, float w, float h) {
        Draw.image(TRANS_BASE_HOVER, x, y, w, h)
                .nineSlice(1) // Bordes de 6px
                .atlasSize(3, 3) // Tamaño del atlas
                .draw(gui);
    }
    
    // Nuevo método para dibujar la base del Slider
    public void BaseDef2(float x, float y, float w, float h) {
        Draw.image(BASE_DEF_2, x, y, w, h)
                .nineSlice(1) // Borde de 1px (según tu descripción)
                .atlasSize(3, 3) // Tamaño 3x3
                .draw(gui);
    }

    public void DefaulButton(float x, float y, float w, float h) {
            Draw.image(BASE_WITHE, x, y, w, h)
                    .nineSlice(3, 3, 3, 3, Draw.CenterMode.STRETCH) // Bordes de 6px
                    .atlasSize(5, 5) // Tamaño del atlas
                    .draw(gui);

        if (widget.isHoveredOrFocused()) {
            Draw.image(BASE_HOVER, x- 1, y-1, w+2, h+2)
                    .nineSlice(4, 4, 4, 4, Draw.CenterMode.STRETCH) // Bordes de 6px
                    .atlasSize(7, 7) // Tamaño del atlas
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

    public void MapButton(float x, float y, float w, float h) {
        float hUp = h * 0.60f;  // El 60% para la imagen de arriba
        float hDown = h * 0.40f; // El 40% para la base de abajo

        // 1. Parte de ARRIBA (60%) - MAP_BASE_UP
        Draw.image(MAP_BASE_UP, x, y, w, hUp)
                .nineSlice(2, 1, 2, 2) // Solo redondeamos esquinas superiores e laterales
                .uvSize(5, 4)
                .atlasSize(5,5)
                .draw(gui);

        // 2. Parte de ABAJO (40%) - BASE_WHITE (o la que uses de fondo)
        // El 'y' de esta parte empieza donde termina 'hUp'
        Draw.image(BASE_WITHE, x, y + hUp, w, hDown)
                .nineSlice(0, 2, 2, 2) // Solo redondeamos esquinas inferiores y laterales
                .uvSize(5, 3)
                .uvCord(0, 2)
                .atlasSize(5,5)
                .draw(gui);

        // 3. HOVER - Efecto exterior
        if (widget.isHoveredOrFocused()) {
            // Usamos un pequeño offset (-1) para que el borde del hover "envuelva" al botón
            Draw.image(BASE_HOVER, x - 1, y - 1, w + 2, h + 2).nineSlice(4).atlasSize(7, 7).draw(gui);
        }
    }
}