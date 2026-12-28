package com.universalunifier.detection;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.universalunifier.core.Ids;
import com.universalunifier.core.TagPath;
import com.universalunifier.debug.UnifierLog;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.jetbrains.annotations.Nullable;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lit les tags bound, les tags pending du rechargement, et les JSON du ResourceManager.
 * Les ressources tierces invalides sont ignorées.
 */
public final class TagScanner {
    private TagScanner() {}

    public record TagContents(String tagId, String namespace, Set<String> values) {}

    public static Map<String, TagContents> scanItemTags(
            @Nullable ResourceManager resources,
            @Nullable ICondition.IContext context,
            Set<String> categories
    ) {
        Map<String, TagContents> merged = new LinkedHashMap<>(scanBound(BuiltInRegistries.ITEM, categories));
        mergePending(merged, context, Registries.ITEM, categories);
        if (resources != null) {
            scanJson(resources, Registries.tagsDirPath(Registries.ITEM), categories).forEach((id, contents) ->
                    merged.merge(id, contents, TagScanner::mergeContents));
        }
        return merged;
    }

    public static Map<String, TagContents> scanBlockTags(
            @Nullable ResourceManager resources,
            @Nullable ICondition.IContext context,
            Set<String> categories
    ) {
        Map<String, TagContents> merged = new LinkedHashMap<>(scanBound(BuiltInRegistries.BLOCK, categories));
        mergePending(merged, context, Registries.BLOCK, categories);
        if (resources != null) {
            scanJson(resources, Registries.tagsDirPath(Registries.BLOCK), categories).forEach((id, contents) ->
                    merged.merge(id, contents, TagScanner::mergeContents));
        }
        return merged;
    }

    private static <T> void mergePending(
            Map<String, TagContents> merged,
            @Nullable ICondition.IContext context,
            net.minecraft.resources.ResourceKey<Registry<T>> registryKey,
            Set<String> categories
    ) {
        if (context == null) {
            return;
        }
        Set<String> tagIds = new LinkedHashSet<>(merged.keySet());
        try {
            if (Registries.ITEM.equals(registryKey)) {
                BuiltInRegistries.ITEM.getTags().forEach(named -> tagIds.add(named.key().location().toString()));
            } else if (Registries.BLOCK.equals(registryKey)) {
                BuiltInRegistries.BLOCK.getTags().forEach(named -> tagIds.add(named.key().location().toString()));
            }
        } catch (RuntimeException ignored) {
        }
        for (String tagId : tagIds) {
            if (TagPath.parse(tagId, categories).isEmpty()) {
                continue;
            }
            try {
                TagKey<T> key = TagKey.create(registryKey, Identifier.parse(tagId));
                if (!context.isTagLoaded(key)) {
                    continue;
                }
                Set<String> values = new LinkedHashSet<>();
                for (Holder<T> holder : context.getTag(key)) {
                    holder.unwrapKey().ifPresent(resourceKey -> values.add(resourceKey.identifier().toString()));
                }
                if (!values.isEmpty()) {
                    merged.merge(tagId, new TagContents(tagId, Ids.namespace(tagId), values), TagScanner::mergeContents);
                }
            } catch (RuntimeException ex) {
                UnifierLog.debug("Tag pending ignoré {} ({})", tagId, ex.getMessage());
            }
        }
    }

    private static <T> Map<String, TagContents> scanBound(Registry<T> registry, Set<String> categories) {
        Map<String, TagContents> result = new LinkedHashMap<>();
        try {
            registry.getTags().forEach(named -> readNamed(named, categories, result));
        } catch (RuntimeException ex) {
            UnifierLog.debug("Tags bound indisponibles : {}", ex.getMessage());
        }
        return result;
    }

    private static <T> void readNamed(HolderSet.Named<T> named, Set<String> categories, Map<String, TagContents> result) {
        try {
            TagKey<T> key = named.key();
            String tagId = key.location().toString();
            if (TagPath.parse(tagId, categories).isEmpty()) {
                return;
            }
            Set<String> values = new LinkedHashSet<>();
            named.stream().forEach(holder -> holder.unwrapKey().ifPresent(resourceKey -> values.add(resourceKey.identifier().toString())));
            result.put(tagId, new TagContents(tagId, key.location().getNamespace(), values));
        } catch (RuntimeException ex) {
            UnifierLog.debug("Tag ignoré : {}", ex.getMessage());
        }
    }

