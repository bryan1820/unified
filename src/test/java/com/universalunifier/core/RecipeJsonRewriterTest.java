package com.universalunifier.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeJsonRewriterTest {
    @Test
    void rewritesItemsAndKeepsCookingDataAndConditions() {
        JsonObject recipe = JsonParser.parseString("""
                {
                  "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "thermal"}],
                  "type": "minecraft:smelting",
                  "ingredient": "thermal:copper_ingot",
                  "result": {"id": "thermal:copper_nugget", "count": 1},
                  "experience": 0.35,
                  "cookingtime": 200
                }
                """).getAsJsonObject();

        var result = RecipeJsonRewriter.rewrite(
                recipe,
                Map.of(
                        "thermal:copper_ingot", "create:copper_ingot",
                        "thermal:copper_nugget", "create:copper_nugget"
                ),
                Set.of("thermal:copper_ingot", "thermal:copper_nugget", "create:copper_ingot", "create:copper_nugget")
        );

        assertTrue(result.changed());
        JsonObject json = result.json().getAsJsonObject();
        assertEquals("create:copper_ingot", json.get("ingredient").getAsString());
        assertEquals("create:copper_nugget", json.getAsJsonObject("result").get("id").getAsString());
        assertEquals(0.35, json.get("experience").getAsDouble());
        assertEquals(200, json.get("cookingtime").getAsInt());
        assertEquals("neoforge:mod_loaded", json.getAsJsonArray("neoforge:conditions").get(0).getAsJsonObject().get("type").getAsString());
    }

    @Test
    void doesNotRewriteTagsOrUnknownStrings() {
        JsonObject recipe = JsonParser.parseString("""
                {
                  "type": "minecraft:crafting_shaped",
                  "key": {"#": "#c:ingots/copper"},
                  "pattern": ["#"],
                  "result": {"id": "minecraft:copper_block"}
                }
                """).getAsJsonObject();
        var result = RecipeJsonRewriter.rewrite(recipe, Map.of("thermal:copper_ingot", "create:copper_ingot"), Set.of());
        assertFalse(result.changed());
        assertEquals("#c:ingots/copper", result.json().getAsJsonObject().getAsJsonObject("key").get("#").getAsString());
    }

    @Test
    void disableAddsNeverCondition() {
        JsonObject recipe = JsonParser.parseString("{\"type\":\"minecraft:crafting_shapeless\"}").getAsJsonObject();
        JsonObject disabled = RecipeJsonRewriter.disableRecipe(recipe);
        assertEquals("neoforge:never", disabled.getAsJsonArray("neoforge:conditions").get(0).getAsJsonObject().get("type").getAsString());
    }
}
