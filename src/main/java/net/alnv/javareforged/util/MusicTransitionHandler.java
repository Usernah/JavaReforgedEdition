package net.alnv.javareforged.util;

public class MusicTransitionHandler {
    public static volatile boolean isTransitioning = false;
    public static volatile boolean worldLoadingActive = false;

    public static void beginWorldLoad() {
        worldLoadingActive = true;
        isTransitioning = true;
    }

    public static void finishWorldLoad() {
        worldLoadingActive = false;
        isTransitioning = false;
    }

    public static void clear() {
        finishWorldLoad();
    }

    public static boolean shouldProtectWorldLoadAudio() {
        return worldLoadingActive;
    }
}
