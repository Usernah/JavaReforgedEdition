package net.alnv.javareforged.LocalPLayerAPI.context;

import javax.annotation.Nullable;
import net.alnv.javareforged.mixin.multiLocalPLayer.GuiStateAccessor;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class GuiState {
    private int tickCount;
    @Nullable
    private Component overlayMessageString;
    private int overlayMessageTime;
    private boolean animateOverlayMessageColor;
    private boolean chatDisabledByPlayerShown;
    private float vignetteBrightness;
    private int toolHighlightTimer;
    private ItemStack lastToolHighlight = ItemStack.EMPTY;
    private int titleTime;
    @Nullable
    private Component title;
    @Nullable
    private Component subtitle;
    private int titleFadeInTime;
    private int titleStayTime;
    private int titleFadeOutTime;
    private int lastHealth;
    private int displayHealth;
    private long lastHealthTime;
    private long healthBlinkTime;
    private float autosaveIndicatorValue;
    private float lastAutosaveIndicatorValue;
    private float scopeScale;
    private int leftHeight;
    private int rightHeight;

    public static GuiState capture(Gui gui) {
        GuiState state = new GuiState();
        state.captureFrom(gui);
        return state;
    }

    public GuiState copy() {
        GuiState copy = new GuiState();
        copy.tickCount = this.tickCount;
        copy.overlayMessageString = this.overlayMessageString;
        copy.overlayMessageTime = this.overlayMessageTime;
        copy.animateOverlayMessageColor = this.animateOverlayMessageColor;
        copy.chatDisabledByPlayerShown = this.chatDisabledByPlayerShown;
        copy.vignetteBrightness = this.vignetteBrightness;
        copy.toolHighlightTimer = this.toolHighlightTimer;
        copy.lastToolHighlight = this.lastToolHighlight.copy();
        copy.titleTime = this.titleTime;
        copy.title = this.title;
        copy.subtitle = this.subtitle;
        copy.titleFadeInTime = this.titleFadeInTime;
        copy.titleStayTime = this.titleStayTime;
        copy.titleFadeOutTime = this.titleFadeOutTime;
        copy.lastHealth = this.lastHealth;
        copy.displayHealth = this.displayHealth;
        copy.lastHealthTime = this.lastHealthTime;
        copy.healthBlinkTime = this.healthBlinkTime;
        copy.autosaveIndicatorValue = this.autosaveIndicatorValue;
        copy.lastAutosaveIndicatorValue = this.lastAutosaveIndicatorValue;
        copy.scopeScale = this.scopeScale;
        copy.leftHeight = this.leftHeight;
        copy.rightHeight = this.rightHeight;
        return copy;
    }

    public void captureFrom(Gui gui) {
        GuiStateAccessor accessor = (GuiStateAccessor)gui;
        this.tickCount = accessor.tsw$getTickCount();
        this.overlayMessageString = accessor.tsw$getOverlayMessageString();
        this.overlayMessageTime = accessor.tsw$getOverlayMessageTime();
        this.animateOverlayMessageColor = accessor.tsw$getAnimateOverlayMessageColor();
        this.chatDisabledByPlayerShown = accessor.tsw$getChatDisabledByPlayerShown();
        this.vignetteBrightness = accessor.tsw$getVignetteBrightness();
        this.toolHighlightTimer = accessor.tsw$getToolHighlightTimer();
        this.lastToolHighlight = accessor.tsw$getLastToolHighlight().copy();
        this.titleTime = accessor.tsw$getTitleTime();
        this.title = accessor.tsw$getTitle();
        this.subtitle = accessor.tsw$getSubtitle();
        this.titleFadeInTime = accessor.tsw$getTitleFadeInTime();
        this.titleStayTime = accessor.tsw$getTitleStayTime();
        this.titleFadeOutTime = accessor.tsw$getTitleFadeOutTime();
        this.lastHealth = accessor.tsw$getLastHealth();
        this.displayHealth = accessor.tsw$getDisplayHealth();
        this.lastHealthTime = accessor.tsw$getLastHealthTime();
        this.healthBlinkTime = accessor.tsw$getHealthBlinkTime();
        this.autosaveIndicatorValue = accessor.tsw$getAutosaveIndicatorValue();
        this.lastAutosaveIndicatorValue = accessor.tsw$getLastAutosaveIndicatorValue();
        this.scopeScale = accessor.tsw$getScopeScale();
        this.leftHeight = accessor.tsw$getLeftHeight();
        this.rightHeight = accessor.tsw$getRightHeight();
    }

    public void applyTo(Gui gui) {
        GuiStateAccessor accessor = (GuiStateAccessor)gui;
        accessor.tsw$setTickCount(this.tickCount);
        accessor.tsw$setOverlayMessageString(this.overlayMessageString);
        accessor.tsw$setOverlayMessageTime(this.overlayMessageTime);
        accessor.tsw$setAnimateOverlayMessageColor(this.animateOverlayMessageColor);
        accessor.tsw$setChatDisabledByPlayerShown(this.chatDisabledByPlayerShown);
        accessor.tsw$setVignetteBrightness(this.vignetteBrightness);
        accessor.tsw$setToolHighlightTimer(this.toolHighlightTimer);
        accessor.tsw$setLastToolHighlight(this.lastToolHighlight.copy());
        accessor.tsw$setTitleTime(this.titleTime);
        accessor.tsw$setTitle(this.title);
        accessor.tsw$setSubtitle(this.subtitle);
        accessor.tsw$setTitleFadeInTime(this.titleFadeInTime);
        accessor.tsw$setTitleStayTime(this.titleStayTime);
        accessor.tsw$setTitleFadeOutTime(this.titleFadeOutTime);
        accessor.tsw$setLastHealth(this.lastHealth);
        accessor.tsw$setDisplayHealth(this.displayHealth);
        accessor.tsw$setLastHealthTime(this.lastHealthTime);
        accessor.tsw$setHealthBlinkTime(this.healthBlinkTime);
        accessor.tsw$setAutosaveIndicatorValue(this.autosaveIndicatorValue);
        accessor.tsw$setLastAutosaveIndicatorValue(this.lastAutosaveIndicatorValue);
        accessor.tsw$setScopeScale(this.scopeScale);
        accessor.tsw$setLeftHeight(this.leftHeight);
        accessor.tsw$setRightHeight(this.rightHeight);
    }
}
