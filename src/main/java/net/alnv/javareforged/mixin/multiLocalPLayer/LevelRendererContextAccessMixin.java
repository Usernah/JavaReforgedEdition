package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.alnv.javareforged.LocalPLayerAPI.context.ClientRuntimeStateAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererContextAccessMixin {
    @Redirect(
        method = "setupRender",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;player:Lnet/minecraft/client/player/LocalPlayer;", opcode = Opcodes.GETFIELD)
    )
    private LocalPlayer tsw$useContextPlayerForSetupRender(Minecraft minecraft) {
        LocalPlayer player = ClientRuntimeStateAccess.player(minecraft);
        return player != null ? player : minecraft.player;
    }

    @Redirect(
        method = "renderLevel",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;player:Lnet/minecraft/client/player/LocalPlayer;", opcode = Opcodes.GETFIELD)
    )
    private LocalPlayer tsw$useContextPlayerForRenderLevel(Minecraft minecraft) {
        LocalPlayer player = ClientRuntimeStateAccess.player(minecraft);
        return player != null ? player : minecraft.player;
    }

    @Redirect(
        method = "renderLevel",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;level:Lnet/minecraft/client/multiplayer/ClientLevel;", opcode = Opcodes.GETFIELD)
    )
    private ClientLevel tsw$useContextLevelForRenderLevel(Minecraft minecraft) {
        ClientLevel level = ClientRuntimeStateAccess.level(minecraft);
        return level != null ? level : minecraft.level;
    }

    @Redirect(
        method = "renderSky",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;player:Lnet/minecraft/client/player/LocalPlayer;", opcode = Opcodes.GETFIELD)
    )
    private LocalPlayer tsw$useContextPlayerForRenderSky(Minecraft minecraft) {
        LocalPlayer player = ClientRuntimeStateAccess.player(minecraft);
        return player != null ? player : minecraft.player;
    }

    @Redirect(
        method = "renderSky",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;gameRenderer:Lnet/minecraft/client/renderer/GameRenderer;", opcode = Opcodes.GETFIELD)
    )
    private GameRenderer tsw$useContextGameRendererForRenderSky(Minecraft minecraft) {
        return ClientRuntimeStateAccess.gameRenderer(minecraft);
    }

    @Redirect(
        method = "renderWorldBorder",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;gameRenderer:Lnet/minecraft/client/renderer/GameRenderer;", opcode = Opcodes.GETFIELD)
    )
    private GameRenderer tsw$useContextGameRendererForWorldBorder(Minecraft minecraft) {
        return ClientRuntimeStateAccess.gameRenderer(minecraft);
    }
}
