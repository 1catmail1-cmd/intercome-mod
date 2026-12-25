package com.intercom;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public class IntercomMod implements ModInitializer {
    public static final String MOD_ID = "intercom";
    public static final ResourceKey<PlacedFeature> BREAD_ORE_PLACED =
        ResourceKey.create(Registries.PLACED_FEATURE, id("bread_ore"));

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModSounds.init();
        ModContent.init();
        UseBlockCallback.EVENT.register(DoorLink::onUseBlock);
        BiomeModifications.addFeature(
            BiomeSelectors.foundInOverworld(),
            GenerationStep.Decoration.UNDERGROUND_ORES,
            BREAD_ORE_PLACED
        );
    }
}
