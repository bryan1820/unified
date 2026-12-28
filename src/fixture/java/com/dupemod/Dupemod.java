package com.dupemod;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Mod de fixture : second namespace avec les mêmes tags communs que le cuivre vanilla.
 * Chargé uniquement dans les runs de développement, pas dans le jar publié.
 */
@Mod(Dupemod.MOD_ID)
public class Dupemod {
    public static final String MOD_ID = "dupemod";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    public static final DeferredBlock<Block> COPPER_ORE = BLOCKS.registerSimpleBlock(
            "copper_ore",
            properties -> properties.strength(3.0F).requiresCorrectToolForDrops()
    );
    public static final DeferredBlock<Block> DEEPSLATE_COPPER_ORE = BLOCKS.registerSimpleBlock(
            "deepslate_copper_ore",
            properties -> properties.strength(4.5F).requiresCorrectToolForDrops()
    );
    public static final DeferredBlock<Block> COPPER_ORE_MIXED = BLOCKS.registerSimpleBlock(
            "copper_ore_mixed",
            properties -> properties.strength(3.0F).requiresCorrectToolForDrops()
    );

    public static final DeferredItem<Item> COPPER_INGOT = ITEMS.registerSimpleItem("copper_ingot");
    public static final DeferredItem<BlockItem> COPPER_ORE_ITEM = ITEMS.registerSimpleBlockItem(COPPER_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_COPPER_ORE_ITEM = ITEMS.registerSimpleBlockItem(DEEPSLATE_COPPER_ORE);
    public static final DeferredItem<BlockItem> COPPER_ORE_MIXED_ITEM = ITEMS.registerSimpleBlockItem(COPPER_ORE_MIXED);

    public Dupemod(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        NeoForge.EVENT_BUS.addListener(DupemodProbe::onServerStarted);
        NeoForge.EVENT_BUS.addListener(DupemodProbe::onTagsUpdated);
    }
}
