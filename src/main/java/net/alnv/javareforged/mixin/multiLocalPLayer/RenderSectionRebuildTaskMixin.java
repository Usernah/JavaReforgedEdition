package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.alnv.javareforged.LocalPLayerAPI.split.SharedSectionAttachment;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection$RebuildTask")
public abstract class RenderSectionRebuildTaskMixin {
    @Shadow(aliases = "this$1")
    @Final
    private SectionRenderDispatcher.RenderSection tsw$renderSection;

    @Inject(method = "cancel", at = @At("TAIL"))
    private void tsw$releaseSharedCompileGate(CallbackInfo ci) {
        ((SharedSectionAttachment)this.tsw$renderSection).tsw$onSharedCompileCancelled();
    }
}
