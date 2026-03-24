package net.alnv.javareforged.multilocalplayer;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import java.awt.BorderLayout;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import net.alnv.javareforged.multilocalplayer.MultiLocalPlayerLayout.ViewportRect;

final class MultiLocalPlayerShellWindow {
    private final JFrame frame;
    private final JPanel contentPanel;
    private final SlotPanel[] slotPanels;
    private final int totalInstances;

    private MultiLocalPlayerShellWindow(JFrame frame, JPanel contentPanel, SlotPanel[] slotPanels, int totalInstances) {
        this.frame = frame;
        this.contentPanel = contentPanel;
        this.slotPanels = slotPanels;
        this.totalInstances = totalInstances;
    }

    static MultiLocalPlayerShellWindow create(int totalInstances, int initialX, int initialY, int initialWidth, int initialHeight) {
        System.setProperty("java.awt.headless", "false");
        return onEdt(() -> {
            JFrame frame = new JFrame("JavaReforged Split Screen");
            frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            frame.setBackground(Color.BLACK);

            JPanel contentPanel = new JPanel(null);
            contentPanel.setOpaque(true);
            contentPanel.setBackground(Color.BLACK);
            frame.setContentPane(contentPanel);

            SlotPanel[] slotPanels = new SlotPanel[totalInstances];
            for (int slot = 0; slot < totalInstances; slot++) {
                SlotPanel slotPanel = new SlotPanel(slot);
                slotPanels[slot] = slotPanel;
                contentPanel.add(slotPanel.wrapper());
            }

            MultiLocalPlayerShellWindow shellWindow = new MultiLocalPlayerShellWindow(frame, contentPanel, slotPanels, totalInstances);
            contentPanel.addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent event) {
                    shellWindow.layoutSlots();
                }
            });

            frame.setMinimumSize(new Dimension(Math.max(640, initialWidth), Math.max(360, initialHeight)));
            frame.setSize(Math.max(960, initialWidth), Math.max(540, initialHeight));
            if (initialX >= 0 && initialY >= 0) {
                frame.setLocation(initialX, initialY);
            } else {
                frame.setLocationByPlatform(true);
            }
            frame.setVisible(true);
            shellWindow.layoutSlots();
            return shellWindow;
        });
    }

    SlotViewport slotViewport(int slot) {
        return onEdt(() -> {
            if (slot < 0 || slot >= this.slotPanels.length) {
                return null;
            }

            Canvas canvas = this.slotPanels[slot].canvas();
            if (!canvas.isDisplayable()) {
                return null;
            }

            Pointer pointer = Native.getComponentPointer(canvas);
            if (pointer == null) {
                return null;
            }

            return new SlotViewport(
                    Pointer.nativeValue(pointer),
                    Math.max(1, canvas.getWidth()),
                    Math.max(1, canvas.getHeight())
            );
        });
    }

    private void layoutSlots() {
        int width = Math.max(1, this.contentPanel.getWidth());
        int height = Math.max(1, this.contentPanel.getHeight());
        for (int slot = 0; slot < this.slotPanels.length; slot++) {
            ViewportRect rect = MultiLocalPlayerLayout.rectForSlot(this.totalInstances, slot, width, height);
            this.slotPanels[slot].wrapper().setBounds(rect.x(), rect.y(), rect.width(), rect.height());
        }
        this.contentPanel.revalidate();
        this.contentPanel.repaint();
    }

    private static <T> T onEdt(Supplier<T> supplier) {
        if (SwingUtilities.isEventDispatchThread()) {
            return supplier.get();
        }

        AtomicReference<T> value = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        try {
            EventQueue.invokeAndWait(() -> {
                try {
                    value.set(supplier.get());
                } catch (Throwable throwable) {
                    failure.set(throwable);
                }
            });
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to access MultiLocalPlayer shell window on the EDT", exception);
        }

        if (failure.get() != null) {
            throw new IllegalStateException("Failed to create MultiLocalPlayer shell window", failure.get());
        }
        return value.get();
    }

    private record SlotPanel(JPanel wrapper, Canvas canvas) {
        private SlotPanel(int slot) {
            this(createWrapper(slot), createCanvas());
            this.wrapper.setLayout(new BorderLayout());
            this.wrapper.setBackground(Color.BLACK);
            this.wrapper.setBorder(BorderFactory.createLineBorder(new Color(55, 55, 55), 1));
            this.wrapper.add(createLabel(slot), BorderLayout.NORTH);
            this.wrapper.add(this.canvas, BorderLayout.CENTER);
        }

        private static JPanel createWrapper(int slot) {
            JPanel panel = new JPanel();
            panel.setName("multilocalplayer-slot-" + slot);
            return panel;
        }

        private static Canvas createCanvas() {
            Canvas canvas = new Canvas();
            canvas.setBackground(Color.BLACK);
            return canvas;
        }

        private static JLabel createLabel(int slot) {
            JLabel label = new JLabel("Jugador " + (slot + 1), SwingConstants.CENTER);
            label.setOpaque(true);
            label.setBackground(new Color(22, 22, 22));
            label.setForeground(new Color(220, 220, 220));
            label.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
            return label;
        }
    }

    record SlotViewport(long handle, int width, int height) {
    }
}
