package com.otectus.allthesculk.compat;

import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.AllTheSculk;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.locating.IModFile;
import net.minecraftforge.resource.PathPackResources;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Registers conditional built-in server data packs from {@code builtin_packs/<id>/} using Forge's
 * {@link AddPackFindersEvent}. Packs only activate when their target mods and config switches are enabled, keeping
 * upstream worldgen, tags, recipes, advancements, loot modifiers, and ProjectE conversions unpolluted when inactive.
 */
public final class ConditionalPacks {
    private ConditionalPacks() {}

    public record PackSpec(String dirName, String title, BooleanSupplier enabled, String ownerIntegration) {
        public String packId() {
            return AllTheSculk.MOD_ID + ":" + dirName;
        }
    }

    public static final List<PackSpec> SPECS = List.of(
            new PackSpec("compat_dungeons_dd", "All the Sculk: Dungeons and Villages Compat",
                    Integrations.Entry.DUNGEONS_AND_VILLAGES::isActive, Integrations.Entry.DUNGEONS_AND_VILLAGES.id),
            new PackSpec("compat_resonant_synthesis", "All the Sculk: Resonant Synthesis Compat",
                    Integrations.Entry.RESONANT_SYNTHESIS::isActive, Integrations.Entry.RESONANT_SYNTHESIS.id),
            new PackSpec("compat_spellbooks", "All the Sculk: Spellbooks Compat",
                    Integrations.Entry.SPELLBOOKS::isActive, Integrations.Entry.SPELLBOOKS.id),
            new PackSpec("compat_cataclysm_progression", "All the Sculk: Cataclysm Progression Compat",
                    Integrations.Entry.CATACLYSM_PROGRESSION::isActive, Integrations.Entry.CATACLYSM_PROGRESSION.id),
            new PackSpec("compat_cataclysm_netherite_removal", "All the Sculk: Deterministic Cataclysm Netherite Removal",
                    () -> Integrations.Entry.CATACLYSM_PROGRESSION.isActive()
                            && ATSConfig.safeCommonBool(ATSConfig.CATACLYSM_DETERMINISTIC_NETHERITE_REMOVAL,
                            "integrations", "cataclysmDeterministicNetheriteRemoval"),
                    Integrations.Entry.CATACLYSM_PROGRESSION.id),
            new PackSpec("compat_delight", "All the Sculk: Delight Compat",
                    Integrations.Entry.DELIGHT::isActive, Integrations.Entry.DELIGHT.id),
            new PackSpec("compat_emc_guard", "All the Sculk: ProjectE Progression Guard",
                    () -> Integrations.Entry.EMC_GUARD.isActive() && ATSConfig.isProtectedEmcPolicy(),
                    Integrations.Entry.EMC_GUARD.id),
            new PackSpec("compat_regrowth_ecology", "All the Sculk: Regrowth Compatibility & Ecological Bridge",
                    Integrations.Entry.REGROWTH::isActive, Integrations.Entry.REGROWTH.id),
            new PackSpec("compat_create_deep_dark", "All the Sculk: Create Deep Dark Conservation",
                    Integrations.Entry.CREATE_DEEP_DARK::isActive, Integrations.Entry.CREATE_DEEP_DARK.id),
            new PackSpec("compat_sculk_horde", "All the Sculk: Sculk Horde Protection & Faction Tags",
                    Integrations.Entry.SCULK_HORDE::isActive, Integrations.Entry.SCULK_HORDE.id),
            new PackSpec("compat_beyond_deepest_dark_recipes", "All the Sculk: Beyond Deepest Dark Echo Recipe Resolution",
                    () -> ModList.get().isLoaded(BeyondDeepestDarkCompat.MOD_ID), Integrations.Entry.BEYOND_DEEPEST_DARK.id),
            new PackSpec("compat_beyond_deepest_dark_merged", "All the Sculk: Beyond Deepest Dark Merged Expansion",
                    Integrations.Entry.BEYOND_DEEPEST_DARK::isActive, Integrations.Entry.BEYOND_DEEPEST_DARK.id)
    );

    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) return;
        IModFile modFile = ModList.get().getModFileById(AllTheSculk.MOD_ID).getFile();
        event.addRepositorySource(consumer -> {
            for (PackSpec spec : SPECS) {
                if (!spec.enabled().getAsBoolean()) continue;
                Path dir = modFile.findResource("builtin_packs", spec.dirName());
                if (dir == null || !Files.isDirectory(dir)) {
                    AllTheSculk.LOGGER.warn("Missing built-in compatibility pack directory: builtin_packs/{}", spec.dirName());
                    continue;
                }
                Pack pack = Pack.readMetaAndCreate(
                        spec.packId(),
                        Component.literal(spec.title()),
                        true,
                        id -> new PathPackResources(id, true, dir),
                        PackType.SERVER_DATA,
                        Pack.Position.TOP,
                        PackSource.BUILT_IN
                );
                if (pack != null) {
                    consumer.accept(pack);
                } else {
                    AllTheSculk.LOGGER.warn("Failed to read pack.mcmeta for built-in pack {}", spec.packId());
                }
            }
        });
    }

    public static List<String> expectedActivePackIds() {
        return SPECS.stream()
                .filter(s -> s.enabled().getAsBoolean())
                .map(PackSpec::packId)
                .toList();
    }
}
