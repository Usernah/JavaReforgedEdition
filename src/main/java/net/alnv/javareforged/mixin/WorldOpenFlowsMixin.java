package net.alnv.javareforged.mixin;

import net.alnv.javareforged.layouts.overlays.ThreadOverlay;
import net.alnv.javareforged.screens.MainScreen;
import net.alnv.javareforged.util.LocalPlayerRuntimeCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(WorldOpenFlows.class)
public abstract class WorldOpenFlowsMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Unique
    private static void nfml$showMainOverlay(Minecraft mc, String text) {
        if (mc.screen instanceof MainScreen) {
            ThreadOverlay.setSharedMessage(Component.literal(text));
        }
    }

    @Redirect(
            method = "createFreshLevel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;forceSetScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private void nfml$createFreshLevelForceSetScreen(Minecraft mc, Screen screen) {
        if (LocalPlayerRuntimeCompat.isActive(mc)) {
            mc.forceSetScreen(screen);
            return;
        }

        // createFreshLevel abre GenericMessageScreen (selectWorld.data_read).
        if (screen instanceof GenericMessageScreen) {
            nfml$showMainOverlay(mc, "Leyendo Datos...");
            return;
        }
        mc.forceSetScreen(screen);
    }

    @Redirect(
            method = "createFreshLevel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private void nfml$createFreshLevelSetScreen(Minecraft mc, Screen screen) {
        // createFreshLevel abre lastScreen si falla la carga inicial de datapacks.
        mc.setScreen(screen);
    }

    @Redirect(
            method = "createWorldAccess",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private void nfml$createWorldAccessSetScreen(Minecraft mc, Screen screen) {
        // createWorldAccess abre NoticeWithLinkScreen (symlink warning) o null.
        mc.setScreen(screen);
    }

    @Redirect(
            method = "askForBackup",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private void nfml$askForBackupSetScreen(Minecraft mc, Screen screen) {
        // askForBackup abre BackupConfirmScreen.
        mc.setScreen(screen);
    }

    @Redirect(
            method = "confirmWorldCreation",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private static void nfml$confirmWorldCreationSetScreen(Minecraft mc, Screen screen) {
        // confirmWorldCreation abre ConfirmScreen o vuelve a CreateWorldScreen.
        mc.setScreen(screen);
    }

    @Redirect(
            method = "openWorld",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;forceSetScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private void nfml$openWorldForceSetScreen(Minecraft mc, Screen screen) {
        if (LocalPlayerRuntimeCompat.isActive(mc)) {
            mc.forceSetScreen(screen);
            return;
        }

        // openWorld abre GenericMessageScreen (selectWorld.data_read).
        if (screen instanceof GenericMessageScreen) {
            nfml$showMainOverlay(mc, "Leyendo Datos...");
            return;
        }
        mc.forceSetScreen(screen);
    }

    @Redirect(
            method = "openWorldLoadLevelData",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;forceSetScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private void nfml$openWorldLoadLevelDataForceSetScreen(Minecraft mc, Screen screen) {
        if (LocalPlayerRuntimeCompat.isActive(mc)) {
            mc.forceSetScreen(screen);
            return;
        }

        // openWorldLoadLevelData abre GenericMessageScreen (selectWorld.data_read).
        if (screen instanceof GenericMessageScreen) {
            nfml$showMainOverlay(mc, "Leyendo Datos...");
            return;
        }
        mc.forceSetScreen(screen);
    }

    @Redirect(
            method = "openWorldLoadLevelData",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private void nfml$openWorldLoadLevelDataSetScreen(Minecraft mc, Screen screen) {
        // openWorldLoadLevelData abre RecoverWorldDataScreen cuando falla lectura de NBT/datos.
        mc.setScreen(screen);
    }

    @Redirect(
            method = "openWorldCheckVersionCompatibility",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private void nfml$openWorldCheckVersionCompatibilitySetScreen(Minecraft mc, Screen screen) {
        // openWorldCheckVersionCompatibility abre AlertScreen (incompatible) o BackupConfirmScreen.
        mc.setScreen(screen);
    }

    @Redirect(
            method = "openWorldLoadLevelStem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;forceSetScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private void nfml$openWorldLoadLevelStemForceSetScreen(Minecraft mc, Screen screen) {
        if (LocalPlayerRuntimeCompat.isActive(mc)) {
            mc.forceSetScreen(screen);
            return;
        }

        // openWorldLoadLevelStem abre GenericMessageScreen (selectWorld.resource_load).
        if (screen instanceof GenericMessageScreen) {
            nfml$showMainOverlay(mc, "Cargando Recursos...");
            return;
        }
        mc.forceSetScreen(screen);
    }

    @Redirect(
            method = "openWorldLoadLevelStem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private void nfml$openWorldLoadLevelStemSetScreen(Minecraft mc, Screen screen) {
        // openWorldLoadLevelStem abre DatapackLoadFailureScreen o AlertScreen (safe mode failed).
        mc.setScreen(screen);
    }

    @Redirect(
            method = "openWorldCheckDiskSpace",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private void nfml$openWorldCheckDiskSpaceSetScreen(Minecraft mc, Screen screen) {
        // openWorldCheckDiskSpace abre ConfirmScreen (warning.lowDiskSpace).
        mc.setScreen(screen);
    }

    @Redirect(
            method = "promptBundledPackLoadFailure",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            )
    )
    private void nfml$promptBundledPackLoadFailureSetScreen(Minecraft mc, Screen screen) {
        // promptBundledPackLoadFailure abre ConfirmScreen (texturePrompt.failure).
        mc.setScreen(screen);
    }

    @Redirect(
            method = "lambda$createWorldAccess$1",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            ),
            require = 0
    )
    private void nfml$createWorldAccessCallbackSetScreen(Minecraft mc, Screen screen) {
        // Callback de createWorldAccess: vuelve a null tras NoticeWithLinkScreen.
        mc.setScreen(screen);
    }

    @Redirect(
            method = "lambda$confirmWorldCreation$6",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"
            ),
            require = 0
    )
    private static void nfml$confirmWorldCreationCallbackSetScreen(Minecraft mc, Screen screen) {
        // Callback de confirmWorldCreation: vuelve a CreateWorldScreen cuando el usuario cancela.
        mc.setScreen(screen);
    }
}
