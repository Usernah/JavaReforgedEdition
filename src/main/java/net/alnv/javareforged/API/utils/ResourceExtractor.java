package net.alnv.javareforged.API.utils;


import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

    /*
/**
 * Una clase de utilidad para extraer recursos empaquetados dentro del mod.

public class ResourceExtractor {

    /**
     * Extrae un recurso simple (un solo archivo) desde el JAR del mod a una ubicación en el disco.
     *
     * @param resourcePath La ruta interna al recurso (ej. "data/worlds/editor.zip").
     * @param targetPath   La ruta de destino completa en el disco (ej. Path.of("saves/editor.zip")).
     * @throws IOException Si el recurso no se encuentra o hay un error al escribir el archivo.

    public static void extractResource(String resourcePath, Path targetPath) throws IOException {
        // Usamos try-with-resources para asegurarnos de que el InputStream se cierre automáticamente.
        try (InputStream inputStream = Javareforged.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (inputStream == null) {
                throw new IOException("No se pudo encontrar el recurso: " + resourcePath);
            }

            // Creamos los directorios padres si no existen.
            Files.createDirectories(targetPath.getParent());

            // Copiamos el contenido del recurso al archivo de destino.
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * Extrae el contenido de un archivo ZIP desde el JAR del mod a un directorio en el disco.
     *
     * @param resourcePath       La ruta interna al archivo ZIP.
     * @param targetDir          El directorio base donde se extraerá el contenido.
     * @param createContainerDir Si es true, crea una carpeta con el nombre del ZIP dentro de targetDir
     *                           y extrae el contenido ahí. Si es false, extrae directamente en targetDir.
     * @throws IOException Si el recurso no se encuentra o hay un error durante la extracción.

    public static void extractZipContents(String resourcePath, Path targetDir, boolean createContainerDir) throws IOException {
        Path extractionRoot = targetDir;

        if (createContainerDir) {
            // Obtenemos el nombre del archivo sin la extensión .zip
            String zipFileName = Path.of(resourcePath).getFileName().toString();
            String folderName = zipFileName.substring(0, zipFileName.lastIndexOf('.'));
            extractionRoot = targetDir.resolve(folderName);
        }

        // Creamos el directorio de extracción si no existe.
        Files.createDirectories(extractionRoot);

        try (InputStream inputStream = Javareforged.class.getClassLoader().getResourceAsStream(resourcePath);
             ZipInputStream zipInputStream = new ZipInputStream(inputStream)) {

            if (inputStream == null) {
                throw new IOException("No se pudo encontrar el recurso ZIP: " + resourcePath);
            }

            ZipEntry zipEntry;
            while ((zipEntry = zipInputStream.getNextEntry()) != null) {
                Path newFilePath = extractionRoot.resolve(zipEntry.getName());

                // ¡Importante! Medida de seguridad para evitar ataques "Zip Slip".
                // Nos aseguramos de que el archivo se extraiga DENTRO del directorio de destino.
                if (!newFilePath.toAbsolutePath().startsWith(extractionRoot.toAbsolutePath())) {
                    throw new IOException("Entrada de ZIP maliciosa: " + zipEntry.getName());
                }

                if (zipEntry.isDirectory()) {
                    // Si es un directorio, lo creamos.
                    Files.createDirectories(newFilePath);
                } else {
                    // Si es un archivo, creamos los directorios padres y lo copiamos.
                    Files.createDirectories(newFilePath.getParent());
                    Files.copy(zipInputStream, newFilePath, StandardCopyOption.REPLACE_EXISTING);
                }
                zipInputStream.closeEntry();
            }
        }
    }
}

     */