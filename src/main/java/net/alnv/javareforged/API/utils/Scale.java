package net.alnv.javareforged.API.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;

public class Scale {

    public static final int GUI_BASE_WIDTH  = 1920;
    public static final int GUI_BASE_HEIGHT = 1080;

    // -----------------------------
    // Helpers internos en double
    // -----------------------------
    private static double s() {
        var win = Minecraft.getInstance().getWindow();
        return Math.min((double) win.getGuiScaledWidth() / GUI_BASE_WIDTH,
                (double) win.getGuiScaledHeight() / GUI_BASE_HEIGHT);
    }

    private static double offX() {
        var win = Minecraft.getInstance().getWindow();
        return (win.getGuiScaledWidth() - GUI_BASE_WIDTH * s()) / 2.0;
    }

    private static double offY() {
        var win = Minecraft.getInstance().getWindow();
        return (win.getGuiScaledHeight() - GUI_BASE_HEIGHT * s()) / 2.0;
    }

    // ---------------------------------
    // API pública (mismas firmas)
    // ---------------------------------

    public static float getUniformScale() {
        return (float) s();
    }

    public static int getCenteredOffsetX() {
        return (int) Math.round(offX());
    }

    public static int getCenteredOffsetY() {
        return (int) Math.round(offY());
    }

    // Posiciona relativo al lienzo de diseño centrado (un solo redondeo total)
    public static int X(int originalX) {
        return (int) Math.round(offX() + originalX * s());
    }

    public static int Y(int originalY) {
        return (int) Math.round(offY() + originalY * s());
    }

    public static int W(int width) {
        return (int) Math.round(width * s());
    }

    public static int H(int height) {
        return (int) Math.round(height * s());
    }

    public static int W_screen(int width) {
        var win = Minecraft.getInstance().getWindow();
        return (int) Math.round((double) width / GUI_BASE_WIDTH * win.getGuiScaledWidth());
    }

    public static int H_screen(int height) {
        var win = Minecraft.getInstance().getWindow();
        return (int) Math.round((double) height / GUI_BASE_HEIGHT * win.getGuiScaledHeight());
    }

    // --- MÉTODOS RAW (ignoran el centrado) ---
    // Un solo redondeo por expresión; evitamos sumas de round(a)+round(b).

    public static int X_rawLeft(int x) {
        return (int) Math.round(x * s());
    }

    public static int X_rawRight(int designX, int widgetWidth) {
        // left = screenW - round((offsetFromRight + widgetWidth) * s)
        // donde (offsetFromRight + widgetWidth) == (GUI_BASE_WIDTH - designX)
        var win = Minecraft.getInstance().getWindow();
        double screenW = win.getGuiScaledWidth(); // Usamos double para el cálculo
        return (int) Math.round(screenW - (GUI_BASE_WIDTH - designX) * s());
    }

    public static int Y_rawTop(int y) {
        return (int) Math.round(y * s());
    }

    public static int Y_rawBottom(int designY, int widgetHeight) {
        // top = screenH - round((offsetFromBottom + widgetHeight) * s)
        // donde (offsetFromBottom + widgetHeight) == (GUI_BASE_HEIGHT - designY)
        var win = Minecraft.getInstance().getWindow();
        double screenH = win.getGuiScaledHeight(); // Usamos double para el cálculo
        return (int) Math.round(screenH - (GUI_BASE_HEIGHT - designY) * s());
    }

    public static int unscaleX(int screenX) {
        return (int) Math.round((screenX - offX()) / s());
    }

    public static int unscaleY(int screenY) {
        return (int) Math.round((screenY - offY()) / s());
    }

    public static void widgetPanel(AbstractWidget widget, int designW, int designH) {
        int finalW = W(designW);
        int finalH = H(designH);
        widget.setWidth(finalW);
        widget.setHeight(finalH);
    }
}
