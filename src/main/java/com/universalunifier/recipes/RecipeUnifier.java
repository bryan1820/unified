package com.universalunifier.recipes;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.universalunifier.config.UnifierConfig;
import com.universalunifier.core.RecipeJsonRewriter;
import com.universalunifier.debug.UnifierLog;
import com.universalunifier.detection.ReloadContext;
import com.universalunifier.detection.ResourceDetector;
import com.universalunifier.unification.UnificationRuntime;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.event.ModifyRecipeJsonsEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Réécrit les JSON de recettes avant désérialisation.
 * Les recettes d'origine restent intactes si la modification n'est pas sûre.
 */
public final class RecipeUnifier {
    private RecipeUnifier() {}

    public static void onModifyRecipes(ModifyRecipeJsonsEvent event) {
        UnifierConfig.Snapshot config = UnificationRuntime.config();
        UnificationRuntime.State detected = UnificationRuntime.state();
        if (!ReloadContext.detectedThisReload()) {
            if (ReloadContext.resources() != null) {
                detected = ResourceDetector.detect(ReloadContext.resources(), ReloadContext.tags(), config);
                UnificationRuntime.replace(detected);
                ReloadContext.markDetected();
            } else {
                UnifierLog.warn("Unable to scan recipes: reload context unavailable");
                return;
            }
        }

        if (!config.enabled() || !config.unifyRecipes()) {
            return;
        }

        Map<String, String> replacements = detected.replacements();
        Set<String> knownItems = new HashSet<>();
        replacements.forEach((from, to) -> {
            knownItems.add(from);
            knownItems.add(to);
        });

        List<String> rewritten = new ArrayList<>();
        List<String> disabled = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        Map<String, Identifier> fingerprints = new HashMap<>();

        for (Map.Entry<Identifier, JsonElement> entry : event.getRecipeJsons().entrySet()) {
            Identifier id = entry.getKey();
            if (config.blacklistRecipes().contains(id.toString())) {
                continue;
            }
            JsonElement json = entry.getValue();
            try {
                RecipeJsonRewriter.Result result = RecipeJsonRewriter.rewrite(json, replacements, Set.of());
                if (!result.safe()) {
                    String warning = "Unable to safely modify recipe " + id + " (" + result.warning() + ")";
                    warnings.add(warning);
                    UnifierLog.warn("{}", warning);
                    continue;
                }
                JsonElement next = result.changed() ? result.json() : json;
                if (result.changed()) {
                    rewritten.add(id.toString());
                    if (config.mutating()) {
                        UnifierLog.info("Updated recipe: {}", id);
                        entry.setValue(next);
                    } else {
                        UnifierLog.info("Simulation: would update recipe {} -> {}", id, next);
                    }
                }
                if (config.removeDuplicateRecipes() && next.isJsonObject()) {
                    String fingerprint = RecipeJsonRewriter.fingerprint(stripConditions(next.getAsJsonObject()));
                    Identifier previous = fingerprints.putIfAbsent(fingerprint, id);
                    if (previous != null && result.changed()) {
                        disabled.add(id.toString());
                        UnifierLog.info("Disabled duplicate recipe after unification: {} (kept {})", id, previous);
                        if (config.mutating()) {
                            entry.setValue(RecipeJsonRewriter.disableRecipe(next.getAsJsonObject()));
                        }
                    }
                }
            } catch (RuntimeException ex) {
                String warning = "Unable to safely modify recipe " + id + " (" + ex.getMessage() + ")";
                warnings.add(warning);
                UnifierLog.warn("{}", warning);
            }
        }

        UnificationRuntime.replace(detected.withRecipes(rewritten, disabled, warnings));
        if (config.simulationMode()) {
            UnifierLog.info("Simulation mode: {} recipe(s) would be rewritten, {} duplicate(s) disabled", rewritten.size(), disabled.size());
        }
    }

    private static JsonObject stripConditions(JsonObject object) {
        JsonObject copy = object.deepCopy();
        copy.remove("neoforge:conditions");
        return copy;
    }
}
