package net.alnv.javareforged.API.components.meta;

import java.util.List;
import java.util.Map;

/**
 * Representa el contenido deserializado de un archivo .genxmeta.
 * Esta clase es el punto de entrada para interpretar los metadatos de una textura.
 */
public class GenXMeta {
    public final String type;
    public final int atlasWidth;
    public final int atlasHeight;
    // Contiene todos los datos brutos del meta para que otras clases los interpreten.
    public final Map<String, Object> data;

    public GenXMeta(String type, int atlasWidth, int atlasHeight, Map<String, Object> data) {
        this.type = type;
        this.atlasWidth = atlasWidth;
        this.atlasHeight = atlasHeight;
        this.data = data;
    }

    /**
     * Crea una instancia de GenXMeta a partir de un mapa de datos (de un archivo .genxmeta).
     * Este método está optimizado para el formato compacto.
     *
     * @param map El mapa de datos deserializado.
     * @return una nueva instancia de GenXMeta.
     */
    @SuppressWarnings("unchecked") // Necesario para el casteo de List
    public static GenXMeta fromMap(Map<String, Object> map) {
        String type = (String) map.getOrDefault("type", "Image");
        int width = 0;
        int height = 0;

        // Espera encontrar "atlasSize": [width, height]
        if (map.get("atlasSize") instanceof List<?> sizeList && sizeList.size() >= 2) {
            width = ((Number) sizeList.get(0)).intValue();
            height = ((Number) sizeList.get(1)).intValue();
        }

        // Pasamos el mapa completo como 'data'.
        return new GenXMeta(type, width, height, map);
    }
}