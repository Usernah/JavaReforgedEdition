package net.alnv.javareforged.multilocalplayer.platform;

import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.platform.win32.WinDef.RECT;
import com.sun.jna.platform.win32.WinUser;
import com.sun.jna.ptr.IntByReference;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import net.alnv.javareforged.multilocalplayer.MultiLocalPlayerLayout.ViewportRect;
import org.jetbrains.annotations.Nullable;

final class WindowsWindowEmbedBackend implements WindowEmbedBackend {
    private static final int STRIP_STYLE_MASK = WinUser.WS_CAPTION
            | WinUser.WS_THICKFRAME
            | WinUser.WS_MINIMIZEBOX
            | WinUser.WS_MAXIMIZEBOX
            | WinUser.WS_SYSMENU
            | WinUser.WS_POPUP;
    private static final int SET_WINDOW_FLAGS = 0x0040 | 0x0004;

    @Override
    public boolean isSupported() {
        return true;
    }

    @Override
    public @Nullable HostWindow findHostWindow(long hostPid) {
        AtomicReference<HWND> bestWindow = new AtomicReference<>();
        AtomicInteger bestArea = new AtomicInteger();

        User32.INSTANCE.EnumWindows((hwnd, data) -> {
            if (!isOwnedByPid(hwnd, hostPid) || !User32.INSTANCE.IsWindowVisible(hwnd)) {
                return true;
            }
            String title = readWindowTitle(hwnd);
            if (title.isBlank() || title.contains("Loading")) {
                return true;
            }

            RECT rect = new RECT();
            User32.INSTANCE.GetClientRect(hwnd, rect);
            int width = Math.max(0, rect.right - rect.left);
            int height = Math.max(0, rect.bottom - rect.top);
            int area = width * height;
            if (area > bestArea.get()) {
                bestArea.set(area);
                bestWindow.set(hwnd);
            }
            return true;
        }, null);

        HWND window = bestWindow.get();
        if (window == null) {
            return null;
        }

        RECT rect = new RECT();
        User32.INSTANCE.GetClientRect(window, rect);
        RECT windowRect = new RECT();
        User32.INSTANCE.GetWindowRect(window, windowRect);
        return new HostWindow(
                Pointer.nativeValue(window.getPointer()),
                windowRect.left,
                windowRect.top,
                Math.max(1, rect.right - rect.left),
                Math.max(1, rect.bottom - rect.top)
        );
    }

    @Override
    public @Nullable Long findTopLevelWindow(long pid) {
        AtomicReference<HWND> result = new AtomicReference<>();
        User32.INSTANCE.EnumWindows((hwnd, data) -> {
            if (!isOwnedByPid(hwnd, pid) || !User32.INSTANCE.IsWindowVisible(hwnd)) {
                return true;
            }
            String title = readWindowTitle(hwnd);
            if (title.contains("Loading")) {
                return true;
            }
            result.set(hwnd);
            return false;
        }, null);
        HWND window = result.get();
        return window == null ? null : Pointer.nativeValue(window.getPointer());
    }

    @Override
    public void attachChild(long hostWindowHandle, long childWindowHandle, ViewportRect bounds) {
        HWND hostWindow = hwnd(hostWindowHandle);
        HWND childWindow = hwnd(childWindowHandle);
        int style = User32.INSTANCE.GetWindowLong(childWindow, WinUser.GWL_STYLE);
        style |= WinUser.WS_CHILD;
        style &= ~STRIP_STYLE_MASK;
        User32.INSTANCE.SetWindowLong(childWindow, WinUser.GWL_STYLE, style);
        User32.INSTANCE.SetParent(childWindow, hostWindow);
        User32.INSTANCE.SetWindowPos(childWindow, null, bounds.x(), bounds.y(), bounds.width(), bounds.height(), SET_WINDOW_FLAGS);
        User32.INSTANCE.ShowWindow(childWindow, WinUser.SW_SHOW);
    }

    @Override
    public void moveChild(long childWindowHandle, ViewportRect bounds) {
        User32.INSTANCE.MoveWindow(hwnd(childWindowHandle), bounds.x(), bounds.y(), bounds.width(), bounds.height(), true);
    }

    private static boolean isOwnedByPid(HWND hwnd, long pid) {
        IntByReference windowPid = new IntByReference();
        User32.INSTANCE.GetWindowThreadProcessId(hwnd, windowPid);
        return windowPid.getValue() == (int) pid;
    }

    private static String readWindowTitle(HWND hwnd) {
        char[] title = new char[512];
        User32.INSTANCE.GetWindowText(hwnd, title, title.length);
        return NativeStringHelper.trim(title);
    }

    private static HWND hwnd(long handle) {
        return new HWND(Pointer.createConstant(handle));
    }

    private static final class NativeStringHelper {
        private NativeStringHelper() {
        }

        private static String trim(char[] value) {
            int length = 0;
            while (length < value.length && value[length] != 0) {
                length++;
            }
            return new String(value, 0, length).trim();
        }
    }
}
