package net.alnv.javareforged.events;

import net.alnv.javareforged.layouts.HomeLayout;
import net.alnv.javareforged.layouts.PauseLayout;
import net.alnv.javareforged.screens.MainScreen;
import net.alnv.javareforged.screens.ctm_TitleScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

import static net.alnv.javareforged.Javareforged.MODID;

@EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
public class NeoScreensEvents {

    /**
     * Evento que se dispara justo antes de que se abra cualquier pantalla.
     * Nos permite cancelar la apertura o cambiar la pantalla por otra.
     */
    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        // Si el juego intenta abrir la TitleScreen vanilla...
        if (event.getScreen() instanceof TitleScreen && !(event.getScreen() instanceof MainScreen)) {
            // ...la reemplazamos por nuestra pantalla personalizada.
            event.setNewScreen(new MainScreen(new HomeLayout()));
        }

        if (event.getScreen() instanceof PauseScreen && !(event.getScreen() instanceof MainScreen)) {
            // ...la reemplazamos por nuestra pantalla personalizada.
            event.setNewScreen(new MainScreen(new PauseLayout()));
        }
    }

    /**
     * Evento que se dispara después de que una pantalla se ha inicializado (init).
     * Úsalo si quieres AÑADIR botones a una pantalla existente (como el menú de pausa)
     * en lugar de reemplazarla por completo.
     */
    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        // Ejemplo: if (event.getScreen() instanceof PauseScreen) { ... }
    }
}