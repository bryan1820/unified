package com.universalunifier.worldgen;

import com.mojang.serialization.MapCodec;
import com.universalunifier.config.UnifierConfig;
import com.universalunifier.core.Ids;
import com.universalunifier.debug.UnifierLog;
import com.universalunifier.unification.UnificationRuntime;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Retire uniquement les placed features dont toutes les cibles d'ore sont des minerais unifiés en double.
 * Une feature mixte est conservée. Les chunks déjà générés ne sont pas modifiés.
 */
public record UnifyOresBiomeModifier() implements BiomeModifier {
    public static final MapCodec<UnifyOresBiomeModifier> CODEC = MapCodec.unit(UnifyOresBiomeModifier::new);

    @Override
    public synchronized void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.REMOVE) {
            return;
        }
        UnifierConfig.Snapshot config = UnificationRuntime.config();
        if (!config.enabled() || !config.unifyWorldgen()) {
            return;
        }
        UnificationRuntime.State state = UnificationRuntime.state();
        if (state.duplicateOres().isEmpty() && state.blockReplacements().isEmpty()) {
            return;
        }

        List<String> neutralized = new ArrayList<>(state.neutralizedFeatures());
        List<String> mixed = new ArrayList<>(state.mixedFeaturesKept());

        for (GenerationStep.Decoration step : GenerationStep.Decoration.values()) {
            List<Holder<PlacedFeature>> features;
            try {
                features = builder.getGenerationSettings().getFeatures(step);
            } catch (RuntimeException ex) {
                continue;
            }
            features.removeIf(holder -> {
                try {
                    Decision decision = inspect(holder, state);
                    String featureId = holder.getRegisteredName();
                    if (decision == Decision.REMOVE_DUPLICATE) {
                        if (!neutralized.contains(featureId)) {
                            neutralized.add(featureId);
                            if (config.mutating()) {
                                UnifierLog.info("Disabled duplicate worldgen feature: {}", featureId);
                            } else {
                                UnifierLog.info("Simulation: would disable duplicate worldgen feature: {}", featureId);
                            }
                        }
                        return config.mutating();
                    }
                    if (decision == Decision.KEEP_MIXED && !mixed.contains(featureId)) {
                        mixed.add(featureId);
                        UnifierLog.warn("Unable to safely modify mixed worldgen feature {} (other resources kept)", featureId);
                    }
                    return false;
                } catch (RuntimeException ex) {
                    UnifierLog.warn("Unable to inspect worldgen feature ({})", ex.getMessage());
                    return false;
                }
            });
        }
        UnificationRuntime.replace(state.withWorldgen(neutralized, mixed));
    }

    private enum Decision {
        KEEP,
        KEEP_MIXED,
        REMOVE_DUPLICATE
    }

    private static Decision inspect(Holder<PlacedFeature> holder, UnificationRuntime.State state) {
        Set<String> oreBlocks = new LinkedHashSet<>();
        boolean sawOre = false;
        boolean sawOther = false;
        for (Holder<ConfiguredFeature<?, ?>> configuredHolder : holder.value().getFeatures().toList()) {
            ConfiguredFeature<?, ?> configured = configuredHolder.value();
            FeatureConfiguration featureConfig = configured.config();
            if (featureConfig instanceof OreConfiguration ore && (configured.feature() == Feature.ORE || configured.feature() == Feature.SCATTERED_ORE)) {
                sawOre = true;
                for (OreConfiguration.TargetBlockState target : ore.targetStates) {
                    Identifier blockId = BuiltInRegistries.BLOCK.getKey(target.state.getBlock());
                    if (blockId != null) {
                        oreBlocks.add(blockId.toString());
                    }
                }
            } else {
                sawOther = true;
            }
        }
        if (!sawOre) {
            return Decision.KEEP;
        }
        boolean anyDuplicate = false;
        boolean anyKept = sawOther;
        for (String blockId : oreBlocks) {
            String normalized = Ids.normalize(blockId);
            if (state.duplicateOres().contains(normalized) || state.blockReplacements().containsKey(normalized)) {
                anyDuplicate = true;
            } else {
                anyKept = true;
            }
        }
        if (anyDuplicate && !anyKept) {
            return Decision.REMOVE_DUPLICATE;
        }
        if (anyDuplicate) {
            return Decision.KEEP_MIXED;
        }
        return Decision.KEEP;
    }

    @Override
    public MapCodec<? extends BiomeModifier> codec() {
        return CODEC;
    }
}
