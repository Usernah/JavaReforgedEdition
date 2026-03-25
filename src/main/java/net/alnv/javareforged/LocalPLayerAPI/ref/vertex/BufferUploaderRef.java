package net.alnv.javareforged.LocalPLayerAPI.ref.vertex;

import net.alnv.javareforged.LocalPLayerAPI.ref.systems.RenderSystemRef;
import javax.annotation.Nullable;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class BufferUploaderRef {
    @Nullable
    private static VertexBufferRef lastImmediateBuffer;

    public static void reset() {
        if (lastImmediateBuffer != null) {
            invalidate();
            VertexBufferRef.unbind();
        }
    }

    public static void invalidate() {
        lastImmediateBuffer = null;
    }

    public static void drawWithShader(MeshDataRef p_350434_) {
        if (!RenderSystemRef.isOnRenderThreadOrInit()) {
            RenderSystemRef.recordRenderCall(() -> _drawWithShader(p_350434_));
        } else {
            _drawWithShader(p_350434_);
        }
    }

    private static void _drawWithShader(MeshDataRef p_350373_) {
        VertexBufferRef vertexbuffer = upload(p_350373_);
        vertexbuffer.drawWithShader(RenderSystemRef.getModelViewMatrix(), RenderSystemRef.getProjectionMatrix(), RenderSystemRef.getShader());
    }

    public static void draw(MeshDataRef p_350302_) {
        VertexBufferRef vertexbuffer = upload(p_350302_);
        vertexbuffer.draw();
    }

    private static VertexBufferRef upload(MeshDataRef p_350970_) {
        RenderSystemRef.assertOnRenderThread();
        VertexBufferRef vertexbuffer = bindImmediateBuffer(p_350970_.drawState().format());
        vertexbuffer.upload(p_350970_);
        return vertexbuffer;
    }

    private static VertexBufferRef bindImmediateBuffer(VertexFormatRef p_231207_) {
        VertexBufferRef vertexbuffer = p_231207_.getImmediateDrawVertexBuffer();
        bindImmediateBuffer(vertexbuffer);
        return vertexbuffer;
    }

    private static void bindImmediateBuffer(VertexBufferRef p_231205_) {
        if (p_231205_ != lastImmediateBuffer) {
            p_231205_.bind();
            lastImmediateBuffer = p_231205_;
        }
    }
}
