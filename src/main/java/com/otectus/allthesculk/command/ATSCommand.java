package com.otectus.allthesculk.command;

import com.google.gson.GsonBuilder;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.compat.Integrations;
import com.otectus.allthesculk.diag.BiomeSampler;
import com.otectus.allthesculk.diag.ChunkScan;
import com.otectus.allthesculk.diag.InventoryDump;
import com.otectus.allthesculk.diag.Status;
import com.otectus.allthesculk.material.MaterialRecords;
import com.otectus.allthesculk.portal.DonorDimensions;
import com.otectus.allthesculk.world.CavernJigsawStructure;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * {@code /allthesculk}: operator diagnostics (plus a player escape hatch only when the donor dimensions are kept).
 * <ul>
 *   <li>{@code status}: integration report (versions, active biome source, habitats, key recipe, portal policy, invalid mappings).</li>
 *   <li>{@code material <id>}: the reviewed record covering an item or block: canonical output, sources, contexts, exceptions.</li>
 *   <li>{@code arena <structure>}: an arena's host requirements: biomes, terrain adaptation, cavern placement, spacing and start templates.</li>
 *   <li>{@code sample biomes|climate [seed] [radius] [step]}: opt-in, bounded engine sampling; writes a JSON report under the world folder.</li>
 *   <li>{@code escape} (any player, only with {@code removeDonorDimensions=false}): leave a sealed donor dimension.</li>
 * </ul>
 */
public final class ATSCommand {
    private ATSCommand() {}

