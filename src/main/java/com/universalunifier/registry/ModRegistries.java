package com.universalunifier.registry;

import com.mojang.serialization.MapCodec;
import com.universalunifier.UniversalUnifier;
import com.universalunifier.loot.UnifyLootModifier;
import com.universalunifier.worldgen.UnifyOresBiomeModifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModRegistries {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, UniversalUnifier.NAMESPACE);
    public static final DeferredRegister<MapCodec<? extends BiomeModifier>> BIOME_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, UniversalUnifier.NAMESPACE);

    static {
        LOOT_MODIFIERS.register("unify_duplicates", () -> UnifyLootModifier.CODEC);
        BIOME_MODIFIERS.register("unify_ores", () -> UnifyOresBiomeModifier.CODEC);
    }

    private ModRegistries() {}

    public static void register(IEventBus modBus) {
        LOOT_MODIFIERS.register(modBus);
        BIOME_MODIFIERS.register(modBus);
    }
}
