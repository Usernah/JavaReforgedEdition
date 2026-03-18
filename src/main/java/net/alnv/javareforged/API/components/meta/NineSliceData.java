package net.alnv.javareforged.API.components.meta;

import java.util.List;
import java.util.Map;

/**
 * Contiene los datos específicos para un renderizado de tipo NineSlice.
 */
public class NineSliceData {
    public final int borderTop;
    public final int borderBottom;
    public final int borderLeft;
    public final int borderRight;
    public final String centerMode;

    public NineSliceData(int top, int bottom, int left, int right, String mode) {
        this.borderTop = top;
        this.borderBottom = bottom;
        this.borderLeft = left;
        this.borderRight = right;
        this.centerMode = mode;
    }

    /**
     * Crea una instancia de NineSliceData a partir de un mapa de datos.
     * Optimizado para el formato compacto "borders": [t, r, b, l].
     *
     * @param data El mapa de datos que contiene la configuración de NineSlice.
     * @return una nueva instancia de NineSliceData.
     */
    @SuppressWarnings("unchecked") // Necesario para el casteo de List
    public static NineSliceData fromMap(Map<String, Object> data) {
        int top = 0, bottom = 0, left = 0, right = 0;

        // Espera encontrar "borders": [top, right, bottom, left]
        if (data.get("borders") instanceof List<?> borderList && borderList.size() >= 4) {
            // Asumimos el orden estándar: Top, Right, Bottom, Left (como en CSS)
            top = ((Number) borderList.get(0)).intValue();
            right = ((Number) borderList.get(1)).intValue();
            bottom = ((Number) borderList.get(2)).intValue();
            left = ((Number) borderList.get(3)).intValue();
        }

        String centerMode = (String) data.getOrDefault("centerMode", "stretch");

        return new NineSliceData(top, bottom, left, right, centerMode);
    }
}