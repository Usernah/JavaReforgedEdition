package net.alnv.javareforged.API.utils;

import net.minecraft.client.Minecraft;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class AsyncUtils {

    /**
     * Ejecuta una acción en el hilo principal de Minecraft después de un retraso específico.
     * @param action La acción (Runnable) a ejecutar.
     * @param delay El tiempo de retraso.
     * @param unit La unidad de tiempo para el retraso.
     */
    public static void runAfterDelay(Runnable action, long delay, TimeUnit unit) {
        CompletableFuture.delayedExecutor(delay, unit).execute(() -> {
            Minecraft.getInstance().execute(action);
        });
    }
}