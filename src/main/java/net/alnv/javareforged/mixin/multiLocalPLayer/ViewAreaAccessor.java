package net.alnv.javareforged.mixin.multiLocalPLayer;

import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ViewArea.class)
public interface ViewAreaAccessor {
    @Accessor("sectionGridSizeX")
    int tsw$getSectionGridSizeX();

    @Accessor("sectionGridSizeY")
    int tsw$getSectionGridSizeY();

    @Accessor("sectionGridSizeZ")
    int tsw$getSectionGridSizeZ();

    @Accessor("sections")
    SectionRenderDispatcher.RenderSection[] tsw$getSections();
}
