package com.universalunifier.core;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Planifie les remplacements uniquement entre mods distincts.
 * Les variantes d'un même namespace (pierre / deepslate / nether) restent intactes.
 */
public final class ReplacementPlanner {
    private ReplacementPlanner() {}

    public static boolean crossMod(Collection<String> members) {
        Set<String> namespaces = new LinkedHashSet<>();
        for (String member : members) {
            namespaces.add(Ids.namespace(member));
        }
        return namespaces.size() >= 2;
    }

    public static Map<String, String> plan(Collection<String> members, String canonicalItem) {
        Map<String, String> replacements = new LinkedHashMap<>();
        if (members == null || canonicalItem == null || !crossMod(members)) {
            return replacements;
        }
        Set<String> memberSet = new LinkedHashSet<>();
        for (String member : members) {
            memberSet.add(Ids.normalize(member));
        }
        String canonical = Ids.normalize(canonicalItem);
        String canonicalNamespace = Ids.namespace(canonical);
        for (String member : memberSet) {
            if (Ids.namespace(member).equals(canonicalNamespace)) {
                continue;
            }
            String counterpart = canonicalNamespace + ":" + Ids.path(member);
            replacements.put(member, memberSet.contains(counterpart) ? counterpart : canonical);
        }
        return replacements;
    }
}
