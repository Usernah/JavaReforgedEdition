package net.alnv.javareforged.layouts;

import com.mojang.blaze3d.systems.RenderSystem;
import net.alnv.javareforged.components.RenderLayers.Button_Renders;
import net.alnv.javareforged.components.SoundLayers.Button_Sounds;
import net.alnv.javareforged.layouts.overlays.ConfigurationOverlay;
import net.alnv.javareforged.layouts.overlays.ThreadOverlay;
import net.alnv.javareforged.layouts.overlays.WorldListOverlay;
import net.alnv.javareforged.ui.UILayout;
import net.alnv.javareforged.utils.VideoRenderer;
import net.alnv.reforgedapi.API.components.widgets.Button;
import net.alnv.reforgedapi.API.components.widgets.ContainerWidget;
import net.alnv.reforgedapi.API.components.widgets.JavaBaseWidget;
import net.alnv.reforgedapi.API.render.Draw;
import net.alnv.reforgedapi.API.render.Render;
import net.alnv.reforgedapi.API.utils.ResLoader;
import net.alnv.reforgedapi.API.utils.WidgetAnimator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

import static net.alnv.javareforged.Javareforged.MODID;

public class HomeLayout extends UILayout {

    private static VideoRenderer videoRenderer;
    private float targetAlpha = 1.0f;

    @Override
    protected void initLayout() {
        if (videoRenderer == null) videoRenderer = new VideoRenderer("videos/backgrounds/farm.mp4");

        // --- WIDGETS ---
        int containerH = 250 / 2;
        int containerY = (this.height - containerH) / 2;
        ContainerWidget container = new ContainerWidget.Builder(0, containerY, this.width, containerH).build();

        int btnSize = 210 / 2;
        int gap = 42;
        int cX = this.width / 2;
        int cY = containerH / 2;

        int bW = 36 / 2;
        int bH = 36 / 2;
        int bP = 6 / 2; // Padding estándar (3px)
        int bX = this.width - bW - bP;
        int bY = this.height - bH - bP;

        ResLoader iconSingle = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/icons/singleplayer.png");
        ResLoader iconMulti = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/icons/multiplayer.png");
        ResLoader iconRealms = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/icons/realms.png");
        ResLoader iconSingle_blur = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/icons/singleplayer_blur.png");
        ResLoader iconMulti_blur = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/icons/multiplayer_blur.png");
        ResLoader iconRealms_blur = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/icons/realms_blur.png");
        ResLoader iconConfig = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/icons/config.png");
        ResLoader iconExit = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/icons/exit.png");

        Button playSingle = new Button.Builder(0, 0, btnSize, btnSize)
                .onPress(b -> {
                    Button_Renders.startSelection(b);
                    this.startExit(() -> {
                        Button_Renders.resetSelection();
                        System.out.println("HomeLayout: requesting WorldListOverlay");
                        screen.showOverlay(new WorldListOverlay()).fade(250).start();
                    });
                })
                .withRenderer((gui, widget, mouseX, mouseY, partialTick) ->
                        Button_Renders.CardBaseButton(gui, (JavaBaseWidget) widget, iconSingle, Component.literal("Un Jugador"), iconSingle_blur, 20, 150))
                .withSound(Button_Sounds.STANDARD)
                .build();

        Button multiPlayer = new Button.Builder(0, 0, btnSize, btnSize)
                .onPress(b -> {
                    Button_Renders.startSelection(b);
                    this.startExit(() -> {
                        Button_Renders.resetSelection();
                        Minecraft.getInstance().setScreen(new JoinMultiplayerScreen(screen));
                    });
                })
                .withRenderer((gui, widget, mouseX, mouseY, partialTick) -> Button_Renders.CardBaseButton(gui, (JavaBaseWidget) widget, iconMulti, Component.literal("Multijugador"), iconMulti_blur, 20, 150))
                .withSound(Button_Sounds.STANDARD)
                .build();

        Button leftBtn = new Button.Builder(0, 0, btnSize, btnSize)
                .onPress(b -> {
                    Button_Renders.startSelection(b);
                    this.startExit(() -> {
                        Button_Renders.resetSelection();
                        screen.transitionTo(new RealmsMainLayout())
                                .overlay(new ThreadOverlay())
                                .waitFor(RealmsMainLayout::simulateConnection)
                                .fade(100)
                                .start();
                    });
                })
                .withRenderer((gui, widget, mouseX, mouseY, partialTick) -> Button_Renders.CardBaseButton(gui, (JavaBaseWidget) widget, iconRealms, Component.literal("Realms"), iconRealms_blur, 20, 150))
                .withSound(Button_Sounds.STANDARD)
                .build();

        Button configBtn = new Button.Builder(bX, bY, bW, bH)
                .onPress(b -> {
                    Button_Renders.startSelection(b);
                    this.startExit(() -> {
                        Button_Renders.resetSelection();
                        screen.showOverlay(new ConfigurationOverlay()).fade(250).start();
                    });
                })
                .withRenderer((gui, widget, mx, my, pt) ->
                        Button_Renders.MiniSquareButton(gui, (JavaBaseWidget) widget, iconConfig))
                .withSound(Button_Sounds.STANDARD)
                .build();

        Button exitBtn = new Button.Builder(bX - bW - bP, bY, bW, bH)
                .onPress(b ->Minecraft.getInstance().stop())
                .withRenderer((gui, widget, mx, my, pt) -> Button_Renders.MiniSquareButton(gui, (JavaBaseWidget) widget, iconExit))
                .withSound(Button_Sounds.STANDARD)
                .build();

        // --- BOTÓN DE PERFIL (Arriba Derecha) ---
        String playerName = Minecraft.getInstance().getUser().getName();
        // Ajuste de tamaño: Texto + 10px de margen total (5 a cada lado)
        int profileW = Minecraft.getInstance().font.width(playerName) + 6;
        int profileH = 16;
        // Posición: Anclado arriba a la derecha con el mismo padding (bP)
        int profileX = this.width - profileW - bP;
        int profileY = bP;

        Button profileBtn = new Button.Builder(profileX, profileY, profileW, profileH)
                .onPress(b -> {
                    // Acción desactivada por ahora
                })
                // Sin sonido si no hace nada
                .withRenderer((gui, widget, mx, my, pt) -> {
                    int x = widget.getX();
                    int y = widget.getY();
                    int w = widget.getWidth();
                    int h = widget.getHeight();

                    gui.fill(x, y, x + w, y + h, 0x4D000000);
                    
                    // Texto Blanco sin sombra
                    Draw.text(Component.literal(playerName), x + w / 2, y + (h / 2) - 4)
                            .align(Render.TextAlign.CENTER)
                            .color(0xFFFFFFFF)
                            .shadow(false)
                            .draw(gui);
                })
                .build();

        container.addChild(playSingle, cX - (btnSize / 2), cY - (btnSize / 2));
        container.addChild(multiPlayer, cX + (btnSize / 2) + gap, cY - (btnSize / 2));
        container.addChild(leftBtn, cX - (btnSize / 2) - gap - btnSize, cY - (btnSize / 2));

        this.addWidget(container);
        this.addWidget(configBtn);
        this.addWidget(exitBtn);
        this.addWidget(profileBtn);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        if (videoRenderer != null) {
            videoRenderer.render(gui, this.width, this.height);
        } else {
            Render.Fill(gui, 0, 0, this.width, this.height, 0xFF000000);
        }

        float alpha = WidgetAnimator.animate(this, this.targetAlpha, 250);
        
        if (alpha <= 0.01f) return;
        
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);

