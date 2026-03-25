package net.alnv.javareforged.LocalPLayerAPI.ref.vertex;

import java.nio.ByteBuffer;
import javax.annotation.Nullable;
import net.alnv.javareforged.LocalPLayerAPI.ref.platform.GlStateManagerRef;
import net.alnv.javareforged.LocalPLayerAPI.ref.systems.RenderSystemRef;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

@OnlyIn(Dist.CLIENT)
public class VertexBufferRef implements AutoCloseable {
    private final VertexBufferRef.Usage usage;
    private int vertexBufferId;
    private int indexBufferId;
    private int arrayObjectId;
    @Nullable
    private VertexFormatRef format;
    @Nullable
    private RenderSystemRef.AutoStorageIndexBuffer sequentialIndices;
    private VertexFormatRef.IndexType indexType;
    private int indexCount;
    private VertexFormatRef.Mode mode;

    public VertexBufferRef(VertexBufferRef.Usage usage) {
        this.usage = usage;
        RenderSystemRef.assertOnRenderThread();
        this.vertexBufferId = GlStateManagerRef._glGenBuffers();
        this.indexBufferId = GlStateManagerRef._glGenBuffers();
        this.arrayObjectId = GlStateManagerRef._glGenVertexArrays();
    }

    public void upload(MeshDataRef meshData) {
        MeshDataRef meshdata = meshData;

        label40: {
            try {
                if (this.isInvalid()) {
                    break label40;
                }

                RenderSystemRef.assertOnRenderThread();
                MeshDataRef.DrawState meshdata$drawstate = meshData.drawState();
                this.format = this.uploadVertexBuffer(meshdata$drawstate, meshData.vertexBuffer());
                this.sequentialIndices = this.uploadIndexBuffer(meshdata$drawstate, meshData.indexBuffer());
                this.indexCount = meshdata$drawstate.indexCount();
                this.indexType = meshdata$drawstate.indexType();
                this.mode = meshdata$drawstate.mode();
            } catch (Throwable throwable1) {
                if (meshData != null) {
                    try {
                        meshdata.close();
                    } catch (Throwable throwable) {
                        throwable1.addSuppressed(throwable);
                    }
                }

                throw throwable1;
            }

            if (meshData != null) {
                meshData.close();
            }

            return;
        }

        if (meshData != null) {
            meshData.close();
        }
    }

    public void uploadIndexBuffer(ByteBufferBuilderRef.Result result) {
        ByteBufferBuilderRef.Result bytebufferbuilder$result = result;

        label40: {
            try {
                if (this.isInvalid()) {
                    break label40;
                }

                RenderSystemRef.assertOnRenderThread();
                GlStateManagerRef._glBindBuffer(34963, this.indexBufferId);
                RenderSystemRef.glBufferData(34963, result.byteBuffer(), this.usage.id);
                this.sequentialIndices = null;
            } catch (Throwable throwable1) {
                if (result != null) {
                    try {
                        bytebufferbuilder$result.close();
                    } catch (Throwable throwable) {
                        throwable1.addSuppressed(throwable);
                    }
                }

                throw throwable1;
            }

            if (result != null) {
                result.close();
            }

            return;
        }

        if (result != null) {
            result.close();
        }
    }

    private VertexFormatRef uploadVertexBuffer(MeshDataRef.DrawState drawState, @Nullable ByteBuffer byteBuffer) {
        boolean flag = false;
        if (!drawState.format().equals(this.format)) {
            if (this.format != null) {
                this.format.clearBufferState();
            }

            GlStateManagerRef._glBindBuffer(34962, this.vertexBufferId);
            drawState.format().setupBufferState();
            flag = true;
        }

        if (byteBuffer != null) {
            if (!flag) {
                GlStateManagerRef._glBindBuffer(34962, this.vertexBufferId);
            }

            RenderSystemRef.glBufferData(34962, byteBuffer, this.usage.id);
        }

        return drawState.format();
    }

    @Nullable
    private RenderSystemRef.AutoStorageIndexBuffer uploadIndexBuffer(MeshDataRef.DrawState drawState, @Nullable ByteBuffer byteBuffer) {
        if (byteBuffer != null) {
            GlStateManagerRef._glBindBuffer(34963, this.indexBufferId);
            RenderSystemRef.glBufferData(34963, byteBuffer, this.usage.id);
            return null;
        } else {
            RenderSystemRef.AutoStorageIndexBuffer rendersystem$autostorageindexbuffer = RenderSystemRef.getSequentialBuffer(drawState.mode());
            if (rendersystem$autostorageindexbuffer != this.sequentialIndices || !rendersystem$autostorageindexbuffer.hasStorage(drawState.indexCount())) {
                rendersystem$autostorageindexbuffer.bind(drawState.indexCount());
            }

            return rendersystem$autostorageindexbuffer;
        }
    }

    public void bind() {
        BufferUploaderRef.invalidate();
        GlStateManagerRef._glBindVertexArray(this.arrayObjectId);
    }

    public static void unbind() {
        BufferUploaderRef.invalidate();
        GlStateManagerRef._glBindVertexArray(0);
    }

    public void draw() {
        RenderSystemRef.drawElements(this.mode.asGLMode, this.indexCount, this.getIndexType().asGLType);
    }

    private VertexFormatRef.IndexType getIndexType() {
        RenderSystemRef.AutoStorageIndexBuffer rendersystem$autostorageindexbuffer = this.sequentialIndices;
        return rendersystem$autostorageindexbuffer != null ? rendersystem$autostorageindexbuffer.type() : this.indexType;
    }

    public void drawWithShader(Matrix4f modelViewMatrix, Matrix4f projectionMatrix, ShaderInstance shader) {
        if (!RenderSystemRef.isOnRenderThread()) {
            RenderSystemRef.recordRenderCall(() -> this._drawWithShader(new Matrix4f(modelViewMatrix), new Matrix4f(projectionMatrix), shader));
        } else {
            this._drawWithShader(modelViewMatrix, projectionMatrix, shader);
        }
    }

    private void _drawWithShader(Matrix4f modelViewMatrix, Matrix4f projectionMatrix, ShaderInstance shader) {
        shader.setDefaultUniforms(com.mojang.blaze3d.vertex.VertexFormat.Mode.valueOf(this.mode.name()), modelViewMatrix, projectionMatrix, Minecraft.getInstance().getWindow());
        shader.apply();
        this.draw();
        shader.clear();
    }

    @Override
    public void close() {
        if (this.vertexBufferId >= 0) {
            RenderSystemRef.glDeleteBuffers(this.vertexBufferId);
            this.vertexBufferId = -1;
        }

        if (this.indexBufferId >= 0) {
            RenderSystemRef.glDeleteBuffers(this.indexBufferId);
            this.indexBufferId = -1;
        }

        if (this.arrayObjectId >= 0) {
            RenderSystemRef.glDeleteVertexArrays(this.arrayObjectId);
            this.arrayObjectId = -1;
        }
    }

    public VertexFormatRef getFormat() {
        return this.format;
    }

    public boolean isInvalid() {
        return this.arrayObjectId == -1;
    }

    @OnlyIn(Dist.CLIENT)
    public static enum Usage {
        STATIC(35044),
        DYNAMIC(35048);

        final int id;

        private Usage(int id) {
            this.id = id;
        }
    }
}


