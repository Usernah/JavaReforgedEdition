package net.alnv.javareforged.themes;

import java.io.File;
import java.util.List;

public class Theme {
    private final String id;
    private final String description;
    private final List<String> authors;
    private final String version;
    private final String versionCompatibility;
    private final String startScreen;
    private final File themeDirectory; // Para saber dónde encontrar más archivos del tema

    public Theme(String id, String description, List<String> authors, String version, String versionCompatibility, String startScreen, File themeDirectory) {
        this.id = id;
        this.description = description;
        this.authors = authors;
        this.version = version;
        this.versionCompatibility = versionCompatibility;
        this.startScreen = startScreen;
        this.themeDirectory = themeDirectory;
    }

    // --- Getters para acceder a la información ---

    public String getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public List<String> getAuthors() {
        return authors;
    }

    public String getVersion() {
        return version;
    }
    
    public String getVersionCompatibility() {
        return versionCompatibility;
    }

    public String getStartScreen() {
        return startScreen;
    }

    public File getThemeDirectory() {
        return themeDirectory;
    }

    // --- INICIO DE LA MODIFICACIÓN: MÉTODOS DE ACCESO A IMÁGENES ---

    /**
     * Devuelve el archivo del icono del tema (icon.png).
     * @return un File que apunta a icon.png, o null si el directorio del tema no es válido.
     */
    public File getIconFile() {
        if (themeDirectory == null) return null;
        return new File(themeDirectory, "icon.png");
    }

    /**
     * Devuelve el archivo de la imagen de portada del tema (front.png).
     * @return un File que apunta a front.png, o null si el directorio del tema no es válido.
     */
    public File getFrontFile() {
        if (themeDirectory == null) return null;
        return new File(themeDirectory, "front.png");
    }

    // --- FIN DE LA MODIFICACIÓN ---
}