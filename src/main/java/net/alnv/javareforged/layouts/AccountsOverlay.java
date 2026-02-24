package net.alnv.javareforged.layouts;

import com.mojang.blaze3d.systems.RenderSystem;
import net.alnv.javareforged.auth.Account;
import net.alnv.javareforged.auth.AccountStorage;
import net.alnv.javareforged.auth.MicrosoftAuthenticator;
import net.alnv.javareforged.components.RenderLayers.Button_Renders;
import net.alnv.javareforged.components.SoundLayers.Button_Sounds;
import net.alnv.javareforged.ui.TransitionType;
import net.alnv.javareforged.ui.UIOverlay;
import net.alnv.reforgedapi.API.components.widgets.Button;
import net.alnv.reforgedapi.API.components.widgets.ContainerWidget;
import net.alnv.reforgedapi.API.components.widgets.JavaBaseWidget;
import net.alnv.reforgedapi.API.components.widgets.ScrollablePanel;
import net.alnv.reforgedapi.API.render.Draw;
import net.alnv.reforgedapi.API.render.Render;
import net.alnv.reforgedapi.API.utils.EffectManager;
import net.alnv.reforgedapi.API.utils.PostEffectBuilder.PostEffectBuilder;
import net.alnv.reforgedapi.API.utils.ResLoader;
import net.alnv.reforgedapi.API.utils.WidgetAnimator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Random;

import static net.alnv.javareforged.Javareforged.MODID;
import static net.alnv.javareforged.components.SamplesLayers.Button_Layer.MI_FUENTE_TEN;

public class AccountsOverlay extends UIOverlay {

    private static final EffectManager blurEffect = new EffectManager("accounts_blur");
    private float targetProgress = 1.0f;
    
    private static final ResLoader BASE_TEXTURE = ResLoader.NameSpaceAndPatch(MODID, "textures/buttons/base.png");

    private static final int FRAME_WIDTH = 354 / 2;
    private static final int FRAME_HEIGHT = 428 / 2;
    private static final int LIST_WIDTH = 290 / 2;
    private static final int LIST_HEIGHT = 298 / 2;
    private static final int BTN_HEIGHT = 49 / 2;
    
    private boolean isLoggingIn = false;
    private boolean hasError = false;
    private String loginStatus = ""; 

