package net.alnv.javareforged.LocalPLayerAPI.split;

import com.mojang.blaze3d.platform.InputConstants;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class SplitScreenKeys {
    private static final String CATEGORY = "key.categories.test_space_work.split";
    private static final KeyMapping CYCLE_SPLIT = new KeyMapping("key.test_space_work.cycle_split", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F8, CATEGORY);
    private static final KeyMapping CYCLE_CONTROL_CONTEXT = new KeyMapping(
        "key.test_space_work.cycle_control_context",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_F9,
        CATEGORY
    );
    private static boolean cycleSplitPressed;
    private static boolean cycleControlPressed;

    private SplitScreenKeys() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(CYCLE_SPLIT);
        event.register(CYCLE_CONTROL_CONTEXT);
    }

    public static boolean consumeCycleSplit() {
        return CYCLE_SPLIT.consumeClick();
    }

    public static boolean consumeCycleControlContext() {
        return CYCLE_CONTROL_CONTEXT.consumeClick();
    }

    public static boolean pollCycleSplit(long windowPointer) {
        boolean down = InputConstants.isKeyDown(windowPointer, GLFW.GLFW_KEY_F8);
        boolean fire = down && !cycleSplitPressed;
        cycleSplitPressed = down;
        return fire;
    }

    public static boolean pollCycleControlContext(long windowPointer) {
        boolean down = InputConstants.isKeyDown(windowPointer, GLFW.GLFW_KEY_F9);
        boolean fire = down && !cycleControlPressed;
        cycleControlPressed = down;
        return fire;
    }
}
