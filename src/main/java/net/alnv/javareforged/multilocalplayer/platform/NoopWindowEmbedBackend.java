package net.alnv.javareforged.multilocalplayer.platform;

import net.alnv.javareforged.multilocalplayer.MultiLocalPlayerLayout.ViewportRect;
import org.jetbrains.annotations.Nullable;

final class NoopWindowEmbedBackend implements WindowEmbedBackend {
    @Override
    public boolean isSupported() {
        return false;
    }

    @Override
    public @Nullable HostWindow findHostWindow(long hostPid) {
        return null;
    }

    @Override
    public @Nullable Long findTopLevelWindow(long pid) {
        return null;
    }

    @Override
    public void attachChild(long hostWindowHandle, long childWindowHandle, ViewportRect bounds) {
    }

    @Override
    public void moveChild(long childWindowHandle, ViewportRect bounds) {
    }
}
