package com.universalunifier.unification;

import com.universalunifier.config.UnifierConfig;
import com.universalunifier.core.Ids;
import com.universalunifier.debug.UnifierLog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Cache du dernier scan. Invalidé à chaque rechargement de tags / recettes.
 */
public final class UnificationRuntime {
    private static final AtomicReference<State> STATE = new AtomicReference<>(State.empty());
    private static volatile boolean simulationForced;
    private static volatile boolean debugForced;

    private UnificationRuntime() {}

    public static State state() {
        return STATE.get();
    }

    public static void replace(State state) {
        STATE.set(state);
    }

    public static UnifierConfig.Snapshot config() {
        UnifierConfig.Snapshot snapshot = UnifierConfig.snapshot();
        if (!simulationForced && !debugForced) {
            return snapshot;
        }
        return new UnifierConfig.Snapshot(
                snapshot.enabled(),
                snapshot.unifyRecipes(),
                snapshot.unifyLoot(),
                snapshot.unifyWorldgen(),
                snapshot.enrichTags(),
                snapshot.hideDuplicatesInViewers(),
                snapshot.convertOnPickup(),
                snapshot.hideDuplicatesInCreative(),
                snapshot.removeDuplicateRecipes(),
                snapshot.simulationMode() || simulationForced,
                snapshot.debug() || debugForced,
                snapshot.logStartupReport(),
                snapshot.modPriorities(),
                snapshot.tagPriorities(),
                snapshot.defaultModPriority(),
                snapshot.defaultTagPriority(),
                snapshot.canonicalItems(),
                snapshot.resourcePriorities(),
                snapshot.preferredMods(),
                snapshot.itemPriorities(),
                snapshot.aliases(),
                snapshot.blacklistResources(),
                snapshot.blacklistMods(),
                snapshot.blacklistItems(),
                snapshot.blacklistRecipes(),
                snapshot.whitelistResources(),
                snapshot.whitelistMods(),
                snapshot.enabledCategories()
        );
    }

    public static void setSimulationForced(boolean value) {
        simulationForced = value;
    }

    public static boolean simulationForced() {
        return simulationForced;
    }

    public static void setDebugForced(boolean value) {
        debugForced = value;
    }

    public static String canonicalOf(String itemId) {
        return STATE.get().replacements().getOrDefault(Ids.normalize(itemId), Ids.normalize(itemId));
    }

    public static boolean isDuplicate(String itemId) {
        return STATE.get().replacements().containsKey(Ids.normalize(itemId));
    }

    public record Group(
            String key,
            String category,
            String material,
            String canonicalItem,
            List<String> members,
            List<String> replaced,
            List<String> tags
    ) {}

    public record State(
            Map<String, String> replacements,
            Map<String, String> blockReplacements,
            List<Group> groups,
            Set<String> duplicateOres,
            List<String> rewrittenRecipes,
            List<String> disabledRecipes,
            List<String> warnings,
            List<String> neutralizedFeatures,
            List<String> mixedFeaturesKept,
            int lootRewrites,
            boolean simulation
    ) {
        public static State empty() {
            return new State(Map.of(), Map.of(), List.of(), Set.of(), List.of(), List.of(), List.of(), List.of(), List.of(), 0, false);
        }

        public State withRecipes(List<String> rewritten, List<String> disabled, List<String> extraWarnings) {
            List<String> warnings = new ArrayList<>(this.warnings);
            warnings.addAll(extraWarnings);
            return new State(replacements, blockReplacements, groups, duplicateOres, List.copyOf(rewritten), List.copyOf(disabled), List.copyOf(warnings), neutralizedFeatures, mixedFeaturesKept, lootRewrites, simulation);
        }

        public State withWorldgen(List<String> neutralized, List<String> mixed) {
            return new State(replacements, blockReplacements, groups, duplicateOres, rewrittenRecipes, disabledRecipes, warnings, List.copyOf(neutralized), List.copyOf(mixed), lootRewrites, simulation);
        }

        public State withLoot(int count) {
            return new State(replacements, blockReplacements, groups, duplicateOres, rewrittenRecipes, disabledRecipes, warnings, neutralizedFeatures, mixedFeaturesKept, count, simulation);
        }

        public String report() {
            StringBuilder builder = new StringBuilder();
            builder.append("Universal Ore Unifier — rapport\n");
            builder.append("Simulation : ").append(simulation).append('\n');
            builder.append("Groupes détectés : ").append(groups.size()).append('\n');
            builder.append("Items remplacés : ").append(replacements.size()).append('\n');
            builder.append("Recettes modifiées : ").append(rewrittenRecipes.size()).append('\n');
            builder.append("Recettes dupliquées désactivées : ").append(disabledRecipes.size()).append('\n');
            builder.append("Features de minerais neutralisées : ").append(neutralizedFeatures.size()).append('\n');
            builder.append("Features mixtes conservées : ").append(mixedFeaturesKept.size()).append('\n');
            builder.append("Drops unifiés (compteur) : ").append(lootRewrites).append('\n');
            builder.append("Avertissements : ").append(warnings.size()).append('\n');
            for (Group group : groups) {
                builder.append("- ").append(group.key())
                        .append(" canonique=").append(group.canonicalItem())
                        .append(" membres=").append(group.members())
                        .append('\n');
            }
            for (String warning : warnings) {
                builder.append("WARNING: ").append(warning).append('\n');
            }
            return builder.toString();
        }
    }

    public static final class Builder {
        private final Map<String, String> replacements = new LinkedHashMap<>();
        private final Map<String, String> blockReplacements = new LinkedHashMap<>();
        private final List<Group> groups = new ArrayList<>();
        private final Set<String> duplicateOres = new LinkedHashSet<>();
        private final List<String> warnings = new ArrayList<>();

        public void addReplacement(String from, String to) {
            replacements.put(Ids.normalize(from), Ids.normalize(to));
        }

        public void addBlockReplacement(String from, String to) {
            blockReplacements.put(Ids.normalize(from), Ids.normalize(to));
        }

        public void addGroup(Group group) {
            groups.add(group);
        }

        public void addDuplicateOre(String blockId) {
            duplicateOres.add(Ids.normalize(blockId));
        }

        public void warn(String warning) {
            warnings.add(warning);
            UnifierLog.warn("{}", warning);
        }

        public State build(boolean simulation) {
            return new State(
                    Collections.unmodifiableMap(replacements),
                    Collections.unmodifiableMap(blockReplacements),
                    List.copyOf(groups),
                    Collections.unmodifiableSet(duplicateOres),
                    List.of(),
                    List.of(),
                    List.copyOf(warnings),
                    List.of(),
                    List.of(),
                    0,
                    simulation
            );
        }
    }
}
