package com.universalunifier;

import com.universalunifier.command.UnifierCommands;
import com.universalunifier.config.UnifierConfig;
import com.universalunifier.debug.UnifierLog;
import com.universalunifier.detection.ReloadContext;
import com.universalunifier.detection.ResourceDetector;
import com.universalunifier.detection.UnifierReloadListener;
import com.universalunifier.loot.UnifyLootModifier;
import com.universalunifier.recipes.RecipeUnifier;
import com.universalunifier.registry.ModRegistries;
import com.universalunifier.tags.GeneratedPack;
import com.universalunifier.unification.UnificationRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.resource.VanillaServerListeners;

@Mod(UniversalUnifier.MOD_ID)
public class UniversalUnifier {
    public static final String MOD_ID = "universal_unifier";
    public static final String NAMESPACE = "universalunifier";

    public UniversalUnifier(IEventBus modBus, ModContainer container) {
        ModRegistries.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, UnifierConfig.GENERAL_SPEC, "universalunifier/general.toml");
        container.registerConfig(ModConfig.Type.COMMON, UnifierConfig.PRIORITIES_SPEC, "universalunifier/priorities.toml");
        container.registerConfig(ModConfig.Type.COMMON, UnifierConfig.RESOURCES_SPEC, "universalunifier/resources.toml");
        container.registerConfig(ModConfig.Type.COMMON, UnifierConfig.BLACKLIST_SPEC, "universalunifier/blacklist.toml");
        container.registerConfig(ModConfig.Type.COMMON, UnifierConfig.WHITELIST_SPEC, "universalunifier/whitelist.toml");
        container.registerConfig(ModConfig.Type.COMMON, UnifierConfig.CATEGORIES_SPEC, "universalunifier/categories.toml");

        modBus.addListener(this::onConfigReload);
        modBus.addListener(GeneratedPack::addPackFinder);

        NeoForge.EVENT_BUS.addListener(this::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(RecipeUnifier::onModifyRecipes);
        NeoForge.EVENT_BUS.addListener(UnifierCommands::register);
        NeoForge.EVENT_BUS.addListener(this::onTagsUpdated);
        NeoForge.EVENT_BUS.addListener(this::onServerStarted);
        NeoForge.EVENT_BUS.addListener(this::onServerStopped);
        NeoForge.EVENT_BUS.addListener(this::onLootTableLoad);
        NeoForge.EVENT_BUS.addListener(this::onPickup);

        UnifierLog.info("Universal Ore Unifier initialisé");
    }

    private void onConfigReload(ModConfigEvent.Reloading event) {
        UnifierLog.info("Config rechargée ({}). Utilisez /unifier reload pour réappliquer recettes, loot et worldgen.", event.getConfig().getFileName());
    }

    private void onAddReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(UnifierReloadListener.ID, UnifierReloadListener.INSTANCE);
        event.addDependency(UnifierReloadListener.ID, VanillaServerListeners.RECIPES);
    }

    private void onTagsUpdated(TagsUpdatedEvent event) {
        if (!event.shouldUpdateStaticData()) {
            return;
        }
        UnifierConfig.Snapshot config = UnificationRuntime.config();
        UnificationRuntime.State previous = UnificationRuntime.state();
        UnificationRuntime.State rescanned = ResourceDetector.detect(ReloadContext.resources(), ReloadContext.tags(), config);
        UnificationRuntime.replace(rescanned.withRecipes(previous.rewrittenRecipes(), previous.disabledRecipes(), previous.warnings())
                .withWorldgen(previous.neutralizedFeatures(), previous.mixedFeaturesKept())
                .withLoot(previous.lootRewrites()));
        GeneratedPack.write(UnificationRuntime.state(), config);
        if (config.debug()) {
            UnifierLog.debug("Tags mis à jour, {} groupe(s)", UnificationRuntime.state().groups().size());
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            dumpLoadedRecipes(server);
        }
    }

    private void onServerStopped(ServerStoppedEvent event) {
        ReloadContext.clear();
        UnificationRuntime.replace(UnificationRuntime.State.empty());
    }

    private void onServerStarted(ServerStartedEvent event) {
        UnifierConfig.Snapshot config = UnificationRuntime.config();
        if (config.logStartupReport()) {
            UnifierLog.info("{}", UnificationRuntime.state().report());
        }
        dumpLoadedRecipes(event.getServer());
    }

    private void dumpLoadedRecipes(MinecraftServer server) {
        for (String recipeId : UnificationRuntime.state().rewrittenRecipes()) {
            var key = net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.RECIPE,
                    Identifier.parse(recipeId)
            );
            var holder = server.getRecipeManager().byKey(key);
            if (holder.isEmpty()) {
                UnifierLog.info("Loaded recipe {} : absent after unification", recipeId);
                continue;
            }
            var recipe = holder.get().value();
            String ingredients = recipe.placementInfo().ingredients().stream()
                    .flatMap(ingredient -> ingredient.items())
                    .map(item -> BuiltInRegistries.ITEM.getKey(item.value()))
                    .map(id -> id == null ? "?" : id.toString())
                    .distinct()
                    .reduce((left, right) -> left + ", " + right)
                    .orElse("");
            String result = describeResult(recipe);
            UnifierLog.info("Loaded recipe {} ingredients=[{}] result={}", recipeId, ingredients, result);
        }
    }

    private static String describeResult(net.minecraft.world.item.crafting.Recipe<?> recipe) {
        try {
            if (recipe instanceof net.minecraft.world.item.crafting.SingleItemRecipe cooking) {
                var stack = cooking.assemble(new net.minecraft.world.item.crafting.SingleRecipeInput(net.minecraft.world.item.ItemStack.EMPTY));
                Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                return id == null ? "?" : id.toString();
            }
            if (recipe instanceof net.minecraft.world.item.crafting.ShapelessRecipe shapeless && shapeless.result() != null) {
                var stack = shapeless.result().create();
                Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                return id == null ? "?" : id.toString();
            }
        } catch (RuntimeException ex) {
            return "unavailable (" + ex.getMessage() + ")";
        }
        return recipe.getClass().getSimpleName();
    }

    private void onLootTableLoad(LootTableLoadEvent event) {
        // Diagnostic uniquement : la table désérialisée n'est pas réécrite ici.
        // La neutralisation gameplay des drops est faite par UnifyLootModifier.
        if (UnificationRuntime.config().debug()) {
            UnifierLog.debug("Loot table loaded: {}", event.getName());
        }
    }

    private void onPickup(ItemEntityPickupEvent.Post event) {
        UnifierConfig.Snapshot config = UnificationRuntime.config();
        if (!config.enabled() || !config.convertOnPickup() || event.getPlayer().level().isClientSide()) {
            return;
        }
        Inventory inventory = event.getPlayer().getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (id == null || !UnificationRuntime.isDuplicate(id.toString())) {
                continue;
            }
            if (config.simulationMode()) {
                UnifierLog.info("Simulation: would convert picked item {}", id);
                continue;
            }
            inventory.setItem(slot, UnifyLootModifier.unify(stack, config));
        }
    }
}
