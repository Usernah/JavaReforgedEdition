package net.alnv.javareforged.mixin;

import com.mojang.blaze3d.audio.Channel;
import net.minecraft.client.sounds.AudioStream;
import org.lwjgl.openal.AL10;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

@Mixin(Channel.class)
public abstract class MixinChannel {
    @Shadow private int source;
    @Shadow @Nullable private AudioStream stream;
    @Shadow private int streamingBufferSize;
    @Shadow public abstract void play();
    @Shadow public abstract boolean stopped();
    @Shadow protected abstract void pumpBuffers(int readCount);

    // Parámetros de control
    private boolean jf_isBoosted = false;
    private int jf_buffersToFill = 0;
    private boolean jf_allowRecovery = false;
    private int jf_recoveryTicks = 0;

    @Inject(method = "attachBufferStream", at = @At("TAIL"))
    private void prepareGradualBoost(AudioStream stream, CallbackInfo ci) {
        if (!jf_isBoosted) {
            this.streamingBufferSize = Math.max(this.streamingBufferSize * 8, 262144);
            jf_isBoosted = true;
        }

        this.jf_buffersToFill = 48;
        this.jf_allowRecovery = true;
        this.jf_recoveryTicks = 20;
    }

    @Inject(method = "play", at = @At("HEAD"))
    private void markActive(CallbackInfo ci) {
        if (this.stream != null) {
            this.jf_allowRecovery = true;
            this.jf_recoveryTicks = 20;
        }
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void markStopped(CallbackInfo ci) {
        this.jf_allowRecovery = false;
        this.jf_buffersToFill = 0;
        this.jf_recoveryTicks = 0;
    }

    @Inject(method = "updateStream", at = @At("TAIL"))
    private void progressivePump(CallbackInfo ci) {
        if (this.stream == null) {
            return;
        }

        if (this.jf_buffersToFill > 0) {
            try {
                int batch = Math.min(this.jf_buffersToFill, 2);
                this.pumpBuffers(batch);
                this.jf_buffersToFill -= batch;
            } catch (Exception ignored) {
            }
        }

        if (!this.stopped()) {
            this.jf_recoveryTicks = 20;
            return;
        }

        if (!this.jf_allowRecovery || this.jf_recoveryTicks-- <= 0) {
            return;
        }

        try {
            int queuedBefore = AL10.alGetSourcei(this.source, 4117);
            if (queuedBefore == 0) {
                this.pumpBuffers(2);
            }

            if (AL10.alGetSourcei(this.source, 4117) > 0) {
                this.play();
            }
        } catch (Exception ignored) {
        }
    }
}


