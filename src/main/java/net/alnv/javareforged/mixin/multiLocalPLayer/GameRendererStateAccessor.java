package net.alnv.javareforged.mixin.multiLocalPLayer;

import javax.annotation.Nullable;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameRenderer.class)
public interface GameRendererStateAccessor {
    @Accessor("renderDistance")
    float tsw$getRenderDistance();

    @Accessor("renderDistance")
    @Mutable
    void tsw$setRenderDistance(float renderDistance);

    @Accessor("confusionAnimationTick")
    int tsw$getConfusionAnimationTick();

    @Accessor("confusionAnimationTick")
    @Mutable
    void tsw$setConfusionAnimationTick(int confusionAnimationTick);

    @Accessor("fov")
    float tsw$getFov();

    @Accessor("fov")
    @Mutable
    void tsw$setFov(float fov);

    @Accessor("oldFov")
    float tsw$getOldFov();

    @Accessor("oldFov")
    @Mutable
    void tsw$setOldFov(float oldFov);

    @Accessor("darkenWorldAmount")
    float tsw$getDarkenWorldAmount();

    @Accessor("darkenWorldAmount")
    @Mutable
    void tsw$setDarkenWorldAmount(float darkenWorldAmount);

    @Accessor("darkenWorldAmountO")
    float tsw$getDarkenWorldAmountO();

    @Accessor("darkenWorldAmountO")
    @Mutable
    void tsw$setDarkenWorldAmountO(float darkenWorldAmountO);

    @Accessor("renderHand")
    boolean tsw$getRenderHand();

    @Accessor("renderHand")
    @Mutable
    void tsw$setRenderHand(boolean renderHand);

    @Accessor("renderBlockOutline")
    boolean tsw$getRenderBlockOutline();

    @Accessor("renderBlockOutline")
    @Mutable
    void tsw$setRenderBlockOutline(boolean renderBlockOutline);

    @Accessor("lastScreenshotAttempt")
    long tsw$getLastScreenshotAttempt();

    @Accessor("lastScreenshotAttempt")
    @Mutable
    void tsw$setLastScreenshotAttempt(long lastScreenshotAttempt);

    @Accessor("hasWorldScreenshot")
    boolean tsw$getHasWorldScreenshot();

    @Accessor("hasWorldScreenshot")
    @Mutable
    void tsw$setHasWorldScreenshot(boolean hasWorldScreenshot);

    @Accessor("lastActiveTime")
    long tsw$getLastActiveTime();

    @Accessor("lastActiveTime")
    @Mutable
    void tsw$setLastActiveTime(long lastActiveTime);

    @Accessor("panoramicMode")
    boolean tsw$getPanoramicMode();

    @Accessor("panoramicMode")
    @Mutable
    void tsw$setPanoramicMode(boolean panoramicMode);

    @Accessor("zoom")
    float tsw$getZoom();

    @Accessor("zoom")
    @Mutable
    void tsw$setZoom(float zoom);

    @Accessor("zoomX")
    float tsw$getZoomX();

    @Accessor("zoomX")
    @Mutable
    void tsw$setZoomX(float zoomX);

    @Accessor("zoomY")
    float tsw$getZoomY();

    @Accessor("zoomY")
    @Mutable
    void tsw$setZoomY(float zoomY);

    @Accessor("itemActivationItem")
    @Nullable
    ItemStack tsw$getItemActivationItem();

    @Accessor("itemActivationItem")
    @Mutable
    void tsw$setItemActivationItem(@Nullable ItemStack itemActivationItem);

    @Accessor("itemActivationTicks")
    int tsw$getItemActivationTicks();

    @Accessor("itemActivationTicks")
    @Mutable
    void tsw$setItemActivationTicks(int itemActivationTicks);

    @Accessor("itemActivationOffX")
    float tsw$getItemActivationOffX();

    @Accessor("itemActivationOffX")
    @Mutable
    void tsw$setItemActivationOffX(float itemActivationOffX);

    @Accessor("itemActivationOffY")
    float tsw$getItemActivationOffY();

    @Accessor("itemActivationOffY")
    @Mutable
    void tsw$setItemActivationOffY(float itemActivationOffY);

    @Accessor("postEffect")
    @Nullable
    PostChain tsw$getPostEffect();

    @Accessor("postEffect")
    @Mutable
    void tsw$setPostEffect(@Nullable PostChain postEffect);

    @Accessor("blurEffect")
    @Nullable
    PostChain tsw$getBlurEffect();

    @Accessor("blurEffect")
    @Mutable
    void tsw$setBlurEffect(@Nullable PostChain blurEffect);

    @Accessor("effectActive")
    boolean tsw$getEffectActive();

    @Accessor("effectActive")
    @Mutable
    void tsw$setEffectActive(boolean effectActive);
}
