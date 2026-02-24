package net.alnv.javareforged.launcher;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = "javareforged", value = Dist.CLIENT)
public class SplitInputHandler {

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        if (event.getKey() == GLFW.GLFW_KEY_INSERT && event.getAction() == GLFW.GLFW_PRESS) {
            SplitLauncher.launchInstance();
        }
    }
}