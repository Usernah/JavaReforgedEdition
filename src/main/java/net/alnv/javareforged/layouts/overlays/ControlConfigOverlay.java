package net.alnv.javareforged.layouts.overlays;

import net.alnv.javareforged.API.components.widgets.ContainerWidget;
import net.alnv.javareforged.API.components.widgets.JavaBaseWidget;
import net.alnv.javareforged.API.components.widgets.Slider;
import net.alnv.javareforged.client.components.RenderLayers.Button_Renders;
import net.alnv.javareforged.client.components.UIComponents;
import net.alnv.javareforged.ui.UILayout;
import net.alnv.javareforged.ui.templates.ThreeColumnOverlay;
import net.alnv.javareforged.API.components.widgets.Button;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import static net.alnv.javareforged.client.components.UIComponents.BTN_H_SMALL;

public class ControlConfigOverlay extends ThreeColumnOverlay {
    public ControlConfigOverlay(@Nullable UILayout parentLayout) {
        super(parentLayout);
    }



    @Override
    protected void populateLeftColumn(ContainerWidget container) {

        int currentCursorSensi = (int) Math.round(this.minecraft.options.sensitivity().get() * 200.0);

        Slider<Integer> cursorSensiSlider = UIComponents.createSlider("Sensibilidad de cursor", 0, 200, 1, newVal -> {
            this.minecraft.options.sensitivity().set(newVal / 200.0);
        });
        cursorSensiSlider.setValue(currentCursorSensi);
        cursorSensiSlider.setRenderer((gui, widget, mx, my, pt) -> {
            String valueText;
            int val = cursorSensiSlider.getValue();
            valueText = String.valueOf(val);
            Button_Renders.RenderGenericSlider(gui, (JavaBaseWidget) widget, "Sensibilidad de cursor", valueText);
        });

        double currentScrollSensitivity = this.minecraft.options.mouseWheelSensitivity().get();
        int currentScrollSensi = (int) Math.round(Math.log10(currentScrollSensitivity) * 100.0);

        Slider<Integer> scrollSensiSlider = UIComponents.createSlider("Sensibilidad de scroll", -200, 100, 1, newVal -> {
            double actualValue = Math.pow(10.0, newVal / 100.0);
            this.minecraft.options.mouseWheelSensitivity().set(actualValue);
        });

        scrollSensiSlider.setValue(currentScrollSensi);

        scrollSensiSlider.setRenderer((gui, widget, mx, my, pt) -> {
            double actualValue = Math.pow(10.0, scrollSensiSlider.getValue() / 100.0);
            String valueText = String.format(java.util.Locale.ROOT, "%.2f", actualValue);
            Button_Renders.RenderGenericSlider(gui, (JavaBaseWidget) widget, "Sensibilidad de scroll", valueText);
        });

        int currentY = Y_PADDING;
        container.addChild(cursorSensiSlider, 0, currentY);
        currentY += BTN_H_SMALL + BTN_SPACING_2;

        container.addChild(scrollSensiSlider, 0, currentY);
        currentY += BTN_H_SMALL + BTN_SPACING_2;

        Button invertMouseButton = UIComponents.createBooleanCycleButton("Invertir Mouse", this.minecraft.options.invertYMouse().get(), newValue -> {
            this.minecraft.options.invertYMouse().set(newValue);
        });
        container.addChild(invertMouseButton, 0, currentY);
        currentY += BTN_H_SMALL + BTN_SPACING_2;

        Button discreteScrollButton = UIComponents.createBooleanCycleButton("Scroll Directo", this.minecraft.options.discreteMouseScroll().get(), newValue -> {
            this.minecraft.options.discreteMouseScroll().set(newValue);
        });
        container.addChild(discreteScrollButton, 0, currentY);
        currentY += BTN_H_SMALL + BTN_SPACING_2;

        Button rawInputButton = UIComponents.createBooleanCycleButton("Entrada Directa", this.minecraft.options.rawMouseInput().get(), newValue -> {
            if (!this.isPrimaryContext()) {
                return;
            }
            this.minecraft.options.rawMouseInput().set(newValue);
        });
        rawInputButton.setActive(this.isPrimaryContext());
        container.addChild(rawInputButton, 0, currentY);
        currentY += BTN_H_SMALL + BTN_SPACING_2;

        Button touchScreenButton = UIComponents.createBooleanCycleButton("Pantalla tactil", this.minecraft.options.touchscreen().get(), newValue -> {
            if (!this.isPrimaryContext()) {
                return;
            }
            this.minecraft.options.touchscreen().set(newValue);
        });
        touchScreenButton.setActive(this.isPrimaryContext());
        container.addChild(touchScreenButton, 0, currentY);
    }

    @Override
    protected void populateCenterColumn(ContainerWidget container) {

    }

    @Override
    protected void populateRightColumn(ContainerWidget container) {

    }

    @Override
    protected Component getTitle() {
        return Component.literal("Controles");
    }
}
