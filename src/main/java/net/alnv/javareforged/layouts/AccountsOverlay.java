package net.alnv.javareforged.layouts;

import net.alnv.javareforged.auth.Account;
import net.alnv.javareforged.auth.AccountStorage;
import net.alnv.javareforged.auth.MicrosoftAuthenticator;
import net.alnv.javareforged.client.components.RenderLayers.Button_Renders;
import net.alnv.javareforged.client.components.SoundLayers.Button_Sounds;
import net.alnv.javareforged.mixin.MinecraftAccessor;
import net.alnv.javareforged.ui.TransitionType;
import net.alnv.javareforged.ui.UILayout;
import net.alnv.javareforged.ui.UIOverlay;
import net.alnv.javareforged.API.components.widgets.Button;
import net.alnv.javareforged.API.components.widgets.ContainerWidget;
import net.alnv.javareforged.API.components.widgets.JavaBaseWidget;
import net.alnv.javareforged.API.components.widgets.ScrollablePanel;
import net.alnv.javareforged.API.render.Draw;
import net.alnv.javareforged.API.render.Render;
import net.alnv.javareforged.API.utils.EffectManager;
import net.alnv.javareforged.API.utils.PostEffectBuilder.PostEffectBuilder;
import net.alnv.javareforged.API.utils.ResLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Random;

import static net.alnv.javareforged.Javareforged.MODID;
import static net.alnv.javareforged.client.components.SamplesLayers.Button_Layer.MI_FUENTE_TEN;

public class AccountsOverlay extends UIOverlay {

    private ScrollablePanel listPanel;
    private List<Account> accounts;

    private static final EffectManager blurEffect = new EffectManager("accounts_blur");
    private static final ResLoader BASE_TEXTURE = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/base.png");

    private static final int FRAME_WIDTH = 354 / 2;
    private static final int FRAME_HEIGHT = 428 / 2;
    private static final int LIST_WIDTH = 290 / 2;
    private static final int LIST_HEIGHT = 298 / 2;
    private static final int BTN_HEIGHT = 49 / 2;

    private boolean isLoggingIn = false;
    private boolean hasError = false;
    private String loginStatus = "";

    // 🎬 CONSTRUCTOR
    public AccountsOverlay(@Nullable UILayout parentLayout) {
        super(parentLayout);
        this.transitionType = TransitionType.FADE; // Animación global que controla el RenderAnimator
        this.animationDuration = 300;
    }

    @Override
    protected void initLayout() {
        this.widgets.clear();

        if (!blurEffect.isActive()) {
            blurEffect.loadEffects(PostEffectBuilder.create().addBlur(10.0F).build());
        }
        blurEffect.resize(width, height);

        int startX = (this.width - FRAME_WIDTH) / 2;
        int startY = (this.height - FRAME_HEIGHT) / 2;

        ContainerWidget frame = new ContainerWidget.Builder(startX, startY, FRAME_WIDTH, FRAME_HEIGHT).build();

        int listX = (FRAME_WIDTH - LIST_WIDTH) / 2;
        int listY = 40;

        this.listPanel = new ScrollablePanel.Builder(listX, listY, LIST_WIDTH, LIST_HEIGHT)
                .withOrientation(ScrollablePanel.Orientation.VERTICAL)
                .withSpacing(0)
                .withPadding(0)
                .build();

        refreshAccountList();

        frame.addChild(this.listPanel, listX, listY);
        this.addWidget(frame);
    }

    private void refreshAccountList() {
        this.listPanel.clearWidgets();
        this.accounts = AccountStorage.loadAccounts();

        for (Account account : accounts) {
            this.listPanel.addChild(createAccountButton(account));
        }

        this.listPanel.addChild(createAddMsButton());
        this.listPanel.addChild(createAddLocalButton());
    }

    private Button createAccountButton(Account account) {
        return new Button.Builder(0, 0, LIST_WIDTH, BTN_HEIGHT)
                .withSound(Button_Sounds.STANDARD)
                .withRenderer((gui, widget, mx, my, pt) ->
                        Button_Renders.RenderAccountButton(gui, (JavaBaseWidget) widget, account.getUsername(), account.getType() == Account.Type.OFFLINE, null))
                .onPress(btn -> {
                    net.minecraft.client.User.Type mcType = account.getType() == Account.Type.MICROSOFT
                            ? net.minecraft.client.User.Type.MSA
                            : net.minecraft.client.User.Type.LEGACY;

                    String token = account.getAccessToken() != null ? account.getAccessToken() : "0";

                    net.minecraft.client.User newMcUser = new net.minecraft.client.User(
                            account.getUsername(),
                            account.getUuid(),
                            token,
                            java.util.Optional.empty(),
                            java.util.Optional.empty(),
                            mcType
                    );

                    ((MinecraftAccessor) Minecraft.getInstance()).javareforged$setUser(newMcUser);

                    // Salida delegada a UILayout
                    this.startExit(this::returnToParent);
                })
                .build();
    }