    private static Map<String, TagContents> scanJson(ResourceManager resources, String directory, Set<String> categories) {
        Map<String, Set<String>> raw = new LinkedHashMap<>();
        Map<String, Set<String>> nested = new LinkedHashMap<>();
        FileToIdConverter lister = FileToIdConverter.json(directory);
        try {
            for (Map.Entry<Identifier, List<Resource>> entry : lister.listMatchingResourceStacks(resources).entrySet()) {
                Identifier id = lister.fileToId(entry.getKey());
                String tagId = id.toString();
                for (Resource resource : entry.getValue()) {
                    try (Reader reader = resource.openAsReader()) {
                        JsonElement json = JsonParser.parseReader(reader);
                        if (!json.isJsonObject()) {
                            continue;
                        }
                        JsonObject object = json.getAsJsonObject();
                        if (object.has("replace") && object.get("replace").getAsBoolean()) {
                            raw.put(tagId, new LinkedHashSet<>());
                            nested.put(tagId, new LinkedHashSet<>());
                        }
                        readValues(object.get("values"), raw.computeIfAbsent(tagId, key -> new LinkedHashSet<>()), nested.computeIfAbsent(tagId, key -> new LinkedHashSet<>()));
                        if (object.has("remove")) {
                            Set<String> removeItems = new LinkedHashSet<>();
                            Set<String> removeTags = new LinkedHashSet<>();
                            readValues(object.get("remove"), removeItems, removeTags);
                            raw.get(tagId).removeAll(removeItems);
                            nested.get(tagId).removeAll(removeTags);
                        }
                    } catch (Exception ex) {
                        UnifierLog.warn("Unable to read tag file {} ({})", tagId, ex.getMessage());
                    }
                }
            }
        } catch (RuntimeException ex) {
            UnifierLog.warn("Tag JSON scan failed ({})", ex.getMessage());
        }

        Map<String, TagContents> resolved = new LinkedHashMap<>();
        for (String tagId : raw.keySet()) {
            if (TagPath.parse(tagId, categories).isEmpty()) {
                continue;
            }
            Set<String> values = resolve(tagId, raw, nested, new LinkedHashSet<>());
            resolved.put(tagId, new TagContents(tagId, Ids.namespace(tagId), values));
        }
        return resolved;
    }

    private static void readValues(JsonElement element, Set<String> items, Set<String> tags) {
        if (element == null || !element.isJsonArray()) {
            return;
        }
        JsonArray array = element.getAsJsonArray();
        for (JsonElement value : array) {
            try {
                if (value.isJsonPrimitive()) {
                    addEntry(value.getAsString(), items, tags);
                } else if (value.isJsonObject()) {
                    JsonObject object = value.getAsJsonObject();
                    if (object.has("id")) {
                        addEntry(object.get("id").getAsString(), items, tags);
                    }
                }
            } catch (RuntimeException ex) {
                UnifierLog.debug("Entrée de tag invalide ignorée");
            }
        }
    }

    private static void addEntry(String raw, Set<String> items, Set<String> tags) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        if (raw.startsWith("#")) {
            String tag = Ids.normalize(raw.substring(1));
            if (Ids.isValid(tag)) {
                tags.add(tag);
            }
            return;
        }
        String id = Ids.normalize(raw);
        if (Ids.isValid(id)) {
            items.add(id);
        }
    }

    private static Set<String> resolve(String tagId, Map<String, Set<String>> raw, Map<String, Set<String>> nested, Set<String> visiting) {
        if (!visiting.add(tagId)) {
            return Set.of();
        }
        Set<String> values = new LinkedHashSet<>(raw.getOrDefault(tagId, Set.of()));
        for (String child : nested.getOrDefault(tagId, Set.of())) {
            values.addAll(resolve(child, raw, nested, visiting));
        }
        visiting.remove(tagId);
        return values;
    }

    private static TagContents mergeContents(TagContents left, TagContents right) {
        Set<String> values = new LinkedHashSet<>(left.values());
        values.addAll(right.values());
        return new TagContents(left.tagId(), left.namespace(), values);
    }

    public static List<String> knownItemIds() {
        List<String> ids = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            Identifier key = BuiltInRegistries.ITEM.getKey(item);
            if (key != null) {
                ids.add(key.toString());
            }
        }
        return ids;
    }

    public static String blockItemId(String blockId) {
        try {
            Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(blockId));
            if (block == null) {
                return blockId;
            }
            Identifier itemId = BuiltInRegistries.ITEM.getKey(block.asItem());
            return itemId == null ? blockId : itemId.toString();
        } catch (RuntimeException ex) {
            return blockId;
        }
    }
}
