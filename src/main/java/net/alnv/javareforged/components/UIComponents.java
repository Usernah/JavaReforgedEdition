package net.alnv.javareforged.components;

import net.alnv.javareforged.components.RenderLayers.Button_Renders;
import net.alnv.javareforged.components.SoundLayers.Button_Sounds;
import net.alnv.reforgedapi.API.components.widgets.Button;
import net.alnv.reforgedapi.API.components.widgets.JavaBaseWidget;
import net.alnv.reforgedapi.API.components.widgets.Slider;
import net.alnv.reforgedapi.API.components.interfaces.IWidgetRenderer;

import java.util.function.Consumer;

public class UIComponents {

    public static final int COL_WIDTH = 246 / 2;
    public static final int BTN_H_LARGE = 122 / 2;
    public static final int BTN_H_SMALL = 36 / 2;

    public static Button createSmallButton(String text, Button.OnPress onPress) {
        return new Button.Builder(0, 0, COL_WIDTH, BTN_H_SMALL)
                .withRenderer((gui, widget, mx, my, pt) -> Button_Renders.RenderGenericButton(gui, (JavaBaseWidget) widget, text))
                .withSound(Button_Sounds.STANDARD)
                .onPress(onPress)
                .build();
    }

    public static Button createSmallButton(String text) {
        return createSmallButton(text, btn -> {});
    }

    public static Button createLargeButton(IWidgetRenderer renderer, Button.OnPress onPress) {
        return new Button.Builder(0, 0, COL_WIDTH, BTN_H_LARGE)
                .withRenderer(renderer)
                .withSound(Button_Sounds.STANDARD)
                .onPress(onPress)
                .build();
    }

    public static Button createLargeButton(IWidgetRenderer renderer) {
        return createLargeButton(renderer, btn -> {});
    }

    public static Slider<Integer> createSlider(String label, int min, int max, int step, Consumer<Integer> onChange) {
        Slider<Integer> slider = new Slider<>(0, 0, COL_WIDTH, BTN_H_SMALL, min, max, step);
        slider.setOnChange(onChange);
        
        slider.setPadding(3.0f);
        slider.setThumbWidth(10.0f / 2.0f);
        
        // Asignar sonido estándar para sliders
        slider.setSoundHandler(Button_Sounds.SLIDER_STANDARD);

        slider.setRenderer((gui, widget, mx, my, pt) -> Button_Renders.RenderGenericSlider(gui, (JavaBaseWidget) widget, label));
        return slider;
    }
}