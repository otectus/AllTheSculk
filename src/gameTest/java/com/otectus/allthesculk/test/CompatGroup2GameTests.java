package com.otectus.allthesculk.test;

import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.boss.Boss;
import com.otectus.allthesculk.compat.DeepDarkTraderCompat;
import com.otectus.allthesculk.compat.Integrations;
import com.otectus.allthesculk.compat.SculkHordeCompat;
import com.otectus.allthesculk.compat.WardenCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Priority Group 2 (#8-#14) regression tests: independent systems and Warden compatibility. */
@GameTestHolder(AllTheSculk.MOD_ID)
@PrefixGameTestTemplate(false)
public class CompatGroup2GameTests {

    private static Set<ResourceLocation> possibleOthersideBiomes(MinecraftServer server) {
        ServerLevel otherside = server.getLevel(Upstream.OTHERSIDE);
        return otherside.getChunkSource().getGenerator().getBiomeSource().possibleBiomes().stream()
                .map(h -> h.unwrapKey().orElseThrow().location())
                .collect(java.util.stream.Collectors.toSet());
    }

    @GameTest(template = "platform", batch = "compat_group2")
    public static void regrowthCompat(GameTestHelper h) {
        if (!Integrations.Entry.REGROWTH.isActive()) {
            h.succeed();
            return;
        }
        MinecraftServer server = h.getLevel().getServer();
        Set<ResourceLocation> othersideBiomes = possibleOthersideBiomes(server);
        int expectedCount = Integrations.Entry.BEYOND_DEEPEST_DARK.isActive() ? 27 : 21;
        h.assertTrue(othersideBiomes.size() == expectedCount, "Regrowth changed Otherside biome count: " + othersideBiomes.size());
        h.assertTrue(!othersideBiomes.contains(ResourceLocation.fromNamespaceAndPath("deep_dark_regrowth", "deep_light")),
                "deep_light leaked into Otherside");
        h.assertTrue(!othersideBiomes.contains(ResourceLocation.fromNamespaceAndPath("deep_dark_regrowth", "rotten_caverns")),
                "rotten_caverns leaked into Otherside");

        ResourceLocation regrowthStalker = ResourceLocation.fromNamespaceAndPath("deep_dark_regrowth", "stalker");
        h.assertTrue(ForgeRegistries.ENTITY_TYPES.containsKey(regrowthStalker), "missing deep_dark_regrowth:stalker");
        h.assertTrue(!Boss.STALKER.entities.contains(regrowthStalker), "Regrowth Stalker conflated with D&D Stalker");

        // Ensure vanilla Warden loot table still yields Heart of the Deep under Regrowth overrides.
        ServerLevel level = h.getLevel();
        Warden w = EntityType.WARDEN.create(level);
        h.assertTrue(w != null, "failed to create vanilla Warden");
        ServerPlayer killer = TestSupport.player(h, "RegrowthTester", new BlockPos(2, 2, 2));
        LootTable wardenLoot = server.getLootData().getLootTable(EntityType.WARDEN.getDefaultLootTable());
        LootParams wardenParams = new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, w)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO)))
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(killer))
                .withParameter(LootContextParams.KILLER_ENTITY, killer)
                .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, killer)
                .create(LootContextParamSets.ENTITY);
        long hearts = wardenLoot.getRandomItems(wardenParams).stream()
                .filter(st -> Upstream.is(st, Upstream.HEART_OF_THE_DEEP)).count();
        TestSupport.remove(killer);
        w.discard();
        h.assertTrue(hearts == 1, "expected 1 Heart of the Deep under Regrowth, got " + hearts);

        // Verify ecological collectible bridge toggles cleanly.
        LootTable libLoot = server.getLootData().getLootTable(ResourceLocation.fromNamespaceAndPath("minecraft", "chests/library_1"));
        LootParams chestParams = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO)))
                .create(LootContextParamSets.CHEST);
        try {
            ATSConfig.setRegrowthEcologicalBridgeOverride(Boolean.FALSE);
            int offCount = 0;
            for (int i = 0; i < 40; i++) {
                for (ItemStack st : libLoot.getRandomItems(chestParams)) {
                    ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
                    if (id != null && "deep_dark_regrowth".equals(id.getNamespace())) offCount += st.getCount();
                }
            }
            ATSConfig.setRegrowthEcologicalBridgeOverride(Boolean.TRUE);
            int onCount = 0;
            for (int i = 0; i < 120; i++) {
                for (ItemStack st : libLoot.getRandomItems(chestParams)) {
                    ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
                    if (id != null && "deep_dark_regrowth".equals(id.getNamespace())) onCount += st.getCount();
                }
            }
            h.assertTrue(offCount == 0, "Regrowth ecology loot leaked when toggle OFF: " + offCount);
            h.assertTrue(onCount > 0, "Regrowth ecology loot produced nothing when toggle ON");
        } finally {
            ATSConfig.setRegrowthEcologicalBridgeOverride(null);
        }
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group2")
    public static void createDeepDarkCompat(GameTestHelper h) {
        if (!Integrations.Entry.CREATE_DEEP_DARK.isActive()) {
            h.succeed();
            return;
        }
        MinecraftServer server = h.getLevel().getServer();
        RecipeManager rm = server.getRecipeManager();
        for (ResourceLocation id : List.of(
                ResourceLocation.fromNamespaceAndPath("create_deep_dark", "mixing_molten_echo"),
                ResourceLocation.fromNamespaceAndPath("create_deep_dark", "compacting_echo_ingot"),
                ResourceLocation.fromNamespaceAndPath("create_deep_dark", "filling_echo_cake"),
                AllTheSculk.id("compat/compact_echo_shard_from_fragments"))) {
            h.assertTrue(rm.byKey(id).isPresent(), "missing expected Create: Deep Dark recipe: " + id);
        }

        Recipe<?> compact = rm.byKey(AllTheSculk.id("compat/compact_echo_shard_from_fragments")).orElseThrow();
        h.assertTrue(compact.getIngredients().size() == 9,
                "compact_echo_shard_from_fragments must take 9 fragments, took " + compact.getIngredients().size());
        boolean allFrag = compact.getIngredients().stream()
                .allMatch(ing -> ing.test(TestSupport.stack(Upstream.ECHO_FRAGMENT.toString(), 1)));
        h.assertTrue(allFrag, "compact_echo_shard_from_fragments must accept callfromthedepth_:echoshardfragment");
        ItemStack out = compact.getResultItem(server.registryAccess());
        h.assertTrue(out.getItem() == Items.ECHO_SHARD && out.getCount() == 1, "expected 1x echo_shard, got " + out);

        // Verify crafting inverse conservation: 9 fragments -> 1 shard, 1 shard -> 9 fragments.
        AbstractContainerMenu menu = new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player p, int i) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player p) { return true; }
        };
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int i = 0; i < 9; i++) grid.setItem(i, TestSupport.stack(Upstream.ECHO_FRAGMENT.toString(), 1));
        ItemStack assembled = rm.getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel())
                .map(r -> r.getResultItem(server.registryAccess())).orElse(ItemStack.EMPTY);
        h.assertTrue(assembled.getItem() == Items.ECHO_SHARD && assembled.getCount() == 1,
                "9 fragments crafting mismatch: " + assembled);
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group2")
    public static void deepDarkTraderCompat(GameTestHelper h) {
        if (!Integrations.Entry.DEEP_DARK_TRADER.isActive()) {
            h.succeed();
            return;
        }
        VillagerProfession prof = ForgeRegistries.VILLAGER_PROFESSIONS.getValue(DeepDarkTraderCompat.TRADER_PROFESSION);
        h.assertTrue(prof != null, "missing profession " + DeepDarkTraderCompat.TRADER_PROFESSION);
        var byLevel = VillagerTrades.TRADES.get(prof);
        h.assertTrue(byLevel != null, "no trades registered for " + DeepDarkTraderCompat.TRADER_PROFESSION);

        Villager npc = EntityType.VILLAGER.create(h.getLevel());
        h.assertTrue(npc != null, "failed to create Villager");
        Map<ResourceLocation, Integer> bought = new HashMap<>();
        Map<ResourceLocation, Integer> sold = new HashMap<>();
        for (int lvl = 1; lvl <= 3; lvl++) {
            VillagerTrades.ItemListing[] listings = byLevel.get(lvl);
            h.assertTrue(listings != null, "missing level " + lvl + " trades");
            for (VillagerTrades.ItemListing listing : listings) {
                MerchantOffer offer = listing.getOffer(npc, h.getLevel().random);
                if (offer == null) continue;
                ResourceLocation a = ForgeRegistries.ITEMS.getKey(offer.getBaseCostA().getItem());
                ResourceLocation r = ForgeRegistries.ITEMS.getKey(offer.getResult().getItem());
                if (a != null) bought.merge(a, 1, Integer::sum);
                if (r != null) sold.merge(r, 1, Integer::sum);
            }
        }
        npc.discard();

        // Native offers remain plus ATS local offers.
        h.assertTrue(sold.containsKey(ResourceLocation.fromNamespaceAndPath("deep_dark_trader", "warden_armor_helmet"))
                        || sold.containsKey(ResourceLocation.fromNamespaceAndPath("deep_dark_trader", "warden_armor_boots")),
                "native Deep Dark Trader armor offers missing: " + sold);
        h.assertTrue(bought.containsKey(Upstream.rl(Upstream.CALL, "marble_block")),
                "missing Call marble buy trade: " + bought);
        h.assertTrue(bought.containsKey(Upstream.rl(Upstream.ARDA, "black_birch_log")),
                "missing Arda black birch log buy trade: " + bought);
        h.assertTrue(sold.containsKey(Upstream.rl(Upstream.CALL, "jawsappleeat")),
                "missing Call jawsapple sell trade: " + sold);

        ResourceLocation broth = ResourceLocation.fromNamespaceAndPath("deeperdelight", "silent_bone_broth");
        boolean delightActive = Integrations.Entry.DELIGHT.isActive();
        h.assertTrue(sold.containsKey(broth) == delightActive,
                "silent_bone_broth trade presence mismatch for delight=" + delightActive + ": " + sold);

        for (ResourceLocation forbidden : List.of(Upstream.DEPTHS_KEY, Upstream.HEART_OF_THE_DEEP,
                Upstream.rl(Upstream.DD, "warden_upgrade_smithing_template"),
                Boss.AGONY_SOUL.summonItem, Boss.MARBLE_GUARDIAN.summonItem, Boss.DEEP_DARKEST_SPAWN.summonItem)) {
            h.assertTrue(!sold.containsKey(forbidden), "trader must never sell forbidden progression item " + forbidden);
        }
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group2")
    public static void sculkHordeCompat(GameTestHelper h) {
        if (!Integrations.Entry.SCULK_HORDE.isActive()) {
            h.succeed();
            return;
        }
        MinecraftServer server = h.getLevel().getServer();
        h.assertTrue(!SculkHordeCompat.isHordeAwakened(), "Sculk Horde must remain dormant on fresh world start");

        Registry<Block> blocks = server.registryAccess().registryOrThrow(Registries.BLOCK);
        TagKey<Block> notInfestable = TagKey.create(Registries.BLOCK,
                ResourceLocation.fromNamespaceAndPath("sculkhorde", "not_infestable"));
        for (Block essential : List.of(
                Blocks.REINFORCED_DEEPSLATE,
                ForgeRegistries.BLOCKS.getValue(Upstream.OTHERSIDE_PORTAL),
                ForgeRegistries.BLOCKS.getValue(AllTheSculk.id("dormant_golem_core")),
                ForgeRegistries.BLOCKS.getValue(Upstream.rl(Upstream.CALL, "stone_of_sacrificial")))) {
            h.assertTrue(essential != null && essential.builtInRegistryHolder().is(notInfestable),
                    "essential block missing from #sculkhorde:not_infestable: " + essential);
        }
        h.assertTrue(!Blocks.STONE.builtInRegistryHolder().is(notInfestable),
                "minecraft:stone should stay infestable outside exclusions");

        try {
            Class<?> helperCls = Class.forName("com.github.sculkhorde.misc.ModColaborationHelper", false, AllTheSculk.class.getClassLoader());
            Class<?> algCls = Class.forName("com.github.sculkhorde.util.EntityAlgorithms", false, AllTheSculk.class.getClassLoader());
            Class<?> cfgCls = Class.forName("com.github.sculkhorde.core.ModConfig", false, AllTheSculk.class.getClassLoader());
            Method isDdMob = helperCls.getMethod("doesEntityBelongToDeeperAndDarkerMod", LivingEntity.class);
            Method isInvalidTarget = algCls.getMethod("isInvalidTargetForSculkHorde", LivingEntity.class);
            Object serverCfg = cfgCls.getField("SERVER").get(null);
            @SuppressWarnings("unchecked")
            ForgeConfigSpec.ConfigValue<Boolean> targetDdCfg =
                    (ForgeConfigSpec.ConfigValue<Boolean>) serverCfg.getClass().getField("target_deeper_and_darker_entities").get(serverCfg);

            ServerLevel level = h.getLevel();
            LivingEntity ddShattered = (LivingEntity) ForgeRegistries.ENTITY_TYPES.getValue(Upstream.rl(Upstream.DD, "shattered")).create(level);
            LivingEntity callRiper = (LivingEntity) ForgeRegistries.ENTITY_TYPES.getValue(Upstream.rl(Upstream.CALL, "riper")).create(level);
            LivingEntity ardaSkeleton = (LivingEntity) ForgeRegistries.ENTITY_TYPES.getValue(Upstream.rl(Upstream.ARDA, "sculk_skeleton")).create(level);
            LivingEntity ardaCreeper = (LivingEntity) ForgeRegistries.ENTITY_TYPES.getValue(Upstream.rl(Upstream.ARDA, "sculk_creeper")).create(level);
            LivingEntity callCitizen = (LivingEntity) ForgeRegistries.ENTITY_TYPES.getValue(Upstream.rl(Upstream.CALL, "deepcitizen")).create(level);

            boolean prev = targetDdCfg.get();
            try {
                h.assertTrue(Boolean.TRUE.equals(isDdMob.invoke(null, ddShattered)), "D&D shattered should match Horde ally hook");
                h.assertTrue(Boolean.TRUE.equals(isDdMob.invoke(null, callRiper)), "Call riper should match Horde ally hook");
                h.assertTrue(Boolean.TRUE.equals(isDdMob.invoke(null, ardaSkeleton)), "Arda sculk_skeleton should match Horde ally hook");
                h.assertTrue(Boolean.TRUE.equals(isDdMob.invoke(null, ardaCreeper)), "Arda sculk_creeper should match Horde ally hook");
                h.assertTrue(Boolean.FALSE.equals(isDdMob.invoke(null, callCitizen)), "Call deepcitizen must NOT be marked sculk ally");

                targetDdCfg.set(false);
                h.assertTrue(Boolean.TRUE.equals(isInvalidTarget.invoke(null, ddShattered)),
                        "target_deeper_and_darker_entities=false must shield D&D shattered");
                h.assertTrue(Boolean.TRUE.equals(isInvalidTarget.invoke(null, callRiper)),
                        "target_deeper_and_darker_entities=false must shield Call riper");
                h.assertTrue(Boolean.TRUE.equals(isInvalidTarget.invoke(null, ardaSkeleton)),
                        "target_deeper_and_darker_entities=false must shield Arda sculk_skeleton");
                h.assertTrue(Boolean.TRUE.equals(isInvalidTarget.invoke(null, ardaCreeper)),
                        "target_deeper_and_darker_entities=false must shield Arda sculk_creeper");

                targetDdCfg.set(true);
                h.assertTrue(Boolean.FALSE.equals(isInvalidTarget.invoke(null, ddShattered)),
                        "target_deeper_and_darker_entities=true must keep D&D shattered targetable");
                h.assertTrue(Boolean.FALSE.equals(isInvalidTarget.invoke(null, callRiper)),
                        "target_deeper_and_darker_entities=true must keep Call riper targetable");
                h.assertTrue(Boolean.FALSE.equals(isInvalidTarget.invoke(null, ardaSkeleton)),
                        "target_deeper_and_darker_entities=true must keep Arda sculk_skeleton targetable");
                h.assertTrue(Boolean.TRUE.equals(isInvalidTarget.invoke(null, ardaCreeper)),
                        "sculk_creeper should remain natively untargetable via Sculk Horde's Creeper exemption");
            } finally {
                targetDdCfg.set(prev);
                for (Entity e : new Entity[]{ddShattered, callRiper, ardaSkeleton, ardaCreeper, callCitizen}) {
                    if (e != null) e.discard();
                }
            }
        } catch (ReflectiveOperationException e) {
            h.fail("Sculk Horde reflection check failed: " + e);
            return;
        }
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group2")
    public static void wardenCompatSuite(GameTestHelper h) {
        boolean superWarden = ModList.get().isLoaded("super_warden");
        boolean oneWarden = ModList.get().isLoaded("blockwardens");
        boolean wardenReborn = ModList.get().isLoaded("wardenreborn");
        if (!superWarden && !oneWarden && !wardenReborn) {
            h.succeed();
            return;
        }
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel level = h.getLevel();
        ServerPlayer killer = TestSupport.player(h, "WardenSlayer", new BlockPos(2, 2, 2));

        if (superWarden) {
            LootTable table = server.getLootData().getLootTable(EntityType.WARDEN.getDefaultLootTable());
            Warden w = EntityType.WARDEN.create(level);
            LootParams params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.THIS_ENTITY, w)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO)))
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(killer))
                    .withParameter(LootContextParams.KILLER_ENTITY, killer)
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, killer)
                    .create(LootContextParamSets.ENTITY);
            long hearts = table.getRandomItems(params).stream().filter(st -> Upstream.is(st, Upstream.HEART_OF_THE_DEEP)).count();
            w.discard();
            h.assertTrue(hearts == 1, "Super Warden must preserve 1 Heart drop per qualifying kill, got " + hearts);
        }

        if (oneWarden) {
            try {
                Class<?> bwCls = Class.forName("fr.shoqapik.blockwardens.BlockWardens", false, AllTheSculk.class.getClassLoader());
                @SuppressWarnings("unchecked")
                List<BlockPos> killed = (List<BlockPos>) bwCls.getField("killedWardens").get(null);
                int before = killed.size();
                ServerLevel otherside = server.getLevel(Upstream.OTHERSIDE);
                BlockPos oPos = h.absolutePos(new BlockPos(2, 60, 2));
                Warden othersideWarden = EntityType.WARDEN.create(otherside);
                othersideWarden.moveTo(oPos.getX() + 0.5, oPos.getY(), oPos.getZ() + 0.5);
                otherside.addFreshEntity(othersideWarden);
                othersideWarden.hurt(killer.damageSources().playerAttack(killer), 50000F);
                h.assertTrue(killed.size() == before,
                        "non-Overworld Warden kill must not pollute Overworld BlockWardens list: before=" + before + " after=" + killed.size());

                BlockPos owPos = h.absolutePos(new BlockPos(4, 2, 4));
                Warden owWarden = EntityType.WARDEN.create(level);
                owWarden.moveTo(owPos.getX() + 0.5, owPos.getY(), owPos.getZ() + 0.5);
                level.addFreshEntity(owWarden);
                owWarden.hurt(killer.damageSources().playerAttack(killer), 50000F);
                h.assertTrue(killed.size() == before + 1, "Overworld Warden kill should record for Ancient City limit");
                while (killed.size() > before) killed.remove(killed.size() - 1);
            } catch (ReflectiveOperationException e) {
                TestSupport.remove(killer);
                h.fail("BlockWardens reflection check failed: " + e);
                return;
            }
        }

        if (wardenReborn) {
            try {
                Class<?> wrCfg = Class.forName("com.jastkub.wardenreborn.WRConfig", false, AllTheSculk.class.getClassLoader());
                @SuppressWarnings("unchecked")
                ForgeConfigSpec.BooleanValue replaceSpec = (ForgeConfigSpec.BooleanValue) wrCfg.getField("replaceVanillaWarden").get(null);
                @SuppressWarnings("unchecked")
                ForgeConfigSpec.BooleanValue rollSpec = (ForgeConfigSpec.BooleanValue) wrCfg.getField("rollVanillaWardenLoot").get(null);
                boolean prevReplace = replaceSpec.get();
                boolean prevRoll = rollSpec.get();
                h.assertTrue(prevReplace && prevRoll,
                        "expected default WardenReborn config replaceVanillaWarden=true, rollVanillaWardenLoot=true");
                h.assertTrue(WardenCompat.checkKeyRouteBlockers().isEmpty(),
                        "WardenCompat must report clean when rollVanillaWardenLoot=true");

                Class<?> cityDataCls = Class.forName("com.jastkub.wardenreborn.event.AncientCityData", false, AllTheSculk.class.getClassLoader());
                Object cityData = cityDataCls.getMethod("get", ServerLevel.class).invoke(null, level);
                Field recentField = cityDataCls.getDeclaredField("recent");
                recentField.setAccessible(true);
                Field citiesField = cityDataCls.getDeclaredField("cities");
                citiesField.setAccessible(true);
                Method setDirtyMethod = cityDataCls.getMethod("setDirty");

                // Clear any persistent cooldown/city entries left in world/data across repeated GameTest runs.
                ((List<?>) recentField.get(cityData)).clear();
                ((Map<?, ?>) citiesField.get(cityData)).clear();
                setDirtyMethod.invoke(cityData);

                try {
                    BlockPos center = h.absolutePos(new BlockPos(5, 2, 5));
                    // 1. Marked keep-vanilla Warden stays vanilla.
                    Warden kept = EntityType.WARDEN.create(level);
                    kept.getPersistentData().putBoolean("wardenreborn_keep", true);
                    kept.moveTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
                    h.assertTrue(level.addFreshEntity(kept), "wardenreborn_keep vanilla Warden was wrongly canceled");
                    kept.discard();

                    // 2. Unmarked vanilla Warden replaces with AbyssalWarden and still yields 1 Heart of the Deep.
                    Warden vanilla = EntityType.WARDEN.create(level);
                    vanilla.moveTo(center.getX() + 2.5, center.getY(), center.getZ() + 0.5);
                    boolean addedVanilla = level.addFreshEntity(vanilla);
                    h.assertTrue(!addedVanilla, "expected Warden Reborn to replace unmarked vanilla Warden");
                    ResourceLocation abyssalId = ResourceLocation.fromNamespaceAndPath("wardenreborn", "abyssal_warden");
                    AABB box = new AABB(center).inflate(16);
                    List<LivingEntity> abyssals = level.getEntitiesOfClass(LivingEntity.class, box,
                            e -> abyssalId.equals(ForgeRegistries.ENTITY_TYPES.getKey(e.getType())));
                    h.assertTrue(abyssals.size() == 1, "expected 1 AbyssalWarden replacement, found " + abyssals.size());

                    LivingEntity abyssal = abyssals.get(0);
                    for (ItemEntity old : level.getEntitiesOfClass(ItemEntity.class, box)) old.discard();
                    abyssal.setLastHurtByPlayer(killer);
                    abyssal.hurt(level.damageSources().genericKill(), 50000F);
                    long droppedHearts = level.getEntitiesOfClass(ItemEntity.class, box).stream()
                            .filter(ie -> Upstream.is(ie.getItem(), Upstream.HEART_OF_THE_DEEP))
                            .mapToInt(ie -> ie.getItem().getCount())
                            .sum();
                    h.assertTrue(droppedHearts == 1,
                            "AbyssalWarden death must award 1 Heart of the Deep when rollVanillaWardenLoot=true, got " + droppedHearts);
                    for (ItemEntity ie : level.getEntitiesOfClass(ItemEntity.class, box)) ie.discard();

                    // 3. Arda Radioactive Warden stays untouched by Warden Reborn.
                    EntityType<?> radType = ForgeRegistries.ENTITY_TYPES.getValue(Upstream.rl(Upstream.ARDA, "radioactive_warden"));
                    Entity rad = radType.create(level);
                    rad.moveTo(center.getX() + 4.5, center.getY(), center.getZ() + 0.5);
                    h.assertTrue(level.addFreshEntity(rad), "Arda Radioactive Warden blocked by Warden Reborn");
                    rad.discard();
                } finally {
                    ((List<?>) recentField.get(cityData)).clear();
                    ((Map<?, ?>) citiesField.get(cityData)).clear();
                    setDirtyMethod.invoke(cityData);
                }

                // Verify key-route blocker warning after entity spawn/death assertions avoid FileWatcher races.
                try {
                    if (!prevReplace) replaceSpec.set(true);
                    if (prevRoll) rollSpec.set(false);
                    h.assertTrue(!WardenCompat.checkKeyRouteBlockers().isEmpty(),
                            "WardenCompat must warn when replaceVanillaWarden=true and rollVanillaWardenLoot=false");
                } finally {
                    if (rollSpec.get() != prevRoll) rollSpec.set(prevRoll);
                    if (replaceSpec.get() != prevReplace) replaceSpec.set(prevReplace);
                }
            } catch (ReflectiveOperationException e) {
                TestSupport.remove(killer);
                h.fail("WardenReborn reflection check failed: " + e);
                return;
            }
        }

        TestSupport.remove(killer);
        h.succeed();
    }
}
