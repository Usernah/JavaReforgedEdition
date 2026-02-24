package net.alnv.javareforged.launcher;

import com.sun.jna.Native;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.platform.win32.WinUser;
import com.sun.jna.ptr.IntByReference;

import javax.swing.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class WindowCompositor {

    private static JFrame motherFrame;
    private static final List<HWND> capturedWindows = new CopyOnWriteArrayList<>();
    private static boolean isCompositing = false;

    public static void startCompositing() {
        if (isCompositing) return;
        isCompositing = true;

        // FIX: Minecraft fuerza java.awt.headless=true. Debemos desactivarlo para usar JFrame.
        System.setProperty("java.awt.headless", "false");

        // HOOK: Matar instancias hijas al cerrar la principal
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("[Compositor] Cerrando instancias hijas...");
            killChildProcesses();
        }));

        // Ejecutar en el hilo de Swing (EDT) para evitar problemas gráficos
        SwingUtilities.invokeLater(() -> {
            createMotherWindow();
            startUpdateLoop();
        });
    }

    private static void createMotherWindow() {
        motherFrame = new JFrame("Minecraft Split Screen Host");
        motherFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        motherFrame.setSize(1920, 1080);
        motherFrame.setExtendedState(JFrame.MAXIMIZED_BOTH); // Pantalla completa
        motherFrame.setLayout(null); // Layout absoluto para posicionar ventanas manualmente con JNA
        motherFrame.getContentPane().setBackground(java.awt.Color.BLACK);

        // Listener para actualizar posiciones al redimensionar la ventana madre
        motherFrame.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateLayout();
            }
        });

        motherFrame.setVisible(true);
        motherFrame.toFront();
        motherFrame.requestFocus();
    }

    private static void startUpdateLoop() {
        Thread loop = new Thread(() -> {
            while (isCompositing) {
                cleanupInvalidWindows();
                scanAndCaptureWindows();
                updateLayout();
                try {
                    // OPTIMIZACIÓN: Escaneo ultra-rápido (10ms) para capturar ventanas instantáneamente
                    Thread.sleep(10); 
                } catch (InterruptedException e) {
                    break;
                }
            }
        });
        loop.setDaemon(true);
        loop.start();
    }

    private static void cleanupInvalidWindows() {
        User32 user32 = User32.INSTANCE;
        // Detectar ventanas que ya no existen (cerradas por el usuario o crash)
        // Al eliminarlas de la lista, el updateLayout() reajustará las restantes automáticamente.
        boolean removed = capturedWindows.removeIf(hwnd -> !user32.IsWindow(hwnd));
        if (removed) {
            System.out.println("[Compositor] Ventana cerrada detectada. Reajustando layout...");
            if (motherFrame != null) motherFrame.repaint();
        }
    }

    private static void scanAndCaptureWindows() {
        final User32 user32 = User32.INSTANCE;
        // Buscamos el HWND de nuestra ventana madre para no capturarla por error
        HWND motherHwnd = user32.FindWindow(null, "Minecraft Split Screen Host");

        user32.EnumWindows((hwnd, data) -> {
            char[] buffer = new char[1024];
            user32.GetWindowText(hwnd, buffer, buffer.length);
            String title = Native.toString(buffer);

            // Filtro: Ventanas que contengan "Minecraft" pero NO sean la madre
            if (title != null && title.contains("Minecraft") && !title.contains("Split Screen Host")) {
                // Restauramos IsWindowVisible. El "cuadrado negro" ocurre porque capturamos la ventana
                // antes de que Minecraft haya inicializado sus gráficos. Debemos esperar a que sea visible.
                if (user32.IsWindowVisible(hwnd)) {
                    if (!capturedWindows.contains(hwnd)) {
                        System.out.println("[Compositor] Capturando ventana: " + title);
                        if (motherHwnd != null) {
                            // TRUCO: Mover fuera de pantalla INMEDIATAMENTE antes de procesar
                            // Esto evita el "flicker" o que se vea la ventana flotando un instante.
                            user32.MoveWindow(hwnd, -10000, -10000, 100, 100, false);

                            captureWindow(hwnd, motherHwnd);
                            capturedWindows.add(hwnd);
                        }
                    }
                }
            }
            return true;
        }, null);
    }

    private static void captureWindow(HWND childHwnd, HWND parentHwnd) {
        User32 user32 = User32.INSTANCE;

        // 1. Quitar bordes y decoraciones (Caption, Botones, etc.)
        int style = user32.GetWindowLong(childHwnd, WinUser.GWL_STYLE);
        int newStyle = style & ~(WinUser.WS_CAPTION | WinUser.WS_THICKFRAME | WinUser.WS_SYSMENU | WinUser.WS_MINIMIZEBOX | WinUser.WS_MAXIMIZEBOX);
        user32.SetWindowLong(childHwnd, WinUser.GWL_STYLE, newStyle);

        // 2. Incrustar dentro de la madre
        user32.SetParent(childHwnd, parentHwnd);
    }

    private static void updateLayout() {
        if (motherFrame == null || capturedWindows.isEmpty()) return;

        int width = motherFrame.getContentPane().getWidth();
        int height = motherFrame.getContentPane().getHeight();
        int count = capturedWindows.size();
        User32 user32 = User32.INSTANCE;

        // Lógica de Layout Dinámico
        if (count == 1) {
            // 1 Jugador: Pantalla Completa
            user32.MoveWindow(capturedWindows.get(0), 0, 0, width, height, true);
        } else if (count >= 2) {
            int halfWidth = width / 2;
            int halfHeight = height / 2;

            if (count == 2) {
                // 2 Jugadores: Split Vertical (Izquierda / Derecha)
                user32.MoveWindow(capturedWindows.get(0), 0, 0, halfWidth, height, true);
                user32.MoveWindow(capturedWindows.get(1), halfWidth, 0, halfWidth, height, true);
            } else {
                // 3 o 4 Jugadores: Grid 2x2
                // J1: Arriba-Izquierda
                user32.MoveWindow(capturedWindows.get(0), 0, 0, halfWidth, halfHeight, true);
                // J2: Arriba-Derecha
                user32.MoveWindow(capturedWindows.get(1), halfWidth, 0, halfWidth, halfHeight, true);
                // J3: Abajo-Izquierda
                if (count >= 3) {
                    user32.MoveWindow(capturedWindows.get(2), 0, halfHeight, halfWidth, halfHeight, true);
                }
                // J4: Abajo-Derecha (si existe)
                if (count >= 4) {
                    user32.MoveWindow(capturedWindows.get(3), halfWidth, halfHeight, halfWidth, halfHeight, true);
                }
            }
        }
    }

    private static void killChildProcesses() {
        User32 user32 = User32.INSTANCE;
        long myPid = ProcessHandle.current().pid();

        for (HWND hwnd : capturedWindows) {
            try {
                IntByReference pidRef = new IntByReference();
                user32.GetWindowThreadProcessId(hwnd, pidRef);
                int pid = pidRef.getValue();

                if (pid != myPid) {
                    ProcessHandle.of(pid).ifPresent(ProcessHandle::destroyForcibly);
                }
            } catch (Exception ignored) {}
        }
    }
}