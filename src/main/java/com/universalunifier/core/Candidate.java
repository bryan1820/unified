package com.universalunifier.core;

import java.util.Objects;

/**
 * Candidat à la sélection canonique pour un groupe (catégorie + matériau).
 */
public final class Candidate {
    private final String itemId;
    private final String modId;
    private final boolean explicit;
    private final Integer itemPriority;
    private final Integer resourcePriority;
    private final boolean resourcePreferredMod;
    private final int modPriority;
    private final int tagPriority;
    private final boolean vanilla;

    public Candidate(
            String itemId,
            String modId,
            boolean explicit,
            Integer itemPriority,
            Integer resourcePriority,
            boolean resourcePreferredMod,
            int modPriority,
            int tagPriority,
            boolean vanilla
    ) {
        this.itemId = Ids.normalize(itemId);
        this.modId = modId == null ? Ids.namespace(itemId) : modId;
        this.explicit = explicit;
        this.itemPriority = itemPriority;
        this.resourcePriority = resourcePriority;
        this.resourcePreferredMod = resourcePreferredMod;
        this.modPriority = modPriority;
        this.tagPriority = tagPriority;
        this.vanilla = vanilla;
    }

    public String itemId() {
        return itemId;
    }

    public String modId() {
        return modId;
    }

    public boolean explicit() {
        return explicit;
    }

    public Integer itemPriority() {
        return itemPriority;
    }

    public Integer resourcePriority() {
        return resourcePriority;
    }

    public boolean resourcePreferredMod() {
        return resourcePreferredMod;
    }

    public int modPriority() {
        return modPriority;
    }

    public int tagPriority() {
        return tagPriority;
    }

    public boolean vanilla() {
        return vanilla;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Candidate other && itemId.equals(other.itemId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemId);
    }
}
