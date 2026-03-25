package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemInHandRenderer.class)
public interface ItemInHandRendererStateAccessor {
    @Accessor("mainHandItem")
    ItemStack tsw$getMainHandItem();

    @Accessor("mainHandItem")
    @Mutable
    void tsw$setMainHandItem(ItemStack mainHandItem);

    @Accessor("offHandItem")
    ItemStack tsw$getOffHandItem();

    @Accessor("offHandItem")
    @Mutable
    void tsw$setOffHandItem(ItemStack offHandItem);

    @Accessor("mainHandHeight")
    float tsw$getMainHandHeight();

    @Accessor("mainHandHeight")
    @Mutable
    void tsw$setMainHandHeight(float mainHandHeight);

    @Accessor("oMainHandHeight")
    float tsw$getOMainHandHeight();

    @Accessor("oMainHandHeight")
    @Mutable
    void tsw$setOMainHandHeight(float oMainHandHeight);

    @Accessor("offHandHeight")
    float tsw$getOffHandHeight();

    @Accessor("offHandHeight")
    @Mutable
    void tsw$setOffHandHeight(float offHandHeight);

    @Accessor("oOffHandHeight")
    float tsw$getOOffHandHeight();

    @Accessor("oOffHandHeight")
    @Mutable
    void tsw$setOOffHandHeight(float oOffHandHeight);
}
