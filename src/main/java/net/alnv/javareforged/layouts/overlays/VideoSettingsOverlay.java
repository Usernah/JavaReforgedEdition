package net.alnv.javareforged.layouts.overlays;

import net.alnv.javareforged.components.RenderLayers.Button_Renders;
import net.alnv.javareforged.components.UIComponents;
import net.alnv.javareforged.ui.templates.ThreeColumnOverlay;
import net.alnv.reforgedapi.API.components.widgets.ContainerWidget;
import net.alnv.reforgedapi.API.components.widgets.JavaBaseWidget;
import net.alnv.reforgedapi.API.components.widgets.Slider;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class VideoSettingsOverlay extends ThreeColumnOverlay {

    @Override
    protected Component getTitle() {
        return Component.literal("Ajustes de Video");
    }

    @Override
    protected void populateLeftColumn(ContainerWidget container) {
        int currentFov = (int) Minecraft.getInstance().options.fov().get().doubleValue();
        
        Slider<Integer> fovSlider = UIComponents.createSlider("Campo de Vision", 30, 110, 1, newVal -> {
            Minecraft.getInstance().options.fov().set( newVal);
        });
        
        fovSlider.setValue(currentFov);

        fovSlider.setRenderer((gui, widget, mx, my, pt) -> {
            String valueText;
            int val = fovSlider.getValue();
            if (val == 70) {
                valueText = "Normal";
            } else if (val == 110) {
                valueText = "Quake Pro";
            } else {
                valueText = String.valueOf(val);
            }
            
            Button_Renders.RenderGenericSlider(gui, (JavaBaseWidget) widget, "Campo de Vision", valueText);
        });

        container.addChild(fovSlider, 0, Y_PADDING);
    }

    @Override
    protected void populateCenterColumn(ContainerWidget container) {
    }

    @Override
    protected void populateRightColumn(ContainerWidget container) {
    }

    @Override
    protected void onCloseOverlay() {
        // Volver a Configuración sin fade de fondo
        screen.showOverlay(new ConfigurationOverlay().setDisableBackgroundFade(true)).fade(250).start();
    }
}