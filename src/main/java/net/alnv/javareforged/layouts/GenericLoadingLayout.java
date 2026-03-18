package net.alnv.javareforged.layouts;

import net.alnv.javareforged.API.utils.EffectManager;
import net.alnv.javareforged.API.utils.PostEffectBuilder.PostEffectBuilder;
import net.alnv.javareforged.API.utils.ResLoader;
import net.alnv.javareforged.ui.UILayout;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import static net.alnv.javareforged.Javareforged.MODID;

public class GenericLoadingLayout extends UILayout {

    private static final ResLoader LOAD_ICON = ResLoader.NameSpaceAndPatch(MODID, "textures/menus/load_icon_anim.png");
    private static final EffectManager BLUR_EFFECT = new EffectManager("overlay_blur");

    private final Component message;

    public GenericLoadingLayout(Component message) {
        this.message = (message != null) ? message : Component.empty();
    }

    @Override
    protected void initLayout() {
        if (!BLUR_EFFECT.isActive()) {
            BLUR_EFFECT.loadEffects(PostEffectBuilder.create().addBlur(5.0F).build());
        }
        BLUR_EFFECT.resize(width, height);

    }

    @Override
    protected void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {

    }
}
