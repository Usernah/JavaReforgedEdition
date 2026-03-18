package net.alnv.javareforged.playerdata;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.alnv.javareforged.util.LegacyPlayerColors;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record PlayerProfileData(int legacyColorIndex) {
    public static final int UNASSIGNED_COLOR_INDEX = -1;
    public static final PlayerProfileData DEFAULT = new PlayerProfileData(UNASSIGNED_COLOR_INDEX);
    public static final Codec<PlayerProfileData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("legacyColorIndex", UNASSIGNED_COLOR_INDEX).forGetter(PlayerProfileData::legacyColorIndex)
    ).apply(instance, PlayerProfileData::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerProfileData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            PlayerProfileData::legacyColorIndex,
            PlayerProfileData::new
    );

    public boolean hasLegacyColor() {
        return legacyColorIndex >= 0;
    }

    public PlayerProfileData withLegacyColorIndex(int colorIndex) {
        return new PlayerProfileData(Math.floorMod(colorIndex, LegacyPlayerColors.size()));
    }

    public int resolvedLegacyColorIndex() {
        return hasLegacyColor() ? Math.floorMod(legacyColorIndex, LegacyPlayerColors.size()) : 0;
    }

    public int legacyColorRgb() {
        return LegacyPlayerColors.get(resolvedLegacyColorIndex());
    }
}
