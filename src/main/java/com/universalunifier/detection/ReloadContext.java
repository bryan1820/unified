package com.universalunifier.detection;

import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.jetbrains.annotations.Nullable;

/**
 * Contexte du rechargement serveur en cours. Rempli avant le chargement des recettes.
 */
public final class ReloadContext {
    private static volatile ResourceManager resources;
    private static volatile ICondition.IContext tags;
    private static volatile boolean detectedThisReload;

    private ReloadContext() {}

    public static void begin(ResourceManager resourceManager, @Nullable ICondition.IContext tagContext) {
        resources = resourceManager;
        tags = tagContext;
        detectedThisReload = false;
    }

    public static void markDetected() {
        detectedThisReload = true;
    }

    public static boolean detectedThisReload() {
        return detectedThisReload;
    }

    public static @Nullable ResourceManager resources() {
        return resources;
    }

    public static @Nullable ICondition.IContext tags() {
        return tags;
    }

    public static void clear() {
        resources = null;
        tags = null;
        detectedThisReload = false;
    }
}
