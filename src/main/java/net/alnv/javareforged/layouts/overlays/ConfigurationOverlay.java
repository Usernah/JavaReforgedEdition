package net.alnv.javareforged.layouts.overlays;

import net.alnv.javareforged.components.RenderLayers.Button_Renders;
import net.alnv.javareforged.components.UIComponents;
import net.alnv.javareforged.layouts.HomeLayout;
import net.alnv.javareforged.ui.TransitionType;
import net.alnv.javareforged.ui.templates.ThreeColumnOverlay;
import net.alnv.reforgedapi.API.components.widgets.Button;
import net.alnv.reforgedapi.API.components.widgets.ContainerWidget;
import net.alnv.reforgedapi.API.components.widgets.JavaBaseWidget;
import net.minecraft.network.chat.Component;

public class ConfigurationOverlay extends ThreeColumnOverlay {

    @Override
    protected Component getTitle() {
        return Component.literal("Configuración");
    }

    @Override
    protected void populateLeftColumn(ContainerWidget container) {
        // Botón Video: Abre VideoSettingsOverlay sin fade de fondo para evitar parpadeo
        Button videoBtn = UIComponents.createLargeButton(
            (gui, widget, mx, my, pt) -> Button_Renders.RenderVideoSettings(gui, (JavaBaseWidget) widget),
            btn -> screen.showOverlay(new VideoSettingsOverlay().setDisableBackgroundFade(true)).fade(250).start()
        );

        Button resourceBtn = UIComponents.createLargeButton((gui, widget, mx, my, pt) -> 
            Button_Renders.RenderResourcePacks(gui, (JavaBaseWidget) widget));

        container.addChild(videoBtn, 0, Y_PADDING);
        container.addChild(resourceBtn, 0, Y_PADDING + UIComponents.BTN_H_LARGE + UIComponents.BTN_H_SMALL);
    }

    @Override
    protected void populateCenterColumn(ContainerWidget container) {
        Button controlsBtn = UIComponents.createLargeButton((gui, widget, mx, my, pt) -> 
            Button_Renders.RenderGenericButton(gui, (JavaBaseWidget) widget, "Controles"));
        
        Button gameplayBtn = UIComponents.createSmallButton("Ajuste de jugabilidad...");
        Button langBtn = UIComponents.createSmallButton("Idioma y accesibilidad...");
        Button chatBtn = UIComponents.createSmallButton("Ajustes de chat...");

        int currentY = Y_PADDING;
        container.addChild(controlsBtn, 0, currentY);
        currentY += UIComponents.BTN_H_LARGE + BTN_SPACING;
        
        container.addChild(gameplayBtn, 0, currentY);
        currentY += UIComponents.BTN_H_SMALL + BTN_SPACING;
        
        container.addChild(langBtn, 0, currentY);
        currentY += UIComponents.BTN_H_SMALL + BTN_SPACING;
        
        container.addChild(chatBtn, 0, currentY);
    }

    @Override
    protected void populateRightColumn(ContainerWidget container) {
        Button musicBtn = UIComponents.createSmallButton("Musica y sonido...");
        Button telemetryBtn = UIComponents.createSmallButton("Telemetria...");
        Button creditsBtn = UIComponents.createSmallButton("Creditos y atribuciones");
        
        Button infoBtn = UIComponents.createLargeButton((gui, widget, mx, my, pt) -> 
            Button_Renders.RenderInfoButton(gui, (JavaBaseWidget) widget));

        int currentY = Y_PADDING;
        container.addChild(musicBtn, 0, currentY);
        currentY += UIComponents.BTN_H_SMALL + BTN_SPACING;
        
        container.addChild(telemetryBtn, 0, currentY);
        currentY += UIComponents.BTN_H_SMALL + BTN_SPACING;
        
        container.addChild(creditsBtn, 0, currentY);
        currentY += UIComponents.BTN_H_SMALL + BTN_SPACING;
        
        container.addChild(infoBtn, 0, currentY);
    }

    @Override
    protected void onCloseOverlay() {
        screen.closeOverlay();
        screen.switchLayout(new HomeLayout(), TransitionType.NONE, 0);
    }
}