    private static final int MAX_RADIUS = 8192;
    private static final int MIN_STEP = 32;

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("allthesculk");
        if (!DonorDimensions.removing() || Integrations.Entry.BEYOND_DEEPEST_DARK.isActive()) {
            root.then(Commands.literal("escape").executes(ATSCommand::escape));
        }
        dispatcher.register(root
                .then(Commands.literal("status").requires(s -> s.hasPermission(2))
                        .executes(c -> status(c, false))
                        .then(Commands.literal("verbose").executes(c -> status(c, true))))
                .then(Commands.literal("material").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("id", ResourceLocationArgument.id()).executes(ATSCommand::material)))
                .then(Commands.literal("arena").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("structure", ResourceLocationArgument.id()).executes(ATSCommand::arena)))
                .then(Commands.literal("sample").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("biomes")
                                .executes(c -> sampleBiomes(c, c.getSource().getServer().getWorldData().worldGenOptions().seed(), 2048, 64))
                                .then(Commands.argument("seed", LongArgumentType.longArg())
                                        .executes(c -> sampleBiomes(c, LongArgumentType.getLong(c, "seed"), 2048, 64))
                                        .then(Commands.argument("radius", IntegerArgumentType.integer(64, MAX_RADIUS))
                                                .executes(c -> sampleBiomes(c, LongArgumentType.getLong(c, "seed"), IntegerArgumentType.getInteger(c, "radius"), 64))
                                                .then(Commands.argument("step", IntegerArgumentType.integer(MIN_STEP, 1024))
                                                        .executes(c -> sampleBiomes(c, LongArgumentType.getLong(c, "seed"),
                                                                IntegerArgumentType.getInteger(c, "radius"), IntegerArgumentType.getInteger(c, "step")))))))
                        .then(Commands.literal("climate")
                                .executes(c -> sampleClimate(c, c.getSource().getServer().getWorldData().worldGenOptions().seed()))
                                .then(Commands.argument("seed", LongArgumentType.longArg())
                                        .executes(c -> sampleClimate(c, LongArgumentType.getLong(c, "seed"))))))
                .then(Commands.literal("scan").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("chunkX", IntegerArgumentType.integer())
                                .then(Commands.argument("chunkZ", IntegerArgumentType.integer())
                                        .then(Commands.argument("radius", IntegerArgumentType.integer(0, 12)).executes(ATSCommand::scan)))))
                .then(Commands.literal("inventory").requires(s -> s.hasPermission(2)).executes(ATSCommand::inventory)));
    }

    private static int status(CommandContext<CommandSourceStack> ctx, boolean verbose) {
        Status.Report report = Status.build(ctx.getSource().getServer(), verbose);
        report.lines().forEach(l -> ctx.getSource().sendSuccess(() -> Component.literal(l), false));
        if (report.problems().isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.literal("no problems found").withStyle(ChatFormatting.GREEN), false);
        } else {
            report.problems().forEach(p -> ctx.getSource().sendFailure(Component.literal("problem: " + p)));
        }
        return report.problems().isEmpty() ? 1 : 0;
    }

    private static int material(CommandContext<CommandSourceStack> ctx) {
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "id");
        CommandSourceStack src = ctx.getSource();
        boolean item = ForgeRegistries.ITEMS.containsKey(id), block = ForgeRegistries.BLOCKS.containsKey(id);
        src.sendSuccess(() -> Component.literal(id + ": item=" + item + " block=" + block), false);
        Optional<Map.Entry<ResourceLocation, MaterialRecords.Record>> found = MaterialRecords.get().find(id);
        if (found.isEmpty()) {
            src.sendSuccess(() -> Component.literal("no equalization record: kept as its own material, unchanged"), false);
            return 1;
        }
        MaterialRecords.Record r = found.get().getValue();
        String role = r.canonical().filter(id::equals).isPresent() ? "canonical" : r.sources().contains(id) ? "duplicate source" : "exception";
        src.sendSuccess(() -> Component.literal("family " + r.family() + " (" + found.get().getKey() + "), role: " + role), false);
        src.sendSuccess(() -> Component.literal("canonical: " + r.canonical().map(ResourceLocation::toString).orElse("none (distinct materials kept)")), false);
        src.sendSuccess(() -> Component.literal("sources: " + r.sources() + " contexts: " + r.contexts() + " exceptions: " + r.exceptions()), false);
        src.sendSuccess(() -> Component.literal("treatment: " + r.treatment()), false);
        return 1;
    }

    private static int arena(CommandContext<CommandSourceStack> ctx) {
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "structure");
        CommandSourceStack src = ctx.getSource();
        MinecraftServer server = src.getServer();
        Registry<Structure> structures = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure s = structures.get(id);
        if (s == null) {
            src.sendFailure(Component.literal("unknown structure " + id));
            return 0;
        }
        Holder<Structure> holder = structures.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(Registries.STRUCTURE, id));
        src.sendSuccess(() -> Component.literal(id + ": type=" + ForgeRegistriesHelper.typeName(server, s) + " step=" + s.step()
                + " terrain=" + s.terrainAdaptation() + " biomes=" + s.biomes().size()), false);
        Set<String> tags = new LinkedHashSet<>();
        holder.tags().forEach(t -> tags.add("#" + t.location()));
        src.sendSuccess(() -> Component.literal("tags: " + tags), false);
        server.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).entrySet().forEach(e -> {
            StructureSet set = e.getValue();
            if (set.structures().stream().anyMatch(x -> x.structure().value() == s)) {
                String placement = set.placement() instanceof RandomSpreadStructurePlacement r
                        ? "random_spread spacing=" + r.spacing() + " separation=" + r.separation()
                        : set.placement().getClass().getSimpleName();
                src.sendSuccess(() -> Component.literal("set " + e.getKey().location() + ": " + placement), false);
            }
        });
        if (s instanceof CavernJigsawStructure cavern) {
            CavernJigsawStructure.CavernPlacement p = cavern.cavern();
            src.sendSuccess(() -> Component.literal("otherside placement: floor y " + p.minFloorY() + ".." + p.maxFloorY()
                    + ", clearance " + p.clearance() + ", floor_offset " + p.floorOffset() + ", box y " + p.minY() + ".." + p.maxY()
                    + ", min_open_columns " + p.minOpenColumns() + ", require_perimeter_open " + p.requirePerimeterOpen()), false);
            StructureTemplatePool pool = cavern.startPool().value();
            List<StructurePoolElement> elements = pool.getShuffledTemplates(RandomSource.create(0));
            Set<String> sizes = new LinkedHashSet<>();
            for (StructurePoolElement el : elements) {
                sizes.add(el.toString().replaceAll(".*Left\\[|\\]\\].*", "") + " " + el.getSize(server.getStructureManager(), Rotation.NONE).toShortString());
            }
            src.sendSuccess(() -> Component.literal("start templates (x,y,z): " + sizes), false);
        }
        return 1;
    }

    private static int sampleBiomes(CommandContext<CommandSourceStack> ctx, long seed, int radius, int step) {
        CommandSourceStack src = ctx.getSource();
        long t0 = System.nanoTime();
        BiomeSampler.Report report = BiomeSampler.sample(src.getServer(), seed, 0, 0, radius, step);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        Path file = writeReport(src.getServer(), "biomes-" + seed + "-r" + radius + "-s" + step + ".json", report);
        report.countsByY().forEach((y, counts) -> src.sendSuccess(() -> Component.literal("y=" + y + ": " + counts.size() + " biomes"), false));
        src.sendSuccess(() -> Component.literal("nearest occurrence from 0,0: " + report.nearest()), false);
        src.sendSuccess(() -> Component.literal(report.samples() + " samples in " + ms + " ms; report: " + file), false);
        return report.nearest().size();
    }

    private static int sampleClimate(CommandContext<CommandSourceStack> ctx, long seed) {
        CommandSourceStack src = ctx.getSource();
        float[] qs = {0.0f, 0.1f, 0.2f, 0.3f, 0.4f, 0.5f, 0.6f, 0.7f, 0.8f, 0.9f, 1.0f};
        Map<String, float[]> q = BiomeSampler.climateQuantiles(src.getServer(), seed, 8192, 64, qs);
        Path file = writeReport(src.getServer(), "climate-" + seed + ".json", Map.of("quantiles", qs, "values", q));
        q.forEach((axis, v) -> src.sendSuccess(() -> Component.literal(axis + " deciles: " + java.util.Arrays.toString(v)), false));
        src.sendSuccess(() -> Component.literal("report: " + file), false);
        return 1;
    }

    private static int scan(CommandContext<CommandSourceStack> ctx) {
        int cx = IntegerArgumentType.getInteger(ctx, "chunkX"), cz = IntegerArgumentType.getInteger(ctx, "chunkZ");
        int r = IntegerArgumentType.getInteger(ctx, "radius");
        long t0 = System.nanoTime();
        ChunkScan.Report report = ChunkScan.scan(ctx.getSource().getLevel(), cx, cz, r);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        Path file = writeReport(ctx.getSource().getServer(), "scan-" + ctx.getSource().getLevel().dimension().location().getPath()
                + "-" + cx + "_" + cz + "_r" + r + ".json", report);
        ctx.getSource().sendSuccess(() -> Component.literal("scanned " + (2 * r + 1) * (2 * r + 1) + " chunks in " + ms + " ms, "
                + report.structureStarts().size() + " structure starts; report: " + file), false);
        return report.structureStarts().size();
    }

    private static int inventory(CommandContext<CommandSourceStack> ctx) {
        Path file = writeReport(ctx.getSource().getServer(), "inventory.json", InventoryDump.build(ctx.getSource().getServer()));
        ctx.getSource().sendSuccess(() -> Component.literal("inventory: " + file), false);
        return 1;
    }

    private static Path writeReport(MinecraftServer server, String name, Object data) {
        Path dir = server.getWorldPath(LevelResource.ROOT).resolve("allthesculk").resolve("reports");
        Path file = dir.resolve(name);
        try {
            Files.createDirectories(dir);
            Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(data));
        } catch (IOException e) {
            return Path.of("<write failed: " + e.getMessage() + ">");
        }
        return file;
    }

    private static int escape(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        if (!DonorDimensions.inDonor(player)) {
            ctx.getSource().sendFailure(Component.translatable("message.allthesculk.escape_not_needed"));
            return 0;
        }
        DonorDimensions.escape(player);
        ctx.getSource().sendSuccess(() -> Component.translatable("message.allthesculk.escaped"), false);
        return 1;
    }

    /** Structure type registry name for display. */
    static final class ForgeRegistriesHelper {
        static String typeName(MinecraftServer server, Structure s) {
            return String.valueOf(server.registryAccess().registryOrThrow(Registries.STRUCTURE_TYPE).getKey(s.type()));
        }
    }
}
