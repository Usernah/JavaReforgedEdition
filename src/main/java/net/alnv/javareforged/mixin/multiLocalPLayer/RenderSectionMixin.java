package net.alnv.javareforged.mixin.multiLocalPLayer;

import com.google.common.collect.Sets;
import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.split.SharedSectionAttachment;
import net.alnv.javareforged.LocalPLayerAPI.split.SharedSectionBackendStore;
import net.alnv.javareforged.LocalPLayerAPI.split.SharedSectionRenderSectionBridge;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(SectionRenderDispatcher.RenderSection.class)
public abstract class RenderSectionMixin implements SharedSectionRenderSectionBridge {
    @Shadow
    @Final
    public int index;

    @Shadow
    public final AtomicReference<SectionRenderDispatcher.CompiledSection> compiled = new AtomicReference<>(SectionRenderDispatcher.CompiledSection.UNCOMPILED);

    @Shadow
    @Final
    private AtomicInteger initialCompilationCancelCount;

    @Shadow
    @Final
    private Set<BlockEntity> globalBlockEntities;

    @Shadow
    @Final
    private Map<RenderType, VertexBuffer> buffers;

    @Shadow
    @Final
    private BlockPos.MutableBlockPos origin;

    @Shadow
    @Final
    private BlockPos.MutableBlockPos[] relativeOrigins;

    @Shadow
    private AABB bb;

    @Shadow(aliases = "this$0")
    @Final
    private SectionRenderDispatcher tsw$owner;

    @Shadow
    protected abstract boolean cancelTasks();

    @Unique
    private SharedSectionBackendStore.SharedSectionBackend tsw$sharedBackend;

    @Unique
    private boolean tsw$localBuffersDiscarded;

    /**
     * @author Codex
     * @reason Use shared GPU buffers per world section instead of one buffer set per viewport context.
     */
    @Overwrite
    public VertexBuffer getBuffer(RenderType renderType) {
        SharedSectionBackendStore.SharedSectionBackend backend = this.tsw$ensureSharedBackend();
        return backend != null ? backend.buffer(renderType) : this.buffers.get(renderType);
    }

    /**
     * @author Codex
     * @reason Bind this RenderSection instance to shared backend state for its section origin.
     */
    @Overwrite
    public void setOrigin(int x, int y, int z) {
        this.reset();
        this.origin.set(x, y, z);
        this.bb = new AABB((double)x, (double)y, (double)z, (double)(x + 16), (double)(y + 16), (double)(z + 16));

        for (Direction direction : Direction.values()) {
            this.relativeOrigins[direction.ordinal()].set(this.origin).move(direction, 16);
        }

        this.tsw$bindSharedBackend(x, y, z);
    }

    /**
     * @author Codex
     * @reason Read compiled state from shared backend so the same section is not treated as uncompiled by every viewport.
     */
    @Overwrite
    public SectionRenderDispatcher.CompiledSection getCompiled() {
        SharedSectionBackendStore.SharedSectionBackend backend = this.tsw$sharedBackend;
        return backend != null ? backend.compiled() : this.compiled.get();
    }

    /**
     * @author Codex
     * @reason Reset only local ownership; do not destroy shared backend state for other viewport renderers.
     */
    @Overwrite
    private void reset() {
        this.cancelTasks();
        this.tsw$clearLocalGlobalBlockEntities();
        this.compiled.set(SectionRenderDispatcher.CompiledSection.UNCOMPILED);
        this.tsw$unbindSharedBackend();
    }

    /**
     * @author Codex
     * @reason Release this RenderSection attachment without closing shared buffers still used by other contexts.
     */
    @Overwrite
    public void releaseBuffers() {
        this.reset();
    }

    /**
     * @author Codex
     * @reason Track dirty state once per shared world section.
     */
    @Overwrite
    public void setDirty(boolean playerChanged) {
        SharedSectionBackendStore.SharedSectionBackend backend = this.tsw$ensureSharedBackend();
        if (backend != null) {
            backend.markDirty(playerChanged);
        }
    }

    /**
     * @author Codex
     * @reason Mark shared section clean once a compile has been scheduled.
     */
    @Overwrite
    public void setNotDirty() {
        SharedSectionBackendStore.SharedSectionBackend backend = this.tsw$ensureSharedBackend();
        if (backend != null) {
            backend.markClean();
        }
    }

    /**
     * @author Codex
     * @reason Query dirty state from the shared backend.
     */
    @Overwrite
    public boolean isDirty() {
        SharedSectionBackendStore.SharedSectionBackend backend = this.tsw$ensureSharedBackend();
        return backend == null || backend.isDirty();
    }

