package net.alnv.javareforged.launcher;

import net.neoforged.fml.earlydisplay.RenderElement;
import java.lang.reflect.Proxy;
import java.util.List;

public class GenXRenderElement {

    /**
     * Inyecta el fondo verde usando Proxy Dinámico para saltar las interfaces privadas de NeoForge.
     * Detecta automáticamente los nombres de los Enums según la versión de NeoForge 21.
     */
    public static void injectGreenScreen(List<Object> elements) {
        try {
            // 1. Cargamos las clases internas por reflexión
            Class<?> initializerClass = Class.forName("net.neoforged.fml.earlydisplay.RenderElement$Initializer");
            Class<?> rendererClass = Class.forName("net.neoforged.fml.earlydisplay.RenderElement$Renderer");
            Class<?> shaderClass = Class.forName("net.neoforged.fml.earlydisplay.ElementShader$RenderType");
            Class<?> formatClass = Class.forName("net.neoforged.fml.earlydisplay.SimpleBufferBuilder$Format");
            Class<?> modeClass = Class.forName("net.neoforged.fml.earlydisplay.SimpleBufferBuilder$Mode");
            Class<?> quadHelperClass = Class.forName("net.neoforged.fml.earlydisplay.QuadHelper");

            // 2. BUSCADOR DE ENUMS ROBUSTO (Para evitar el error de "No enum constant")
            Object colorEnum = findEnum(shaderClass, "FLAT", "COLOR", "POSITION_COLOR", "SOLID");
            Object posColorFormat = findEnum(formatClass, "POS_COLOR", "POSITION_COLOR");
            Object quadsMode = findEnum(modeClass, "QUADS", "QUAD");

            // 3. Creamos el "Renderer" (el que dibuja el verde)
            Object rendererProxy = Proxy.newProxyInstance(
                    rendererClass.getClassLoader(),
                    new Class<?>[]{rendererClass},
                    (proxy, method, args) -> {
                        if (method.getName().equals("accept")) {
                            // args[0] = SimpleBufferBuilder, args[1] = DisplayContext, args[2] = frame (int)
                            Object bb = args[0];
                            Object ctx = args[1];

                            // --- PASO 1: Configurar el Shader para Color Plano ---
                            Object shader = ctx.getClass().getMethod("elementShader").invoke(ctx);
                            shader.getClass().getMethod("updateRenderTypeUniform", shaderClass).invoke(shader, colorEnum);

                            // --- PASO 2: Iniciar el Buffer ---
                            bb.getClass().getMethod("begin", formatClass, modeClass).invoke(bb, posColorFormat, quadsMode);

                            // --- PASO 3: Dibujar el rectángulo Verde (0xFF00FF00) ---
                            int width = (int) ctx.getClass().getMethod("scaledWidth").invoke(ctx);
                            int height = (int) ctx.getClass().getMethod("scaledHeight").invoke(ctx);

                            quadHelperClass.getMethod("loadQuad",
                                            bb.getClass(), float.class, float.class, float.class, float.class,
                                            float.class, float.class, float.class, float.class, int.class)
                                    .invoke(null, bb, 0f, (float)width, 0f, (float)height, 0f, 1f, 0f, 1f, 0xFF00FF00);

                            // --- PASO 4: Finalizar dibujo ---
                            bb.getClass().getMethod("draw").invoke(bb);
                        }
                        return null;
                    }
            );

            // 4. Creamos el "Initializer" que entrega el Renderer a NeoForge
            Object initializerProxy = Proxy.newProxyInstance(
                    initializerClass.getClassLoader(),
                    new Class<?>[]{initializerClass},
                    (proxy, method, args) -> method.getName().equals("get") ? rendererProxy : null
            );

            // 5. Instanciamos el RenderElement real e inyectamos en la lista original
            Object greenElement = RenderElement.class.getConstructor(initializerClass).newInstance(initializerProxy);

            elements.clear();
            elements.add(greenElement);

            System.out.println("[GenX] Pantalla verde inyectada correctamente.");

        } catch (Exception e) {
            System.err.println("[GenX] Error crítico en la inyección de RenderElement:");
            e.printStackTrace();
        }
    }

    /**
     * Busca una constante en un Enum probando varios nombres posibles.
     */
    private static Object findEnum(Class<?> enumClass, String... names) {
        Object[] constants = enumClass.getEnumConstants();
        for (String name : names) {
            for (Object constant : constants) {
                if (constant.toString().equalsIgnoreCase(name)) return constant;
            }
        }
        // Si no encuentra ninguno, devuelve el primero por defecto para no romper
        return constants.length > 0 ? constants[0] : null;
    }
}
