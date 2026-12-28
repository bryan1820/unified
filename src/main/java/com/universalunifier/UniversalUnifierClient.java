package com.universalunifier;

import com.universalunifier.config.UnifierConfig;
import com.universalunifier.unification.UnificationRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@Mod(value = UniversalUnifier.MOD_ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = UniversalUnifier.MOD_ID, value = Dist.CLIENT)
public class UniversalUnifierClient {
    public UniversalUnifierClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    static void hideDuplicates(BuildCreativeModeTabContentsEvent event) {
        UnifierConfig.Snapshot config = UnificationRuntime.config();
        if (!config.enabled() || !config.hideDuplicatesInCreative() || config.simulationMode()) {
            return;
        }
        event.removeIf(UniversalUnifierClient::isDuplicate, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
    }

    private static boolean isDuplicate(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id != null && UnificationRuntime.isDuplicate(id.toString());
    }
}
