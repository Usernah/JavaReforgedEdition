package net.alnv.javareforged.LocalPLayerAPI.ref.vertex;

import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class DefaultVertexFormatRef {
    public static final VertexFormatRef BLIT_SCREEN = VertexFormatRef.builder().add("Position", VertexFormatElement.POSITION).build();
    public static final VertexFormatRef BLOCK = VertexFormatRef.builder()
        .add("Position", VertexFormatElement.POSITION)
        .add("Color", VertexFormatElement.COLOR)
        .add("UV0", VertexFormatElement.UV0)
        .add("UV2", VertexFormatElement.UV2)
        .add("Normal", VertexFormatElement.NORMAL)
        .padding(1)
        .build();
    public static final VertexFormatRef NEW_ENTITY = VertexFormatRef.builder()
        .add("Position", VertexFormatElement.POSITION)
        .add("Color", VertexFormatElement.COLOR)
        .add("UV0", VertexFormatElement.UV0)
        .add("UV1", VertexFormatElement.UV1)
        .add("UV2", VertexFormatElement.UV2)
        .add("Normal", VertexFormatElement.NORMAL)
        .padding(1)
        .build();
    public static final VertexFormatRef PARTICLE = VertexFormatRef.builder()
        .add("Position", VertexFormatElement.POSITION)
        .add("UV0", VertexFormatElement.UV0)
        .add("Color", VertexFormatElement.COLOR)
        .add("UV2", VertexFormatElement.UV2)
        .build();
    public static final VertexFormatRef POSITION = VertexFormatRef.builder().add("Position", VertexFormatElement.POSITION).build();
    public static final VertexFormatRef POSITION_COLOR = VertexFormatRef.builder()
        .add("Position", VertexFormatElement.POSITION)
        .add("Color", VertexFormatElement.COLOR)
        .build();
    public static final VertexFormatRef POSITION_COLOR_NORMAL = VertexFormatRef.builder()
        .add("Position", VertexFormatElement.POSITION)
        .add("Color", VertexFormatElement.COLOR)
        .add("Normal", VertexFormatElement.NORMAL)
        .padding(1)
        .build();
    public static final VertexFormatRef POSITION_COLOR_LIGHTMAP = VertexFormatRef.builder()
        .add("Position", VertexFormatElement.POSITION)
        .add("Color", VertexFormatElement.COLOR)
        .add("UV2", VertexFormatElement.UV2)
        .build();
    public static final VertexFormatRef POSITION_TEX = VertexFormatRef.builder()
        .add("Position", VertexFormatElement.POSITION)
        .add("UV0", VertexFormatElement.UV0)
        .build();
    public static final VertexFormatRef POSITION_TEX_COLOR = VertexFormatRef.builder()
        .add("Position", VertexFormatElement.POSITION)
        .add("UV0", VertexFormatElement.UV0)
        .add("Color", VertexFormatElement.COLOR)
        .build();
    public static final VertexFormatRef POSITION_COLOR_TEX_LIGHTMAP = VertexFormatRef.builder()
        .add("Position", VertexFormatElement.POSITION)
        .add("Color", VertexFormatElement.COLOR)
        .add("UV0", VertexFormatElement.UV0)
        .add("UV2", VertexFormatElement.UV2)
        .build();
    public static final VertexFormatRef POSITION_TEX_LIGHTMAP_COLOR = VertexFormatRef.builder()
        .add("Position", VertexFormatElement.POSITION)
        .add("UV0", VertexFormatElement.UV0)
        .add("UV2", VertexFormatElement.UV2)
        .add("Color", VertexFormatElement.COLOR)
        .build();
    public static final VertexFormatRef POSITION_TEX_COLOR_NORMAL = VertexFormatRef.builder()
        .add("Position", VertexFormatElement.POSITION)
        .add("UV0", VertexFormatElement.UV0)
        .add("Color", VertexFormatElement.COLOR)
        .add("Normal", VertexFormatElement.NORMAL)
        .padding(1)
        .build();
}
