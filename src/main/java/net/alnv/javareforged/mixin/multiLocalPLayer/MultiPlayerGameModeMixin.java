package net.alnv.javareforged.mixin.multiLocalPLayer;

import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientRuntimeStateAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private GameType localPlayerMode;

    @Shadow
    @Nullable
    private GameType previousLocalPlayerMode;

    @Inject(method = "setLocalMode(Lnet/minecraft/world/level/GameType;Lnet/minecraft/world/level/GameType;)V", at = @At("HEAD"), cancellable = true)
    private void tsw$handleSetLocalMode(GameType gameType, @Nullable GameType previousGameType, CallbackInfo ci) {
        this.localPlayerMode = gameType;
        this.previousLocalPlayerMode = previousGameType;
        LocalPlayer player = ClientRuntimeStateAccess.player(this.minecraft);
        if (player != null) {
            this.localPlayerMode.updatePlayerAbilities(player.getAbilities());
        }
        ci.cancel();
    }

    @Inject(method = "setLocalMode(Lnet/minecraft/world/level/GameType;)V", at = @At("HEAD"), cancellable = true)
    private void tsw$handleSetLocalMode(GameType gameType, CallbackInfo ci) {
        if (gameType != this.localPlayerMode) {
            this.previousLocalPlayerMode = this.localPlayerMode;
        }

        this.localPlayerMode = gameType;
        LocalPlayer player = ClientRuntimeStateAccess.player(this.minecraft);
        if (player != null) {
            this.localPlayerMode.updatePlayerAbilities(player.getAbilities());
        }
        ci.cancel();
    }
}
