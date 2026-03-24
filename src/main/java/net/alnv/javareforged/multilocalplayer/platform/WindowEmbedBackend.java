package net.alnv.javareforged.multilocalplayer.platform;

import com.sun.jna.Platform;
import net.alnv.javareforged.multilocalplayer.MultiLocalPlayerLayout.ViewportRect;
import org.jetbrains.annotations.Nullable;

public interface WindowEmbedBackend {
    static WindowEmbedBackend create() {
        if (Platform.isWindows()) {
            return new WindowsWindowEmbedBackend();
        }
        return new NoopWindowEmbedBackend();
    }

    boolean isSupported();

    @Nullable HostWindow findHostWindow(long hostPid);

    @Nullable Long findTopLevelWindow(long pid);

    void attachChild(long hostWindowHandle, long childWindowHandle, ViewportRect bounds);

    void moveChild(long childWindowHandle, ViewportRect bounds);

    record HostWindow(long handle, int x, int y, int width, int height) {
    }
}
