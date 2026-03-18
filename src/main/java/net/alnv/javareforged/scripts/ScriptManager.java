package net.alnv.javareforged.scripts;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.HostAccess;
import org.graalvm.polyglot.Value;

import java.util.stream.Collectors;

public class ScriptManager {
    private static Context context;

    public static void init() {
        // Configuramos el contexto para que JS pueda hablar con nuestras clases de Java
        context = Context.newBuilder("js")
                .allowHostAccess(HostAccess.ALL) // Permite acceso a métodos de Java
                .allowHostClassLookup(s -> true) // Permite buscar clases de Java
                .build();

        System.out.println("[GenX] 🧠 Cerebro GraalJS inicializado.");
    }

    // Método para ejecutar un script simple
    public static void eval(String code) {
        if (context != null) {
            context.eval("js", code);
        }
    }

    public static void loadScript(String path) {
        try {
            // Obtenemos el archivo desde los recursos del mod
            var resource = Minecraft.getInstance().getResourceManager()
                    .getResource(ResourceLocation.fromNamespaceAndPath("javareforged", path));

            if (resource.isPresent()) {
                try (var reader = resource.get().openAsReader()) {
                    String content = reader.lines().collect(Collectors.joining("\n"));
                    context.eval("js", content);
                    System.out.println("[GenX] 📜 Script cargado con éxito: " + path);
                }
            }
        } catch (Exception e) {
            System.err.println("[GenX] ❌ Error cargando el script: " + e.getMessage());
        }
    }

    // Método para pasarle objetos de Java a JS
    public static void exposeObject(String name, Object obj) {
        context.getBindings("js").putMember(name, obj);
    }
}