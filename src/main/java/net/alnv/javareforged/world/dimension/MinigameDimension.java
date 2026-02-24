package net.alnv.javareforged.world.dimension;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import static net.alnv.javareforged.Javareforged.MODID;

public class MinigameDimension {
    // Esta Key debe coincidir con el nombre del archivo JSON en data/javareforged/dimension/minigame.json
    public static final ResourceKey<Level> MINIGAME_KEY = ResourceKey.create(
            Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(MODID, "minigame")
    );
}