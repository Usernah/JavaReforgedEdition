package net.alnv.javareforged.client.components;

import net.alnv.javareforged.client.components.RenderLayers.Button_Renders;
import net.alnv.javareforged.client.components.SoundLayers.Button_Sounds;
import net.alnv.javareforged.API.components.widgets.Button;
import net.alnv.javareforged.API.components.widgets.JavaBaseWidget;
import net.alnv.javareforged.API.components.widgets.Slider;
import net.alnv.javareforged.API.components.interfaces.IWidgetRenderer;

import java.util.List;
import java.util.function.Consumer;

public class UIComponents {

    public static final int COL_WIDTH = 275 / 2;
    public static final int BTN_H_LARGE = 129 / 2;
    public static final int BTN_H_LARGE_2 = 177 / 2;
    public static final int BTN_H_SMALL = 33 / 2;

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

    public static Button createCycleButton(String label, List<String> values, int initialIndex, Consumer<Integer> onChange) {
        List<String> cycleValues = List.copyOf(values);
        int maxIndex = Math.max(cycleValues.size() - 1, 0);
        int[] currentIndex = {Math.max(0, Math.min(initialIndex, maxIndex))};

        return new Button.Builder(0, 0, COL_WIDTH, BTN_H_SMALL)
                .withRenderer((gui, widget, mx, my, pt) -> Button_Renders.RenderGenericCycleButton(
                        gui,
                        (JavaBaseWidget) widget,
                        label,
                        cycleValues.isEmpty() ? "" : cycleValues.get(currentIndex[0])
                ))
                .withSound(Button_Sounds.STANDARD)
                .onPress(btn -> {
                    if (cycleValues.isEmpty()) {
                        return;
                    }
                    currentIndex[0] = (currentIndex[0] + 1) % cycleValues.size();
                    onChange.accept(currentIndex[0]);
                })
                .build();
    }

    public static Button createBooleanCycleButton(String label, boolean initialValue, Consumer<Boolean> onChange) {
        return createCycleButton(label, List.of("No", "Si"), initialValue ? 1 : 0, index -> onChange.accept(index == 1));
    }

    public static Button createLargeButton(int h,IWidgetRenderer renderer, Button.OnPress onPress) {
        return new Button.Builder(0, 0, COL_WIDTH, h)
                .withRenderer(renderer)
                .withSound(Button_Sounds.STANDARD)
                .onPress(onPress)
                .build();
    }

    public static Button createLargeButton(int h, IWidgetRenderer renderer) {
        return createLargeButton(h, renderer, btn -> {});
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
