package net.alnv.javareforged.util;

import net.alnv.javareforged.LocalPLayerAPI.context.MinecraftHostBridge;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

public final class LocalPlayerRuntimeCompat {
    private LocalPlayerRuntimeCompat() {
    }

    public static boolean isActive() {
        return isActive(Minecraft.getInstance());
    }

    public static boolean isActive(@Nullable Minecraft minecraft) {
        return minecraft instanceof MinecraftHostBridge hostBridge
                && hostBridge.tsw$getClientHostRuntime() != null;
    }
}
