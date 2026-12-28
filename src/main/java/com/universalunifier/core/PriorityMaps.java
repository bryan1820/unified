package com.universalunifier.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lecture des listes de configuration {@code cle=valeur}.
 */
public final class PriorityMaps {
    private PriorityMaps() {}

    public static Map<String, Integer> parseIntMap(List<? extends String> entries, Map<String, Integer> defaults) {
        Map<String, Integer> map = new LinkedHashMap<>();
        if (defaults != null) {
            defaults.forEach((k, v) -> map.put(k.toLowerCase(Locale.ROOT), v));
        }
        if (entries == null) {
            return Collections.unmodifiableMap(map);
        }
        for (String entry : entries) {
            if (entry == null || entry.isBlank() || entry.trim().startsWith("#")) {
                continue;
            }
            int eq = entry.indexOf('=');
            if (eq <= 0 || eq == entry.length() - 1) {
                continue;
            }
            String key = entry.substring(0, eq).trim().toLowerCase(Locale.ROOT);
            try {
                map.put(key, Integer.parseInt(entry.substring(eq + 1).trim()));
            } catch (NumberFormatException ignored) {
                // Entrée invalide ignorée : jamais de crash pour une config tierce mal formée.
            }
        }
        return Collections.unmodifiableMap(map);
    }

    public static Map<String, String> parseStringMap(List<? extends String> entries) {
        Map<String, String> map = new LinkedHashMap<>();
        if (entries == null) {
            return Collections.unmodifiableMap(map);
        }
        for (String entry : entries) {
            if (entry == null || entry.isBlank() || entry.trim().startsWith("#")) {
                continue;
            }
            int eq = entry.indexOf('=');
            if (eq <= 0 || eq == entry.length() - 1) {
                continue;
            }
            String key = entry.substring(0, eq).trim().toLowerCase(Locale.ROOT);
            String value = Ids.normalize(entry.substring(eq + 1).trim());
            if (Ids.isValid(value)) {
                map.put(key, value);
            }
        }
        return Collections.unmodifiableMap(map);
    }

    /**
     * Alias de matériau : {@code ingots/cuprum=copper}. La valeur reste un nom de matériau,
     * jamais un identifiant d'item préfixé par {@code minecraft:}.
     */
    public static Map<String, String> parseAliasMap(List<? extends String> entries) {
        Map<String, String> map = new LinkedHashMap<>();
        if (entries == null) {
            return Collections.unmodifiableMap(map);
        }
        for (String entry : entries) {
            if (entry == null || entry.isBlank() || entry.trim().startsWith("#")) {
                continue;
            }
            int eq = entry.indexOf('=');
            if (eq <= 0 || eq == entry.length() - 1) {
                continue;
            }
            String key = entry.substring(0, eq).trim().toLowerCase(Locale.ROOT);
            String value = entry.substring(eq + 1).trim().toLowerCase(Locale.ROOT);
            if (!key.isEmpty() && !value.isEmpty() && !value.contains(":")) {
                map.put(key, value);
            }
        }
        return Collections.unmodifiableMap(map);
    }

    /**
     * Priorités de ressource non numériques : {@code copper=create} préfère ce mod pour le matériau.
     */
    public static Map<String, String> parsePreferredMods(List<? extends String> entries) {
        Map<String, String> map = new LinkedHashMap<>();
        if (entries == null) {
            return Collections.unmodifiableMap(map);
        }
        for (String entry : entries) {
            if (entry == null || entry.isBlank() || entry.trim().startsWith("#")) {
                continue;
            }
            int eq = entry.indexOf('=');
            if (eq <= 0 || eq == entry.length() - 1) {
                continue;
            }
            String key = entry.substring(0, eq).trim().toLowerCase(Locale.ROOT);
            String value = entry.substring(eq + 1).trim().toLowerCase(Locale.ROOT);
            if (!key.isEmpty() && !value.isEmpty() && !value.chars().allMatch(Character::isDigit) && !value.contains(":")) {
                map.put(key, value);
            }
        }
        return Collections.unmodifiableMap(map);
    }

    public static int modPriority(Map<String, Integer> mods, String modId, int fallback) {
        if (modId == null) {
            return fallback;
        }
        return mods.getOrDefault(modId.toLowerCase(Locale.ROOT), fallback);
    }
}