    @Override
    protected void initLayout() {
        if (!blurEffect.isActive()) {
            blurEffect.loadEffects(PostEffectBuilder.create().addBlur(10.0F).build());
        }
        blurEffect.resize(width, height);

        int startX = (this.width - FRAME_WIDTH) / 2;
        int startY = (this.height - FRAME_HEIGHT) / 2;

        ContainerWidget frame = new ContainerWidget.Builder(startX, startY, FRAME_WIDTH, FRAME_HEIGHT).build();
        
        int listX = (FRAME_WIDTH - LIST_WIDTH) / 2;
        int listY = 40; 
        
        ScrollablePanel listPanel = new ScrollablePanel.Builder(listX, listY, LIST_WIDTH, LIST_HEIGHT)
                .withOrientation(ScrollablePanel.Orientation.VERTICAL)
                .withSpacing(0) 
                .withPadding(0)
                .build();
        
        List<Account> accounts = AccountStorage.loadAccounts();
        
        for (Account account : accounts) {
            Button accBtn = new Button.Builder(0, 0, LIST_WIDTH, BTN_HEIGHT)
                    .withSound(Button_Sounds.STANDARD)
                    .withRenderer((gui, widget, mx, my, pt) -> 
                        Button_Renders.RenderAccountButton(gui, (JavaBaseWidget) widget, account.getUsername(), account.getType() == Account.Type.OFFLINE, null))
                    .onPress(btn -> {
                        System.out.println("Seleccionada: " + account.getUsername());
                    })
                    .build();
            
            listPanel.addChild(accBtn);
        }
        
        Button addMsBtn = new Button.Builder(0, 0, LIST_WIDTH, BTN_HEIGHT)
                .withSound(Button_Sounds.STANDARD)
                .withRenderer((gui, widget, mx, my, pt) -> 
                    Button_Renders.RenderAddAccountButton(gui, (JavaBaseWidget) widget, "Agregar cuenta de Microsoft", true))
                .onPress(btn -> {
                    if (isLoggingIn) return;
                    isLoggingIn = true;
                    hasError = false;
                    loginStatus = "Iniciando sesión en el navegador...";
                    
                    // Usar el nuevo método de servidor local
                    MicrosoftAuthenticator.loginWithBrowser().thenAccept(account -> {
                        Minecraft.getInstance().execute(() -> {
                            accounts.add(account);
                            AccountStorage.saveAccounts(accounts);
                            isLoggingIn = false;
                            this.initLayout();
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
        
        listPanel.addChild(addMsBtn);
        
        Button addLocalBtn = new Button.Builder(0, 0, LIST_WIDTH, BTN_HEIGHT)
                .withSound(Button_Sounds.STANDARD)
                .withRenderer((gui, widget, mx, my, pt) -> 
                    Button_Renders.RenderAddAccountButton(gui, (JavaBaseWidget) widget, "Agregar usuario local", false))
                .onPress(btn -> {
                    String randomName = "Player_" + new Random().nextInt(1000);
                    Account newAccount = new Account(randomName);
                    accounts.add(newAccount);
                    AccountStorage.saveAccounts(accounts);
                    this.initLayout();
                })
                .build();
        
        listPanel.addChild(addLocalBtn);

        frame.addChild(listPanel, listX, listY);
        this.addWidget(frame);
    }

    @Override
    public void onOpen() {
        WidgetAnimator.animate(this, 0.0f, 0);
        this.targetProgress = 1.0f;
    }

    @Override
    public void startExit(Runnable onFinished) {
        this.targetProgress = 2.0f;
        new Thread(() -> {
            try { Thread.sleep(animationDuration); } catch (InterruptedException ignored) {}
            Minecraft.getInstance().execute(onFinished);
        }).start();
    }

    private Component safeLiteral(String text) {
        return Component.literal(text != null ? text : "");
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        float progress = WidgetAnimator.animate(this, this.targetProgress, animationDuration);
        
        float alphaFactor = (progress <= 1.0f) ? progress : (2.0f - progress);
        alphaFactor = Mth.clamp(alphaFactor, 0.0f, 1.0f);

        if (alphaFactor > 0.01f) {
            blurEffect.resize(width, height);
            blurEffect.process(partialTick);
            int alpha = (int)(alphaFactor * 180);
            gui.fill(0, 0, width, height, (alpha << 24) | 0x000000);
        }

        float scale = 0.8f + (0.2f * alphaFactor);
        
        gui.pose().pushPose();
        gui.pose().translate(width / 2.0f, height / 2.0f, 0);
        gui.pose().scale(scale, scale, 1.0f);
        gui.pose().translate(-width / 2.0f, -height / 2.0f, 0);
        
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alphaFactor);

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

        for (var widget : widgets) {
            widget.render(gui, mouseX, mouseY, partialTick);
        }
        
        if (isLoggingIn) {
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
        
        gui.flush();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        gui.pose().popPose();
    }
    
    @Override
    protected void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isLoggingIn) {
            int cy = height / 2;

            if (hasError) {
                if (mouseY > cy + 40 && mouseY < cy + 60) {
                    isLoggingIn = false;
                    hasError = false;
                }
                return true;
            }
            
            if (mouseY > cy + 60 && mouseY < cy + 80) {
                isLoggingIn = false;
                MicrosoftAuthenticator.stopServer(); // Detener servidor
                return true;
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (isLoggingIn) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                isLoggingIn = false;
                hasError = false;
                MicrosoftAuthenticator.stopServer();
                return true;
            }
            return false;
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.startExit(() -> {
                screen.closeOverlay();
                screen.switchLayout(new HomeLayout(), TransitionType.NONE, 0);
            });
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}