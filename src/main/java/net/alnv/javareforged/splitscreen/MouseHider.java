package net.alnv.javareforged.splitscreen;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public class MouseHider {

    private static boolean isHidden = false;

    public static void setHidden(boolean hidden) {
        if (isHidden == hidden) return; // Evitar llamadas innecesarias a GLFW
        isHidden = hidden;

        Minecraft mc = Minecraft.getInstance();
        long window = mc.getWindow().getWindow();

        if (hidden) {
            // Ocultar cursor del sistema
            GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
        } else {
            // Mostrar cursor normal
            GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
        }
    }

    public static boolean isHidden() {
        return isHidden;
    }
}