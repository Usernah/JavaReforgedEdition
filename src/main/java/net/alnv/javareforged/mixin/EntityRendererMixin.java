package net.alnv.javareforged.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientHostRuntime;
import net.alnv.javareforged.LocalPLayerAPI.context.ClientRuntimeStateAccess;
import net.alnv.javareforged.playerdata.PlayerProfileDataManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<T extends Entity> {
    @Unique
    private static final double JAVAREFORGED$COLOR_FILL_DISTANCE_SQR = 16.0D * 16.0D;
    @Unique
    private static final float JAVAREFORGED$TEXT_SCALE = 0.025F;
    @Unique
    private static final float JAVAREFORGED$FRAME_PADDING = 3.0F;
    @Unique
    private static final float JAVAREFORGED$FRAME_THICKNESS = 1.0F;
    @Unique
    private static final int JAVAREFORGED$FAR_FILL_ALPHA = 0x96;
    @Unique
    private static final float JAVAREFORGED$DISCRETE_ALPHA_SCALE = 0.72F;
    @Unique
    private static final int JAVAREFORGED$SEE_THROUGH_BORDER_ALPHA = 0x70;
    @Unique
    private static final int JAVAREFORGED$NORMAL_BORDER_ALPHA = 0xD0;
    @Unique
    private static final int JAVAREFORGED$DISCRETE_BORDER_ALPHA = 0x58;

    @Shadow
    @Final
    protected EntityRenderDispatcher entityRenderDispatcher;

    @Shadow
    public abstract Font getFont();

    @Inject(method = "renderNameTag", at = @At("HEAD"), cancellable = true)
    private void javareforged$renderLegacyPlayerNameTag(
            T entity,
            Component displayName,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick,
            CallbackInfo ci
    ) {
        if (!(entity instanceof Player player)) {
            return;
        }

        Vec3 anchor = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getViewYRot(partialTick));
        if (anchor == null) {
            return;
        }

        boolean seeThrough = !entity.isDiscrete();
        int lineY = "deadmau5".equals(displayName.getString()) ? -10 : 0;
        Font font = this.getFont();
        int textWidth = font.width(displayName);
        float textX = (float)(-textWidth / 2);
        int playerColor = PlayerProfileDataManager.getLegacyColor(player);
        double distanceSqr = this.entityRenderDispatcher.distanceToSqr(entity);

        poseStack.pushPose();
        poseStack.translate(anchor.x, anchor.y + 0.5D, anchor.z);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.scale(JAVAREFORGED$TEXT_SCALE, -JAVAREFORGED$TEXT_SCALE, JAVAREFORGED$TEXT_SCALE);

        Matrix4f matrix = poseStack.last().pose();
        this.javareforged$renderLegacyFrame(font, matrix, bufferSource, packedLight, seeThrough, textX, lineY, textWidth, playerColor, distanceSqr);
        font.drawInBatch(
                displayName,
                textX,
                (float) lineY,
                553648127,
                false,
                matrix,
                bufferSource,
                seeThrough ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL,
                0,
                packedLight
        );
        if (seeThrough) {
            font.drawInBatch(displayName, textX, (float) lineY, -1, false, matrix, bufferSource, Font.DisplayMode.NORMAL, 0, packedLight);
        }

        poseStack.popPose();
        ci.cancel();
    }

    @Unique
    private void javareforged$renderLegacyFrame(
            Font font,
            Matrix4f matrix,
            MultiBufferSource bufferSource,
            int packedLight,
            boolean seeThrough,
            float textX,
            float lineY,
            int textWidth,
            int playerColor,
            double distanceSqr
    ) {
        BakedGlyph whiteGlyph = ((FontAccessor) font).javareforged$getFontSet(Style.DEFAULT_FONT).whiteGlyph();
        float left = textX - JAVAREFORGED$FRAME_PADDING;
        float right = textX + textWidth + JAVAREFORGED$FRAME_PADDING;
        float top = lineY - 2.0F;
        float bottom = lineY + 10.0F;
        float innerLeft = left + JAVAREFORGED$FRAME_THICKNESS;
        float innerRight = right - JAVAREFORGED$FRAME_THICKNESS;
        float innerTop = top + JAVAREFORGED$FRAME_THICKNESS;
        float innerBottom = bottom - JAVAREFORGED$FRAME_THICKNESS;

        int fillRgb = distanceSqr >= JAVAREFORGED$COLOR_FILL_DISTANCE_SQR ? playerColor : 0x000000;
        int backgroundAlpha = this.javareforged$resolveBackgroundAlpha(distanceSqr, seeThrough);

        if (seeThrough) {
            VertexConsumer seeThroughBuffer = bufferSource.getBuffer(whiteGlyph.renderType(Font.DisplayMode.SEE_THROUGH));
            int fillColor = this.javareforged$withAlpha(fillRgb, backgroundAlpha);
            int seeThroughBorder = this.javareforged$withAlpha(playerColor, JAVAREFORGED$SEE_THROUGH_BORDER_ALPHA);

            this.javareforged$renderRect(whiteGlyph, matrix, seeThroughBuffer, packedLight, innerLeft, innerTop, innerRight, innerBottom, fillColor);
            this.javareforged$renderFrameBorder(whiteGlyph, matrix, seeThroughBuffer, packedLight, left, top, right, bottom, innerTop, innerBottom, seeThroughBorder);

            VertexConsumer normalBuffer = bufferSource.getBuffer(whiteGlyph.renderType(Font.DisplayMode.NORMAL));
            int normalBorder = this.javareforged$withAlpha(playerColor, JAVAREFORGED$NORMAL_BORDER_ALPHA);
            this.javareforged$renderFrameBorder(whiteGlyph, matrix, normalBuffer, packedLight, left, top, right, bottom, innerTop, innerBottom, normalBorder);
            return;
        }

        VertexConsumer normalBuffer = bufferSource.getBuffer(whiteGlyph.renderType(Font.DisplayMode.NORMAL));
        int fillColor = this.javareforged$withAlpha(fillRgb, backgroundAlpha);
        int borderColor = this.javareforged$withAlpha(playerColor, JAVAREFORGED$DISCRETE_BORDER_ALPHA);
        this.javareforged$renderRect(whiteGlyph, matrix, normalBuffer, packedLight, innerLeft, innerTop, innerRight, innerBottom, fillColor);
        this.javareforged$renderFrameBorder(whiteGlyph, matrix, normalBuffer, packedLight, left, top, right, bottom, innerTop, innerBottom, borderColor);
    }

    @Unique
    private int javareforged$resolveBackgroundAlpha(double distanceSqr, boolean seeThrough) {
        float vanillaOpacity = Minecraft.getInstance().options.getBackgroundOpacity(0.25F);
        int vanillaAlpha = Mth.clamp((int) (vanillaOpacity * 255.0F), 0, 255);
        int resolved = distanceSqr >= JAVAREFORGED$COLOR_FILL_DISTANCE_SQR
                ? Math.max(vanillaAlpha, JAVAREFORGED$FAR_FILL_ALPHA)
                : vanillaAlpha;
        if (!seeThrough) {
            resolved = Mth.clamp((int) (resolved * JAVAREFORGED$DISCRETE_ALPHA_SCALE), 0, 255);
        }
        return resolved;
    }

    @Unique
    private int javareforged$withAlpha(int rgb, int alpha) {
        return (alpha & 255) << 24 | rgb & 0xFFFFFF;
    }

    @Unique
    private void javareforged$renderFrameBorder(
            BakedGlyph whiteGlyph,
            Matrix4f matrix,
            VertexConsumer buffer,
            int packedLight,
            float left,
            float top,
            float right,
            float bottom,
            float innerTop,
            float innerBottom,
            int color
    ) {
        this.javareforged$renderRect(whiteGlyph, matrix, buffer, packedLight, left, top, right, top + JAVAREFORGED$FRAME_THICKNESS, color);
        this.javareforged$renderRect(whiteGlyph, matrix, buffer, packedLight, left, bottom - JAVAREFORGED$FRAME_THICKNESS, right, bottom, color);
        this.javareforged$renderRect(whiteGlyph, matrix, buffer, packedLight, left, innerTop, left + JAVAREFORGED$FRAME_THICKNESS, innerBottom, color);
        this.javareforged$renderRect(whiteGlyph, matrix, buffer, packedLight, right - JAVAREFORGED$FRAME_THICKNESS, innerTop, right, innerBottom, color);
    }

    @Unique
    private void javareforged$renderRect(
            BakedGlyph whiteGlyph,
            Matrix4f matrix,
            VertexConsumer buffer,
            int packedLight,
            float left,
            float top,
            float right,
            float bottom,
            int color
    ) {
        float alpha = (float) (color >> 24 & 255) / 255.0F;
        float red = (float) (color >> 16 & 255) / 255.0F;
        float green = (float) (color >> 8 & 255) / 255.0F;
        float blue = (float) (color & 255) / 255.0F;
        // Vanilla text effects use bottom -> top ordering here.
        whiteGlyph.renderEffect(new BakedGlyph.Effect(left, bottom, right, top, 0.01F, red, green, blue, alpha), matrix, buffer, packedLight);
    }
}
