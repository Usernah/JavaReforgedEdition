package net.alnv.javareforged.layouts.overlays;

import com.mojang.blaze3d.systems.RenderSystem;
import net.alnv.javareforged.ui.UIOverlay;
import net.alnv.reforgedapi.API.render.Draw;
import net.alnv.reforgedapi.API.render.Render;
import net.alnv.reforgedapi.API.utils.EffectManager;
import net.alnv.reforgedapi.API.utils.PostEffectBuilder.PostEffectBuilder;
import net.alnv.reforgedapi.API.utils.ResLoader;
import net.alnv.reforgedapi.API.utils.WidgetAnimator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import static net.alnv.javareforged.Javareforged.MODID;

public class ThreadOverlay extends UIOverlay {

    private static final ResLoader Load_icon = ResLoader.NameSpaceAndPatch(MODID, "textures/menus/load_icon_anim.png");
    private static final EffectManager blurEffect = new EffectManager("overlay_blur");
    private static float lastBlurRadius = -1.0f; // Para optimizar y no recargar si no cambia

    private float targetAlpha = 1.0f;

    public ThreadOverlay() {
        this.animationDuration = 250; // Por defecto es más rápido que otros overlays
    }

    @Override
    protected void initLayout() {
        blurEffect.resize(width, height);
    }

    @Override
    public void onOpen() {
        // Fade In: Forzamos el valor a 0.0 inmediatamente y apuntamos a 1.0
        WidgetAnimator.animate(this, 0.0f, 0);
        this.targetAlpha = 1.0f;
    }

    @Override
    public void startExit(Runnable onFinished) {
        // Fade Out: Apuntamos a 0.0
        this.targetAlpha = 0.0f;

        // Esperamos a que termine la animación (250ms) antes de ejecutar el callback
        new Thread(() -> {
            try { Thread.sleep(animationDuration); } catch (InterruptedException ignored) {}
            Minecraft.getInstance().execute(onFinished);
        }).start();
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // Calcular Alpha actual
        float alpha = WidgetAnimator.animate(this, this.targetAlpha, animationDuration);

        // Si es invisible, no dibujamos nada (evita sombras raras en el blur)
        if (alpha <= 0.01f) return;

        // 0. Aplicar Blur al fondo (lo que hay detrás del overlay)
        // Blur dinámico: 0.0 -> 5.0 basado en la animación de entrada/salida
        float blurRadius = 5.0f * alpha;

        // Optimización: Solo recargamos el shader si el radio cambia significativamente
        if (Math.abs(blurRadius - lastBlurRadius) > 0.05f) {
            blurEffect.loadEffects(PostEffectBuilder.create().addBlur(blurRadius).build());
            lastBlurRadius = blurRadius;
        }

        // Solo procesamos si hay algo de blur visible
        if (blurRadius > 0.1f) {
            blurEffect.resize(width, height);
            blurEffect.process(partialTick);
        }

        // Aplicar transparencia global para el contenido del overlay
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);

        // 1. Fondo Fill (Gris oscuro semitransparente ~50%)
        Render.Fill(gui, 0, 0, width, height, 0x80151515);

        // 2. Icono de Carga Animado (Centrado)
        Draw.image(Load_icon, (width / 2f) - (64 / 2f), (height / 2f) - (64 / 2f), 64, 64)
                .uvSize(15, 15)
                .atlasSize(15, 120)
                .animate(150, true)
                .draw(gui);

        // ¡CRÍTICO! Forzamos el dibujado ahora mismo para que se aplique el alpha
        // antes de que lo restauremos abajo.
        gui.flush();

        // Restaurar color
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }
}