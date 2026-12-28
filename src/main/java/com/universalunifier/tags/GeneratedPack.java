package com.universalunifier.tags;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.universalunifier.config.UnifierConfig;
import com.universalunifier.debug.UnifierLog;
import com.universalunifier.unification.UnificationRuntime;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Datapack généré : tags canoniques enrichis et masquage viewer.
 * Écrit sur disque pour le prochain reload. La simulation n'écrit rien.
 */
public final class GeneratedPack {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String PACK_META = """
            {
              "pack": {
                "description": "Universal Ore Unifier generated tags",
                "min_format": [101, 1],
                "max_format": [101, 1]
              }
            }
            """;

    private GeneratedPack() {}

    public static Path root() {
        return FMLPaths.CONFIGDIR.get().resolve("universalunifier").resolve("generated_pack");
    }

    public static void write(UnificationRuntime.State state, UnifierConfig.Snapshot config) {
        if (!config.mutating()) {
            UnifierLog.info("Simulation mode: generated tag pack not written");
            writeEmptyPack();
            return;
        }
        Path root = root();
        try {
            clearExistingPack();
            Files.createDirectories(root);
            Files.writeString(root.resolve("pack.mcmeta"), PACK_META, StandardCharsets.UTF_8);

            if (config.enrichTags()) {
                for (UnificationRuntime.Group group : state.groups()) {
                    writeTag("item", group);
                    if (group.category().equals("ores") || group.category().equals("storage_blocks")) {
                        writeTag("block", group);
                    }
                }
            }
            if (config.hideDuplicatesInViewers()) {
                writeHidden(state);
            }
        } catch (IOException ex) {
            UnifierLog.error("Failed to write generated datapack", ex);
        }
    }

    public static void writeEmptyPack() {
        try {
            clearExistingPack();
            Files.createDirectories(root());
            Files.writeString(root().resolve("pack.mcmeta"), PACK_META, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            UnifierLog.error("Failed to clear generated datapack", ex);
        }
    }

    private static void clearExistingPack() {
        Path root = root();
        if (!Files.exists(root)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    public static void addPackFinder(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) {
            return;
        }
        Path root = root();
        if (!Files.isDirectory(root) || !Files.exists(root.resolve("pack.mcmeta"))) {
            return;
        }
        PackLocationInfo location = new PackLocationInfo(
                "universalunifier_generated",
                Component.literal("Universal Ore Unifier"),
                PackSource.BUILT_IN,
                Optional.empty()
        );
        Pack.ResourcesSupplier supplier = new Pack.ResourcesSupplier() {
            @Override
            public PathPackResources openPrimary(PackLocationInfo locationInfo) {
                return new PathPackResources(locationInfo, root);
            }

            @Override
            public PathPackResources openFull(PackLocationInfo locationInfo, Pack.Metadata metadata) {
                return new PathPackResources(locationInfo, root);
            }
        };
        Pack pack = Pack.readMetaAndCreate(
                location,
                supplier,
                PackType.SERVER_DATA,
                new PackSelectionConfig(true, Pack.Position.TOP, true)
        );
        if (pack != null) {
            event.addRepositorySource(consumer -> consumer.accept(pack));
        }
    }

    private static void writeTag(String registry, UnificationRuntime.Group group) throws IOException {
        Path file = root().resolve("data").resolve("c").resolve("tags").resolve(registry)
                .resolve(group.category()).resolve(group.material() + ".json");
        Files.createDirectories(file.getParent());
        JsonObject json = new JsonObject();
        json.addProperty("replace", false);
        JsonArray values = new JsonArray();
        Set<String> members = new LinkedHashSet<>(group.members());
        members.add(group.canonicalItem());
        members.stream().sorted().forEach(id -> {
            JsonObject entry = new JsonObject();
            entry.addProperty("id", id);
            entry.addProperty("required", false);
            values.add(entry);
        });
        json.add("values", values);
        Files.writeString(file, GSON.toJson(json), StandardCharsets.UTF_8);
    }

    private static void writeHidden(UnificationRuntime.State state) throws IOException {
        Path file = root().resolve("data").resolve("c").resolve("tags").resolve("item").resolve("hidden_from_recipe_viewers.json");
        Files.createDirectories(file.getParent());
        JsonObject json = new JsonObject();
        json.addProperty("replace", false);
        JsonArray values = new JsonArray();
        state.replacements().keySet().stream().sorted().forEach(id -> {
            JsonObject entry = new JsonObject();
            entry.addProperty("id", id);
            entry.addProperty("required", false);
            values.add(entry);
        });
        json.add("values", values);
        Files.writeString(file, GSON.toJson(json), StandardCharsets.UTF_8);
    }
}
