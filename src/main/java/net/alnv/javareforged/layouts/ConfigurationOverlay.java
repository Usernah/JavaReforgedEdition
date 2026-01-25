package net.alnv.javareforged.layouts;

import com.mojang.blaze3d.systems.RenderSystem;
import net.alnv.javareforged.components.RenderLayers.Button_Renders;
import net.alnv.javareforged.components.SoundLayers.Button_Sounds;
import net.alnv.javareforged.ui.TransitionType;
import net.alnv.javareforged.ui.UIOverlay;
import net.alnv.reforgedapi.API.components.widgets.Button;
import net.alnv.reforgedapi.API.components.widgets.ContainerWidget;
import net.alnv.reforgedapi.API.components.widgets.JavaBaseWidget;
import net.alnv.reforgedapi.API.render.Draw;
import net.alnv.reforgedapi.API.render.Render;
import net.alnv.reforgedapi.API.utils.EffectManager;
import net.alnv.reforgedapi.API.utils.PostEffectBuilder.PostEffectBuilder;
import net.alnv.reforgedapi.API.utils.WidgetAnimator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import static net.alnv.javareforged.components.SamplesLayers.Button_Layer.MI_FUENTE_TEN;

public class ConfigurationOverlay extends UIOverlay {

    private static final EffectManager blurEffect = new EffectManager("config_blur");
    
    // Animación: 0.0 (Abajo/Oculto) -> 1.0 (Arriba/Visible)
    private float targetProgress = 1.0f;

    @Override
    protected void initLayout() {
        // FIX: Forzamos una duración suave (350ms) ignorando la configuración rápida externa

        if (!blurEffect.isActive()) {
            blurEffect.loadEffects(PostEffectBuilder.create().addBlur(10.0F).build());
        }
        blurEffect.resize(width, height);

        // --- LAYOUT ---
        int colWidth = 246 / 2; // 123
        int colHeight = 480 / 2; // 240
        int padding = 31;
        int Ypadding = 86 / 2;
        
        // Ancho total = 123 * 3 + 31 * 2 = 369 + 62 = 431
        int totalWidth = (colWidth * 3) + (padding * 2);
        int startX = (this.width - totalWidth) / 2;
        int startY = (this.height - colHeight) / 2;

        // Contenedor Izquierdo
        ContainerWidget leftCol = new ContainerWidget.Builder(startX, startY, colWidth, colHeight).build();
        
        // Botones Izquierda
        int btnH_Large = 126 / 2; // 63
        
        // Botón Video
        Button videoBtn = new Button.Builder(0, 0, colWidth, btnH_Large)
                .withRenderer((gui, widget, mx, my, pt) -> Button_Renders.RenderVideoSettings(gui, (JavaBaseWidget) widget))
                .withSound(Button_Sounds.STANDARD)
                .build();

        // Botón Recursos (Debajo del de video, con un pequeño margen si quieres, o pegado)
        // Asumimos un margen estándar de 5px
        Button resourceBtn = new Button.Builder(0, btnH_Large + 5, colWidth, btnH_Large)
                .withRenderer((gui, widget, mx, my, pt) -> Button_Renders.RenderResourcePacks(gui, (JavaBaseWidget) widget))
                .withSound(Button_Sounds.STANDARD)
                .build();

        leftCol.addChild(videoBtn, 0, Ypadding);
        leftCol.addChild(resourceBtn, 0, btnH_Large + Ypadding + (36 / 2));

        this.addWidget(leftCol);
        
        // Aquí irían los otros contenedores (Centro y Derecha)
    }

    @Override
    public void onOpen() {
        // Empezamos en 0 (Oculto)
        WidgetAnimator.animate(this, 0.0f, 0);
        this.targetProgress = 1.0f;
    }

    @Override
    public void startExit(Runnable onFinished) {
        // Salida hacia arriba: Vamos a 2.0
        this.targetProgress = 2.0f;
        new Thread(() -> {
            try { Thread.sleep(animationDuration); } catch (InterruptedException ignored) {}
            Minecraft.getInstance().execute(onFinished);
        }).start();
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // Animación de Progreso (0 -> 1 -> 2)
        float progress = WidgetAnimator.animate(this, this.targetProgress, animationDuration);
        
        // Calculamos el Alpha basado en el progreso (Triángulo: 0->1->0)
        // Si estamos entrando (0-1), alpha es progress.
        // Si estamos saliendo (1-2), alpha es 2.0 - progress.
        float alphaFactor = (progress <= 1.0f) ? progress : (2.0f - progress);
        alphaFactor = Mth.clamp(alphaFactor, 0.0f, 1.0f);

        // 1. Fondo (Blur + Negro 70%) - Fade basado en progreso
        if (alphaFactor > 0.01f) {
            blurEffect.resize(width, height);
            blurEffect.process(partialTick);
            
            // Opacidad del fondo
            int alpha = (int)(alphaFactor * 180); // 180 es aprox 70% de 255
            gui.fill(0, 0, width, height, (alpha << 24) | 0x000000);
        }

        // 2. Contenido (Slide Up)
        // Si progress es 0, offset es height (abajo). Si es 1, offset es 0 (centro).
        // Si progress es 2, offset es -height (arriba).
        float yOffset = (1.0f - progress) * (float)height;
        
        gui.pose().pushPose();
        gui.pose().translate(0, yOffset, 0);
        
        // Aplicar Fade al contenido (Botones y Texto)
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alphaFactor);

        // Renderizar widgets
        for (var widget : widgets) {
            widget.render(gui, mouseX, (int)(mouseY - yOffset), partialTick);
        }

        Draw.text(Component.literal("Configuración"), (68 / 2), (20 / 2)).scale(2.0F).shadow(false).font(MI_FUENTE_TEN).align(Render.TextAlign.LEFT).draw(gui);
        
        // Flush para asegurar que se dibuje con transparencia antes de resetear
        gui.flush();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        gui.pose().popPose();
    }
    
    @Override
    protected void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // Anulamos el fondo por defecto para manejarlo en render()
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Salir con ESC
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.startExit(() -> {
                screen.closeOverlay();
                // FIX: Recargamos HomeLayout para que haga Fade In y vuelva a ser visible
                // (Ya que al abrirse el overlay, el HomeLayout anterior se quedó en Alpha 0)
                screen.switchLayout(new HomeLayout(), TransitionType.NONE, 0);
            });
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}