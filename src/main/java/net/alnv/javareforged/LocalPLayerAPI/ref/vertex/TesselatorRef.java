package net.alnv.javareforged.LocalPLayerAPI.ref.vertex;

import javax.annotation.Nullable;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class TesselatorRef {
    private static final int MAX_BYTES = 786432;
    private final ByteBufferBuilderRef buffer;
    @Nullable
    private static TesselatorRef instance;

    public static void init() {
        if (instance != null) {
            throw new IllegalStateException("TesselatorRef has already been initialized");
        } else {
            instance = new TesselatorRef();
        }
    }

    public static TesselatorRef getInstance() {
        if (instance == null) {
            instance = new TesselatorRef();
        }

        return instance;
    }

    public TesselatorRef(int capacity) {
        this.buffer = new ByteBufferBuilderRef(capacity);
    }

    public TesselatorRef() {
        this(786432);
    }

    public BufferBuilderRef begin(VertexFormatRef.Mode mode, VertexFormatRef format) {
        return new BufferBuilderRef(this.buffer, mode, format);
    }

    public void clear() {
        this.buffer.clear();
    }
}
