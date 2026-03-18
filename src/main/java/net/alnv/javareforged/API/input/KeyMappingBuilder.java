package net.alnv.javareforged.API.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

import java.util.Objects;

/**
 * Un constructor para crear instancias de {@link KeyMapping} de forma limpia y fluida.
 * <p>
 * Ejemplo de uso para otro mod:
 * <pre>{@code
 * public static final KeyMapping CUSTOM_KEY = KeyMappingBuilder.create("custom_action")
 *         .modid("other_mod_id")
 *         .defaultKey(InputConstants.KEY_K)
 *         .category("key.categories.other_mod")
 *         .build();
 * }</pre>
 */
public class KeyMappingBuilder {

    private final String description;
    private String modId; // Ahora es obligatorio
    private int defaultKeyCode = GLFW.GLFW_KEY_UNKNOWN;
    private String category;

    private KeyMappingBuilder(String description) {
        this.description = Objects.requireNonNull(description, "La descripción no puede ser nula");
    }

    /**
     * Comienza a construir un nuevo KeyMapping.
     *
     * @param description El nombre único para esta asignación de tecla (ej., "interact").
     * @return Una nueva instancia del constructor.
     */
    public static KeyMappingBuilder create(String description) {
        return new KeyMappingBuilder(description);
    }

    /**
     * (Obligatorio) Establece el ID del mod al que pertenecerá esta tecla.
     * Esto determina el namespace para la clave de traducción y la categoría por defecto.
     *
     * @param modId El ID del mod (ej., "my_awesome_mod").
     * @return La instancia del constructor para encadenar.
     */
    public KeyMappingBuilder modid(String modId) {
        this.modId = Objects.requireNonNull(modId, "El Mod ID no puede ser nulo");
        // Establecer una categoría por defecto basada en el Mod ID si aún no se ha especificado una.
        if (this.category == null) {
            this.category = "key.categories." + modId;
        }
        return this;
    }

    /**
     * Establece la tecla por defecto para esta asignación.
     *
     * @param key La tecla de {@link InputConstants} (ej., {@code InputConstants.KEY_G}).
     * @return La instancia del constructor para encadenar.
     */
    public KeyMappingBuilder defaultKey(InputConstants.Key key) {
        this.defaultKeyCode = key.getValue();
        return this;
    }

    /**
     * (Opcional) Establece la categoría para esta asignación de tecla.
     * Si no se llama, se usará una categoría por defecto basada en el Mod ID.
     *
     * @param category La clave de traducción para la categoría (ej., "key.categories.mymod").
     * @return La instancia del constructor para encadenar.
     */
    public KeyMappingBuilder category(String category) {
        this.category = Objects.requireNonNull(category, "La categoría no puede ser nula");
        return this;
    }

    /**
     * Finaliza el proceso de construcción y crea la instancia de {@link KeyMapping}.
     *
     * @return El KeyMapping recién creado.
     * @throws IllegalStateException si no se ha llamado al método {@code modid()}.
     */
    public KeyMapping build() {
        if (this.modId == null || this.modId.isBlank()) {
            throw new IllegalStateException("El Mod ID es obligatorio. Por favor, llama a .modid(\"tu_mod_id\") antes de .build()");
        }

        String translationKey = "key." + this.modId + "." + this.description;
        return new KeyMapping(
                translationKey,
                InputConstants.Type.KEYSYM,
                this.defaultKeyCode,
                this.category
        );
    }
}