package net.alnv.javareforged.layouts.overlays;

import net.alnv.javareforged.client.components.RenderLayers.Button_Renders;
import net.alnv.javareforged.client.components.UIComponents;
import net.alnv.javareforged.ui.UILayout;
import net.alnv.javareforged.ui.templates.ThreeColumnOverlay;
import net.alnv.javareforged.API.components.widgets.Button;
import net.alnv.javareforged.API.components.widgets.ContainerWidget;
import net.alnv.javareforged.API.components.widgets.JavaBaseWidget;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import static net.alnv.javareforged.client.components.UIComponents.BTN_H_LARGE;
import static net.alnv.javareforged.client.components.UIComponents.BTN_H_LARGE_2;

public class ConfigurationOverlay extends ThreeColumnOverlay {

    // 🎬 CONSTRUCTOR: Recibe el Layout Padre
    public ConfigurationOverlay(@Nullable UILayout parentLayout) {
        super(parentLayout);
    }

    @Override
    protected Component getTitle() {
        return Component.literal("Configuración");
    }

    @Override
    protected void populateLeftColumn(ContainerWidget container) {
        // Le pasamos 'this' a VideoSettingsOverlay para que sepa cómo volver
        Button videoBtn = UIComponents.createLargeButton(BTN_H_LARGE,
                (gui, widget, mx, my, pt) -> Button_Renders.RenderVideoSettings(gui, (JavaBaseWidget) widget),
                // 🎬 FIX: Usamos switchOverlay para una transición fluida sin parpadeos de fondo
                btn -> this.switchOverlay(new VideoSettingsOverlay(this))
        );

        Button resourceBtn = UIComponents.createLargeButton(BTN_H_LARGE_2,(gui, widget, mx, my, pt) ->
                Button_Renders.RenderResourcePacks(gui, (JavaBaseWidget) widget),
                btn -> this.switchOverlay(new ThreadOverlay()));

        container.addChild(videoBtn, 0, Y_PADDING);
        container.addChild(resourceBtn, 0, Y_PADDING + BTN_H_LARGE + BTN_SPACING);
    }

    @Override
    protected void populateCenterColumn(ContainerWidget container) {
        Button controlsBtn = UIComponents.createLargeButton(BTN_H_LARGE,(gui, widget, mx, my, pt) ->
                Button_Renders.RenderGenericButton(gui, (JavaBaseWidget) widget, "Controles"),
                btn -> this.switchOverlay(new ControlConfigOverlay(this))
                );

        Button gameplayBtn = UIComponents.createSmallButton("Ajuste de jugabilidad...");
        Button langBtn = UIComponents.createSmallButton("Idioma...");
        Button AccesBtn = UIComponents.createSmallButton("Accesibilidad...");
        Button chatBtn = UIComponents.createSmallButton("Ajustes de chat...");

        int currentY = Y_PADDING;
        container.addChild(controlsBtn, 0, currentY);
        currentY += BTN_H_LARGE + BTN_SPACING;

        container.addChild(gameplayBtn, 0, currentY);
        currentY += UIComponents.BTN_H_SMALL + BTN_SPACING;

        container.addChild(langBtn, 0, currentY);
        currentY += UIComponents.BTN_H_SMALL + BTN_SPACING;

        container.addChild(AccesBtn, 0, currentY);
        currentY += UIComponents.BTN_H_SMALL + BTN_SPACING;

        container.addChild(chatBtn, 0, currentY);
    }

    @Override
    protected void populateRightColumn(ContainerWidget container) {
        Button musicBtn = UIComponents.createSmallButton("Musica y sonido...");
        Button telemetryBtn = UIComponents.createSmallButton("Telemetria...");
        Button creditsBtn = UIComponents.createSmallButton("Creditos y atribuciones");
        Button devoptBtn = UIComponents.createSmallButton("Opcioens de desarollador...");

        Button infoBtn = UIComponents.createLargeButton(BTN_H_LARGE,(gui, widget, mx, my, pt) ->
                Button_Renders.RenderInfoButton(gui, (JavaBaseWidget) widget));

        int currentY = Y_PADDING;
        container.addChild(musicBtn, 0, currentY);
        currentY += UIComponents.BTN_H_SMALL + BTN_SPACING;

        container.addChild(telemetryBtn, 0, currentY);
        currentY += UIComponents.BTN_H_SMALL + BTN_SPACING;

        container.addChild(creditsBtn, 0, currentY);
        currentY += UIComponents.BTN_H_SMALL + BTN_SPACING;

        container.addChild(devoptBtn, 0, currentY);
        currentY += UIComponents.BTN_H_SMALL + BTN_SPACING;

        container.addChild(infoBtn, 0, currentY);
    }
}