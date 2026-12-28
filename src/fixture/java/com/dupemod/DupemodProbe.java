package com.dupemod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Journalise les recettes chargées et un comptage de blocs autour du spawn.
 */
public final class DupemodProbe {
    private DupemodProbe() {}

    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        dumpRecipe(server, "dupemod:copper_from_stick");
        dumpRecipe(server, "dupemod:copper_ingot_from_smelting_copper_ore");
        dumpRecipe(server, "minecraft:copper_ingot_from_smelting_copper_ore");
        scanSpawn(server.overworld());
    }

    public static void onTagsUpdated(TagsUpdatedEvent event) {
        if (!event.shouldUpdateStaticData()) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        dumpRecipe(server, "dupemod:copper_from_stick");
        dumpRecipe(server, "dupemod:copper_ingot_from_smelting_copper_ore");
    }

    private static void dumpRecipe(MinecraftServer server, String recipeId) {
        ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> key = ResourceKey.create(
                Registries.RECIPE,
                Identifier.parse(recipeId)
        );
        var holder = server.getRecipeManager().byKey(key);
        if (holder.isEmpty()) {
            System.out.println("[DupemodProbe] Recipe absent: " + recipeId);
            return;
        }
        RecipeHolder<?> recipeHolder = holder.get();
        String ingredients = recipeHolder.value().placementInfo().ingredients().stream()
                .map(DupemodProbe::describe)
                .collect(Collectors.joining(", "));
        String result = describeResult(recipeHolder);
        System.out.println("[DupemodProbe] Loaded recipe " + recipeId + " ingredients=[" + ingredients + "] result=" + result);
    }

    private static String describe(Ingredient ingredient) {
        return ingredient.items()
                .map(item -> BuiltInRegistries.ITEM.getKey(item.value()))
                .map(id -> id == null ? "?" : id.toString())
                .collect(Collectors.joining("|"));
    }

    private static String describeResult(RecipeHolder<?> holder) {
        try {
            if (holder.value() instanceof ShapelessRecipe shapeless && shapeless.result() != null) {
                Identifier id = BuiltInRegistries.ITEM.getKey(shapeless.result().create().getItem());
                return id == null ? "?" : id.toString();
            }
            if (holder.value() instanceof SingleItemRecipe cooking) {
                var stack = cooking.assemble(new net.minecraft.world.item.crafting.SingleRecipeInput(net.minecraft.world.item.ItemStack.EMPTY));
                Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                return id == null ? "?" : id.toString();
            }
        } catch (RuntimeException ex) {
            return "unavailable (" + ex.getMessage() + ")";
        }
        return holder.value().getClass().getSimpleName();
    }

    private static void scanSpawn(ServerLevel level) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        String[] tracked = {
                "dupemod:copper_ore",
                "dupemod:deepslate_copper_ore",
                "dupemod:copper_ore_mixed",
                "minecraft:copper_ore",
                "minecraft:deepslate_copper_ore",
                "minecraft:iron_ore"
        };
        for (String id : tracked) {
            counts.put(id, 0);
        }
        BlockPos spawn = level.getRespawnData().globalPos().pos();
        int minY = Math.max(level.getMinY(), -32);
        int maxY = Math.min(level.getMaxY(), 80);
        for (int x = spawn.getX() - 48; x <= spawn.getX() + 48; x++) {
            for (int z = spawn.getZ() - 48; z <= spawn.getZ() + 48; z++) {
                for (int y = minY; y <= maxY; y++) {
                    BlockState state = level.getBlockState(new BlockPos(x, y, z));
                    Block block = state.getBlock();
                    Identifier id = BuiltInRegistries.BLOCK.getKey(block);
                    if (id != null && counts.containsKey(id.toString())) {
                        counts.merge(id.toString(), 1, Integer::sum);
                    }
                }
            }
        }
        System.out.println("[DupemodProbe] Spawn scan " + spawn + " counts=" + counts);
    }
}
