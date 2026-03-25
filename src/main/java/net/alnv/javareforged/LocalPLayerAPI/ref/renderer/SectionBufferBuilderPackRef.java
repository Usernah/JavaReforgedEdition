package net.alnv.javareforged.LocalPLayerAPI.ref.renderer;

import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import java.util.List;
import java.util.Map;
import net.alnv.javareforged.LocalPLayerAPI.ref.vertex.ByteBufferBuilderRef;
import net.minecraft.Util;
import net.minecraft.client.renderer.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class SectionBufferBuilderPackRef implements AutoCloseable {
    private static final List<RenderType> RENDER_TYPES = RenderType.chunkBufferLayers();
    public static final int TOTAL_BUFFERS_SIZE = RENDER_TYPES.stream().mapToInt(RenderType::bufferSize).sum();
    private final Map<RenderType, ByteBufferBuilderRef> buffers = Util.make(new Reference2ObjectArrayMap<>(RENDER_TYPES.size()), packBuffers -> {
        for (RenderType rendertype : RENDER_TYPES) {
            packBuffers.put(rendertype, new ByteBufferBuilderRef(rendertype.bufferSize()));
        }
    });

    public ByteBufferBuilderRef buffer(RenderType renderType) {
        return this.buffers.get(renderType);
    }

    public void clearAll() {
        this.buffers.values().forEach(ByteBufferBuilderRef::clear);
    }

    public void discardAll() {
        this.buffers.values().forEach(ByteBufferBuilderRef::discard);
    }

    @Override
    public void close() {
        this.buffers.values().forEach(ByteBufferBuilderRef::close);
    }
}


