package net.alnv.javareforged.themes;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.alnv.javareforged.Javareforged;
import net.minecraft.client.Minecraft;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.nio.file.*;
import java.util.*;

public class ThemeManager {
    /*

    private static final String DEFAULT_THEMES_PATH_IN_JAR = "net/alnv/javareforged/resources/themes";
    private static final File THEMES_DIRECTORY = new File(Minecraft.getInstance().gameDirectory, "themes");
    
    // Almacenará todos los temas que encontremos, usando el ID del tema como clave.
    private static final Map<String, Theme> loadedThemes = new HashMap<>();

    public static void initialize() {
        Javareforged.LOGGER.info("Inicializando ThemeManager...");
        try {
            if (!THEMES_DIRECTORY.exists()) {
                Javareforged.LOGGER.info("El directorio 'themes' no existe. Creándolo...");
                Files.createDirectories(THEMES_DIRECTORY.toPath());
            }

            Javareforged.LOGGER.info("Extrayendo temas predeterminados...");
            extractDefaultThemes();
            Javareforged.LOGGER.info("Temas predeterminados extraídos correctamente.");

            // --- INICIO DE LA MODIFICACIÓN ---
            Javareforged.LOGGER.info("Escaneando y cargando temas desde: " + THEMES_DIRECTORY.getAbsolutePath());
            scanAndLoadThemes();
            // --- FIN DE LA MODIFICACIÓN ---

        } catch (Exception e) {
            Javareforged.LOGGER.error("Falló la inicialización de ThemeManager. El sistema de temas puede no funcionar.", e);
        }
    }
    
    private static void scanAndLoadThemes() {
        File[] themeDirs = THEMES_DIRECTORY.listFiles(File::isDirectory);
        if (themeDirs == null) {
            Javareforged.LOGGER.warn("No se encontraron directorios de temas o ocurrió un error al leerlos.");
            return;
        }

        for (File themeDir : themeDirs) {
            File themeDef = new File(themeDir, "theme.def");
            if (themeDef.exists()) {
                try {
                    Properties props = new Properties();
                    props.load(new FileReader(themeDef));

                    String id = props.getProperty("id");
                    if (id == null || id.trim().isEmpty()) {
                        Javareforged.LOGGER.warn("El tema en '{}' no tiene un ID válido y será ignorado.", themeDir.getName());
                        continue;
                    }
                    
                    // La lista de autores puede estar separada por comas
                    List<String> authors = Arrays.asList(props.getProperty("authors", "").split("\\s*,\\s*"));

                    Theme theme = new Theme(
                            id,
                            props.getProperty("description", ""),
                            authors,
                            props.getProperty("version", "1.0"),
                            props.getProperty("ver_compatibility", "[*]"),
                            props.getProperty("start_screen", ""),
                            themeDir
                    );

                    loadedThemes.put(theme.getId(), theme);
                    Javareforged.LOGGER.info("Tema cargado: '{}' (ID: {})", themeDir.getName(), theme.getId());

                } catch (IOException e) {
                    Javareforged.LOGGER.error("No se pudo leer el archivo theme.def para el tema: " + themeDir.getName(), e);
                }
            } else {
                Javareforged.LOGGER.warn("El directorio '{}' parece ser un tema pero le falta el archivo 'theme.def'.", themeDir.getName());
            }
        }
        
        Javareforged.LOGGER.info("Carga de temas finalizada. Total de temas cargados: {}", loadedThemes.size());
    }

    private static void extractDefaultThemes() throws Exception {
        // ... (el código de extractDefaultThemes se mantiene igual, no es necesario mostrarlo de nuevo)
        URI uri = ThemeManager.class.getClassLoader().getResource(DEFAULT_THEMES_PATH_IN_JAR).toURI();
        
        try (FileSystem fileSystem = (uri.getScheme().equals("jar") ? FileSystems.newFileSystem(uri, Collections.emptyMap()) : null)) {
            Path sourcePath = Paths.get(uri);
            Path destinationPath = THEMES_DIRECTORY.toPath();

            try (java.util.stream.Stream<Path> stream = Files.walk(sourcePath)) {
                stream.forEach(source -> {
                    try {
                        Path destination = destinationPath.resolve(sourcePath.relativize(source).toString());
                        if (Files.isDirectory(source)) {
                            if(!Files.exists(destination)) Files.createDirectories(destination);
                        } else {
                            Files.copy(source, destination, StandardCopyOption.REPLACE_EXISTING);
                        }
                    } catch (IOException e) {
                        throw new RuntimeException("No se pudo copiar el recurso del tema: " + source, e);
                    }
                });
            }
        }
    }
    
    // --- Método de acceso público ---
    public static Optional<Theme> getTheme(String id) {
        return Optional.ofNullable(loadedThemes.get(id));
    }
    
    public static Collection<Theme> getAllThemes() {
        return loadedThemes.values();
    }

     */
}