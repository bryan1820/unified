package com.universalunifier.detection;

import com.universalunifier.UniversalUnifier;
import com.universalunifier.config.UnifierConfig;
import com.universalunifier.debug.UnifierLog;
import com.universalunifier.unification.UnificationRuntime;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.neoforge.resource.ContextAwareReloadListener;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Scanne les tags et choisit les items canoniques avant {@code RecipeManager}.
 * Les recettes sont le premier listener vanilla : le scan ne peut pas attendre le serveur.
 */
public final class UnifierReloadListener extends ContextAwareReloadListener {
    public static final UnifierReloadListener INSTANCE = new UnifierReloadListener();
    public static final Identifier ID = Identifier.fromNamespaceAndPath(UniversalUnifier.NAMESPACE, "detect_resources");

    private UnifierReloadListener() {}

    @Override
    public CompletableFuture<Void> reload(
            PreparableReloadListener.SharedState currentReload,
            Executor taskExecutor,
            PreparableReloadListener.PreparationBarrier preparationBarrier,
            Executor reloadExecutor
    ) {
        return CompletableFuture.runAsync(() -> {
            ReloadContext.begin(currentReload.resourceManager(), getContext());
            UnifierConfig.Snapshot config = UnificationRuntime.config();
            UnificationRuntime.State state = ResourceDetector.detect(currentReload.resourceManager(), getContext(), config);
            UnificationRuntime.replace(state);
            ReloadContext.markDetected();
            UnifierLog.info("Scan avant recettes : {} groupe(s), {} remplacement(s)", state.groups().size(), state.replacements().size());
        }, taskExecutor).thenCompose(preparationBarrier::wait);
    }
}
