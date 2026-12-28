package com.universalunifier.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Réécrit un JSON de recette en remplaçant uniquement des identifiants d'items connus.
 * Les tags ({@code #...}), conditions, temps de cuisson, XP et composants sont conservés.
 */
public final class RecipeJsonRewriter {
    private RecipeJsonRewriter() {}

    public record Result(boolean changed, boolean safe, JsonElement json, List<String> replacements, String warning) {
        public static Result unchanged(JsonElement json) {
            return new Result(false, true, json, List.of(), null);
        }
    }

    public static Result rewrite(JsonElement original, Map<String, String> replacements, Set<String> knownItems) {
        if (original == null || original.isJsonNull()) {
            return new Result(false, false, original, List.of(), "JSON de recette vide");
        }
        if (!original.isJsonObject()) {
            return new Result(false, false, original, List.of(), "La recette n'est pas un objet JSON");
        }
        JsonObject copy = original.getAsJsonObject().deepCopy();
        List<String> applied = new ArrayList<>();
        try {
            rewriteElement(copy, replacements, knownItems, applied, true);
        } catch (RuntimeException ex) {
            return new Result(false, false, original, List.of(), "Réécriture interrompue : " + ex.getMessage());
        }
        if (applied.isEmpty()) {
            return Result.unchanged(original);
        }
        return new Result(true, true, copy, List.copyOf(applied), null);
    }

    public static JsonObject disableRecipe(JsonObject original) {
        JsonObject copy = original.deepCopy();
        JsonArray conditions = new JsonArray();
        if (copy.has("neoforge:conditions") && copy.get("neoforge:conditions").isJsonArray()) {
            conditions = copy.getAsJsonArray("neoforge:conditions").deepCopy();
        }
        JsonObject never = new JsonObject();
        never.addProperty("type", "neoforge:never");
        conditions.add(never);
        copy.add("neoforge:conditions", conditions);
        return copy;
    }

    public static String fingerprint(JsonElement json) {
        return json == null ? "" : json.toString();
    }

    private static void rewriteElement(
            JsonElement element,
            Map<String, String> replacements,
            Set<String> knownItems,
            List<String> applied,
            boolean root
    ) {
        if (element == null || element.isJsonNull()) {
            return;
        }
        if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            // Les conditions NeoForge ne doivent jamais être réécrites comme des items.
            for (String key : new LinkedHashSet<>(object.keySet())) {
                if (root && "neoforge:conditions".equals(key)) {
                    continue;
                }
                JsonElement child = object.get(key);
                if (child != null && child.isJsonPrimitive() && child.getAsJsonPrimitive().isString()) {
                    String replaced = replaceIfItem(child.getAsString(), replacements, knownItems, applied);
                    if (replaced != null) {
                        object.addProperty(key, replaced);
                    }
                } else {
                    rewriteElement(child, replacements, knownItems, applied, false);
                }
            }
            return;
        }
        if (element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            for (int i = 0; i < array.size(); i++) {
                JsonElement child = array.get(i);
                if (child != null && child.isJsonPrimitive() && child.getAsJsonPrimitive().isString()) {
                    String replaced = replaceIfItem(child.getAsString(), replacements, knownItems, applied);
                    if (replaced != null) {
                        array.set(i, new JsonPrimitive(replaced));
                    }
                } else {
                    rewriteElement(child, replacements, knownItems, applied, false);
                }
            }
        }
    }

    private static String replaceIfItem(
            String raw,
            Map<String, String> replacements,
            Set<String> knownItems,
            List<String> applied
    ) {
        if (raw == null || raw.isBlank() || raw.startsWith("#")) {
            return null;
        }
        if (!Ids.isValid(raw)) {
            return null;
        }
        String id = Ids.normalize(raw);
        if (knownItems != null && !knownItems.isEmpty() && !knownItems.contains(id)) {
            return null;
        }
        String canonical = replacements.get(id);
        if (canonical == null || canonical.equals(id)) {
            return null;
        }
        applied.add(id + " -> " + canonical);
        return canonical;
    }
}
