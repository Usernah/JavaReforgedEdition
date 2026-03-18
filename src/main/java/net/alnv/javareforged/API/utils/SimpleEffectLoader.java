package net.alnv.javareforged.API.utils;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;

public class SimpleEffectLoader {

    private static PostChain activeChain;
    private static int lastWidth = 0;
    private static int lastHeight = 0;

    public static void load(ResourceLocation location) {
        Minecraft mc = Minecraft.getInstance();
        
        mc.execute(() -> {
            if (activeChain != null) {
                activeChain.close();
                activeChain = null;
            }
            
            try {
                activeChain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), location);
                // Inicializar tamaños
                lastWidth = mc.getMainRenderTarget().width;
                lastHeight = mc.getMainRenderTarget().height;
                activeChain.resize(lastWidth, lastHeight);
                
                System.out.println("SimpleEffectLoader: Efecto UI cargado -> " + location);
            } catch (Exception e) {
                System.err.println("SimpleEffectLoader: Error fatal al cargar -> " + location);
                e.printStackTrace();
            }
        });
    }

    public static void render(float partialTick) {
        if (activeChain != null) {
            Minecraft mc = Minecraft.getInstance();
            // Obtener dimensiones actuales del RenderTarget principal
            int currentW = mc.getMainRenderTarget().width;
            int currentH = mc.getMainRenderTarget().height;

            // Verificar si hubo cambio de tamaño y ajustar si es necesario
            if (lastWidth != currentW || lastHeight != currentH) {
                resize(currentW, currentH);
            }

            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();
            
            activeChain.process(partialTick);
            
            mc.getMainRenderTarget().bindWrite(true);
        }
    }

    public static void resize(int width, int height) {
        if (activeChain != null) {
            activeChain.resize(width, height);
            lastWidth = width;
            lastHeight = height;
        }
    }

    public static void close() {
        Minecraft mc = Minecraft.getInstance();
        Runnable closeTask = () -> {
            if (activeChain != null) {
                activeChain.close();
                activeChain = null;
            }
            lastWidth = 0;
            lastHeight = 0;
        };

        if (RenderSystem.isOnRenderThread()) {
            closeTask.run();
        } else {
            mc.execute(closeTask);
        }
    }

    public static void testWarp() {
        load(ResourceLocation.fromNamespaceAndPath("javareforged", "shaders/post/warp.json"));
    }
}
