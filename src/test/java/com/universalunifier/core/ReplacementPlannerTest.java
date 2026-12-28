package com.universalunifier.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReplacementPlannerTest {
    @Test
    void ignoresSameNamespaceOreVariants() {
        List<String> vanilla = List.of(
                "minecraft:copper_ore",
                "minecraft:deepslate_copper_ore"
        );
        assertFalse(ReplacementPlanner.crossMod(vanilla));
        assertTrue(ReplacementPlanner.plan(vanilla, "minecraft:copper_ore").isEmpty());
    }

    @Test
    void mapsForeignOreToSamePathCounterpart() {
        List<String> members = List.of(
                "minecraft:copper_ore",
                "minecraft:deepslate_copper_ore",
                "thermal:copper_ore",
                "thermal:deepslate_copper_ore"
        );
        Map<String, String> plan = ReplacementPlanner.plan(members, "minecraft:copper_ore");
        assertEquals("minecraft:copper_ore", plan.get("thermal:copper_ore"));
        assertEquals("minecraft:deepslate_copper_ore", plan.get("thermal:deepslate_copper_ore"));
        assertFalse(plan.containsKey("minecraft:deepslate_copper_ore"));
    }

    @Test
    void fallsBackToCanonicalWhenPathsDiffer() {
        List<String> members = List.of("create:copper_ingot", "mekanism:ingot_copper");
        Map<String, String> plan = ReplacementPlanner.plan(members, "create:copper_ingot");
        assertEquals("create:copper_ingot", plan.get("mekanism:ingot_copper"));
    }
}
