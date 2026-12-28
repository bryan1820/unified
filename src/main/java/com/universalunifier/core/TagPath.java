package com.universalunifier.core;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Découpe un tag {@code namespace:categorie/materiau} sans jamais fusionner deux matériaux
 * uniquement parce que leurs noms se ressemblent.
 */
public final class TagPath {
    public static final Set<String> DEFAULT_CATEGORIES = Set.of(
            "ores",
            "raw_materials",
            "ingots",
            "nuggets",
            "dusts",
            "plates",
            "gears",
            "rods",
            "gems",
            "crystals",
            "storage_blocks",
            "clusters",
            "dirty_dusts",
            "clumps",
            "shards",
            "crushed_ores"
    );

    private final String tagId;
    private final String namespace;
    private final String category;
    private final String material;

    private TagPath(String tagId, String namespace, String category, String material) {
        this.tagId = tagId;
        this.namespace = namespace;
        this.category = category;
        this.material = material;
    }

    public static Optional<TagPath> parse(String rawTagId, Set<String> enabledCategories) {
        if (rawTagId == null || rawTagId.isBlank()) {
            return Optional.empty();
        }
        String tagId = Ids.normalize(rawTagId.startsWith("#") ? rawTagId.substring(1) : rawTagId);
        if (!Ids.isValid(tagId)) {
            return Optional.empty();
        }
        String path = Ids.path(tagId);
        int slash = path.indexOf('/');
        if (slash <= 0 || slash == path.length() - 1) {
            return Optional.empty();
        }
        String category = path.substring(0, slash).toLowerCase(Locale.ROOT);
        String material = path.substring(slash + 1).toLowerCase(Locale.ROOT);
        if (material.contains("/")) {
            // Exemple : storage_blocks/raw_copper — la catégorie est le premier segment,
            // le matériau conserve le reste pour ne pas confondre raw_copper et copper.
            material = path.substring(slash + 1).toLowerCase(Locale.ROOT);
        }
        Set<String> categories = enabledCategories == null || enabledCategories.isEmpty()
                ? DEFAULT_CATEGORIES
                : enabledCategories;
        if (!categories.contains(category)) {
            return Optional.empty();
        }
        if (material.isBlank() || material.contains("//")) {
            return Optional.empty();
        }
        return Optional.of(new TagPath(tagId, Ids.namespace(tagId), category, material));
    }

    public String tagId() {
        return tagId;
    }

    public String namespace() {
        return namespace;
    }

    public String category() {
        return category;
    }

    public String material() {
        return material;
    }

    /**
     * Clé de regroupement : même catégorie + même matériau. Les namespaces {@code c} et {@code forge}
     * peuvent donc converger, contrairement à deux matériaux distincts.
     */
    public String groupKey() {
        return category + "/" + material;
    }
}