    /**
     * @author Codex
     * @reason Query player-caused dirty state from the shared backend.
     */
    @Overwrite
    public boolean isDirtyFromPlayer() {
        SharedSectionBackendStore.SharedSectionBackend backend = this.tsw$ensureSharedBackend();
        return backend != null && backend.isDirtyFromPlayer();
    }

    /**
     * @author Codex
     * @reason Broadcast shared global block entity state to all viewport attachments for this section.
     */
    @Overwrite
    void updateGlobalBlockEntities(Collection<BlockEntity> blockEntities) {
        SharedSectionBackendStore.SharedSectionBackend backend = this.tsw$ensureSharedBackend();
        if (backend != null) {
            backend.publishGlobalBlockEntities(blockEntities);
        }
    }

    /**
     * @author Codex
     * @reason Complete compilation once per shared section and notify all viewport attachments.
     */
    @Overwrite
    void setCompiled(SectionRenderDispatcher.CompiledSection compiled) {
        this.initialCompilationCancelCount.set(0);
        SharedSectionBackendStore.SharedSectionBackend backend = this.tsw$ensureSharedBackend();
        if (backend != null) {
            backend.completeCompile(compiled);
            return;
        }

        this.compiled.set(compiled);
        this.tsw$renderer().addRecentlyCompiledSection((SectionRenderDispatcher.RenderSection)(Object)this);
    }

    @Override
    public void tsw$applySharedCompiled(SectionRenderDispatcher.CompiledSection compiledSection, boolean notifyRenderer) {
        this.compiled.set(compiledSection);
        this.initialCompilationCancelCount.set(0);
        if (notifyRenderer && compiledSection != SectionRenderDispatcher.CompiledSection.UNCOMPILED) {
            this.tsw$renderer().addRecentlyCompiledSection((SectionRenderDispatcher.RenderSection)(Object)this);
        }
    }

    @Override
    public void tsw$applySharedGlobalBlockEntities(Collection<BlockEntity> blockEntities) {
        Set<BlockEntity> additions = Sets.newHashSet(blockEntities);
        Set<BlockEntity> removals;
        synchronized (this.globalBlockEntities) {
            removals = Sets.newHashSet(this.globalBlockEntities);
            additions.removeAll(this.globalBlockEntities);
            removals.removeAll(blockEntities);
            this.globalBlockEntities.clear();
            this.globalBlockEntities.addAll(blockEntities);
        }

        this.tsw$renderer().updateGlobalBlockEntities(removals, additions);
    }

    @Override
    public void tsw$onSharedCompileCancelled() {
        SharedSectionBackendStore.SharedSectionBackend backend = this.tsw$sharedBackend;
        if (backend != null) {
            backend.markDirty(false);
        }
    }

    @Unique
    private void tsw$bindSharedBackend(int x, int y, int z) {
        ClientLevel level = ((SectionRenderDispatcherStateAccessor)this.tsw$owner).tsw$getLevel();
        if (level == null) {
            this.tsw$sharedBackend = null;
            return;
        }

        this.tsw$discardLocalBuffersOnce();
        this.tsw$sharedBackend = SharedSectionBackendStore.bind(level.dimension(), x, y, z, this);
    }

    @Unique
    @Nullable
    private SharedSectionBackendStore.SharedSectionBackend tsw$ensureSharedBackend() {
        if (this.tsw$sharedBackend != null) {
            return this.tsw$sharedBackend;
        }

        ClientLevel level = ((SectionRenderDispatcherStateAccessor)this.tsw$owner).tsw$getLevel();
        if (level == null) {
            return null;
        }

        this.tsw$bindSharedBackend(this.origin.getX(), this.origin.getY(), this.origin.getZ());
        return this.tsw$sharedBackend;
    }

    @Override
    @Nullable
    public SharedSectionBackendStore.SharedSectionBackend tsw$getSharedBackend() {
        return this.tsw$ensureSharedBackend();
    }

    @Unique
    private void tsw$unbindSharedBackend() {
        if (this.tsw$sharedBackend == null) {
            return;
        }

        SharedSectionBackendStore.unbind(this.tsw$sharedBackend, this);
        this.tsw$sharedBackend = null;
    }

    @Unique
    private void tsw$clearLocalGlobalBlockEntities() {
        this.tsw$applySharedGlobalBlockEntities(Set.of());
    }

    @Unique
    private void tsw$discardLocalBuffersOnce() {
        if (this.tsw$localBuffersDiscarded) {
            return;
        }

        this.buffers.values().forEach(VertexBuffer::close);
        this.tsw$localBuffersDiscarded = true;
    }

    @Unique
    private LevelRenderer tsw$renderer() {
        return ((SectionRenderDispatcherStateAccessor)this.tsw$owner).tsw$getRenderer();
    }
}
