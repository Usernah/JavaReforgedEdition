package net.alnv.javareforged.API.utils;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Clase auxiliar para buscar texturas y almacenar sus metadatos asociados.
 * Ahora puede contener información adicional como Nineslice o datos de animación.
 */
public class ResLoader {

    // --- INICIO DE LA MODIFICACIÓN ---

    private static final Map<String, ResLoader> dynamicTextureCache = new HashMap<>();

    /**
     * Método centralizado y privado para cargar una textura desde cualquier fuente de InputStream.
     * Se encarga de leer, registrar la textura dinámica y cachearla.
     *
     * @param cacheKey           Una clave única para el caché (ej. ruta absoluta del archivo).
     * @param resourceIdentifier Un nombre para identificar el recurso en logs y en el ResourceLocation.
     * @param inputStreamSupplier Un proveedor que devuelve el InputStream de la imagen.
     * @return Un ResLoader listo para usar, o null si falla la carga.
     */
    @Nullable
    private static ResLoader loadFromStream(String cacheKey, String resourceIdentifier, Supplier<InputStream> inputStreamSupplier) {
        // 1. Revisa el caché primero.
        if (dynamicTextureCache.containsKey(cacheKey)) {
            return dynamicTextureCache.get(cacheKey);
        }

        // 2. Usa try-with-resources para asegurar que el stream se cierre.
        try (InputStream inputStream = inputStreamSupplier.get()) {
            if (inputStream == null) {
                System.err.println("No se pudo encontrar o abrir el recurso: " + resourceIdentifier);
                return null;
            }

            // 3. Lee, registra y cachea la textura.
            NativeImage nativeImage = NativeImage.read(inputStream);
            DynamicTexture dynamicTexture = new DynamicTexture(nativeImage);
            TextureManager textureManager = Minecraft.getInstance().getTextureManager();

            // Sanitiza el identificador para usarlo en el path del ResourceLocation.
            String cleanName = resourceIdentifier.toLowerCase().replaceAll("[^a-z0-9/._-]", "_");
            // TODO: El namespace "javareforged" está hardcodeado. Considerar hacerlo dinámico.
            ResourceLocation dynamicLocation = ResourceLocation.fromNamespaceAndPath("javareforged", "dynamic/" + cleanName);

            textureManager.register(dynamicLocation, dynamicTexture);

            ResLoader resLoader = new ResLoader(dynamicLocation);
            dynamicTextureCache.put(cacheKey, resLoader);

            System.out.println("Textura dinámica cargada para '" + resourceIdentifier + "' en -> " + dynamicLocation);
            return resLoader;

        } catch (Exception e) {
            // Captura cualquier excepción durante la obtención o procesamiento del stream.
            System.err.println("Error fatal al cargar la textura dinámica para: " + resourceIdentifier);
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Carga una textura desde un archivo externo. Ahora utiliza el método de carga por stream.
     */
    @Nullable
    public static ResLoader fromFile(File imageFile) {
        if (imageFile == null || !imageFile.exists()) {
            return null;
        }
        String filePath = imageFile.getAbsolutePath();

        // El Supplier gestiona la creación del FileInputStream.
        Supplier<InputStream> streamSupplier = () -> {
            try {
                return new FileInputStream(imageFile);
            } catch (IOException e) {
                // Envolvemos la excepción chequeada en una no chequeada para que el Supplier la pueda lanzar.
                throw new RuntimeException(e);
            }
        };

        return loadFromStream(filePath, imageFile.getName(), streamSupplier);
    }

    /**
     * ¡NUEVO! Carga una textura desde un recurso interno "privado" (fuera de 'assets').
     * Perfecto para imágenes incluidas en el JAR que no son parte de los recursos estándar.
     *
     * @param internalPath Ruta absoluta al recurso dentro del JAR, comenzando con '/'.
     *                     Ej: "/internal_themes/default/background.png"
     * @return Un ResLoader listo para usar, o null si falla.
     */
    @Nullable
    public static ResLoader fromInternal(String internalPath) {
        if (internalPath == null || internalPath.isEmpty()) {
            return null;
        }

        // Para recursos internos, la ruta es la clave de caché y el identificador.
        // getResourceAsStream puede devolver null si no lo encuentra, lo cual es manejado por loadFromStream.
        Supplier<InputStream> streamSupplier = () -> ResLoader.class.getResourceAsStream(internalPath);

        return loadFromStream(internalPath, internalPath, streamSupplier);
    }

    // --- FIN DE LA MODIFICACIÓN ---


    public final ResourceLocation location;

    /**
     * Campo para almacenar metadatos adicionales (ej. NinesliceInfo).
     * Es nullable porque no todas las texturas tendrán metadatos.
     */
    @Nullable
    private final Object metadata;

    /**
     * Constructor principal que acepta una ubicación y metadatos opcionales.
     * @param location La ubicación del recurso.
     * @param metadata Los metadatos asociados (puede ser null).
     */
    public ResLoader(ResourceLocation location, @Nullable Object metadata) {
        this.location = location;
        this.metadata = metadata;
    }

    /**
     * Constructor de conveniencia para crear un ResLoader sin metadatos.
     * @param location La ubicación del recurso.
     */
    public ResLoader(ResourceLocation location) {
        this(location, null);
    }
    
    // ... el resto de la clase (MOD, MC, PARSE, etc.) se mantiene igual ...

    /**
     * Obtiene los metadatos asociados a esta textura, si existen y son del tipo esperado.
     * @param type La clase del tipo de metadatos que se espera (ej. NinesliceInfo.class).
     * @return Una instancia de los metadatos o null si no existen o no son del tipo correcto.
     * @param <T> El tipo genérico de los metadatos.
     */
    @Nullable
    public <T> T getMetadata(Class<T> type) {
        if (metadata != null && type.isInstance(metadata)) {
            return type.cast(metadata);
        }
        return null;
    }

    /**
     * Este metodo solo busca recursos dentro del mod GenX.Java.Reforged.
     * @param path ubicacion de los recursos ej: "textures/test/test.png"
     */
    public static ResLoader MOD(String path) {
        // TODO: En el futuro, este método también debería buscar el .genxmeta asociado.
        return new ResLoader(ResourceLocation.fromNamespaceAndPath("genx_java_reforged", path));
    }

    /**
     * Este metodo solo busca recursos Vanilla del juego no externas.
     * @param path ubicacion de los recursos ej: "textures/gui/toasts.png"
     */
    public static ResLoader MC(String path) {
        // TODO: En el futuro, este método también debería buscar el .genxmeta asociado.
        return new ResLoader(ResourceLocation.withDefaultNamespace(path));
    }

    public static ResLoader NameSpaceAndPatch(String NameSpace, String Patch) {
        // TODO: En el futuro, este método también debería buscar el .genxmeta asociado.
        return new ResLoader(ResourceLocation.fromNamespaceAndPath(NameSpace, Patch));
    }

    /**
     * Este metodo sirve para buscar recursos externos.
     * @param fullPath ubicacion de los recursos ej: "NOMBRE_DE_TU_MOD:textures/test/test.png"
     */
    public static ResLoader PARSE(String fullPath) {
        // TODO: En el futuro, este método también debería buscar el .genxmeta asociado.
        return new ResLoader(ResourceLocation.parse(fullPath));
    }

    public Optional<InputStream> getAsStream() {
        try {
            ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
            Optional<Resource> resourceOptional = resourceManager.getResource(this.res());

            return resourceOptional.map(resource -> {
                try {
                    return resource.open();
                } catch (IOException e) {
                    return null;
                }
            });
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    /**
     * Carga una textura dinámica desde un Supplier<InputStream>.
     * Útil para fuentes no triviales (por ejemplo, iconos de resource packs activos).
     */
    @Nullable
    public static ResLoader fromStream(String cacheKey, String resourceIdentifier, Supplier<InputStream> inputStreamSupplier) {
        if (cacheKey == null || cacheKey.isEmpty() || inputStreamSupplier == null) {
            return null;
        }
        String safeId = (resourceIdentifier == null || resourceIdentifier.isEmpty()) ? cacheKey : resourceIdentifier;
        return loadFromStream(cacheKey, safeId, inputStreamSupplier);
    }

    public ResourceLocation res() {
        return location;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ResLoader resLoader = (ResLoader) o;
        // Ahora también comparamos los metadatos para una igualdad completa.
        return Objects.equals(location, resLoader.location) && Objects.equals(metadata, resLoader.metadata);
    }

    @Override
    public int hashCode() {
        // Incluimos los metadatos en el hash.
        return Objects.hash(location, metadata);
    }
}
