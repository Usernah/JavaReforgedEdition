package net.alnv.javareforged.client.sound;

public class ConfigSoundsLogic {
    public static boolean alwaysPlayMusic = false;
    public static int fadeInTicks = 40;
    public static int fadeOutTicks = 60;
    public static boolean seamlessTransitions = true;
    public static int seamlessSoundTransitions = 0;
    public static boolean allowPausingMusic = false; // default false

    public static int minStartTicks = 20 * 20;  // 20 segundos
    public static int maxStartTicks = 60 * 20;  // 1 minuto
    public static int minDelayTicks = 20 * 20;  // 20 segundos
    public static int maxDelayTicks = 60 * 20;  // 1 minuto
}