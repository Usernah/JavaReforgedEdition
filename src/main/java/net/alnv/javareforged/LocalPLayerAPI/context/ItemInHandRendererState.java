package net.alnv.javareforged.LocalPLayerAPI.context;

import net.alnv.javareforged.mixin.multiLocalPLayer.ItemInHandRendererStateAccessor;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;

public final class ItemInHandRendererState {
    private ItemStack mainHandItem = ItemStack.EMPTY;
    private ItemStack offHandItem = ItemStack.EMPTY;
    private float mainHandHeight;
    private float oMainHandHeight;
    private float offHandHeight;
    private float oOffHandHeight;

    public static ItemInHandRendererState capture(ItemInHandRenderer itemInHandRenderer) {
        ItemInHandRendererState state = new ItemInHandRendererState();
        state.captureFrom(itemInHandRenderer);
        return state;
    }

    public ItemInHandRendererState copy() {
        ItemInHandRendererState copy = new ItemInHandRendererState();
        copy.mainHandItem = this.mainHandItem.copy();
        copy.offHandItem = this.offHandItem.copy();
        copy.mainHandHeight = this.mainHandHeight;
        copy.oMainHandHeight = this.oMainHandHeight;
        copy.offHandHeight = this.offHandHeight;
        copy.oOffHandHeight = this.oOffHandHeight;
        return copy;
    }

    public void captureFrom(ItemInHandRenderer itemInHandRenderer) {
        ItemInHandRendererStateAccessor accessor = (ItemInHandRendererStateAccessor)itemInHandRenderer;
        this.mainHandItem = accessor.tsw$getMainHandItem().copy();
        this.offHandItem = accessor.tsw$getOffHandItem().copy();
        this.mainHandHeight = accessor.tsw$getMainHandHeight();
        this.oMainHandHeight = accessor.tsw$getOMainHandHeight();
        this.offHandHeight = accessor.tsw$getOffHandHeight();
        this.oOffHandHeight = accessor.tsw$getOOffHandHeight();
    }

    public void applyTo(ItemInHandRenderer itemInHandRenderer) {
        ItemInHandRendererStateAccessor accessor = (ItemInHandRendererStateAccessor)itemInHandRenderer;
        accessor.tsw$setMainHandItem(this.mainHandItem.copy());
        accessor.tsw$setOffHandItem(this.offHandItem.copy());
        accessor.tsw$setMainHandHeight(this.mainHandHeight);
        accessor.tsw$setOMainHandHeight(this.oMainHandHeight);
        accessor.tsw$setOffHandHeight(this.offHandHeight);
        accessor.tsw$setOOffHandHeight(this.oOffHandHeight);
    }
}
