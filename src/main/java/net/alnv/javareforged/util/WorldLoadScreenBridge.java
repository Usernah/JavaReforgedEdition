package net.alnv.javareforged.util;

import net.alnv.javareforged.screens.MainScreen;
import org.jetbrains.annotations.Nullable;

public final class WorldLoadScreenBridge {
    @Nullable
    private static MainScreen retainedMainScreen;

    private WorldLoadScreenBridge() {
    }

    public static void retain(MainScreen screen) {
        retainedMainScreen = screen;
    }

    @Nullable
    public static MainScreen getRetained() {
        return retainedMainScreen;
    }

    public static void clear() {
        retainedMainScreen = null;
    }
}
