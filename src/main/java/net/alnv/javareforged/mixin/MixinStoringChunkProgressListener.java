package net.alnv.javareforged.mixin;

import net.alnv.javareforged.layouts.overlays.ThreadOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StoringChunkProgressListener.class)
public abstract class MixinStoringChunkProgressListener {
    @Unique
    private static String javareforged$lastStatusName;

    @Inject(method = "onStatusChange", at = @At("TAIL"))
    private void javareforged$updateLoadingMessage(ChunkPos chunkPos, @Nullable ChunkStatus status, CallbackInfo ci) {
        if (status == null) {
            return;
        }

        String statusName = status.getName();
        if (statusName.equals(javareforged$lastStatusName)) {
            return;
        }
        javareforged$lastStatusName = statusName;

        ThreadOverlay.setSharedMessage(Component.literal("Cargando terreno: " + javareforged$friendlyName(status)));
    }

    @Unique
    private static String javareforged$friendlyName(ChunkStatus status) {
        if (status == ChunkStatus.EMPTY) return "inicializando";
        if (status == ChunkStatus.STRUCTURE_STARTS) return "estructuras";
        if (status == ChunkStatus.STRUCTURE_REFERENCES) return "referencias";
        if (status == ChunkStatus.BIOMES) return "biomas";
        if (status == ChunkStatus.NOISE) return "ruido";
        if (status == ChunkStatus.SURFACE) return "superficie";
        if (status == ChunkStatus.CARVERS) return "cavernas";
        if (status == ChunkStatus.FEATURES) return "detalles";
        if (status == ChunkStatus.INITIALIZE_LIGHT) return "preparando luz";
        if (status == ChunkStatus.LIGHT) return "iluminacion";
        if (status == ChunkStatus.SPAWN) return "entidades";
        if (status == ChunkStatus.FULL) return "finalizando";

        String key = status.getName();
        int separator = key.indexOf(':');
        return separator >= 0 ? key.substring(separator + 1) : key;
    }
}
