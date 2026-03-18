package net.alnv.javareforged.layouts.overlays;

import net.alnv.javareforged.API.render.Draw;
import net.alnv.javareforged.API.render.Render;
import net.alnv.javareforged.API.utils.EffectManager;
import net.alnv.javareforged.API.utils.PostEffectBuilder.PostEffectBuilder;
import net.alnv.javareforged.API.utils.ResLoader;
import net.alnv.javareforged.layouts.HomeLayout;
import net.alnv.javareforged.ui.TransitionType;
import net.alnv.javareforged.ui.UIOverlay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import static net.alnv.javareforged.Javareforged.MODID;

public class ThreadOverlay extends UIOverlay {

    private static final ResLoader LOAD_ICON = ResLoader.NameSpaceAndPatch(MODID, "textures/menus/load_icon_anim.png");
    private static final EffectManager BLUR_EFFECT = new EffectManager("overlay_blur");
    private static volatile Component sharedMessage = Component.empty();

    public ThreadOverlay() {
        this.transitionType = TransitionType.FADE;
        this.animationDuration = 300;
    }

    public static void setSharedMessage(Component message) {
        sharedMessage = (message != null) ? message : Component.empty();
    }

    public void setMessage(Component message) {
        setSharedMessage(message);
    }

    @Override
    protected void initLayout() {
        if (!BLUR_EFFECT.isActive()) {
            BLUR_EFFECT.loadEffects(PostEffectBuilder.create().addBlur(10.0F).build());
        }
        BLUR_EFFECT.resize(width, height);
    }

    @Override
    public void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        BLUR_EFFECT.resize(width, height);
        BLUR_EFFECT.process(gui, partialTick);

        if (this.transitionProgress > 0.01f) {
            int alpha = (int) (this.transitionProgress * 180.0f);
            Render.Fill(gui, 0, 0, this.width, this.height, (alpha << 80) | 0x000000);
        }
    }

    @Override
    protected void renderForeground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        Draw.image(LOAD_ICON, (width / 2f) - (450 / 2), (height - (60f / 2) - (37 / 2)), 37 / 2, 37 / 2)
                .uvSize(15, 15)
                .atlasSize(15, 120)
                .animate(150, true)
                .draw(gui);

        if (!sharedMessage.getString().isEmpty()) {
            Draw.text(sharedMessage, width / 2, (height / 2) + 42)
                    .align(Render.TextAlign.CENTER)
                    .color(0xFFFFFFFF)
                    .shadow(false)
                    .draw(gui);
        }

        RenderLogo(gui, 1.0f);
    }

    private static ResLoader minecraft = ResLoader.NameSpaceAndPatch(MODID, "textures/titles/minecraft.png");
    private static ResLoader ed_reforged = ResLoader.NameSpaceAndPatch(MODID, "textures/titles/edition_reforged.png");

    public void RenderLogo(GuiGraphics gui, float alpha) {
        int w = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        Draw.image(minecraft, (w / 2) - (277 / 4f), 19 / 2f, 277 / 2f, 69 / 2f).alpha(alpha).draw(gui);
        Draw.image(ed_reforged, (w / 2) - (277 / 4f), 58 / 2f, 277 / 2f, 16 / 2f).alpha(alpha).draw(gui);
    }
}
