package net.alnv.javareforged.playerdata;

import net.alnv.javareforged.Javareforged;
import net.alnv.javareforged.util.LegacyPlayerColors;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = Javareforged.MODID)
public final class PlayerProfileDataManager {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Javareforged.MODID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PlayerProfileData>> PLAYER_PROFILE =
            ATTACHMENTS.register("player_profile", () -> AttachmentType.builder(() -> PlayerProfileData.DEFAULT)
                    .serialize(PlayerProfileData.CODEC)
                    .copyOnDeath()
                    .sync(PlayerProfileData.STREAM_CODEC)
                    .build());

    private static final String DATA_FILE_NAME = "player_profile_data";

    private PlayerProfileDataManager() {
    }

    public static PlayerProfileData get(Player player) {
        return player.getData(PLAYER_PROFILE);
    }

    public static int getLegacyColor(Player player) {
        return get(player).legacyColorRgb();
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ensureProfile(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ensureProfile(player);
        }
    }

    private static PlayerProfileData ensureProfile(ServerPlayer player) {
        PlayerProfileStore store = PlayerProfileStore.get(player.serverLevel());
        PlayerProfileData current = player.getExistingDataOrNull(PLAYER_PROFILE);
        PlayerProfileData resolved = store.resolve(player.getUUID(), current);
        if (!resolved.equals(current)) {
            player.setData(PLAYER_PROFILE, resolved);
        }
        return resolved;
    }

    private static final class PlayerProfileStore extends SavedData {
        private static final String PLAYERS_TAG = "players";
        private static final String UUID_TAG = "uuid";
        private static final String LEGACY_COLOR_INDEX_TAG = "legacyColorIndex";
        private static final Factory<PlayerProfileStore> FACTORY = new Factory<>(PlayerProfileStore::new, PlayerProfileStore::load);

        private final Map<UUID, PlayerProfileData> profiles = new HashMap<>();

        private static PlayerProfileStore get(ServerLevel level) {
            return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_FILE_NAME);
        }

        private static PlayerProfileStore load(CompoundTag tag, HolderLookup.Provider registries) {
            PlayerProfileStore store = new PlayerProfileStore();
            ListTag players = tag.getList(PLAYERS_TAG, Tag.TAG_COMPOUND);
            for (Tag entryTag : players) {
                CompoundTag entry = (CompoundTag) entryTag;
                if (!entry.hasUUID(UUID_TAG)) {
                    continue;
                }

                int legacyColorIndex = entry.getInt(LEGACY_COLOR_INDEX_TAG);
                if (legacyColorIndex < 0) {
                    continue;
                }

                store.profiles.put(entry.getUUID(UUID_TAG), PlayerProfileData.DEFAULT.withLegacyColorIndex(legacyColorIndex));
            }
            return store;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag players = new ListTag();
            for (Map.Entry<UUID, PlayerProfileData> entry : this.profiles.entrySet()) {
                PlayerProfileData profile = entry.getValue();
                if (!profile.hasLegacyColor()) {
                    continue;
                }

                CompoundTag playerTag = new CompoundTag();
                playerTag.putUUID(UUID_TAG, entry.getKey());
                playerTag.putInt(LEGACY_COLOR_INDEX_TAG, profile.resolvedLegacyColorIndex());
                players.add(playerTag);
            }
            tag.put(PLAYERS_TAG, players);
            return tag;
        }

        private PlayerProfileData resolve(UUID playerId, @Nullable PlayerProfileData attachmentData) {
            PlayerProfileData stored = this.profiles.get(playerId);
            if (stored != null) {
                return stored;
            }

            if (attachmentData != null && attachmentData.hasLegacyColor()) {
                PlayerProfileData normalized = attachmentData.withLegacyColorIndex(attachmentData.legacyColorIndex());
                this.profiles.put(playerId, normalized);
                this.setDirty();
                return normalized;
            }

            PlayerProfileData created = PlayerProfileData.DEFAULT.withLegacyColorIndex(findAvailableColorIndex(playerId));
            this.profiles.put(playerId, created);
            this.setDirty();
            return created;
        }

        private int findAvailableColorIndex(UUID playerId) {
            boolean[] used = new boolean[LegacyPlayerColors.size()];
            for (PlayerProfileData profile : this.profiles.values()) {
                if (profile.hasLegacyColor()) {
                    used[profile.resolvedLegacyColorIndex()] = true;
                }
            }

            for (int i = 0; i < used.length; i++) {
                if (!used[i]) {
                    return i;
                }
            }

            return Math.floorMod(playerId.hashCode(), LegacyPlayerColors.size());
        }
    }
}
