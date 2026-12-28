package com.universalunifier.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Sélection déterministe de l'item canonique.
 *
 * <ol>
 *   <li>item explicitement choisi</li>
 *   <li>priorité par item (la plus forte après le choix explicite)</li>
 *   <li>mod préféré de la ressource, puis priorité numérique de la ressource</li>
 *   <li>priorité du mod</li>
 *   <li>priorité du tag</li>
 *   <li>défaut : Minecraft d'abord, puis ordre lexicographique de l'identifiant</li>
 * </ol>
 *
 * En cas d'égalité à une étape, on passe à l'étape suivante. L'égalité finale est
 * départagée par {@link Ids#compare(String, String)}.
 */
public final class CanonicalSelector {
    private CanonicalSelector() {}

    public static Candidate select(List<Candidate> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            throw new IllegalArgumentException("Aucun candidat");
        }
        List<Candidate> pool = new ArrayList<>(candidates);

        List<Candidate> explicit = pool.stream().filter(Candidate::explicit).toList();
        if (explicit.size() == 1) {
            return explicit.getFirst();
        }
        if (explicit.size() > 1) {
            pool = new ArrayList<>(explicit);
        }

        pool = keepBest(pool, Comparator.comparingInt(c -> c.itemPriority() == null ? Integer.MIN_VALUE : c.itemPriority()));

        List<Candidate> preferred = pool.stream().filter(Candidate::resourcePreferredMod).toList();
        if (!preferred.isEmpty()) {
            pool = new ArrayList<>(preferred);
        }
        pool = keepBest(pool, Comparator.comparingInt(c -> c.resourcePriority() == null ? Integer.MIN_VALUE : c.resourcePriority()));
        pool = keepBest(pool, Comparator.comparingInt(Candidate::modPriority));
        pool = keepBest(pool, Comparator.comparingInt(Candidate::tagPriority));

        List<Candidate> vanilla = pool.stream().filter(Candidate::vanilla).toList();
        if (!vanilla.isEmpty()) {
            pool = new ArrayList<>(vanilla);
        }

        pool.sort(Comparator.comparing(Candidate::itemId, Ids::compare));
        return pool.getFirst();
    }

    private static List<Candidate> keepBest(List<Candidate> pool, Comparator<Candidate> comparator) {
        if (pool.size() <= 1) {
            return pool;
        }
        Candidate best = pool.stream().max(comparator).orElseThrow();
        List<Candidate> kept = new ArrayList<>();
        for (Candidate candidate : pool) {
            if (comparator.compare(candidate, best) == 0) {
                kept.add(candidate);
            }
        }
        return kept;
    }

    public static boolean same(Candidate left, Candidate right) {
        return Objects.equals(left.itemId(), right.itemId());
    }
}
