package net.alnv.javareforged.client;

import net.alnv.javareforged.client.sound.ConfigSoundsLogic;
import net.alnv.javareforged.interfaces.ISoundHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;


@EventBusSubscriber(bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class MusicTransitionHandler {

    public static boolean isTransitioning = false;

    @SubscribeEvent
    public static  void onPlayerJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof LocalPlayer && event.getLevel().isClientSide) {
            System.out.println("[MusicTransitionHandler] Player JOINED world: " + event.getLevel());
            isTransitioning = true;

            Minecraft minecraft = Minecraft.getInstance();

            if (minecraft.getSoundManager() != null) {
                System.out.println("[MusicTransitionHandler] Triggering fade-in...");
                ((ISoundHandler) minecraft.getSoundManager())
                        .moods$fadeSounds((float) ConfigSoundsLogic.fadeInTicks);
            } else {
                System.out.println("[MusicTransitionHandler] SoundManager is null!");
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        Minecraft minecraft = Minecraft.getInstance();

        // LÓGICA FINAL:
        // Si el nivel (world) NO es nulo, significa que ESTÁBAMOS en un mundo y estamos SALIENDO.
        // Ahí SÍ queremos el Fade-Out.
        if (minecraft.level != null) {
            System.out.println("[MusicTransitionHandler] REAL EXIT: Saliendo del mundo al menú. Fade-Out ON.");
            isTransitioning = true;

            if (minecraft.getSoundManager() != null) {
                ((ISoundHandler) minecraft.getSoundManager())
                        .moods$fadeSounds((float) ConfigSoundsLogic.fadeInTicks);
            }
        } else {
            // Si el nivel es NULL, significa que estábamos en el Menú y estamos ENTRANDO a un mundo.
            // En este caso, NO hacemos nada. Dejamos que la música del menú siga sonando
            // hasta que el Mixin del mundo nuevo la reemplace.
            System.out.println("[MusicTransitionHandler] STARTING WORLD: Entrando desde el menú. Ignorando Fade-Out.");
        }
    }


}