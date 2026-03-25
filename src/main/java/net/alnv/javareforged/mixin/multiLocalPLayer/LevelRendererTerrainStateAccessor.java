package net.alnv.javareforged.mixin.multiLocalPLayer;

import com.mojang.blaze3d.vertex.VertexBuffer;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelRenderer.class)
public interface LevelRendererTerrainStateAccessor {
    @Accessor("viewArea")
    ViewArea tsw$getViewArea();

    @Mutable
    @Accessor("viewArea")
    void tsw$setViewArea(ViewArea viewArea);

    @Accessor("visibleSections")
    ObjectArrayList<SectionRenderDispatcher.RenderSection> tsw$getVisibleSections();

    @Accessor("sectionRenderDispatcher")
    SectionRenderDispatcher tsw$getSectionRenderDispatcher();

    @Accessor("sectionOcclusionGraph")
    SectionOcclusionGraph tsw$getSectionOcclusionGraph();

    @Mutable
    @Accessor("sectionOcclusionGraph")
    void tsw$setSectionOcclusionGraph(SectionOcclusionGraph sectionOcclusionGraph);

    @Accessor("capturedFrustum")
    Frustum tsw$getCapturedFrustum();

    @Accessor("lastCameraSectionX")
    int tsw$getLastCameraSectionX();

    @Accessor("lastCameraSectionX")
    void tsw$setLastCameraSectionX(int lastCameraSectionX);

    @Accessor("lastCameraSectionY")
    int tsw$getLastCameraSectionY();

    @Accessor("lastCameraSectionY")
    void tsw$setLastCameraSectionY(int lastCameraSectionY);

    @Accessor("lastCameraSectionZ")
    int tsw$getLastCameraSectionZ();

    @Accessor("lastCameraSectionZ")
    void tsw$setLastCameraSectionZ(int lastCameraSectionZ);

    @Accessor("prevCamX")
    double tsw$getPrevCamX();

    @Accessor("prevCamX")
    void tsw$setPrevCamX(double prevCamX);

    @Accessor("prevCamY")
    double tsw$getPrevCamY();

    @Accessor("prevCamY")
    void tsw$setPrevCamY(double prevCamY);

    @Accessor("prevCamZ")
    double tsw$getPrevCamZ();

    @Accessor("prevCamZ")
    void tsw$setPrevCamZ(double prevCamZ);

    @Accessor("prevCamRotX")
    double tsw$getPrevCamRotX();

    @Accessor("prevCamRotX")
    void tsw$setPrevCamRotX(double prevCamRotX);

    @Accessor("prevCamRotY")
    double tsw$getPrevCamRotY();

    @Accessor("prevCamRotY")
    void tsw$setPrevCamRotY(double prevCamRotY);

    @Accessor("xTransparentOld")
    double tsw$getXTransparentOld();

    @Accessor("xTransparentOld")
    void tsw$setXTransparentOld(double xTransparentOld);

    @Accessor("yTransparentOld")
    double tsw$getYTransparentOld();

    @Accessor("yTransparentOld")
    void tsw$setYTransparentOld(double yTransparentOld);

    @Accessor("zTransparentOld")
    double tsw$getZTransparentOld();

    @Accessor("zTransparentOld")
    void tsw$setZTransparentOld(double zTransparentOld);

    @Accessor("generateClouds")
    boolean tsw$getGenerateClouds();

    @Accessor("generateClouds")
    void tsw$setGenerateClouds(boolean generateClouds);

    @Accessor("prevCloudX")
    int tsw$getPrevCloudX();

    @Accessor("prevCloudX")
    void tsw$setPrevCloudX(int prevCloudX);

    @Accessor("prevCloudY")
    int tsw$getPrevCloudY();

    @Accessor("prevCloudY")
    void tsw$setPrevCloudY(int prevCloudY);

    @Accessor("prevCloudZ")
    int tsw$getPrevCloudZ();

    @Accessor("prevCloudZ")
    void tsw$setPrevCloudZ(int prevCloudZ);

    @Accessor("prevCloudColor")
    Vec3 tsw$getPrevCloudColor();

    @Accessor("prevCloudColor")
    void tsw$setPrevCloudColor(Vec3 prevCloudColor);

    @Accessor("prevCloudsType")
    CloudStatus tsw$getPrevCloudsType();

    @Accessor("prevCloudsType")
    void tsw$setPrevCloudsType(CloudStatus prevCloudsType);

    @Accessor("cloudBuffer")
    VertexBuffer tsw$getCloudBuffer();

    @Accessor("cloudBuffer")
    void tsw$setCloudBuffer(VertexBuffer cloudBuffer);
}
