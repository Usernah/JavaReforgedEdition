package net.alnv.javareforged.mixin.multiLocalPLayer;

import javax.annotation.Nullable;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Gui.class)
public interface GuiStateAccessor {
    @Accessor("tickCount")
    int tsw$getTickCount();

    @Accessor("tickCount")
    @Mutable
    void tsw$setTickCount(int tickCount);

    @Accessor("overlayMessageString")
    @Nullable
    Component tsw$getOverlayMessageString();

    @Accessor("overlayMessageString")
    @Mutable
    void tsw$setOverlayMessageString(@Nullable Component overlayMessageString);

    @Accessor("overlayMessageTime")
    int tsw$getOverlayMessageTime();

    @Accessor("overlayMessageTime")
    @Mutable
    void tsw$setOverlayMessageTime(int overlayMessageTime);

    @Accessor("animateOverlayMessageColor")
    boolean tsw$getAnimateOverlayMessageColor();

    @Accessor("animateOverlayMessageColor")
    @Mutable
    void tsw$setAnimateOverlayMessageColor(boolean animateOverlayMessageColor);

    @Accessor("chatDisabledByPlayerShown")
    boolean tsw$getChatDisabledByPlayerShown();

    @Accessor("chatDisabledByPlayerShown")
    @Mutable
    void tsw$setChatDisabledByPlayerShown(boolean chatDisabledByPlayerShown);

    @Accessor("vignetteBrightness")
    float tsw$getVignetteBrightness();

    @Accessor("vignetteBrightness")
    @Mutable
    void tsw$setVignetteBrightness(float vignetteBrightness);

    @Accessor("toolHighlightTimer")
    int tsw$getToolHighlightTimer();

    @Accessor("toolHighlightTimer")
    @Mutable
    void tsw$setToolHighlightTimer(int toolHighlightTimer);

    @Accessor("lastToolHighlight")
    ItemStack tsw$getLastToolHighlight();

    @Accessor("lastToolHighlight")
    @Mutable
    void tsw$setLastToolHighlight(ItemStack lastToolHighlight);

    @Accessor("titleTime")
    int tsw$getTitleTime();

    @Accessor("titleTime")
    @Mutable
    void tsw$setTitleTime(int titleTime);

    @Accessor("title")
    @Nullable
    Component tsw$getTitle();

    @Accessor("title")
    @Mutable
    void tsw$setTitle(@Nullable Component title);

    @Accessor("subtitle")
    @Nullable
    Component tsw$getSubtitle();

    @Accessor("subtitle")
    @Mutable
    void tsw$setSubtitle(@Nullable Component subtitle);

    @Accessor("titleFadeInTime")
    int tsw$getTitleFadeInTime();

    @Accessor("titleFadeInTime")
    @Mutable
    void tsw$setTitleFadeInTime(int titleFadeInTime);

    @Accessor("titleStayTime")
    int tsw$getTitleStayTime();

    @Accessor("titleStayTime")
    @Mutable
    void tsw$setTitleStayTime(int titleStayTime);

    @Accessor("titleFadeOutTime")
    int tsw$getTitleFadeOutTime();

    @Accessor("titleFadeOutTime")
    @Mutable
    void tsw$setTitleFadeOutTime(int titleFadeOutTime);

    @Accessor("lastHealth")
    int tsw$getLastHealth();

    @Accessor("lastHealth")
    @Mutable
    void tsw$setLastHealth(int lastHealth);

    @Accessor("displayHealth")
    int tsw$getDisplayHealth();

    @Accessor("displayHealth")
    @Mutable
    void tsw$setDisplayHealth(int displayHealth);

    @Accessor("lastHealthTime")
    long tsw$getLastHealthTime();

    @Accessor("lastHealthTime")
    @Mutable
    void tsw$setLastHealthTime(long lastHealthTime);

    @Accessor("healthBlinkTime")
    long tsw$getHealthBlinkTime();

    @Accessor("healthBlinkTime")
    @Mutable
    void tsw$setHealthBlinkTime(long healthBlinkTime);

    @Accessor("autosaveIndicatorValue")
    float tsw$getAutosaveIndicatorValue();

    @Accessor("autosaveIndicatorValue")
    @Mutable
    void tsw$setAutosaveIndicatorValue(float autosaveIndicatorValue);

    @Accessor("lastAutosaveIndicatorValue")
    float tsw$getLastAutosaveIndicatorValue();

    @Accessor("lastAutosaveIndicatorValue")
    @Mutable
    void tsw$setLastAutosaveIndicatorValue(float lastAutosaveIndicatorValue);

    @Accessor("scopeScale")
    float tsw$getScopeScale();

    @Accessor("scopeScale")
    @Mutable
    void tsw$setScopeScale(float scopeScale);

    @Accessor("leftHeight")
    int tsw$getLeftHeight();

    @Accessor("leftHeight")
    @Mutable
    void tsw$setLeftHeight(int leftHeight);

    @Accessor("rightHeight")
    int tsw$getRightHeight();

    @Accessor("rightHeight")
    @Mutable
    void tsw$setRightHeight(int rightHeight);
}
