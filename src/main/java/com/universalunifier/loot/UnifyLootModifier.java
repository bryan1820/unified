package com.universalunifier.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.universalunifier.config.UnifierConfig;
import com.universalunifier.debug.UnifierLog;
import com.universalunifier.unification.UnificationRuntime;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Neutralise les drops non canoniques après tirage de n'importe quelle loot table.
 * Couvre blocs, mobs, coffres et autres tables passant par le système GLM.
 */
public final class UnifyLootModifier extends LootModifier {
    public static final MapCodec<UnifyLootModifier> CODEC = RecordCodecBuilder.mapCodec(instance ->
            codecStart(instance).apply(instance, UnifyLootModifier::new));

    public UnifyLootModifier(LootItemCondition[] conditions, int priority) {
        super(conditions, priority);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        UnifierConfig.Snapshot config = UnificationRuntime.config();
        if (!config.enabled() || !config.unifyLoot()) {
            return generatedLoot;
        }
        int converted = 0;
        for (int i = 0; i < generatedLoot.size(); i++) {
            ItemStack stack = generatedLoot.get(i);
            ItemStack unified = unify(stack, config);
            if (unified != stack) {
                generatedLoot.set(i, unified);
                converted++;
                Identifier from = BuiltInRegistries.ITEM.getKey(stack.getItem());
                Identifier to = BuiltInRegistries.ITEM.getKey(unified.getItem());
                UnifierLog.info("Converted loot drop {} -> {}", from, to);
            } else if (config.simulationMode() && isDuplicateDrop(stack)) {
                Identifier from = BuiltInRegistries.ITEM.getKey(stack.getItem());
                UnifierLog.info("Simulation: would convert loot drop {} -> {}", from, UnificationRuntime.canonicalOf(from.toString()));
            }
        }
        if (converted > 0) {
            UnificationRuntime.replace(UnificationRuntime.state().withLoot(UnificationRuntime.state().lootRewrites() + converted));
        }
        return generatedLoot;
    }

    public static ItemStack unify(ItemStack stack, UnifierConfig.Snapshot config) {
        if (stack == null || stack.isEmpty()) {
            return stack;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null) {
            return stack;
        }
        String canonical = UnificationRuntime.canonicalOf(id.toString());
        if (canonical.equals(id.toString())) {
            return stack;
        }
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(canonical));
        if (item == null) {
            return stack;
        }
        if (config.simulationMode()) {
            return stack;
        }
        return stack.transmuteCopy(item);
    }

    private static boolean isDuplicateDrop(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && UnificationRuntime.isDuplicate(id.toString());
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
