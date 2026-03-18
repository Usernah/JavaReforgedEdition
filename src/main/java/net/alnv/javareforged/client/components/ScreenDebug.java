package net.alnv.javareforged.client.components;

import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.Window;

public class ScreenDebug {

    public static void logResolution() {
        Window window = Minecraft.getInstance().getWindow();
        
        System.out.println("=== DEBUG RESOLUCION ===");
        System.out.println("Fisica (Monitor): " + window.getScreenWidth() + "x" + window.getScreenHeight());
        System.out.println("Logica (GUI):     " + window.getGuiScaledWidth() + "x" + window.getGuiScaledHeight());
        System.out.println("Factor de Escala: " + window.getGuiScale());
        System.out.println("========================");
    }
}