package com.universalunifier.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.universalunifier.config.UnifierConfig;
import com.universalunifier.debug.UnifierLog;
import com.universalunifier.detection.ReloadContext;
import com.universalunifier.detection.ResourceDetector;
import com.universalunifier.tags.GeneratedPack;
import com.universalunifier.unification.UnificationRuntime;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class UnifierCommands {
    private UnifierCommands() {}

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("unifier")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("reload").executes(ctx -> reload(ctx.getSource())))
                .then(Commands.literal("scan").executes(ctx -> scan(ctx.getSource())))
                .then(Commands.literal("report").executes(ctx -> report(ctx.getSource())))
                .then(Commands.literal("list")
                        .executes(ctx -> list(ctx.getSource(), null))
                        .then(Commands.argument("resource", StringArgumentType.word())
                                .executes(ctx -> list(ctx.getSource(), StringArgumentType.getString(ctx, "resource")))))
                .then(Commands.literal("simulate").executes(ctx -> simulate(ctx.getSource())))
                .then(Commands.literal("debug").executes(ctx -> debug(ctx.getSource())))
        );
    }

    private static int reload(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        source.sendSuccess(() -> Component.translatable("commands.unifier.reload"), true);
        UnifierLog.info("Command /unifier reload");
        server.reloadResources(server.getPackRepository().getSelectedIds()).exceptionally(error -> {
            UnifierLog.error("Reload failed", error);
            return null;
        });
        return 1;
    }

    private static int scan(CommandSourceStack source) {
        UnifierConfig.Snapshot config = UnificationRuntime.config();
        UnificationRuntime.State previous = UnificationRuntime.state();
        UnificationRuntime.State rescanned = ResourceDetector.detect(source.getServer().getResourceManager(), ReloadContext.tags(), config);
        UnificationRuntime.replace(rescanned.withRecipes(previous.rewrittenRecipes(), previous.disabledRecipes(), previous.warnings())
                .withWorldgen(previous.neutralizedFeatures(), previous.mixedFeaturesKept())
                .withLoot(previous.lootRewrites()));
        UnificationRuntime.State state = UnificationRuntime.state();
        source.sendSuccess(() -> Component.translatable("commands.unifier.scan", state.groups().size(), state.replacements().size()), false);
        UnifierLog.info("Command /unifier scan groups={} replacements={}", state.groups().size(), state.replacements().size());
        return state.groups().size();
    }

    private static int report(CommandSourceStack source) {
        String report = UnificationRuntime.state().report();
        UnifierLog.info("Command /unifier report\n{}", report);
        for (String line : report.split("\n")) {
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return 1;
    }

    private static int list(CommandSourceStack source, String resource) {
        UnificationRuntime.State state = UnificationRuntime.state();
        if (state.groups().isEmpty()) {
            source.sendSuccess(() -> Component.translatable("commands.unifier.list.empty"), false);
            UnifierLog.info("Command /unifier list{} -> empty", resource == null ? "" : " " + resource);
            return 0;
        }
        int shown = 0;
        for (UnificationRuntime.Group group : state.groups()) {
            if (resource != null && !group.material().equalsIgnoreCase(resource) && !group.key().equalsIgnoreCase(resource)) {
                continue;
            }
            shown++;
            String line = group.key() + " -> " + group.canonicalItem() + " " + group.members();
            source.sendSuccess(() -> Component.literal(line), false);
            UnifierLog.info("Command /unifier list{} : {}", resource == null ? "" : " " + resource, line);
        }
        if (shown == 0) {
            source.sendSuccess(() -> Component.translatable("commands.unifier.list.missing", resource), false);
            UnifierLog.info("Command /unifier list {} -> missing", resource);
        }
        return shown;
    }

    private static int simulate(CommandSourceStack source) {
        boolean next = !UnificationRuntime.simulationForced();
        UnificationRuntime.setSimulationForced(next);
        if (next) {
            GeneratedPack.writeEmptyPack();
        }
        source.sendSuccess(() -> Component.translatable(next ? "commands.unifier.simulate.on" : "commands.unifier.simulate.off"), true);
        UnifierLog.info("Command /unifier simulate forced={}", next);
        reload(source);
        return 1;
    }

    private static int debug(CommandSourceStack source) {
        UnificationRuntime.setDebugForced(true);
        source.sendSuccess(() -> Component.translatable("commands.unifier.debug"), false);
        UnifierLog.info("Command /unifier debug");
        UnifierLog.info("Generated pack: {}", GeneratedPack.root());
        UnifierLog.info("{}", UnificationRuntime.state().report());
        return 1;
    }
}
