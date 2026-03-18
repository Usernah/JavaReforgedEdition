package net.alnv.javareforged.ui.navigation;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

public final class UiInputBindings {
    private UiInputBindings() {
    }

    @Nullable
    public static UiAction fromKeyboardKey(int keyCode) {
        return switch (keyCode) {
            case GLFW.GLFW_KEY_UP -> UiAction.MOVE_UP;
            case GLFW.GLFW_KEY_DOWN -> UiAction.MOVE_DOWN;
            case GLFW.GLFW_KEY_LEFT -> UiAction.MOVE_LEFT;
            case GLFW.GLFW_KEY_RIGHT -> UiAction.MOVE_RIGHT;
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> UiAction.ACCEPT;
            case GLFW.GLFW_KEY_BACKSPACE -> UiAction.CANCEL;
            case GLFW.GLFW_KEY_ESCAPE -> UiAction.BACK;
            default -> null;
        };
    }
}
