package net.alnv.javareforged.util;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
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
    private static final String TEMP_LEVEL_PREFIX = "_temp_session";
    private static final Object TEMP_SESSION_LOCK = new Object();
    public static final String REFORGED_ICON = "preview_world_icon.png";
    private static volatile String currentWorldId;
    private static volatile String currentTempLevelId;
    private static volatile boolean tempLoadInProgress;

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
     * Blocking world load. Kept for compatibility.
     */
    public static void loadWorldById(String levelId) {
        String tempFolderName = prepareTempSession(levelId);
        if (tempFolderName == null) {
            return;
        }

        openTempWorld(tempFolderName);
    }

    /**
     * Non-blocking world load for UI interactions.
     */
    public static void loadWorldByIdAsync(String levelId) {
        synchronized (TEMP_SESSION_LOCK) {
            if (tempLoadInProgress) {
                System.err.println("Ya hay una carga de mundo temporal en progreso");
                return;
            }
            tempLoadInProgress = true;
        }

        Thread worker = new Thread(() -> {
            String tempFolderName = prepareTempSession(levelId);
            if (tempFolderName == null) {
                synchronized (TEMP_SESSION_LOCK) {
                    tempLoadInProgress = false;
                }
                return;
            }

            mc.execute(() -> {
                try {
                    openTempWorld(tempFolderName);
                } finally {
                    synchronized (TEMP_SESSION_LOCK) {
                        tempLoadInProgress = false;
                    }
                }
            });
        }, "javareforged-world-loader");
        worker.setDaemon(true);
        worker.start();
    }

    private static String prepareTempSession(String levelId) {
        synchronized (TEMP_SESSION_LOCK) {
            currentWorldId = levelId;

            File originalFolder = new File(mc.gameDirectory, "saves/" + levelId);
            if (!originalFolder.exists() || !originalFolder.isDirectory()) {
                System.err.println("Error: El mundo origen no existe: " + levelId);
                return null;
            }

            File savesFolder = new File(mc.gameDirectory, "saves");
            String tempFolderName = TEMP_LEVEL_PREFIX + "_" + System.currentTimeMillis();
            File tempFolder = new File(savesFolder, tempFolderName);

            try {
                cleanupTempSessions(savesFolder);
                FileUtils.forceMkdir(tempFolder);
                FileUtils.copyDirectory(
                        originalFolder,
                        tempFolder,
                        file -> !"session.lock".equalsIgnoreCase(file.getName()),
                        true
                );

                try {
                    Path path = tempFolder.toPath();
                    Files.setAttribute(path, "dos:hidden", true);
                    Files.setAttribute(path, "dos:system", true);
                } catch (Exception ignored) {
                }

                currentTempLevelId = tempFolderName;
                return tempFolderName;
            } catch (IOException e) {
                currentTempLevelId = null;
                e.printStackTrace();
                return null;
            }
        }
    }

    /**
     * Manual save/commit and snapshot capture.
     */
    public static void saveCurrentWorldManual(String originalLevelId) {
        if (mc.getSingleplayerServer() == null) return;

        mc.getSingleplayerServer().saveAllChunks(true, true, true);
        captureWorldSnapshot(originalLevelId);

        File tempFolder = getCurrentTempDirectory();
        if (tempFolder == null || !tempFolder.isDirectory()) {
            System.err.println("No existe una sesion temporal activa para guardar");
            return;
        }

        File originalFolder = new File(mc.gameDirectory, "saves/" + originalLevelId);
        try {
            FileUtils.copyDirectory(
                    tempFolder,
                    originalFolder,
                    file -> !"session.lock".equalsIgnoreCase(file.getName()),
                    true
            );
            System.out.println("Mundo guardado exitosamente en " + originalLevelId + "!");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static boolean isTemporarySession(String levelId) {
        return levelId != null && levelId.startsWith(TEMP_LEVEL_PREFIX);
    }

    private static void openTempWorld(String tempFolderName) {
        mc.createWorldOpenFlows().openWorld(tempFolderName, () ->
                System.err.println("Error al abrir la sesion temporal"));
    }

    private static File getCurrentTempDirectory() {
        String tempLevelId = currentTempLevelId;
        if (tempLevelId == null || tempLevelId.isBlank()) {
            return null;
        }
        return new File(mc.gameDirectory, "saves/" + tempLevelId);
    }

    private static void cleanupTempSessions(File savesFolder) throws IOException {
        File[] tempSessions = savesFolder.listFiles(file -> file.getName().startsWith(TEMP_LEVEL_PREFIX));
        if (tempSessions == null) {
            return;
        }

        for (File tempSession : tempSessions) {
            if (!tempSession.exists()) {
                continue;
            }

            if (tempSession.isDirectory()) {
                FileUtils.deleteDirectory(tempSession);
            } else {
                FileUtils.forceDelete(tempSession);
            }
        }
    }

    private static void captureWorldSnapshot(String levelId) {
        boolean oldHideGui = mc.options.hideGui;
        mc.options.hideGui = true;

        RenderTarget target = new TextureTarget(800, 450, true, Minecraft.ON_OSX);
        target.copyDepthFrom(mc.getMainRenderTarget());

        NativeImage nativeImage = Screenshot.takeScreenshot(target);
        File iconFile = new File(mc.gameDirectory, "saves/" + levelId + "/" + REFORGED_ICON);

        try {
            nativeImage.writeToFile(iconFile);
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            nativeImage.close();
            target.destroyBuffers();
            mc.options.hideGui = oldHideGui;
        }
    }
}
