package net.alnv.javareforged.API.components.interfaces;

public interface IEffectControl {
    /**
     * Si es true, el widget se renderiza en la Capa 2 y recibe
     * los efectos del widgetEffects (Blur, Bloom, Warp, etc).
     */
    boolean hasEffect();

    /**
     * Define si el widget debe ser procesado con efectos.
     */
    void setEffect(boolean active);

    /**
     * Si es true, el widget se renderiza en la Capa 3 (encima de todo y nítido).
     * Útil para botones de cerrar o alertas importantes.
     */
    default boolean isExcluded() {
        return !hasEffect();
    }
}
