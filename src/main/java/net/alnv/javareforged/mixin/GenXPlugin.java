package net.alnv.javareforged.mixin;

import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.platform.win32.WinDef.RECT;
import com.sun.jna.platform.win32.WinUser;
import com.sun.jna.ptr.IntByReference;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.objectweb.asm.tree.ClassNode;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;

public class GenXPlugin implements IMixinConfigPlugin {

    private static JWindow splashOverlay;
    private static volatile boolean running = true;
    private static HWND parentHwnd = null;

    @Override
    public void onLoad(String mixinPackage) {
        // 1. LIMPIEZA DE NEOFORGE (Lobotoma)
        try {
            Class<?> handlerClass = Class.forName("net.neoforged.fml.loading.ImmediateWindowHandler");
            Field providerField = handlerClass.getDeclaredField("provider");
            providerField.setAccessible(true);
            Object provider = providerField.get(null);
            if (provider != null) {
                Field elementsField = provider.getClass().getDeclaredField("elements");
                elementsField.setAccessible(true);
                ((List<?>) elementsField.get(provider)).clear();
                Field colorField = provider.getClass().getDeclaredField("colourScheme");
                colorField.setAccessible(true);
                Class<?> colorEnum = Class.forName("net.neoforged.fml.earlydisplay.ColourScheme");
                colorField.set(provider, Enum.valueOf((Class<Enum>) colorEnum, "BLACK"));
            }
        } catch (Exception ignored) {}

        // 2. HILO DE CONTROL DE VENTANA
        new Thread(() -> {
            try {
                System.setProperty("java.awt.headless", "false"); //
                int myPid = Kernel32.INSTANCE.GetCurrentProcessId();

                // Esperamos a que Minecraft sea visible para capturarlo
                while (running && parentHwnd == null) {
                    User32.INSTANCE.EnumWindows((hwnd, data) -> {
                        IntByReference windowPid = new IntByReference();
                        User32.INSTANCE.GetWindowThreadProcessId(hwnd, windowPid);
                        if (windowPid.getValue() == myPid && User32.INSTANCE.IsWindowVisible(hwnd)) {
                            parentHwnd = hwnd;
                            return false;
                        }
                        return true;
                    }, null);
                    Thread.sleep(50);
                }

                if (parentHwnd != null) {
                    SwingUtilities.invokeLater(() -> {
                        splashOverlay = new JWindow();
                        splashOverlay.add(new SplashPanel());
                        splashOverlay.pack();
                        if (Platform.isWindows()) bindWindows(splashOverlay, parentHwnd);
                        splashOverlay.setVisible(true);
                        splashOverlay.toFront();
                    });

                    // 🛠️ Bucle de estirado dinámico
                    while (running) {
                        if (splashOverlay != null && splashOverlay.isVisible()) {
                            RECT rect = new RECT();
                            User32.INSTANCE.GetClientRect(parentHwnd, rect);
                            HWND childHwnd = new HWND(Native.getComponentPointer(splashOverlay));
                            User32.INSTANCE.MoveWindow(childHwnd, 0, 0, rect.right - rect.left, rect.bottom - rect.top, true);
                        }
                        Thread.sleep(10);
                    }
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private void bindWindows(JWindow child, HWND parent) {
        User32 user32 = User32.INSTANCE;
        HWND childHwnd = new HWND(Native.getComponentPointer(child));
        int style = user32.GetWindowLong(childHwnd, WinUser.GWL_STYLE);
        user32.SetWindowLong(childHwnd, WinUser.GWL_STYLE, style | WinUser.WS_CHILD);
        user32.SetParent(childHwnd, parent); //
        user32.SetWindowPos(childHwnd, new HWND(Pointer.createConstant(0)), 0, 0, 0, 0, 0x0040 | 0x0001 | 0x0002);
    }

    public static void closeSplash() {
        running = false;
        if (splashOverlay != null) {
            SwingUtilities.invokeLater(() -> {
                splashOverlay.dispose();
                splashOverlay = null;
            });
        }
    }

    // --- PANEL DE RENDERIZADO (Gris oscuro, Título, Icono Animado) ---
    private static class SplashPanel extends JPanel {
        private BufferedImage titleImg, animSheet;
        private Font mcFont;
        private final long startTime = System.currentTimeMillis();

        public SplashPanel() {
            try {
                titleImg = ImageIO.read(getClass().getResourceAsStream("/assets/javareforged/textures/titles/minecraft.png"));
                animSheet = ImageIO.read(getClass().getResourceAsStream("/assets/javareforged/textures/menus/load_icon_anim.png"));
                InputStream fontStream = getClass().getResourceAsStream("/assets/javareforged/font/minecraft_ten.ttf");
                mcFont = Font.createFont(Font.TRUETYPE_FONT, fontStream);
            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // 1. Fondo Gris Medio-Oscuro
            g2.setColor(new Color(40, 40, 40));
            g2.fillRect(0, 0, w, h);

            // Escala basada en 950x534
            double sw = w / 950.0;
            double sh = h / 534.0;

            // 2. TÍTULO (x226 y61 500x125)
            if (titleImg != null) {
                g2.drawImage(titleImg, (int)(226 * sw), (int)(61 * sh), (int)(500 * sw), (int)(125 * sh), null);
            }

            // 3. ICONO ANIMADO (x412 y202 120x120) - Recorte de 128x128
            if (animSheet != null) {
                renderAnimation(g2, sw, sh);
            }

            // 4. TEXTO CENTRADO (y378)
            if (mcFont != null) {
                g2.setFont(mcFont.deriveFont((float)(30 * sh)));
                g2.setColor(Color.WHITE);
                String text = "CARGANDO JAVAREFORGED...";
                int tx = (w - g2.getFontMetrics().stringWidth(text)) / 2;
                g2.drawString(text, tx, (int)(378 * sh));
            }
            repaint();
        }

        private void renderAnimation(Graphics2D g2, double sw, double sh) {
            // 1. Verificación de seguridad
            if (animSheet == null) return;

            int frameSize = 128; // Tamaño de cada cuadro en tu .png
            int totalFrames = animSheet.getHeight() / frameSize;
            if (totalFrames <= 0) return;

            // 2. Tiempo y Progresión
            long elapsed = System.currentTimeMillis() - startTime;
            double progress = elapsed / 500.0; // 0.5s por frame

            int currentFrame = (int) progress % totalFrames;
            int nextFrame = (currentFrame + 1) % totalFrames;
            float alpha = (float) (progress - Math.floor(progress));

            // 3. DESTINO (En tu pantalla JWindow)
            int dx1 = (int) (412 * sw);
            int dy1 = (int) (202 * sh);
            int dSize = (int) (120 * sw); // El icono mide 120x120 en pantalla
            int dx2 = dx1 + dSize;
            int dy2 = dy1 + dSize;

            Composite oldComp = g2.getComposite();

            // --- DIBUJAR FRAME ACTUAL (Desvaneciéndose) ---
            int sy1_cur = currentFrame * frameSize;
            int sy2_cur = sy1_cur + frameSize;

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f - alpha));
            g2.drawImage(animSheet,
                    dx1, dy1, dx2, dy2,      // DESTINO: x1, y1, x2, y2
                    0, sy1_cur, 128, sy2_cur, // ORIGEN: x1, y1, x2, y2 (Recorte)
                    null);

            // --- DIBUJAR SIGUIENTE FRAME (Apareciendo) ---
            int sy1_next = nextFrame * frameSize;
            int sy2_next = sy1_next + frameSize;

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2.drawImage(animSheet,
                    dx1, dy1, dx2, dy2,      // DESTINO: x1, y1, x2, y2
                    0, sy1_next, 128, sy2_next, // ORIGEN: x1, y1, x2, y2 (Recorte)
                    null);

            g2.setComposite(oldComp);
        }

    }

    // Métodos Mixin obligatorios...
    @Override public boolean shouldApplyMixin(String t, String m) { return true; }
    @Override public void acceptTargets(Set<String> t1, Set<String> t2) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String t, ClassNode c, String m, IMixinInfo i) {}
    @Override public void postApply(String t, ClassNode c, String m, IMixinInfo i) {}
    @Override public String getRefMapperConfig() { return null; }
}