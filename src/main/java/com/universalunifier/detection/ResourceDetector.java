package com.universalunifier.detection;

import com.universalunifier.config.UnifierConfig;
import com.universalunifier.core.Candidate;
import com.universalunifier.core.CanonicalSelector;
import com.universalunifier.core.Ids;
import com.universalunifier.core.PriorityMaps;
import com.universalunifier.core.ReplacementPlanner;
import com.universalunifier.core.TagPath;
import com.universalunifier.debug.UnifierLog;
import com.universalunifier.unification.UnificationRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Regroupe les items par tags de même catégorie et même matériau.
 * Deux ressources ne sont jamais fusionnées sur le seul nom d'item.
 */
public final class ResourceDetector {
    private ResourceDetector() {}

    public static UnificationRuntime.State detect(
            @Nullable ResourceManager resources,
            @Nullable ICondition.IContext context,
            UnifierConfig.Snapshot config
    ) {
        UnificationRuntime.Builder builder = new UnificationRuntime.Builder();
        if (!config.enabled() || config.enabledCategories().isEmpty()) {
            return builder.build(config.simulationMode());
        }

        Map<String, TagScanner.TagContents> itemTags = TagScanner.scanItemTags(resources, context, config.enabledCategories());
        Map<String, TagScanner.TagContents> blockTags = TagScanner.scanBlockTags(resources, context, config.enabledCategories());
        Set<String> knownItems = new LinkedHashSet<>(TagScanner.knownItemIds());

        Map<String, GroupAcc> groups = new LinkedHashMap<>();
        collect(itemTags, config, groups, knownItems, false);
        collect(blockTags, config, groups, knownItems, true);

        for (GroupAcc group : groups.values()) {
            if (group.members.size() < 2) {
                continue;
            }
            if (!allowedMaterial(group.material, config)) {
                continue;
            }
            List<Candidate> candidates = new ArrayList<>();
            String explicitId = config.canonicalItems().get(group.key);
            String preferredMod = config.preferredMods().get(group.material);
            for (String member : group.members) {
                if (!knownItems.contains(member) && !group.blockMembers.contains(member)) {
                    builder.warn("Unknown item skipped: " + member);
                    continue;
                }
                String modId = Ids.namespace(member);
                if (config.blacklistMods().contains(modId) || config.blacklistItems().contains(member)) {
                    continue;
                }
                if (!config.whitelistMods().isEmpty() && !config.whitelistMods().contains(modId) && !"minecraft".equals(modId)) {
                    continue;
                }
                Integer resourcePriority = config.resourcePriorities().get(group.material);
                Integer itemPriority = config.itemPriorities().get(member);
                int tagPriority = group.tagPriority.getOrDefault(member, config.defaultTagPriority());
                candidates.add(new Candidate(
                        member,
                        modId,
                        explicitId != null && Ids.equalsId(explicitId, member),
                        itemPriority,
                        resourcePriority,
                        preferredMod != null && preferredMod.equals(modId),
                        PriorityMaps.modPriority(config.modPriorities(), modId, config.defaultModPriority()),
                        tagPriority,
                        "minecraft".equals(modId)
                ));
            }
            if (candidates.size() < 2) {
                continue;
            }
            List<String> candidateIds = candidates.stream().map(Candidate::itemId).toList();
            if (!ReplacementPlanner.crossMod(candidateIds)) {
                continue;
            }
            if (explicitId != null && candidates.stream().noneMatch(Candidate::explicit)) {
                builder.warn("Configured canonical item missing for " + group.key + ": " + explicitId);
            }
            Candidate canonical = CanonicalSelector.select(candidates);
            UnifierLog.info("Detected duplicate resource: {}", group.material);
            UnifierLog.info("Canonical item selected: {}", canonical.itemId());

            Map<String, String> planned = ReplacementPlanner.plan(candidateIds, canonical.itemId());
            List<String> replaced = new ArrayList<>();
            planned.forEach((from, to) -> {
                builder.addReplacement(from, to);
                replaced.add(from);
                UnifierLog.info("Replaced {}", from);
            });
            if (group.category.equals("ores") || group.category.equals("storage_blocks")) {
                String canonicalBlock = canonicalBlockId(canonical.itemId(), group);
                Map<String, String> blockPlan = ReplacementPlanner.plan(group.blockMembers, canonicalBlock);
                blockPlan.forEach((from, to) -> {
                    builder.addBlockReplacement(from, to);
                    if (group.category.equals("ores")) {
                        builder.addDuplicateOre(from);
                    }
                });
            }
            builder.addGroup(new UnificationRuntime.Group(
                    group.key,
                    group.category,
                    group.material,
                    canonical.itemId(),
                    List.copyOf(group.members),
                    List.copyOf(replaced),
                    List.copyOf(group.tags)
            ));
        }
        return builder.build(config.simulationMode());
    }

    private static void collect(
            Map<String, TagScanner.TagContents> tags,
            UnifierConfig.Snapshot config,
            Map<String, GroupAcc> groups,
            Set<String> knownItems,
            boolean blocks
    ) {
        for (TagScanner.TagContents contents : tags.values()) {
            var parsed = TagPath.parse(contents.tagId(), config.enabledCategories());
            if (parsed.isEmpty()) {
                continue;
            }
            TagPath path = parsed.get();
            String material = config.aliases().getOrDefault(path.groupKey(), config.aliases().getOrDefault(path.material(), path.material()));
            String key = path.category() + "/" + material;
            GroupAcc group = groups.computeIfAbsent(key, ignored -> new GroupAcc(key, path.category(), material));
            group.tags.add(contents.tagId());
            int tagPriority = PriorityMaps.modPriority(config.tagPriorities(), contents.namespace(), config.defaultTagPriority());
            for (String value : contents.values()) {
                String id = Ids.normalize(value);
                if (!Ids.isValid(id)) {
                    continue;
                }
                if (blocks) {
                    group.blockMembers.add(id);
                    group.members.add(id);
                } else if (knownItems.contains(id)) {
                    group.members.add(id);
                }
                group.tagPriority.merge(id, tagPriority, Math::max);
            }
        }
    }

    private static boolean allowedMaterial(String material, UnifierConfig.Snapshot config) {
        if (config.blacklistResources().contains(material)) {
            return false;
        }
        return config.whitelistResources().isEmpty() || config.whitelistResources().contains(material);
    }

    private static String canonicalBlockId(String canonicalItem, GroupAcc group) {
        if (group.blockMembers.contains(canonicalItem)) {
            return canonicalItem;
        }
        try {
            Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(canonicalItem));
            if (item != null) {
                var block = net.minecraft.world.level.block.Block.byItem(item);
                Identifier id = BuiltInRegistries.BLOCK.getKey(block);
                if (id != null && group.blockMembers.contains(id.toString())) {
                    return id.toString();
                }
            }
        } catch (RuntimeException ignored) {
        }
        return group.blockMembers.stream().sorted(Ids::compare).findFirst().orElse(canonicalItem);
    }

    private static final class GroupAcc {
        private final String key;
        private final String category;
        private final String material;
        private final Set<String> members = new LinkedHashSet<>();
        private final Set<String> blockMembers = new LinkedHashSet<>();
        private final Set<String> tags = new LinkedHashSet<>();
        private final Map<String, Integer> tagPriority = new LinkedHashMap<>();

        private GroupAcc(String key, String category, String material) {
            this.key = key;
            this.category = category;
            this.material = material;
        }
    }
}
