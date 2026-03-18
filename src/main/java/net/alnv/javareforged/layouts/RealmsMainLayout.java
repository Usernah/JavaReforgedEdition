package net.alnv.javareforged.layouts;

import com.mojang.blaze3d.systems.RenderSystem;
import net.alnv.javareforged.client.components.RenderLayers.Button_Renders;
import net.alnv.javareforged.client.components.SoundLayers.Button_Sounds;
import net.alnv.javareforged.ui.UILayout;
import net.alnv.javareforged.API.components.widgets.Button;
import net.alnv.javareforged.API.components.widgets.JavaBaseWidget;
import net.alnv.javareforged.API.render.Render;
import net.alnv.javareforged.API.utils.ResLoader;
import net.alnv.javareforged.API.utils.FactorCalculator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import static net.alnv.javareforged.Javareforged.MODID;

public class RealmsMainLayout extends UILayout {

    private float targetAlpha = 1.0f;

    // Tarea estática que simula la carga de este layout
    public static void simulateConnection() {
        try {
            Thread.sleep(3000); // Simula 3 segundos de conexión o carga de recursos
        } catch (InterruptedException ignored) {}
    }

    @Override
    protected void initLayout() {
        // Botón para volver al menú principal
        int btnSize = 210 / 2;
        ResLoader iconSingle = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/icons/singleplayer.png");
        ResLoader iconSingle_blur = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/icons/singleplayer_blur.png");

        Button backBtn = new Button.Builder((width - btnSize) / 2, (height - btnSize) / 2, btnSize, btnSize)
                .onPress(b -> {
                    Button_Renders.startSelection(b);
                    this.startExit(() -> {
                        Button_Renders.resetSelection();
                        // Volver a Home con transición suave
                        screen.transitionTo(new HomeLayout())
                                .fade(250)
                                .start();
                    });
                })
                .withRenderer((gui, widget, mouseX, mouseY, partialTick) ->
                        Button_Renders.CardBaseButton(gui, (JavaBaseWidget) widget, iconSingle, Component.literal("Volver"), iconSingle_blur, 20, 150))
                .withSound(Button_Sounds.STANDARD)
                .build();

        this.addWidget(backBtn);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // 1. Fondo Rojo Intenso
        Render.Fill(gui, 0, 0, width, height, 0xFFFF0000);

        // 2. Animación de opacidad para el botón (Fade In/Out local)
        float alpha = FactorCalculator.animate(this, this.targetAlpha, 500);
        
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);
        for (var widget : widgets) {
            widget.render(gui, mouseX, mouseY, partialTick);
        }
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    @Override
    protected void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {}

    @Override
    public void onOpen() {
        FactorCalculator.animate(this, 0.0f, 0);
        this.targetAlpha = 1.0f;
    }

    public void startExit(Runnable onFinished) {
        this.targetAlpha = 0.0f;
        new Thread(() -> {
            try { Thread.sleep(500); } catch (InterruptedException ignored) {}
            minecraft.execute(onFinished);
        }).start();
    }
    
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (Button_Renders.isTransitioning()) return false;
        return super.mouseClicked(mouseX, mouseY, button);
    }
}