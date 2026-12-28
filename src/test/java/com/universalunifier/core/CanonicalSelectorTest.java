package com.universalunifier.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CanonicalSelectorTest {
    @Test
    void explicitItemWinsOverModPriority() {
        Candidate create = candidate("create:copper_ingot", false, null, null, false, 90, 100, false);
        Candidate thermal = candidate("thermal:copper_ingot", true, null, null, false, 70, 100, false);
        Candidate chosen = CanonicalSelector.select(List.of(create, thermal));
        assertEquals("thermal:copper_ingot", chosen.itemId());
    }

    @Test
    void itemPriorityBeatsModPriority() {
        Candidate create = candidate("create:copper_ingot", false, 10, null, false, 90, 100, false);
        Candidate thermal = candidate("thermal:copper_ingot", false, 95, null, false, 70, 100, false);
        assertEquals("thermal:copper_ingot", CanonicalSelector.select(List.of(create, thermal)).itemId());
    }

    @Test
    void resourcePriorityBeatsModPriority() {
        Candidate create = candidate("create:copper_ingot", false, null, 10, false, 90, 100, false);
        Candidate mekanism = candidate("mekanism:ingot_copper", false, null, 50, false, 80, 100, false);
        Candidate chosen = CanonicalSelector.select(List.of(create, mekanism));
        assertEquals("mekanism:ingot_copper", chosen.itemId());
    }

    @Test
    void preferredModBeatsGenericModPriority() {
        Candidate create = candidate("create:copper_ingot", false, null, null, true, 90, 100, false);
        Candidate minecraft = candidate("minecraft:copper_ingot", false, null, null, false, 100, 100, true);
        assertEquals("create:copper_ingot", CanonicalSelector.select(List.of(create, minecraft)).itemId());
    }

    @Test
    void modPriorityThenTagThenLexicographic() {
        Candidate mekanism = candidate("mekanism:ingot_copper", false, null, null, false, 80, 50, false);
        Candidate thermal = candidate("thermal:copper_ingot", false, null, null, false, 70, 90, false);
        assertEquals("mekanism:ingot_copper", CanonicalSelector.select(List.of(mekanism, thermal)).itemId());

        Candidate a = candidate("modb:copper_ingot", false, null, null, false, 50, 10, false);
        Candidate b = candidate("moda:copper_ingot", false, null, null, false, 50, 10, false);
        assertEquals("moda:copper_ingot", CanonicalSelector.select(List.of(a, b)).itemId());
    }

    @Test
    void vanillaWinsDefaultTieBreak() {
        Candidate vanilla = candidate("minecraft:copper_ingot", false, null, null, false, 50, 10, true);
        Candidate other = candidate("othermod:copper_ingot", false, null, null, false, 50, 10, false);
        assertEquals("minecraft:copper_ingot", CanonicalSelector.select(List.of(other, vanilla)).itemId());
    }

    private static Candidate candidate(
            String id,
            boolean explicit,
            Integer itemPriority,
            Integer resource,
            boolean preferredMod,
            int mod,
            int tag,
            boolean vanilla
    ) {
        return new Candidate(id, Ids.namespace(id), explicit, itemPriority, resource, preferredMod, mod, tag, vanilla);
    }
}
