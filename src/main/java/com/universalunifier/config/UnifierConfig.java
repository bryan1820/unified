package com.universalunifier.config;

import com.universalunifier.core.PriorityMaps;
import com.universalunifier.core.TagPath;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Six fichiers TOML sous {@code config/universalunifier/}.
 * Les commentaires et exemples sont fournis via {@link ModConfigSpec.Builder#comment(String...)}.
 */
public final class UnifierConfig {
    public static final ModConfigSpec GENERAL_SPEC;
    public static final ModConfigSpec PRIORITIES_SPEC;
    public static final ModConfigSpec RESOURCES_SPEC;
    public static final ModConfigSpec BLACKLIST_SPEC;
    public static final ModConfigSpec WHITELIST_SPEC;
    public static final ModConfigSpec CATEGORIES_SPEC;

    public static final General GENERAL;
    public static final Priorities PRIORITIES;
    public static final Resources RESOURCES;
    public static final Blacklist BLACKLIST;
    public static final Whitelist WHITELIST;
    public static final Categories CATEGORIES;

    static {
        var generalPair = new ModConfigSpec.Builder().configure(General::new);
        GENERAL = generalPair.getLeft();
        GENERAL_SPEC = generalPair.getRight();

        var prioritiesPair = new ModConfigSpec.Builder().configure(Priorities::new);
        PRIORITIES = prioritiesPair.getLeft();
        PRIORITIES_SPEC = prioritiesPair.getRight();

        var resourcesPair = new ModConfigSpec.Builder().configure(Resources::new);
        RESOURCES = resourcesPair.getLeft();
        RESOURCES_SPEC = resourcesPair.getRight();

        var blacklistPair = new ModConfigSpec.Builder().configure(Blacklist::new);
        BLACKLIST = blacklistPair.getLeft();
        BLACKLIST_SPEC = blacklistPair.getRight();

        var whitelistPair = new ModConfigSpec.Builder().configure(Whitelist::new);
        WHITELIST = whitelistPair.getLeft();
        WHITELIST_SPEC = whitelistPair.getRight();

        var categoriesPair = new ModConfigSpec.Builder().configure(Categories::new);
        CATEGORIES = categoriesPair.getLeft();
        CATEGORIES_SPEC = categoriesPair.getRight();
    }

    private UnifierConfig() {}

    public static Snapshot snapshot() {
        return Snapshot.capture();
    }

    public static final class General {
        public final ModConfigSpec.BooleanValue enabled;
        public final ModConfigSpec.BooleanValue unifyRecipes;
        public final ModConfigSpec.BooleanValue unifyLoot;
        public final ModConfigSpec.BooleanValue unifyWorldgen;
        public final ModConfigSpec.BooleanValue enrichTags;
        public final ModConfigSpec.BooleanValue hideDuplicatesInViewers;
        public final ModConfigSpec.BooleanValue convertOnPickup;
        public final ModConfigSpec.BooleanValue hideDuplicatesInCreative;
        public final ModConfigSpec.BooleanValue removeDuplicateRecipes;
        public final ModConfigSpec.BooleanValue simulationMode;
        public final ModConfigSpec.BooleanValue debug;
        public final ModConfigSpec.BooleanValue logStartupReport;

        private General(ModConfigSpec.Builder builder) {
            builder.comment(
                    "Universal Ore Unifier — configuration générale.",
                    "Un rechargement de fichier met à jour ces valeurs. Les recettes, tags, loot et worldgen",
                    "nécessitent ensuite /unifier reload ou /reload pour être réappliqués."
            ).push("general");
            enabled = builder.comment("Active l'unification. false = le mod ne modifie rien.").define("enabled", true);
            unifyRecipes = builder.comment("Réécrit les recettes data-driven pour utiliser l'item canonique.").define("unify_recipes", true);
            unifyLoot = builder.comment("Remplace les drops non canoniques via un Global Loot Modifier.").define("unify_loot", true);
            unifyWorldgen = builder.comment("Empêche la génération des minerais en double dans les nouveaux chunks.").define("unify_worldgen", true);
            enrichTags = builder.comment("Ajoute les items équivalents dans les tags canoniques c:<categorie>/<materiau>.").define("enrich_tags", true);
            hideDuplicatesInViewers = builder.comment(
                    "Ajoute les doublons au tag c:hidden_from_recipe_viewers (JEI/REI s'ils le respectent).",
                    "Ceci ne remplace PAS l'unification gameplay."
            ).define("hide_duplicates_in_recipe_viewers", true);
            convertOnPickup = builder.comment("Convertit un drop non canonique en item canonique au ramassage.").define("convert_on_pickup", true);
            hideDuplicatesInCreative = builder.comment("Retire les items non canoniques des onglets créatifs côté client.").define("hide_duplicates_in_creative", true);
            removeDuplicateRecipes = builder.comment(
                    "Après réécriture, désactive les recettes devenues identiques (condition neoforge:never).",
                    "La recette d'origine n'est pas effacée du datapack."
            ).define("remove_duplicate_recipes", true);
            simulationMode = builder.comment("true = calcule et journalise les changements sans rien modifier.").define("simulation_mode", false);
            debug = builder.comment("Logs détaillés.").define("debug", false);
            logStartupReport = builder.comment("Affiche le rapport d'unification au démarrage du serveur.").define("log_startup_report", true);
            builder.pop();
        }
    }

    public static final class Priorities {
        public final ModConfigSpec.ConfigValue<List<? extends String>> modPriorities;
        public final ModConfigSpec.ConfigValue<List<? extends String>> tagPriorities;
        public final ModConfigSpec.IntValue defaultModPriority;
        public final ModConfigSpec.IntValue defaultTagPriority;

        private Priorities(ModConfigSpec.Builder builder) {
            builder.comment(
                    "Priorités de sélection canonique.",
                    "Format : identifiant=entier. Plus la valeur est haute, plus l'entrée est préférée.",
                    "Exemple : minecraft=100, create=90, mekanism=80, thermal=70, autres=50."
            ).push("priorities");
            modPriorities = builder.comment(
                    "Priorité des mods. Exemple :",
                    "\"minecraft=100\"",
                    "\"create=90\"",
                    "\"mekanism=80\"",
                    "\"thermal=70\""
            ).defineListAllowEmpty("mod_priorities",
                    List.of("minecraft=100", "create=90", "mekanism=80", "thermal=70"),
                    () -> "modid=50",
                    o -> o instanceof String);
            tagPriorities = builder.comment(
                    "Priorité des namespaces de tags. Exemple : \"c=100\", \"forge=90\"."
            ).defineListAllowEmpty("tag_namespace_priorities",
                    List.of("c=100", "forge=90", "minecraft=80"),
                    () -> "c=100",
                    o -> o instanceof String);
            defaultModPriority = builder.comment("Priorité des mods non listés.").defineInRange("default_mod_priority", 50, 0, 10000);
            defaultTagPriority = builder.comment("Priorité des namespaces de tags non listés.").defineInRange("default_tag_priority", 50, 0, 10000);
            builder.pop();
        }
    }

    public static final class Resources {
        public final ModConfigSpec.ConfigValue<List<? extends String>> canonicalItems;
        public final ModConfigSpec.ConfigValue<List<? extends String>> resourcePriorities;
        public final ModConfigSpec.ConfigValue<List<? extends String>> itemPriorities;
        public final ModConfigSpec.ConfigValue<List<? extends String>> aliases;

        private Resources(ModConfigSpec.Builder builder) {
            builder.comment(
                    "Choix manuels par ressource.",
                    "canonical_items : categorie/materiau=item  (priorité la plus forte).",
                    "Exemple : \"ingots/copper=create:copper_ingot\"",
                    "resource_priorities : materiau=mod préféré ou materiau=entier.",
                    "Exemple : \"copper=create\" ou \"copper=80\"",
                    "item_priorities : item=entier. Après le choix explicite, c'est la priorité la plus forte.",
                    "aliases : tag_ou_materiau_alternatif=materiau_canonique. Ne jamais aliaser deux matériaux distincts sans le vouloir."
            ).push("resources");
            canonicalItems = builder.defineListAllowEmpty("canonical_items",
                    List.of("# exemple : ingots/copper=create:copper_ingot"),
                    () -> "ingots/copper=minecraft:copper_ingot",
                    o -> o instanceof String);
            resourcePriorities = builder.defineListAllowEmpty("resource_priorities",
                    List.of("# exemple : copper=80"),
                    () -> "copper=50",
                    o -> o instanceof String);
            itemPriorities = builder.defineListAllowEmpty("item_priorities",
                    List.of("# exemple : create:copper_ingot=95"),
                    () -> "minecraft:copper_ingot=100",
                    o -> o instanceof String);
            aliases = builder.defineListAllowEmpty("aliases",
                    List.of("# exemple : ingots/cuprum=copper"),
                    () -> "ingots/cuprum=copper",
                    o -> o instanceof String);
            builder.pop();
        }
    }

    public static final class Blacklist {
        public final ModConfigSpec.ConfigValue<List<? extends String>> resources;
        public final ModConfigSpec.ConfigValue<List<? extends String>> mods;
        public final ModConfigSpec.ConfigValue<List<? extends String>> items;
        public final ModConfigSpec.ConfigValue<List<? extends String>> recipes;

        private Blacklist(ModConfigSpec.Builder builder) {
            builder.comment("Exclusions. Une entrée blacklistée n'est jamais unifiée.").push("blacklist");
            resources = builder.comment("Matériaux exclus. Exemple : \"netherite\", \"copper\".").defineListAllowEmpty("resources", List.of(), () -> "netherite", o -> o instanceof String);
            mods = builder.comment("Mods exclus. Exemple : \"thermal\".").defineListAllowEmpty("mods", List.of(), () -> "thermal", o -> o instanceof String);
            items = builder.comment("Items exclus. Exemple : \"thermal:copper_ingot\".").defineListAllowEmpty("items", List.of(), () -> "thermal:copper_ingot", o -> o instanceof String);
            recipes = builder.comment("Recettes à ne jamais réécrire. Exemple : \"thermal:machine_frame\".").defineListAllowEmpty("recipes", List.of(), () -> "thermal:machine_frame", o -> o instanceof String);
            builder.pop();
        }
    }

    public static final class Whitelist {
        public final ModConfigSpec.ConfigValue<List<? extends String>> resources;
        public final ModConfigSpec.ConfigValue<List<? extends String>> mods;

        private Whitelist(ModConfigSpec.Builder builder) {
            builder.comment(
                    "Si une liste n'est pas vide, seuls ces éléments participent à l'unification.",
                    "Laisser vide pour autoriser tout ce qui n'est pas blacklisté."
            ).push("whitelist");
            resources = builder.comment("Matériaux autorisés. Exemple : \"copper\".").defineListAllowEmpty("resources", List.of(), () -> "copper", o -> o instanceof String);
            mods = builder.comment("Mods autorisés. Minecraft reste toujours candidat. Exemple : \"create\".").defineListAllowEmpty("mods", List.of(), () -> "create", o -> o instanceof String);
            builder.pop();
        }
    }

    public static final class Categories {
        public final ModConfigSpec.BooleanValue enabled;
        public final ModConfigSpec.ConfigValue<List<? extends String>> enabledCategories;
        public final ModConfigSpec.ConfigValue<List<? extends String>> disabledCategories;

        private Categories(ModConfigSpec.Builder builder) {
            builder.comment(
                    "Catégories de tags unifiées. Le premier segment du chemin de tag, par exemple ingots dans c:ingots/copper."
            ).push("categories");
            enabled = builder.define("enabled", true);
            enabledCategories = builder.defineListAllowEmpty("enabled_categories",
                    List.copyOf(TagPath.DEFAULT_CATEGORIES),
                    () -> "ingots",
                    o -> o instanceof String);
            disabledCategories = builder.comment("Catégories retirées même si elles figurent dans enabled_categories.")
                    .defineListAllowEmpty("disabled_categories", List.of(), () -> "rods", o -> o instanceof String);
            builder.pop();
        }
    }

    public record Snapshot(
            boolean enabled,
            boolean unifyRecipes,
            boolean unifyLoot,
            boolean unifyWorldgen,
            boolean enrichTags,
            boolean hideDuplicatesInViewers,
            boolean convertOnPickup,
            boolean hideDuplicatesInCreative,
            boolean removeDuplicateRecipes,
            boolean simulationMode,
            boolean debug,
            boolean logStartupReport,
            Map<String, Integer> modPriorities,
            Map<String, Integer> tagPriorities,
            int defaultModPriority,
            int defaultTagPriority,
            Map<String, String> canonicalItems,
            Map<String, Integer> resourcePriorities,
            Map<String, String> preferredMods,
            Map<String, Integer> itemPriorities,
            Map<String, String> aliases,
            Set<String> blacklistResources,
            Set<String> blacklistMods,
            Set<String> blacklistItems,
            Set<String> blacklistRecipes,
            Set<String> whitelistResources,
            Set<String> whitelistMods,
            Set<String> enabledCategories
    ) {
        static Snapshot capture() {
            Set<String> categories = lowerSet(CATEGORIES.enabledCategories.get());
            categories.removeAll(lowerSet(CATEGORIES.disabledCategories.get()));
            if (!CATEGORIES.enabled.get()) {
                categories.clear();
            }
            return new Snapshot(
                    GENERAL.enabled.get(),
                    GENERAL.unifyRecipes.get(),
                    GENERAL.unifyLoot.get(),
                    GENERAL.unifyWorldgen.get(),
                    GENERAL.enrichTags.get(),
                    GENERAL.hideDuplicatesInViewers.get(),
                    GENERAL.convertOnPickup.get(),
                    GENERAL.hideDuplicatesInCreative.get(),
                    GENERAL.removeDuplicateRecipes.get(),
                    GENERAL.simulationMode.get(),
                    GENERAL.debug.get(),
                    GENERAL.logStartupReport.get(),
                    PriorityMaps.parseIntMap(PRIORITIES.modPriorities.get(), Map.of(
                            "minecraft", 100, "create", 90, "mekanism", 80, "thermal", 70
                    )),
                    PriorityMaps.parseIntMap(PRIORITIES.tagPriorities.get(), Map.of(
                            "c", 100, "forge", 90, "minecraft", 80
                    )),
                    PRIORITIES.defaultModPriority.get(),
                    PRIORITIES.defaultTagPriority.get(),
                    PriorityMaps.parseStringMap(RESOURCES.canonicalItems.get()),
                    PriorityMaps.parseIntMap(RESOURCES.resourcePriorities.get(), Map.of()),
                    PriorityMaps.parsePreferredMods(RESOURCES.resourcePriorities.get()),
                    PriorityMaps.parseIntMap(RESOURCES.itemPriorities.get(), Map.of()),
                    PriorityMaps.parseAliasMap(RESOURCES.aliases.get()),
                    lowerSet(BLACKLIST.resources.get()),
                    lowerSet(BLACKLIST.mods.get()),
                    idSet(BLACKLIST.items.get()),
                    idSet(BLACKLIST.recipes.get()),
                    lowerSet(WHITELIST.resources.get()),
                    lowerSet(WHITELIST.mods.get()),
                    categories
            );
        }

        public boolean mutating() {
            return enabled && !simulationMode;
        }

        private static Set<String> lowerSet(List<? extends String> values) {
            Set<String> set = new LinkedHashSet<>();
            if (values == null) {
                return set;
            }
            for (String value : values) {
                if (value == null) {
                    continue;
                }
                String trimmed = value.trim().toLowerCase(Locale.ROOT);
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                set.add(trimmed);
            }
            return set;
        }

        private static Set<String> idSet(List<? extends String> values) {
            Set<String> set = new LinkedHashSet<>();
            if (values == null) {
                return set;
            }
            for (String value : values) {
                if (value == null) {
                    continue;
                }
                String trimmed = value.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                set.add(com.universalunifier.core.Ids.normalize(trimmed));
            }
            return set;
        }
    }
}
