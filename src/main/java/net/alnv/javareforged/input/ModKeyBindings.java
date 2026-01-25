package net.alnv.javareforged.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.alnv.reforgedapi.API.input.KeyMappingBuilder;
import net.alnv.reforgedapi.Reforgedapi;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.alnv.javareforged.Javareforged; // Importa su propia clase principal
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Registro central para todas las asignaciones de teclas del mod.
 * <p>
 * Esta clase utiliza el {@link KeyMappingBuilder} para definir las teclas y las registra
 * automáticamente en el bus de eventos de NeoForge.
 * <p>
 * Para añadir una nueva tecla, simplemente declara un nuevo campo {@code public static final KeyMapping}.
 */
@EventBusSubscriber(modid = Javareforged.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ModKeyBindings {

    // --- DEFINICIÓN DE TECLAS ---
    public static final KeyMapping EXAMPLE_KEY = KeyMappingBuilder.create("example_action")
            .modid(Javareforged.MODID)
            .defaultKey(InputConstants.getKey(InputConstants.KEY_G, -1))
            .category("xample_key")
            .build();

    // --- REGISTRO AUTOMÁTICO ---

    private ModKeyBindings() {
        // Clase de utilidad, no instanciable.
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        for (Field field : net.alnv.javareforged.input.ModKeyBindings.class.getFields()) {
            if (Modifier.isPublic(field.getModifiers()) &&
                    Modifier.isStatic(field.getModifiers()) &&
                    Modifier.isFinal(field.getModifiers()) &&
                    field.getType() == KeyMapping.class) {
                try {
                    event.register((KeyMapping) field.get(null));
                } catch (IllegalAccessException e) {
                    System.err.println("No se pudo registrar la asignación de tecla del campo: " + field.getName());
                    e.printStackTrace();
                }
            }
        }
    }
}