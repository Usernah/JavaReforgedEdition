package net.alnv.javareforged.API.components.meta;

import java.util.Map;

public class AnimationData {
    public int frameDuration; // Duración en milisegundos

    /**
     * Opcional. Si es true, la animación intentará suavizar la transición
     * entre fotogramas. Por defecto es 'false'.
     */
    public boolean interpolate = false;

    /**
     * Crea una instancia de AnimationData a partir de un mapa de datos.
     * @param data El mapa que contiene los datos leídos del archivo .genxmeta.
     * @return Un nuevo objeto AnimationData rellenado.
     */
    public static AnimationData fromMap(Map<String, Object> data) {
        AnimationData animation = new AnimationData();

        animation.frameDuration = (Integer) data.getOrDefault("frameDuration", 0);
        // Para los booleanos, podemos hacer una comprobación un poco más robusta.
        Object interpolateValue = data.get("interpolate");
        if (interpolateValue instanceof Boolean) {
            animation.interpolate = (Boolean) interpolateValue;
        } else if (interpolateValue instanceof String) {
            // También soportamos que se escriba "true" o "false" como texto.
            animation.interpolate = Boolean.parseBoolean((String) interpolateValue);
        }

        return animation;
    }
}