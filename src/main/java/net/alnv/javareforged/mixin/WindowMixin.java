package net.alnv.javareforged.mixin;

import com.mojang.blaze3d.platform.Window;
import net.alnv.javareforged.multilocalplayer.MultiLocalPlayerCoordinator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public abstract class WindowMixin {

    @Shadow
    private int framebufferWidth;
    @Shadow
    private int framebufferHeight;
    @Shadow
    private double guiScale;

    @Inject(method = "setGuiScale", at = @At("HEAD"))
    private void startMultiLocalPlayerCoordinator(double scale, CallbackInfo ci) {
        MultiLocalPlayerCoordinator.startIfConfigured();
    }

    @ModifyVariable(method = "setGuiScale", at = @At("HEAD"), argsOnly = true)
    private double smoothGuiScale(double originalScale) {

        // Usamos framebufferWidth y framebufferHeight en lugar de width/height.
        // Estos valores se actualizan en el callback de GLFW justo antes de recalcular la escala,
        // lo que soluciona el problema de que la UI no se ajuste al salir de pantalla completa.

        // Calculamos la escala ideal basada en una resolución base (480x270 para escala 1.0).
        double idealScale = Math.min((double) this.framebufferWidth / 480.0, (double) this.framebufferHeight / 270.0);

        // Aplicamos pasos de 0.2 para permitir escalas intermedias (1.0, 1.2, 1.4...)
        // Esto suaviza el cambio de tamaño de la UI.
        return Math.round(Math.max(1.0, idealScale) / 0.2) * 0.2;
    }
}
