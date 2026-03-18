package net.alnv.javareforged.mixin.multiLocalPLayer;

import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.audio.ContextualSoundRouting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundManager.class)
public abstract class SoundManagerContextMixin {
    @Shadow
    @Final
    private SoundEngine soundEngine;

    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void tsw$routeContextSound(SoundInstance sound, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return;
        }

        SoundInstance routed = ContextualSoundRouting.route(minecraft, sound);
        if (routed == sound) {
            return;
        }

        ci.cancel();
        if (routed != null) {
            this.soundEngine.play(routed);
        }
    }

    @Inject(method = "playDelayed", at = @At("HEAD"), cancellable = true)
    private void tsw$routeDelayedContextSound(SoundInstance sound, int delay, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return;
        }

        SoundInstance routed = ContextualSoundRouting.route(minecraft, sound);
        if (routed == sound) {
            return;
        }

        ci.cancel();
        if (routed != null) {
            this.soundEngine.playDelayed(routed, delay);
        }
    }

    @Inject(method = "queueTickingSound", at = @At("HEAD"), cancellable = true)
    private void tsw$routeTickingContextSound(TickableSoundInstance tickableSound, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return;
        }

        SoundInstance routed = ContextualSoundRouting.route(minecraft, tickableSound);
        if (routed == tickableSound) {
            return;
        }

        ci.cancel();
        if (routed instanceof TickableSoundInstance routedTickableSound) {
            this.soundEngine.queueTickingSound(routedTickableSound);
        } else if (routed != null) {
            throw new IllegalStateException("TSW routed ticking sound lost tickable type");
        }
    }

    @Inject(method = "stop(Lnet/minecraft/client/resources/sounds/SoundInstance;)V", at = @At("HEAD"), cancellable = true)
    private void tsw$stopContextExactSound(SoundInstance sound, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return;
        }
        ContextualSoundRouting.stopExact((SoundManager)(Object)this, minecraft, sound);
        ci.cancel();
    }

    @Inject(method = "stop(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/sounds/SoundSource;)V", at = @At("HEAD"), cancellable = true)
    private void tsw$stopContextMatchedSounds(@Nullable ResourceLocation soundName, @Nullable SoundSource source, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return;
        }
        ContextualSoundRouting.stopMatching((SoundManager)(Object)this, minecraft, soundName, source);
        ci.cancel();
    }
}
