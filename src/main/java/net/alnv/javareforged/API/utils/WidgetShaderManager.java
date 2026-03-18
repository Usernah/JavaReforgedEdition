package net.alnv.javareforged.API.utils;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class WidgetShaderManager {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<ResourceLocation, ShaderInstance> shaders = new HashMap<>();

    public static void loadShader(ResourceLocation shaderName) {
        if (shaders.containsKey(shaderName)) {
            return;
        }
        try {
            // Cargamos el shader con un formato de vértice estándar para UI (Posición, Textura, Color)
            ShaderInstance instance = new ShaderInstance(
                Minecraft.getInstance().getResourceManager(),
                shaderName.toString(),
                DefaultVertexFormat.POSITION_TEX_COLOR
            );
            shaders.put(shaderName, instance);
            LOGGER.info("WidgetShaderManager: Shader '{}' cargado exitosamente.", shaderName);
        } catch (IOException e) {
            LOGGER.error("WidgetShaderManager: No se pudo cargar el shader '{}'.", shaderName, e);
        }
    }

    public static ShaderInstance getShader(ResourceLocation shaderName) {
        return shaders.get(shaderName);
    }

    public static void close() {
        shaders.values().forEach(ShaderInstance::close);
        shaders.clear();
    }
}