package net.alnv.javareforged.splitscreen;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = "javareforged", value = Dist.CLIENT)
public class SdlInputProcessor {

    private static final float MOUSE_SENSITIVITY_X = 12.0f;
    private static final float MOUSE_SENSITIVITY_Y = 12.0f;
    private static final float DEADZONE = 0.2f;
    private static final float CURSOR_SPEED = 15.0f;
    private static final float TRIGGER_THRESHOLD = 0.2f;

    // Estados de botones
    private static boolean wasInventoryPressed = false;
    private static boolean wasBackPressed = false;
    private static boolean wasL1Pressed = false;
    private static boolean wasR1Pressed = false;
    private static boolean wasL3Pressed = false;
    private static boolean wasR3Pressed = false;
    private static boolean wasSelectPressed = false;
    private static boolean wasAltPressed = false;
    private static boolean wasR2Pressed = false;
    private static boolean wasL2Pressed = false;

    private static boolean isSneakingToggled = false;

    // Coordenadas del cursor VIRTUAL. Públicas para que MouseDrawer pueda leerlas.
    public static double virtualCursorX = 0;
    public static double virtualCursorY = 0;
    private static Screen lastScreen = null;

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!SdlGamepad.isConnected() || Minecraft.getInstance().screen != null) return;
        
        float leftStickX = SdlGamepad.axis01(SdlGamepad.AXIS_LEFTX, DEADZONE);
        float leftStickY = SdlGamepad.axis01(SdlGamepad.AXIS_LEFTY, DEADZONE);

        if (Math.abs(leftStickX) > 0 || Math.abs(leftStickY) > 0) {
            event.getInput().forwardImpulse = -leftStickY;
            event.getInput().leftImpulse = -leftStickX;
        }
        
        if (SdlGamepad.button(SdlGamepad.BUTTON_A)) event.getInput().jumping = true;
        if (isSneakingToggled) event.getInput().shiftKeyDown = true;
    }

    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        SdlGamepad.update();
        if (!SdlGamepad.isConnected()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        if (mc.screen != null) {
            // Si estamos en un menú, ocultamos el cursor real y movemos el virtual
            MouseHider.setHidden(true);
            handleVirtualCursorMovement(mc);
        } else {
            // Si no estamos en un menú, nos aseguramos de que el cursor real sea visible
            MouseHider.setHidden(false);
            if (!mc.isPaused()) {
                handleCameraMovement(mc.player);
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        SdlGamepad.initIfNeeded();
        if (!SdlGamepad.isConnected()) {
            if(Minecraft.getInstance().level != null && Minecraft.getInstance().level.getGameTime() % 100 == 0) SdlGamepad.tryReconnect();
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        if (mc.screen != null) {
            handleMenuActions(mc, mc.screen);
        } else {
            handleGameActions(mc, mc.player);
        }
    }

    private static void handleCameraMovement(LocalPlayer player) {
        float rightStickX = SdlGamepad.axis01(SdlGamepad.AXIS_RIGHTX, DEADZONE);
        float rightStickY = SdlGamepad.axis01(SdlGamepad.AXIS_RIGHTY, DEADZONE);

        rightStickX = applyResponseCurve(rightStickX);
        rightStickY = applyResponseCurve(rightStickY);

        float deltaX = rightStickY * MOUSE_SENSITIVITY_Y;
        float deltaY = rightStickX * MOUSE_SENSITIVITY_X;
        
        player.turn(deltaY, deltaX);
    }

    private static void handleVirtualCursorMovement(Minecraft mc) {
        // Centrar cursor si acabamos de abrir una pantalla nueva
        if (mc.screen != lastScreen) {
            virtualCursorX = mc.getWindow().getGuiScaledWidth() / 2.0;
            virtualCursorY = mc.getWindow().getGuiScaledHeight() / 2.0;
            lastScreen = mc.screen;
        }

        float stickX = SdlGamepad.axis01(SdlGamepad.AXIS_LEFTX, DEADZONE);
        float stickY = SdlGamepad.axis01(SdlGamepad.AXIS_LEFTY, DEADZONE);
        
        stickX = applyResponseCurve(stickX);
        stickY = applyResponseCurve(stickY);

        virtualCursorX += stickX * CURSOR_SPEED;
        virtualCursorY += stickY * CURSOR_SPEED;

        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        virtualCursorX = Math.max(0, Math.min(width, virtualCursorX));
        virtualCursorY = Math.max(0, Math.min(height, virtualCursorY));
        
        // Inyectar evento de hover para que los botones reaccionen
        mc.screen.mouseMoved(virtualCursorX, virtualCursorY);
    }

    private static void handleMenuActions(Minecraft mc, Screen screen) {
        boolean isBackPressed = SdlGamepad.button(SdlGamepad.BUTTON_B);
        if (isBackPressed && !wasBackPressed) screen.onClose();
        wasBackPressed = isBackPressed;

        double mouseX = virtualCursorX;
        double mouseY = virtualCursorY;

        boolean isSelect = SdlGamepad.button(SdlGamepad.BUTTON_A);
        if (isSelect && !wasSelectPressed) {
            screen.mouseClicked(mouseX, mouseY, 0);
        } else if (!isSelect && wasSelectPressed) {
            screen.mouseReleased(mouseX, mouseY, 0);
        }
        wasSelectPressed = isSelect;

        boolean isAlt = SdlGamepad.button(SdlGamepad.BUTTON_X);
        if (isAlt && !wasAltPressed) {
            screen.mouseClicked(mouseX, mouseY, 1);
        } else if (!isAlt && wasAltPressed) {
            screen.mouseReleased(mouseX, mouseY, 1);
        }
        wasAltPressed = isAlt;
    }

    private static void handleGameActions(Minecraft mc, LocalPlayer player) {
        boolean isL1 = SdlGamepad.button(SdlGamepad.BUTTON_LEFTSHOULDER);
        if (isL1 && !wasL1Pressed) player.getInventory().selected = (player.getInventory().selected - 1 + 9) % 9;
        wasL1Pressed = isL1;

        boolean isR1 = SdlGamepad.button(SdlGamepad.BUTTON_RIGHTSHOULDER);
        if (isR1 && !wasR1Pressed) player.getInventory().selected = (player.getInventory().selected + 1) % 9;
        wasR1Pressed = isR1;

        boolean isL3 = SdlGamepad.button(SdlGamepad.BUTTON_LEFTSTICK);
        if (isL3 && !wasL3Pressed) KeyMapping.click(mc.options.keyTogglePerspective.getKey());
        wasL3Pressed = isL3;

        boolean isR3 = SdlGamepad.button(SdlGamepad.BUTTON_RIGHTSTICK);
        if (isR3 && !wasR3Pressed) isSneakingToggled = !isSneakingToggled;
        wasR3Pressed = isR3;

        float r2 = SdlGamepad.axis01(SdlGamepad.AXIS_TRIGGERRIGHT, TRIGGER_THRESHOLD);
        boolean isR2Down = r2 > 0.5f;
        if (isR2Down) {
            if (!wasR2Pressed) KeyMapping.click(mc.options.keyAttack.getKey());
            KeyMapping.set(mc.options.keyAttack.getKey(), true);
        } else {
            if (wasR2Pressed) KeyMapping.set(mc.options.keyAttack.getKey(), false);
        }
        wasR2Pressed = isR2Down;

        float l2 = SdlGamepad.axis01(SdlGamepad.AXIS_TRIGGERLEFT, TRIGGER_THRESHOLD);
        boolean isL2Down = l2 > 0.5f;
        if (isL2Down) {
            if (!wasL2Pressed) KeyMapping.click(mc.options.keyUse.getKey());
            KeyMapping.set(mc.options.keyUse.getKey(), true);
        } else {
            if (wasL2Pressed) KeyMapping.set(mc.options.keyUse.getKey(), false);
        }
        wasL2Pressed = isL2Down;

        boolean isInventoryPressed = SdlGamepad.button(SdlGamepad.BUTTON_Y);
        if (isInventoryPressed && !wasInventoryPressed) mc.setScreen(new InventoryScreen(player));
        wasInventoryPressed = isInventoryPressed;

        boolean isDropPressed = SdlGamepad.button(SdlGamepad.BUTTON_B);
        if (isDropPressed && !wasBackPressed) KeyMapping.click(mc.options.keyDrop.getKey());
        wasBackPressed = isDropPressed;
    }

    private static float applyResponseCurve(float input) {
        float sign = Math.signum(input);
        float abs = Math.abs(input);
        return sign * (abs * abs);
    }
}