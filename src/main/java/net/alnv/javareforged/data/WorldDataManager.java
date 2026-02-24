package net.alnv.javareforged.data;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.world.level.storage.LevelStorageException;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class WorldDataManager {

    private static final Minecraft mc = Minecraft.getInstance();
    // Ruta de ejecución aislada para evitar tocar los saves originales
    private static final File TEMP_DIR = new File(mc.gameDirectory, "session_run");
    public static final String REFORGED_ICON = "preview_world_icon.png";
    private static String currentWorldId;

    public static List<LevelSummary> getWorlds() {
        LevelStorageSource storage = mc.getLevelSource();
        try {
            return storage.loadLevelSummaries(storage.findLevelCandidates()).get();
        } catch (LevelStorageException | InterruptedException | ExecutionException e) {
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    /**
     * Prepara la carpeta TEMP y lanza el mundo desde ahí.
     */
    public static void loadWorldById(String levelId) {

        currentWorldId = levelId;
        // 1. Carpeta Original
        File originalFolder = new File(mc.gameDirectory, "saves/" + levelId);

        if (!originalFolder.exists() || !originalFolder.isDirectory()) {
            System.err.println("Error: El mundo origen no existe: " + levelId);
            return; // Salimos elegantemente en lugar de crashear
        }
        // 2. Carpeta de Ejecución (Sigue estando en SAVES para que openWorld la vea)
        // Pero le ponemos un nombre que tu WorldList ignore (ej. que empiece con _)
        String tempFolderName = "_temp_session";
        File tempFolder = new File(mc.gameDirectory, "saves/" + tempFolderName);

        try {
            // A. Limpiar sesión previa y copiar el mundo real al clon
            if (tempFolder.exists()) FileUtils.deleteQuietly(tempFolder);
            FileUtils.copyDirectory(originalFolder, tempFolder);

            try {
                Path path = tempFolder.toPath();
                // "dos:hidden" la hace invisible
                Files.setAttribute(path, "dos:hidden", true);
                // "dos:system" le dice a Windows que es un archivo crítico del sistema
                Files.setAttribute(path, "dos:system", true);
            } catch (Exception ignored) {
                // Ignoramos si falla (por ejemplo en Linux/Mac que no usan atributos DOS)
            }

            // B. AHORA SÍ: El método que tenés en tu IDE va a funcionar
            // Porque "_reforged_session" existe dentro de la ruta que Minecraft espera.
            mc.createWorldOpenFlows().openWorld(tempFolderName, () -> {
                System.err.println("¡Error al abrir la sesión temporal!");
            });

        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    /**
     * Lógica de Guardado Manual (Commit) + Captura de Pantalla
     */
    public static void saveCurrentWorldManual(String originalLevelId) {
        if (mc.getSingleplayerServer() == null) return;

        // A. Forzamos el volcado de RAM a la carpeta de sesión (TEMP)
        mc.getSingleplayerServer().saveAllChunks(true, true, true);

        // B. SACAR CAPTURA LIMPIA (800x450, sin HUD)
        captureWorldSnapshot(originalLevelId);

        // C. Sincronizamos la carpeta TEMP con la carpeta REAL de saves
        File originalFolder = new File(mc.gameDirectory, "saves/" + originalLevelId);
        try {
            FileUtils.copyDirectory(TEMP_DIR, originalFolder);
            System.out.println("¡Mundo guardado exitosamente en " + originalLevelId + "!");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void captureWorldSnapshot(String levelId) {
        boolean oldHideGui = mc.options.hideGui;
        mc.options.hideGui = true; // F1 automático

        // 1. Creamos el buffer de resolución fija (800x450)
        RenderTarget target = new TextureTarget(800, 450, true, Minecraft.ON_OSX);

        // 2. Copiamos el contenido del mundo al buffer
        target.copyDepthFrom(mc.getMainRenderTarget());

        // 3. USAMOS EL MÉTODO QUE VISTE EN EL DECOMPILER: Screenshot.takeScreenshot
        // Esto extrae los píxeles del buffer a un objeto NativeImage
        NativeImage nativeImage = Screenshot.takeScreenshot(target);

        // 4. Preparamos el archivo de destino
        File iconFile = new File(mc.gameDirectory, "saves/" + levelId + "/" + REFORGED_ICON);

        try {
            // NativeImage sí tiene writeToFile
            nativeImage.writeToFile(iconFile);
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            // IMPORTANTE: NativeImage usa memoria nativa (fuera de la JVM), hay que cerrarlo
            nativeImage.close();
            target.destroyBuffers();
            mc.options.hideGui = oldHideGui;
        }
    }

}
