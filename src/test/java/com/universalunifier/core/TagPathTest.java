package com.universalunifier.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TagPathTest {
    @Test
    void groupsCommonAndForgeCopperIngotsTogether() {
        var c = TagPath.parse("c:ingots/copper", TagPath.DEFAULT_CATEGORIES).orElseThrow();
        var forge = TagPath.parse("forge:ingots/copper", TagPath.DEFAULT_CATEGORIES).orElseThrow();
        assertEquals(c.groupKey(), forge.groupKey());
        assertEquals("ingots/copper", c.groupKey());
    }

    @Test
    void doesNotMergeCopperAndTinOrOreAndIngot() {
        var copper = TagPath.parse("c:ingots/copper", TagPath.DEFAULT_CATEGORIES).orElseThrow();
        var tin = TagPath.parse("c:ingots/tin", TagPath.DEFAULT_CATEGORIES).orElseThrow();
        var ore = TagPath.parse("c:ores/copper", TagPath.DEFAULT_CATEGORIES).orElseThrow();
        assertTrue(!copper.groupKey().equals(tin.groupKey()));
        assertTrue(!copper.groupKey().equals(ore.groupKey()));
    }

    @Test
    void keepsRawStorageBlocksDistinctFromMetalBlocks() {
        var raw = TagPath.parse("c:storage_blocks/raw_copper", TagPath.DEFAULT_CATEGORIES).orElseThrow();
        var metal = TagPath.parse("c:storage_blocks/copper", TagPath.DEFAULT_CATEGORIES).orElseThrow();
        assertEquals("raw_copper", raw.material());
        assertEquals("copper", metal.material());
    }
}
