package net.alnv.javareforged.splitscreen;

import net.alnv.reforgedapi.API.render.Draw;
import net.alnv.reforgedapi.API.utils.ResLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = "javareforged", value = Dist.CLIENT)
public class MouseDrawer {

    private static final ResLoader CURSOR_TEXTURE = ResLoader.NameSpaceAndPatch("javareforged", "textures/gui/cursor.png");
    private static final int CURSOR_SIZE = 16;

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        Minecraft mc = Minecraft.getInstance();
        
        // Solo dibujar si el mouse nativo está oculto (indica que el mando está activo en un menú)
        if (MouseHider.isHidden() && mc.screen != null) { // Añadido mc.screen != null
            GuiGraphics graphics = event.getGuiGraphics();
            
            // Obtenemos la posición VIRTUAL del cursor (desde SdlInputProcessor)
            double mouseX = SdlInputProcessor.virtualCursorX;
            double mouseY = SdlInputProcessor.virtualCursorY;
            
            // Centramos la textura
            float drawX = (float)mouseX - (CURSOR_SIZE / 2.0f);
            float drawY = (float)mouseY - (CURSOR_SIZE / 2.0f);
            
            // Dibujamos el cursor
            Draw.image(CURSOR_TEXTURE, drawX, drawY, CURSOR_SIZE, CURSOR_SIZE).draw(graphics);
        }
    }
}