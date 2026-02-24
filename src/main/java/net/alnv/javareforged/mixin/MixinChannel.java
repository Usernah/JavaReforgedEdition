package net.alnv.javareforged.mixin;

import com.mojang.blaze3d.audio.Channel;
import net.minecraft.client.sounds.AudioStream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

@Mixin(Channel.class)
public abstract class MixinChannel {
    @Shadow @Nullable private AudioStream stream;
    @Shadow private int source;
    @Shadow private int streamingBufferSize;

    @Shadow public void play() {}
    @Shadow public boolean stopped() { return false; }
    @Shadow private void pumpBuffers(int readCount) {}

    @Inject(method = "attachBufferStream", at = @At("TAIL"))
    private void boostBufferOnAttach(AudioStream stream, CallbackInfo ci) {
        // Multiplicamos por 16 el tamaño original (pasa de 16KB a 256KB aprox)
        // Cada vez que el disco lee, trae un pedazo gigante de música.
        this.streamingBufferSize *= 16;

        // Cargamos 60 buffers extra. Sumados a los 4 originales, tenés 64.
        // Son como 15-20 segundos de música "en el tanque" (RAM).
        this.pumpBuffers(60);
        System.out.println("[AudioFix] Blindaje EXTREMO: 64 buffers (aprox 16MB RAM).");
    }

    @Inject(method = "updateStream", at = @At("TAIL"))
    private void aggressiveResuscitate(CallbackInfo ci) {
        if (this.stopped() && this.stream != null) {
            // Si el lag fue tan bestia que vació los 64 buffers,
            // le metemos una carga de 32 de un saque para revivirlo.
            this.pumpBuffers(32);
            this.play();
            System.out.println("[AudioFix] Desfibrilador activado: 32 buffers cargados tras freeze.");
        }
    }
}

