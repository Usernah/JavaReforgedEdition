package net.alnv.javareforged.splitscreen;

import com.mrcrayfish.controllable_sdl.api.Sdl;
import com.mrcrayfish.controllable_sdl.api.SdlSubSystemConst;
import com.mrcrayfish.controllable_sdl.api.gamecontroller.SDL_GameController;
import com.mrcrayfish.controllable_sdl.api.gamecontroller.SdlGamecontroller;
import com.mrcrayfish.controllable_sdl.api.joystick.SdlJoystick;
import com.mrcrayfish.controllable_sdl.jna.SdlNativeLibraryLoader;

public final class SdlGamepad {
    private static boolean initialized = false;
    private static SDL_GameController controller = null;
    private static boolean printedDebug = false;

    // --- Constantes de Input (Valores de la API de SDL2) ---
    public static final int AXIS_LEFTX = 0;
    public static final int AXIS_LEFTY = 1;
    public static final int AXIS_RIGHTX = 2;
    public static final int AXIS_RIGHTY = 3;
    public static final int AXIS_TRIGGERLEFT = 4;
    public static final int AXIS_TRIGGERRIGHT = 5;

    public static final int BUTTON_A = 0;
    public static final int BUTTON_B = 1;
    public static final int BUTTON_X = 2;
    public static final int BUTTON_Y = 3;
    public static final int BUTTON_BACK = 4;
    public static final int BUTTON_GUIDE = 5;
    public static final int BUTTON_START = 6;
    public static final int BUTTON_LEFTSTICK = 7;
    public static final int BUTTON_RIGHTSTICK = 8;
    public static final int BUTTON_LEFTSHOULDER = 9;
    public static final int BUTTON_RIGHTSHOULDER = 10;
    public static final int BUTTON_DPAD_UP = 11;
    public static final int BUTTON_DPAD_DOWN = 12;
    public static final int BUTTON_DPAD_LEFT = 13;
    public static final int BUTTON_DPAD_RIGHT = 14;
    // --- Fin Constantes ---

    private SdlGamepad() {}

    public static void initIfNeeded() {
        if (initialized) return;
        SdlNativeLibraryLoader.registerNativeMethods(Sdl.class);
        SdlNativeLibraryLoader.registerNativeMethods(SdlJoystick.class);
        SdlNativeLibraryLoader.registerNativeMethods(SdlGamecontroller.class);
        int rc = Sdl.SDL_Init(SdlSubSystemConst.SDL_INIT_GAMECONTROLLER | SdlSubSystemConst.SDL_INIT_JOYSTICK);
        if (rc != 0) {
            throw new IllegalStateException("SDL_Init failed with code " + rc);
        }
        openFirstController();
        initialized = true;
    }

    public static boolean isConnected() {
        return controller != null;
    }

    public static void update() {
        if (!initialized) return;
        SdlGamecontroller.SDL_GameControllerUpdate();
    }

    public static void tryReconnect() {
        if (!initialized) initIfNeeded();
        if (controller == null) openFirstController();
    }

    private static void openFirstController() {
        int n = SdlJoystick.SDL_NumJoysticks();
        controller = null;
        for (int i = 0; i < n; i++) {
            if (SdlGamecontroller.SDL_IsGameController(i)) {
                SDL_GameController c = SdlGamecontroller.SDL_GameControllerOpen(i);
                if (c != null) {
                    controller = c;
                    break;
                }
            }
        }
        debugPrintOnce(n);
    }

    private static void debugPrintOnce(int joysticks) {
        if (printedDebug) return;
        printedDebug = true;
        System.out.println("[SplitSDL] SDL_NumJoysticks=" + joysticks);
        if (controller != null) {
            String name = SdlGamecontroller.SDL_GameControllerName(controller);
            System.out.println("[SplitSDL] Opened controller: " + name);
        } else {
            System.out.println("[SplitSDL] No SDL gamecontroller opened.");
        }
    }

    public static float axis01(int axisConst, float deadzone) {
        if (controller == null) return 0f;
        short v = SdlGamecontroller.SDL_GameControllerGetAxis(controller, axisConst);
        float f = v / 32767.0f;
        if (Math.abs(f) < deadzone) return 0f;
        return clamp(f, -1f, 1f);
    }

    public static boolean button(int buttonConst) {
        if (controller == null) return false;
        byte v = SdlGamecontroller.SDL_GameControllerGetButton(controller, buttonConst);
        return v != 0;
    }

    public static void shutdown() {
        if (controller != null) {
            SdlGamecontroller.SDL_GameControllerClose(controller);
            controller = null;
        }
        if (initialized) {
            Sdl.SDL_Quit();
            initialized = false;
        }
        printedDebug = false;
    }

    private static float clamp(float v, float a, float b) {
        return Math.max(a, Math.min(b, v));
    }
}
