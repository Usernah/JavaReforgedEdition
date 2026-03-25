package net.alnv.javareforged.LocalPLayerAPI.context;

import javax.annotation.Nullable;
import net.alnv.javareforged.mixin.multiLocalPLayer.GameRendererStateAccessor;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.world.item.ItemStack;

public final class GameRendererState {
    private float renderDistance;
    private int confusionAnimationTick;
    private float fov;
    private float oldFov;
    private float darkenWorldAmount;
    private float darkenWorldAmountO;
    private boolean renderHand;
    private boolean renderBlockOutline;
    private long lastScreenshotAttempt;
    private boolean hasWorldScreenshot;
    private long lastActiveTime;
    private boolean panoramicMode;
    private float zoom;
    private float zoomX;
    private float zoomY;
    @Nullable
    private ItemStack itemActivationItem;
    private int itemActivationTicks;
    private float itemActivationOffX;
    private float itemActivationOffY;
    @Nullable
    private PostChain postEffect;
    @Nullable
    private PostChain blurEffect;
    private boolean effectActive;

    public static GameRendererState capture(GameRenderer gameRenderer) {
        GameRendererState state = new GameRendererState();
        state.captureFrom(gameRenderer);
        return state;
    }

    public static GameRendererState createSecondaryBaseline(GameRenderer gameRenderer) {
        GameRendererState state = capture(gameRenderer);
        state.zoom = 1.0F;
        state.zoomX = 0.0F;
        state.zoomY = 0.0F;
        state.itemActivationItem = null;
        state.itemActivationTicks = 0;
        state.itemActivationOffX = 0.0F;
        state.itemActivationOffY = 0.0F;
        state.postEffect = null;
        state.effectActive = false;
        state.panoramicMode = false;
        state.hasWorldScreenshot = false;
        state.lastScreenshotAttempt = 0L;
        return state;
    }

    public GameRendererState copy() {
        GameRendererState copy = new GameRendererState();
        copy.renderDistance = this.renderDistance;
        copy.confusionAnimationTick = this.confusionAnimationTick;
        copy.fov = this.fov;
        copy.oldFov = this.oldFov;
        copy.darkenWorldAmount = this.darkenWorldAmount;
        copy.darkenWorldAmountO = this.darkenWorldAmountO;
        copy.renderHand = this.renderHand;
        copy.renderBlockOutline = this.renderBlockOutline;
        copy.lastScreenshotAttempt = this.lastScreenshotAttempt;
        copy.hasWorldScreenshot = this.hasWorldScreenshot;
        copy.lastActiveTime = this.lastActiveTime;
        copy.panoramicMode = this.panoramicMode;
        copy.zoom = this.zoom;
        copy.zoomX = this.zoomX;
        copy.zoomY = this.zoomY;
        copy.itemActivationItem = this.itemActivationItem != null ? this.itemActivationItem.copy() : null;
        copy.itemActivationTicks = this.itemActivationTicks;
        copy.itemActivationOffX = this.itemActivationOffX;
        copy.itemActivationOffY = this.itemActivationOffY;
        copy.postEffect = this.postEffect;
        copy.blurEffect = this.blurEffect;
        copy.effectActive = this.effectActive;
        return copy;
    }

    public void captureFrom(GameRenderer gameRenderer) {
        GameRendererStateAccessor accessor = (GameRendererStateAccessor)gameRenderer;
        this.renderDistance = accessor.tsw$getRenderDistance();
        this.confusionAnimationTick = accessor.tsw$getConfusionAnimationTick();
        this.fov = accessor.tsw$getFov();
        this.oldFov = accessor.tsw$getOldFov();
        this.darkenWorldAmount = accessor.tsw$getDarkenWorldAmount();
        this.darkenWorldAmountO = accessor.tsw$getDarkenWorldAmountO();
        this.renderHand = accessor.tsw$getRenderHand();
        this.renderBlockOutline = accessor.tsw$getRenderBlockOutline();
        this.lastScreenshotAttempt = accessor.tsw$getLastScreenshotAttempt();
        this.hasWorldScreenshot = accessor.tsw$getHasWorldScreenshot();
        this.lastActiveTime = accessor.tsw$getLastActiveTime();
        this.panoramicMode = accessor.tsw$getPanoramicMode();
        this.zoom = accessor.tsw$getZoom();
        this.zoomX = accessor.tsw$getZoomX();
        this.zoomY = accessor.tsw$getZoomY();
        ItemStack activationItem = accessor.tsw$getItemActivationItem();
        this.itemActivationItem = activationItem != null ? activationItem.copy() : null;
        this.itemActivationTicks = accessor.tsw$getItemActivationTicks();
        this.itemActivationOffX = accessor.tsw$getItemActivationOffX();
        this.itemActivationOffY = accessor.tsw$getItemActivationOffY();
        this.postEffect = accessor.tsw$getPostEffect();
        this.blurEffect = accessor.tsw$getBlurEffect();
        this.effectActive = accessor.tsw$getEffectActive();
    }

    public void applyTo(GameRenderer gameRenderer) {
        GameRendererStateAccessor accessor = (GameRendererStateAccessor)gameRenderer;
        accessor.tsw$setRenderDistance(this.renderDistance);
        accessor.tsw$setConfusionAnimationTick(this.confusionAnimationTick);
        accessor.tsw$setFov(this.fov);
        accessor.tsw$setOldFov(this.oldFov);
        accessor.tsw$setDarkenWorldAmount(this.darkenWorldAmount);
        accessor.tsw$setDarkenWorldAmountO(this.darkenWorldAmountO);
        accessor.tsw$setRenderHand(this.renderHand);
        accessor.tsw$setRenderBlockOutline(this.renderBlockOutline);
        accessor.tsw$setLastScreenshotAttempt(this.lastScreenshotAttempt);
        accessor.tsw$setHasWorldScreenshot(this.hasWorldScreenshot);
        accessor.tsw$setLastActiveTime(this.lastActiveTime);
        accessor.tsw$setPanoramicMode(this.panoramicMode);
        accessor.tsw$setZoom(this.zoom);
        accessor.tsw$setZoomX(this.zoomX);
        accessor.tsw$setZoomY(this.zoomY);
        accessor.tsw$setItemActivationItem(this.itemActivationItem != null ? this.itemActivationItem.copy() : null);
        accessor.tsw$setItemActivationTicks(this.itemActivationTicks);
        accessor.tsw$setItemActivationOffX(this.itemActivationOffX);
        accessor.tsw$setItemActivationOffY(this.itemActivationOffY);
        accessor.tsw$setPostEffect(this.postEffect);
        accessor.tsw$setBlurEffect(this.blurEffect);
        accessor.tsw$setEffectActive(this.effectActive);
    }
}