        RenderLogo(gui, alpha);

        int finalMouseX = Button_Renders.isTransitioning() ? -1 : mouseX;
        int finalMouseY = Button_Renders.isTransitioning() ? -1 : mouseY;
        for (AbstractWidget widget : widgets) {
            widget.render(gui, finalMouseX, finalMouseY, partialTick);
        }

        gui.flush();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    @Override
    protected void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (Button_Renders.isTransitioning()) return false;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onOpen() {
        WidgetAnimator.animate(this, 0.0f, 0);
        this.targetAlpha = 1.0f;
    }

    @Override
    public void startExit(Runnable onFinished) {
        this.targetAlpha = 0.0f;
        new Thread(() -> {
            try { Thread.sleep(500); } catch (InterruptedException ignored) {}
            Minecraft.getInstance().execute(onFinished);
        }).start();
    }

    private static ResLoader minecraft = ResLoader.NameSpaceAndPatch(MODID, "textures/titles/minecraft.png");
    private static ResLoader ed_reforged = ResLoader.NameSpaceAndPatch(MODID, "textures/titles/edition_reforged.png");

    public void RenderLogo(GuiGraphics gui, float alpha) {
        int w = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        Draw.image(minecraft, (w / 2) - (277 / 4f), 19 / 2f, 277 / 2f, 69 / 2f).alpha(alpha).draw(gui);
        Draw.image(ed_reforged, (w / 2) - (277 / 4f), 58 / 2f, 277 / 2f, 16 / 2f).alpha(alpha).draw(gui);
    }
}