    private Button createAddMsButton() {
        return new Button.Builder(0, 0, LIST_WIDTH, BTN_HEIGHT)
                .withSound(Button_Sounds.STANDARD)
                .withRenderer((gui, widget, mx, my, pt) ->
                        Button_Renders.RenderAddAccountButton(gui, (JavaBaseWidget) widget, "Agregar cuenta de Microsoft", true))
                .onPress(btn -> {
                    if (isLoggingIn) return;
                    isLoggingIn = true;
                    hasError = false;
                    loginStatus = "Abriendo navegador...";

                    MicrosoftAuthenticator.loginWithBrowser().thenAccept(account -> {
                        Minecraft.getInstance().execute(() -> {
                            this.accounts.add(account);
                            AccountStorage.saveAccounts(this.accounts);
                            isLoggingIn = false;
                            refreshAccountList();
                        });
                    }).exceptionally(e -> {
                        Minecraft.getInstance().execute(() -> {
                            hasError = true;
                            loginStatus = "Error: " + e.getMessage();
                        });
                        return null;
                    });
                })
                .build();
    }

    private Button createAddLocalButton() {
        return new Button.Builder(0, 0, LIST_WIDTH, BTN_HEIGHT)
                .withSound(Button_Sounds.STANDARD)
                .withRenderer((gui, widget, mx, my, pt) ->
                        Button_Renders.RenderAddAccountButton(gui, (JavaBaseWidget) widget, "Agregar usuario local", false))
                .onPress(btn -> {
                    Account newAccount = new Account("Player_" + new Random().nextInt(1000));
                    this.accounts.add(newAccount);
                    AccountStorage.saveAccounts(this.accounts);
                    refreshAccountList();
                })
                .build();
    }

    private Component safeLiteral(String text) {
        return Component.literal(text != null ? text : "");
    }

    // 🎬 FONDO Y COMPONENTES VISUALES BASE
    @Override
    protected void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // Solo procesamos el blur si es visible
        if (this.transitionProgress > 0.05f) {
            blurEffect.resize(width, height);
            blurEffect.process(gui, partialTick);

            int alpha = (int)(this.transitionProgress * 180);
            gui.fill(0, 0, width, height, (alpha << 24) | 0x000000);
        }

        int startX = (this.width - FRAME_WIDTH) / 2;
        int startY = (this.height - FRAME_HEIGHT) / 2;

        Draw.image(BASE_TEXTURE, startX, startY, FRAME_WIDTH, FRAME_HEIGHT)
                .nineSlice(2)
                .atlasSize(5, 5)
                .draw(gui);

        Draw.text(safeLiteral("CUENTAS DE MINECRAFT"), width / 2, startY + 10)
                .align(Render.TextAlign.CENTER)
                .font(MI_FUENTE_TEN)
                .scale(2.5f)
                .shadow(false)
                .color(0xFFFFFFFF)
                .draw(gui);
    }

    // 🎬 SUPERPOSICIÓN DEL LOGIN SOBRE LOS WIDGETS
    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        // 1. UILayout dibuja el fondo (renderBackground) y los widgets (listPanel) con el efecto visual aplicado
        super.render(gui, mouseX, mouseY, partialTick);

        // 2. Dibujamos la ventana emergente si estamos iniciando sesión
        if (isLoggingIn) {
            int startX = (this.width - FRAME_WIDTH) / 2;
            int startY = (this.height - FRAME_HEIGHT) / 2;

            gui.fill(startX, startY, startX + FRAME_WIDTH, startY + FRAME_HEIGHT, 0xEE000000);

            if (hasError) {
                Draw.text(safeLiteral("¡Error!"), width / 2, height / 2 - 20)
                        .align(Render.TextAlign.CENTER).scale(1.5f).color(0xFFFF5555).draw(gui);

                Draw.text(safeLiteral(loginStatus), width / 2, height / 2 + 10)
                        .align(Render.TextAlign.CENTER).color(0xFFFFFFFF).draw(gui);

                Draw.text(safeLiteral("[Cerrar]"), width / 2, height / 2 + 50)
                        .align(Render.TextAlign.CENTER).color(0xFFFFFFFF).draw(gui);
            } else {
                String status = loginStatus != null ? loginStatus : "Cargando...";
                Draw.text(safeLiteral(status), width / 2, height / 2)
                        .align(Render.TextAlign.CENTER).color(0xFFFFFFFF).draw(gui);

                Draw.text(safeLiteral("[Cancelar]"), width / 2, height / 2 + 70)
                        .align(Render.TextAlign.CENTER).color(0xFFFF5555).draw(gui);
            }
        }
    }

    // 🎬 MANEJO DE EVENTOS
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isAnimating()) return false;

        if (isLoggingIn) {
            int cy = height / 2;
            if (hasError && mouseY > cy + 40 && mouseY < cy + 60) {
                isLoggingIn = false;
                hasError = false;
            } else if (!hasError && mouseY > cy + 60 && mouseY < cy + 80) {
                isLoggingIn = false;
            }
            return true; // Bloquea clics hacia los widgets subyacentes
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (isAnimating()) return false;

        if (isLoggingIn) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                isLoggingIn = false;
                hasError = false;
                return true;
            }
            return false; // Bloquea otras teclas mientras está el diálogo
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.startExit(this::returnToParent);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
