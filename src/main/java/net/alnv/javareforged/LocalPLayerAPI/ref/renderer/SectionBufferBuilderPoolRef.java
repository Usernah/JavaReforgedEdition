package net.alnv.javareforged.LocalPLayerAPI.ref.renderer;

import com.google.common.collect.Queues;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import javax.annotation.Nullable;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.slf4j.Logger;

@OnlyIn(Dist.CLIENT)
public class SectionBufferBuilderPoolRef {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final Queue<SectionBufferBuilderPackRef> freeBuffers;
    private volatile int freeBufferCount;

    private SectionBufferBuilderPoolRef(List<SectionBufferBuilderPackRef> freeBuffers) {
        this.freeBuffers = Queues.newArrayDeque(freeBuffers);
        this.freeBufferCount = this.freeBuffers.size();
    }

    public static SectionBufferBuilderPoolRef allocate(int bufferCount) {
        int i = Math.max(1, (int)((double)Runtime.getRuntime().maxMemory() * 0.3) / SectionBufferBuilderPackRef.TOTAL_BUFFERS_SIZE);
        int j = Math.max(1, Math.min(bufferCount, i));
        List<SectionBufferBuilderPackRef> list = new ArrayList<>(j);

        try {
            for (int k = 0; k < j; k++) {
                list.add(new SectionBufferBuilderPackRef());
            }
        } catch (OutOfMemoryError outofmemoryerror) {
            LOGGER.warn("Allocated only {}/{} buffers", list.size(), j);
            int l = Math.min(list.size() * 2 / 3, list.size() - 1);

            for (int i1 = 0; i1 < l; i1++) {
                list.remove(list.size() - 1).close();
            }
        }

        return new SectionBufferBuilderPoolRef(list);
    }

    @Nullable
    public SectionBufferBuilderPackRef acquire() {
        SectionBufferBuilderPackRef sectionbufferbuilderpack = this.freeBuffers.poll();
        if (sectionbufferbuilderpack != null) {
            this.freeBufferCount = this.freeBuffers.size();
            return sectionbufferbuilderpack;
        } else {
            return null;
        }
    }

    public void release(SectionBufferBuilderPackRef buffer) {
        this.freeBuffers.add(buffer);
        this.freeBufferCount = this.freeBuffers.size();
    }

    public boolean isEmpty() {
        return this.freeBuffers.isEmpty();
    }

    public int getFreeBufferCount() {
        return this.freeBufferCount;
    }
}


