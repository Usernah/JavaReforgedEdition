package net.alnv.javareforged.screens;

import com.mojang.blaze3d.systems.RenderSystem;
import net.alnv.javareforged.utils.VideoRenderer;
import net.alnv.reforgedapi.API.components.widgets.*;
import net.alnv.reforgedapi.API.render.Draw;
import net.alnv.reforgedapi.API.render.Render;
import net.alnv.reforgedapi.API.utils.PostEffectBuilder.PostEffectBuilder;
import net.alnv.reforgedapi.API.utils.ResLoader;
import net.alnv.javareforged.components.WidgetStyleRenderer;
import net.alnv.javareforged.components.WidgetsLayersSamples;
import net.alnv.reforgedapi.API.utils.EffectManager;
//import net.alnv.minigames.game.GameState;
import net.alnv.reforgedapi.API.utils.AsyncUtils;
import net.alnv.javareforged.components.WidgetsLayersSamples.BackgroundColor;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static net.alnv.javareforged.Javareforged.MODID;
import static net.alnv.javareforged.components.WidgetsLayersSamples.BTN_BACKGROUND;

public class ctm_TitleScreen extends BaseScreen {

    public ctm_TitleScreen() {
        super(Component.literal("TitleScreen"));
    }
    /*

    private float lastWidth = 0;
    private float lastHeight = 0;

    private int w, h, darkText, lightText;
    private int TextContainerW, TextContainerH, TextContainerX, TextContainerY;
    private int sepH, sepW;
    private int bigBtnH, carBtnW, carBtnH, AchivH, SquadBtnH, SquadBtnW;
    private int squadIconX, squadIconY, squadIconW, squadIconH;
    public int cardX, cardY, cardW, cardH;

    private LoadBar animatedLoadBar;

    // Singleton para mantener el video vivo
    private static VideoRenderer videoRenderer;

    // --- GESTORES DE EFECTOS POR CAPA ---
    // Los hacemos STATIC para que sobrevivan al cambio de pantalla
    private static final EffectManager backgroundEffects = new EffectManager("background");
    private static final EffectManager widgetEffects = new EffectManager("widgets");
    // Nuevo efecto aislado para el botón (isolated = true)
    private static final EffectManager playButtonEffect = new EffectManager("play_btn_glow", true);


    @Override
    protected void init() {
        super.init();
        this.rebuildWidgets();

        // 2. SOLO inicializar si no existe.
        // Esto evita que el video se reinicie al volver de Opciones.
        if (videoRenderer == null) {
            File videoFile = extractVideoResource("videos/backgrounds/farm.mp4");
            if (videoFile != null) {
                videoRenderer = new VideoRenderer(videoFile);
            }
        }

        // 1. Configurar efectos del FONDO (Video)
        // Ejemplo: Un poco de desenfoque y aberración cromática para dar ambiente
        // SOLO cargamos si no están activos (evita recargar y parpadeos)
        if (!backgroundEffects.isActive()) {
            backgroundEffects.loadEffects(
                PostEffectBuilder.create()
                        .addBlur(5.0F) // Desenfoque suave
                        .build()
            );
        }
        // Aseguramos que el tamaño sea correcto por si la ventana cambió de tamaño mientras no estábamos
        // IMPORTANTE: Usar dimensiones FÍSICAS (getWindow) para evitar el efecto "Gigante/Zoom"
        backgroundEffects.resize(Minecraft.getInstance().getWindow().getWidth(), Minecraft.getInstance().getWindow().getHeight());

        // 3. Configurar efecto aislado para el botón JUGAR
        if (!playButtonEffect.isActive()) {
            playButtonEffect.loadEffects(
                PostEffectBuilder.create()
                    .addBloom(0.6f, 1.5f) // Umbral bajo, Intensidad alta para que brille mucho
                    .build()
            );
        }
        playButtonEffect.resize(Minecraft.getInstance().getWindow().getWidth(), Minecraft.getInstance().getWindow().getHeight());

        // 2. Configurar efectos de los WIDGETS (Botones)
        // Ejemplo: Un Bloom intenso para que brillen

    }

    private File extractVideoResource(String resourcePath) {
        try {
            ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(MODID, resourcePath);
            Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(loc);

            if (resource.isPresent()) {
                File tempDir = new File(Minecraft.getInstance().gameDirectory, "temp_videos");
                if (!tempDir.exists()) tempDir.mkdirs();

                File videoFile = new File(tempDir, "background.mp4");

                // Solo extraer si no existe o si queremos forzar actualización (opcional)
                if (!videoFile.exists()) {
                    try (InputStream in = resource.get().open();
                         FileOutputStream out = new FileOutputStream(videoFile)) {
                        byte[] buffer = new byte[1024];
                        int read;
                        while ((read = in.read(buffer)) != -1) {
                            out.write(buffer, 0, read);
                        }
                    }
                }
                return videoFile;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        super.resize(minecraft, width, height);
        
        // Usamos dimensiones FÍSICAS para mantener la resolución 1:1 y evitar desajustes en los shaders
        int physW = minecraft.getWindow().getWidth();
        int physH = minecraft.getWindow().getHeight();
        
        backgroundEffects.resize(physW, physH);
        widgetEffects.resize(physW, physH);
        playButtonEffect.resize(physW, physH);
    }

    @Override
    public void removed() {
        super.removed();
        // Limpiar efectos al salir de la pantalla
        // YA NO cerramos los efectos aquí. Se mantienen vivos en memoria (static).
        // Esto soluciona que se "pierdan" al volver de otra pantalla.
        // playButtonEffect tampoco se cierra aquí.
        // NO cerramos globalVideoRenderer
    }

    private void calculateLayout() {
        this.w = this.width / 2;
        this.h = this.height / 2;
        this.darkText = 0xFF212124;
        this.lightText = 0xFFbbbcc1;
        this.TextContainerW = 200 / 2;
        this.TextContainerH = 22 / 2;
        this.TextContainerX = this.w - (329 / 2);
        this.TextContainerY = this.h - (89 / 2);
        this.sepH = 6 / 2;
        this.sepW = 18 / 2;
        this.bigBtnH = 112 / 2;
        this.carBtnW = 191 / 2;
        this.carBtnH = 259 / 2;
        this.AchivH = 54 / 2;
        this.SquadBtnW = (82 + 24) / 2;
        this.SquadBtnH = (82 + 44) / 2;
        this.squadIconX = 4 / 2;
        this.squadIconY = 20 / 2;
        this.squadIconW = 96 / 2;
        this.squadIconH = 96 / 2;

        this.cardX = this.w - (402 / 2) ;
        this.cardY = this.h - (70 / 2);
        this.cardW = 150 / 2;
        this.cardH = 190 / 2;
    }

    protected void rebuildWidgets() {
        this.clearWidgets();
        this.calculateLayout();

        this.addRenderableWidget(
            new Button.Builder(this.cardX, this.cardY, this.cardW, this.cardH)
                .onPress((b) -> {
                    b.setPressed(!b.isPressed());
                    GameState.isEditorMode = true;
                    AsyncUtils.runAfterDelay(() -> {
                        b.setPressed(false);
                        Minecraft.getInstance().setScreen(new SelectWorldScreen(this));
                    }, 150, TimeUnit.MILLISECONDS);
                })
                .withRenderer((gui, button) -> {
                    // Envolvemos el renderizado del botón en nuestro efecto aislado
                    playButtonEffect.renderIsolated(gui, () -> {
                        WidgetStyleRenderer.HoverColorButton(gui, button, BackgroundColor.DarkGray, BackgroundColor.Green);
                        WidgetStyleRenderer.TextCustomButton(gui, button, Component.literal("JUGAR"), button.getWidth() / 2, 100, this.lightText, 1.0f, true, Render.TextAlign.CENTER);
                    });
                })
                .build()
        );

        String longText = "Este es un texto de prueba muy largo para nuestro nuevo componente TextLabel...";
        this.addRenderableWidget(
            new TextLabel.Builder(this.cardX + this.cardW + 10, this.cardY, 150, 100)
                .withText(Component.literal(longText))
                .withPadding(5).withTextColor(0xFFDDDDDD).withShadow(true).enableScroll(true)
                .withBackground((gui, label) -> new WidgetsLayersSamples(gui, label).renderBackground(BackgroundColor.DarkGray))
                .build()
        );

        Slider<Integer> testSlider = new Slider<>(this.cardX + this.cardW + 10, this.cardY + 110, 150, 20, 0, 100, 1);
        final int handleWidth = 12;
        final int barHeight = 4;
        testSlider.setBarRenderer((gui, slider) -> {
            int barY = (slider.getY() + slider.getHeight() / 2) - (barHeight / 2);
            int barX = slider.getX() + (handleWidth / 2);
            int barWidth = slider.getWidth() - handleWidth;
            Render.Fill(gui, barX, barY, barWidth, barHeight, 0xFF333333);
        });
        testSlider.setFillRenderer((gui, slider) -> {
            int barY = (slider.getY() + slider.getHeight() / 2) - (barHeight / 2);
            int barX = slider.getX() + (handleWidth / 2);
            int fillWidth = (int) ((slider.getWidth() - handleWidth) * slider.getProgress());
            if (fillWidth > 0) Render.Fill(gui, barX, barY, fillWidth, barHeight, 0xFF53cd37);
        });
        testSlider.setHandleRenderer((gui, slider) -> {
            int handleHeight = 24;
            int handleX = slider.getX() + (int) ((slider.getWidth() - handleWidth) * slider.getProgress());
            int handleY = (slider.getY() + slider.getHeight() / 2) - (handleHeight / 2);
            Render.Fill(gui, handleX, handleY, handleWidth, handleHeight, 0xFFFFFFFF);
            Render.Fill(gui, handleX + 1, handleY + 1, handleWidth - 2, handleHeight - 2, 0xFFbbbcc1);
        });
        testSlider.setOnChange((newValue) -> System.out.println("Slider value: " + newValue));
        this.addRenderableWidget(testSlider);

        this.addRenderableWidget(
            new TextBox.Builder(this.cardX + this.cardW + 10, this.cardY + 140, 150, 20)
                .withPlaceholder(Component.literal("Escribe algo..."))
                .withBackground((gui, tbox) -> new WidgetsLayersSamples(gui, tbox).renderBackground(BackgroundColor.DarkGray))
                .build()
        );

        // --- PRUEBA DE SCROLLABLE PANEL CON CONTAINERS ---
        int panelW = 120;
        int panelH = 150;
        int panelX = (this.width / 4) * 3;
        int panelY = (this.height - panelH) / 2;

        Scrollbar scroller = new Scrollbar.Builder(Scrollbar.Orientation.VERTICAL)
                .withTrack(panelX + panelW - 6, panelY, panelH)
                .withTrackRenderer((gui, s) -> Render.Fill(gui, s.getTrackX(), s.getTrackY(), 6, s.getTrackLength(), 0xFF222222))
                .withHandleRenderer((gui, s) -> {
                    int handleH = (int) (s.getTrackLength() * s.handleLength);
                    int availableSpace = s.getTrackLength() - handleH;
                    int handleY = s.getTrackY() + (int) (availableSpace * s.handlePosition);
                    Render.Fill(gui, s.getTrackX(), handleY, 6, handleH, 0xFF888888);
                })
                .build();

        ScrollablePanel scrollPanel = new ScrollablePanel.Builder(panelX, panelY, panelW, panelH)
                .withOrientation(ScrollablePanel.Orientation.VERTICAL)
                .withSpacing(10)
                .withPadding(5)
                .withScrollbar(scroller)
                .withBackground((gui, p) -> Render.Fill(gui, p.getX(), p.getY(), p.getWidth(), p.getHeight(), 0x80000000))
                .build();

        ContainerWidget box1 = new ContainerWidget.Builder(0, 0, 100, 60)
                .withBackground((gui, c) -> Render.Fill(gui, c.getX(), c.getY(), c.getWidth(), c.getHeight(), 0xFF442222))
                .build();
        box1.addChild(new Button.Builder(0, 0, 80, 20).onPress(b -> System.out.println("Btn A")).withRenderer((gui, b) -> WidgetStyleRenderer.DefaultButton(gui, b, BackgroundColor.Red)).build(), 10, 10);
        box1.addChild(new Button.Builder(0, 0, 80, 20).onPress(b -> System.out.println("Btn B")).withRenderer((gui, b) -> WidgetStyleRenderer.DefaultButton(gui, b, BackgroundColor.Red)).build(), 10, 35);

        ContainerWidget box2 = new ContainerWidget.Builder(0, 0, 100, 80)
                .withBackground((gui, c) -> Render.Fill(gui, c.getX(), c.getY(), c.getWidth(), c.getHeight(), 0xFF222244))
                .build();
        Slider<Integer> innerSlider = new Slider<>(0, 0, 80, 20, 0, 50, 1);
        innerSlider.setBarRenderer((gui, s) -> Render.Fill(gui, s.getX(), s.getY() + 8, s.getWidth(), 4, 0xFF111111));
        innerSlider.setFillRenderer((gui, s) -> Render.Fill(gui, s.getX(), s.getY() + 8, (int)(s.getWidth() * s.getProgress()), 4, 0xFF3333FF));
        innerSlider.setHandleRenderer((gui, s) -> {
            int innerHandleWidth = 8;
            int innerHandleHeight = 16;
            int innerHandleX = s.getX() + (int) ((s.getWidth() - innerHandleWidth) * s.getProgress());
            int innerHandleY = (s.getY() + s.getHeight() / 2) - (innerHandleHeight / 2);
            Render.Fill(gui, innerHandleX, innerHandleY, innerHandleWidth, innerHandleHeight, 0xFFFFFFFF);
        });
        innerSlider.setOnChange(v -> System.out.println("Inner Slider: " + v));
        box2.addChild(innerSlider, 10, 10);
        box2.addChild(new Button.Builder(0, 0, 80, 20).onPress(b -> System.out.println("Btn C")).withRenderer((gui, b) -> WidgetStyleRenderer.DefaultButton(gui, b, BackgroundColor.Blue)).build(), 10, 40);

        ContainerWidget box3 = new ContainerWidget.Builder(0, 0, 100, 60)
                .withBackground((gui, c) -> Render.Fill(gui, c.getX(), c.getY(), c.getWidth(), c.getHeight(), 0xFF224422))
                .build();
        TextBox innerTextBox = new TextBox.Builder(0, 0, 80, 20)
                .withPlaceholder(Component.literal("Inner..."))
                .withBackground((gui, tb) -> Render.Fill(gui, tb.getX(), tb.getY(), tb.getWidth(), tb.getHeight(), 0xAA000000))
                .build();
        box3.addChild(innerTextBox, 10, 10);

        scrollPanel.addChild(box1);
        scrollPanel.addChild(box2);
        scrollPanel.addChild(box3);
        this.addRenderableWidget(scrollPanel);

        // --- PRUEBA DE LOADBAR (CON SCISSOR EXTERNO) ---
        this.animatedLoadBar = new LoadBar.Builder(this.cardX + this.cardW + 10, this.cardY + 170, 150, 10)
            .withOrientation(LoadBar.Orientation.HORIZONTAL)
            .addBackgroundRenderer((gui, bar) -> Render.Fill(gui, bar.getX(), bar.getY(), bar.getWidth(), bar.getHeight(), 0xFF111111))
            .addFillRenderer((gui, bar, progress) -> {
                int fillWidth = (int) (bar.getWidth() * progress);
                if (fillWidth <= 0) return;

                Render.Scissor(gui, bar.getX(), bar.getY(), fillWidth, bar.getHeight());
                // Dibujamos la barra completa, el Scissor la recorta
                Render.Fill(gui, bar.getX(), bar.getY(), bar.getWidth(), bar.getHeight(), 0xFF33AAFF);
                Render.ScissorClose(gui);
            })
            .build();
        this.addRenderableWidget(this.animatedLoadBar);
    }

    @Override
    public void drawUI(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {

        // 1. Renderizar Video de Fondo
        if (videoRenderer != null) {
            videoRenderer.render(guiGraphics, this.width, this.height);
        } else {
            Render.Fill(guiGraphics, 0, 0, this.width, this.height, 0xFF000000);
        }
        backgroundEffects.process(partialTick); // Aplica Blur y Chromatic al video

        // --- CAPA 2: WIDGETS (Botones + Efectos de Widgets) ---
        // Aquí dibujamos los widgets manualmente en lugar de llamar a super.drawUI
        // para poder aplicar efectos sobre ellos.

        // Dibujar todos los widgets
        for (Renderable renderable : this.renderables) {
            renderable.render(guiGraphics, mouseX, mouseY, partialTick);
        }

        // Aplicar efectos a lo que acabamos de dibujar (los botones)
        // Esto tomará el buffer actual (Fondo borroso + Botones nítidos) y le aplicará Bloom.
        // El resultado será: Fondo borroso + Botones con Bloom.
        widgetEffects.process(partialTick);

        // --- CAPA 3: ELEMENTOS NÍTIDOS (Logos, Tooltips, etc.) ---
        // Estos se dibujan AL FINAL y no reciben ningún efecto de post-proceso.

        if (this.animatedLoadBar != null) {
            double time = (double) Util.getMillis() / 2000.0;
            double progress = (Math.sin(time * Math.PI * 2.0) + 1.0) / 2.0;
            this.animatedLoadBar.setProgress(progress);
        }

        this.printGuiSize(guiGraphics);
        int back_w = 40;
        int back_h = 40;
        for (int x = 0; x < this.width; x += back_w) {
            Render.Atlas(guiGraphics, BTN_BACKGROUND, x, 0, back_w, back_w, 32, 32, 16, 16, 50, 50);
        }
        for (int x = 0; x < this.width; x += back_w) {
            Render.Atlas(guiGraphics, BTN_BACKGROUND, x, this.height - (back_h / 2), back_w, back_w, 32, 32, 16, 16, 50, 50);
        }
        int Fill_X = 0;
        int Fill_W = this.width;
        int Fill_H = 6 / 2;
        Render.Fill(guiGraphics, Fill_X, back_h - Fill_H, Fill_W, Fill_H, 0x80080808);
        Render.Fill(guiGraphics, Fill_X, this.height - (back_h / 2), Fill_W, Fill_H, 0x803d3d3d);
        RenderLogo(guiGraphics);
    }

    private void printGuiSize(GuiGraphics gui) {
        float w = gui.guiWidth();
        float h = gui.guiHeight();
        if (w != this.lastWidth || h != this.lastHeight) {
            System.out.println("--- GUI Size Changed ---");
            System.out.println("GUI Width: " + w);
            System.out.println("GUI Height: " + h);
            System.out.println("------------------------");
            this.lastWidth = w;
            this.lastHeight = h;
        }
    }

    private static ResLoader minecraft = ResLoader.NameSpaceAndPatch(MODID, "textures/titles/minecraft.png");
    private static ResLoader ed_reforged = ResLoader.NameSpaceAndPatch(MODID, "textures/titles/edition_reforged.png");
    public static void RenderLogo(GuiGraphics gui) {
        int w = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int h = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        int lX = 224 / 2;
        int lY = 11 / 2;
        int lW = 426 / 2;
        int lH = 112 / 2;
        int VX = 245 / 2;
        int VY = 75 / 2;
        int VW = 381 / 2;
        int VH = 22 / 2;
        Draw.texture(minecraft).at((w / 2) - (lW / 2), lY).size(lW, lH).render(gui);
        Draw.texture(ed_reforged).at((w / 2) - (VW / 2), VY).size(VW, VH).render(gui);
    }

     */
}