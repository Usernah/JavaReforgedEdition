package net.alnv.javareforged.API.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;

import static net.alnv.javareforged.Javareforged.MODID;

@EventBusSubscriber(value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD, modid = MODID)
public class GenXShaders {

    private static ShaderInstance animatedTexShader;

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(MODID, "animated_tex"), DefaultVertexFormat.POSITION_TEX_COLOR), shader -> {
            animatedTexShader = shader;
        });
    }

    public static ShaderInstance getAnimatedTexShader() {
        return animatedTexShader;
    }
}