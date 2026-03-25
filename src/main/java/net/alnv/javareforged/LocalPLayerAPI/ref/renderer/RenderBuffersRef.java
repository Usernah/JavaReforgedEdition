package net.alnv.javareforged.LocalPLayerAPI.ref.renderer;

import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import java.util.SequencedMap;
import net.minecraft.Util;
import net.minecraft.client.renderer.*;
import net.minecraft.client.resources.model.ModelBakery;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class RenderBuffersRef {
    private final SectionBufferBuilderPackRef fixedBufferPack = new SectionBufferBuilderPackRef();
    private final SectionBufferBuilderPoolRef sectionBufferPool;
    private final MultiBufferSource.BufferSource bufferSource;
    private final MultiBufferSource.BufferSource crumblingBufferSource;
    private final OutlineBufferSource outlineBufferSource;

    public RenderBuffersRef(int bufferCount) {
        this.sectionBufferPool = SectionBufferBuilderPoolRef.allocate(bufferCount);
        SequencedMap<RenderType, com.mojang.blaze3d.vertex.ByteBufferBuilder> sequencedmap = Util.make(new Object2ObjectLinkedOpenHashMap<>(), mapBuilders -> {
            mapBuilders.put(Sheets.solidBlockSheet(), new com.mojang.blaze3d.vertex.ByteBufferBuilder(RenderType.solid().bufferSize()));
            mapBuilders.put(Sheets.cutoutBlockSheet(), new com.mojang.blaze3d.vertex.ByteBufferBuilder(RenderType.cutout().bufferSize()));
            mapBuilders.put(Sheets.bannerSheet(), new com.mojang.blaze3d.vertex.ByteBufferBuilder(RenderType.cutoutMipped().bufferSize()));
            mapBuilders.put(Sheets.translucentCullBlockSheet(), new com.mojang.blaze3d.vertex.ByteBufferBuilder(RenderType.translucent().bufferSize()));
            put((Object2ObjectLinkedOpenHashMap<RenderType, com.mojang.blaze3d.vertex.ByteBufferBuilder>)mapBuilders, Sheets.shieldSheet());
            put((Object2ObjectLinkedOpenHashMap<RenderType, com.mojang.blaze3d.vertex.ByteBufferBuilder>)mapBuilders, Sheets.bedSheet());
            put((Object2ObjectLinkedOpenHashMap<RenderType, com.mojang.blaze3d.vertex.ByteBufferBuilder>)mapBuilders, Sheets.shulkerBoxSheet());
            put((Object2ObjectLinkedOpenHashMap<RenderType, com.mojang.blaze3d.vertex.ByteBufferBuilder>)mapBuilders, Sheets.signSheet());
            put((Object2ObjectLinkedOpenHashMap<RenderType, com.mojang.blaze3d.vertex.ByteBufferBuilder>)mapBuilders, Sheets.hangingSignSheet());
            mapBuilders.put(Sheets.chestSheet(), new com.mojang.blaze3d.vertex.ByteBufferBuilder(786432));
            put((Object2ObjectLinkedOpenHashMap<RenderType, com.mojang.blaze3d.vertex.ByteBufferBuilder>)mapBuilders, RenderType.armorEntityGlint());
            put((Object2ObjectLinkedOpenHashMap<RenderType, com.mojang.blaze3d.vertex.ByteBufferBuilder>)mapBuilders, RenderType.glint());
            put((Object2ObjectLinkedOpenHashMap<RenderType, com.mojang.blaze3d.vertex.ByteBufferBuilder>)mapBuilders, RenderType.glintTranslucent());
            put((Object2ObjectLinkedOpenHashMap<RenderType, com.mojang.blaze3d.vertex.ByteBufferBuilder>)mapBuilders, RenderType.entityGlint());
            put((Object2ObjectLinkedOpenHashMap<RenderType, com.mojang.blaze3d.vertex.ByteBufferBuilder>)mapBuilders, RenderType.entityGlintDirect());
            put((Object2ObjectLinkedOpenHashMap<RenderType, com.mojang.blaze3d.vertex.ByteBufferBuilder>)mapBuilders, RenderType.waterMask());
            ModelBakery.DESTROY_TYPES.forEach(destroyType -> put(mapBuilders, destroyType));
        });
        net.neoforged.fml.ModLoader.postEvent(new net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent(sequencedmap));
        this.crumblingBufferSource = MultiBufferSource.immediate(new com.mojang.blaze3d.vertex.ByteBufferBuilder(1536));
        this.bufferSource = MultiBufferSource.immediateWithBuffers(sequencedmap, new com.mojang.blaze3d.vertex.ByteBufferBuilder(786432));
        this.outlineBufferSource = new OutlineBufferSource(this.bufferSource);
    }

    private static void put(Object2ObjectLinkedOpenHashMap<RenderType, com.mojang.blaze3d.vertex.ByteBufferBuilder> mapBuilders, RenderType renderType) {
        mapBuilders.put(renderType, new com.mojang.blaze3d.vertex.ByteBufferBuilder(renderType.bufferSize()));
    }

    public SectionBufferBuilderPackRef fixedBufferPack() {
        return this.fixedBufferPack;
    }

    public SectionBufferBuilderPoolRef sectionBufferPool() {
        return this.sectionBufferPool;
    }

    public MultiBufferSource.BufferSource bufferSource() {
        return this.bufferSource;
    }

    public MultiBufferSource.BufferSource crumblingBufferSource() {
        return this.crumblingBufferSource;
    }

    public OutlineBufferSource outlineBufferSource() {
        return this.outlineBufferSource;
    }
}


