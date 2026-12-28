package com.otectus.allthesculk.test;

import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.compat.BeyondDeepestDarkCompat;
import com.otectus.allthesculk.compat.Integrations;
import com.otectus.allthesculk.compat.WorldProfileData;
import com.otectus.allthesculk.world.CavernJigsawStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Priority Group 3 (#15 Beyond Deepest Dark) regression tests: verifies unmerged independence when default-OFF,
 * opt-in 27-biome climate grid & cavern structure integration, Prism locator role, Ancient Fallen summon/death/disc
 * safety, and WorldProfileData upgrade/refusal/rollback guards.
 */
@GameTestHolder(AllTheSculk.MOD_ID)
@PrefixGameTestTemplate(false)
public class CompatGroup3GameTests {

    private static final List<String> BDD_BIOMES = List.of(
            "darkwaters", "deepabyss", "echocaverns", "forgottenvalley", "frozendepths", "quietwoods"
    );
    private static final List<String> BDD_STRUCTURES = List.of(
            "abondedancientcity", "abondedancientvillage", "ancient_citadel", "ancientcatacombs",
            "ancientportal", "ancientruins", "ancienttomb", "crystallcave"
    );

    private static Set<ResourceLocation> possibleOthersideBiomes(MinecraftServer server) {
        ServerLevel otherside = server.getLevel(Upstream.OTHERSIDE);
        return otherside.getChunkSource().getGenerator().getBiomeSource().possibleBiomes().stream()
                .map(h -> h.unwrapKey().orElseThrow().location())
                .collect(Collectors.toSet());
    }

    @GameTest(template = "platform", batch = "compat_group3")
    public static void beyondUnmergedLeavesUpstreamIntact(GameTestHelper h) {
        if (!ModList.get().isLoaded(BeyondDeepestDarkCompat.MOD_ID) || Integrations.Entry.BEYOND_DEEPEST_DARK.isActive()) {
            h.succeed();
            return;
        }
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel darkbeyond = server.getLevel(BeyondDeepestDarkCompat.DARKBEYOND_DIM);
        h.assertTrue(darkbeyond != null, "unmerged profile must keep beyond_deepest_dark:darkbeyond loaded");
        Set<ResourceLocation> othersideBiomes = possibleOthersideBiomes(server);
        h.assertTrue(othersideBiomes.size() == 21,
                "unmerged profile must leave 21-biome Otherside untouched, got " + othersideBiomes.size());
        for (String b : BDD_BIOMES) {
            h.assertTrue(!othersideBiomes.contains(BeyondDeepestDarkCompat.rl(b)),
                    "unmerged profile leaked Beyond biome into Otherside: " + b);
        }

        // Unmerged mode must NOT suppress the upstream Ancient Prism portal frame test.
        BlockPos frameOrigin = new BlockPos(2, 2, 2);
        TestSupport.frame(h, frameOrigin);
        ServerPlayer player = TestSupport.player(h, "BddUnmergedTester", new BlockPos(2, 2, 4));
        try {
            player.setItemInHand(InteractionHand.MAIN_HAND, TestSupport.stack(BeyondDeepestDarkCompat.ANCIENT_PRISM.toString(), 1));
            TestSupport.useOnFrame(h, player, frameOrigin, InteractionHand.MAIN_HAND);
            ResourceLocation placed = ForgeRegistries.BLOCKS.getKey(h.getBlockState(frameOrigin).getBlock());
            h.assertTrue(BeyondDeepestDarkCompat.PORTAL_BLOCK.equals(placed),
                    "unmerged profile should keep native DarkbeyondPortalBlock placement, got " + placed);

            // Lossless echo_shard -> 9 echoshardfragment -> 9 echonugget -> 1 echo_shard chain
            RecipeManager rm = server.getRecipeManager();
            AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
                @Override
                public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) {
                    return ItemStack.EMPTY;
                }
                @Override
                public boolean stillValid(net.minecraft.world.entity.player.Player p) {
                    return true;
                }
            };
            TransientCraftingContainer oneFrag = new TransientCraftingContainer(menu, 3, 3);
            oneFrag.setItem(0, TestSupport.stack(Upstream.ECHO_FRAGMENT.toString(), 1));
            ItemStack nugget = rm.getRecipeFor(RecipeType.CRAFTING, oneFrag, h.getLevel())
                    .map(r -> r.getResultItem(server.registryAccess())).orElse(ItemStack.EMPTY);
            h.assertTrue(Upstream.is(nugget, BeyondDeepestDarkCompat.rl("echonugget")) && nugget.getCount() == 1,
                    "1 echoshardfragment should craft 1 echonugget cleanly, got " + nugget);

            TransientCraftingContainer nineNuggets = new TransientCraftingContainer(menu, 3, 3);
            for (int i = 0; i < 9; i++) {
                nineNuggets.setItem(i, TestSupport.stack(BeyondDeepestDarkCompat.rl("echonugget").toString(), 1));
            }
            ItemStack restoredShard = rm.getRecipeFor(RecipeType.CRAFTING, nineNuggets, h.getLevel())
                    .map(r -> r.getResultItem(server.registryAccess())).orElse(ItemStack.EMPTY);
            h.assertTrue(restoredShard.is(Items.ECHO_SHARD) && restoredShard.getCount() == 1,
                    "9 echonuggets must craft 1 minecraft:echo_shard, got " + restoredShard);
        } finally {
            TestSupport.remove(player);
        }
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group3")
    public static void beyondMergedWorldgenAndStructures(GameTestHelper h) {
        if (!Integrations.Entry.BEYOND_DEEPEST_DARK.isActive()) {
            h.succeed();
            return;
        }
        MinecraftServer server = h.getLevel().getServer();
        h.assertTrue(WorldProfileData.isMergedBddActive(server), "expected WorldProfileData merged_bdd active");
        h.assertTrue(server.getLevel(BeyondDeepestDarkCompat.DARKBEYOND_DIM) != null,
                "legacy beyond_deepest_dark:darkbeyond dimension must remain present on disk for recovery");

        Set<ResourceLocation> othersideBiomes = possibleOthersideBiomes(server);
        h.assertTrue(othersideBiomes.size() == 27,
                "merged profile must place all 27 biomes (21 + 6 Beyond), got " + othersideBiomes.size());
        for (String b : BDD_BIOMES) {
            h.assertTrue(othersideBiomes.contains(BeyondDeepestDarkCompat.rl(b)),
                    "missing Beyond biome in Otherside biome source: " + b);
        }

        Registry<Structure> structures = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (String s : BDD_STRUCTURES) {
            ResourceLocation sid = BeyondDeepestDarkCompat.rl(s);
            Structure st = structures.get(sid);
            h.assertTrue(st instanceof CavernJigsawStructure,
                    "merged Beyond structure must use allthesculk:cavern_jigsaw: " + sid);
            CavernJigsawStructure cavern = (CavernJigsawStructure) st;
            h.assertTrue(cavern.terrainAdaptation() == TerrainAdjustment.BEARD_BOX,
                    sid + " must use beard_box in Otherside");
            h.assertTrue(cavern.cavern().minY() >= 6 && cavern.cavern().maxY() <= 114 && cavern.cavern().minOpenColumns() >= 1,
                    sid + " cavern bounds unsafe: " + cavern.cavern());
        }
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group3")
    public static void beyondMergedPortalAndPrismRole(GameTestHelper h) {
        if (!Integrations.Entry.BEYOND_DEEPEST_DARK.isActive()) {
            h.succeed();
            return;
        }
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel otherside = server.getLevel(Upstream.OTHERSIDE);
        h.assertTrue(otherside != null, "missing deeperdarker:otherside");

        // 1. Depths key remains the sole igniter on Overworld frames; Ancient Prism refuses frame ignition and locates tombs.
        BlockPos frameOrigin = new BlockPos(2, 2, 2);
        TestSupport.frame(h, frameOrigin);
        ServerPlayer player = TestSupport.player(h, "BddPrismTester", new BlockPos(2, 2, 4));
        try {
            ItemStack prism = TestSupport.stack(BeyondDeepestDarkCompat.ANCIENT_PRISM.toString(), 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, prism);
            TestSupport.useOnFrame(h, player, frameOrigin, InteractionHand.MAIN_HAND);
            h.assertTrue(h.getBlockState(frameOrigin).isAir(),
                    "merged Ancient Prism must not light a DarkbeyondPortalBlock");
            h.assertTrue(player.getCooldowns().isOnCooldown(prism.getItem()),
                    "Ancient Prism locator should set cooldown when used in merged mode");

            // 2. Relighting a legacy darkbeyond_portal with the Depths key converts it to Otherside portal.
            Block portalBlk = ForgeRegistries.BLOCKS.getValue(BeyondDeepestDarkCompat.PORTAL_BLOCK);
            h.assertTrue(portalBlk != null && portalBlk != Blocks.AIR, "missing darkbeyond_portal block");
            BlockState portalState = portalBlk.defaultBlockState();
            for (int x = 0; x < 2; x++) {
                for (int y = 0; y < 3; y++) {
                    h.getLevel().setBlock(h.absolutePos(frameOrigin.offset(x, y, 0)), portalState, 2);
                }
            }
            // Stepped-on contact suppresses teleportation and relights into Otherside portal.
            boolean cancelled = BeyondDeepestDarkCompat.onLegacyPortalContact(
                    h.getLevel(), h.absolutePos(frameOrigin), player);
            h.assertTrue(cancelled, "Overworld contact with legacy darkbeyond_portal must be intercepted");
            h.assertTrue(TestSupport.isOthersidePortal(h, frameOrigin),
                    "legacy darkbeyond_portal should relight to deeperdarker:otherside_portal");

            // 3. Portals inside beyond_deepest_dark:darkbeyond must stay open for recovery.
            ServerLevel legacyDim = server.getLevel(BeyondDeepestDarkCompat.DARKBEYOND_DIM);
            if (legacyDim != null) {
                BlockPos sample = new BlockPos(0, 64, 0);
                boolean cancelLegacy = BeyondDeepestDarkCompat.onLegacyPortalContact(legacyDim, sample, player);
                h.assertTrue(!cancelLegacy, "portals inside beyond_deepest_dark:darkbeyond must remain usable for escape");
            }
        } finally {
            TestSupport.remove(player);
        }
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group3")
    public static void beyondMergedAncientFallenBossSafetyAndRematch(GameTestHelper h) {
        if (!Integrations.Entry.BEYOND_DEEPEST_DARK.isActive()) {
            h.succeed();
            return;
        }
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel level = h.getLevel();
        ServerLevel otherside = server.getLevel(Upstream.OTHERSIDE);
        h.assertTrue(otherside != null, "missing Otherside");
        BlockPos altar = new BlockPos(4, 2, 4);
        Block altarBlk = ForgeRegistries.BLOCKS.getValue(BeyondDeepestDarkCompat.SACRIFICIAL_TABLE);
        h.assertTrue(altarBlk != null && altarBlk != Blocks.AIR, "missing sacrificialtable block");
        h.setBlock(altar, altarBlk);
        BlockPos absAltar = h.absolutePos(altar);

        ServerPlayer player = TestSupport.player(h, "BddFallenTester", new BlockPos(4, 2, 6));
        try {
            ItemStack sacrifices = TestSupport.stack(BeyondDeepestDarkCompat.PURGED_SACRIFICE.toString(), 2);
            boolean first = BeyondDeepestDarkCompat.tryStartSummon(level, absAltar, player, sacrifices);
            h.assertTrue(first, "first Purged Sacrifice ritual should start cleanly");
            h.assertTrue(sacrifices.getCount() == 1, "ritual must consume 1 sacrifice, not clear stack: count=" + sacrifices.getCount());
            boolean second = BeyondDeepestDarkCompat.tryStartSummon(level, absAltar, player, sacrifices);
            h.assertTrue(!second, "second summon while ritual is pending must be refused");
            h.assertTrue(sacrifices.getCount() == 1, "refused summon must not consume sacrifice");

            // Check non-destructive death handler + one-time disc gating (reset persistent flag for idempotent repeats).
            WorldProfileData profileData = WorldProfileData.get(server);
            Field defeatedField = WorldProfileData.class.getDeclaredField("ancientFallenDefeated");
            defeatedField.setAccessible(true);
            defeatedField.setBoolean(profileData, false);
            profileData.setDirty();

            try {
                BlockPos arenaPos = new BlockPos(8, 2, 8);
                h.setBlock(arenaPos, Blocks.STONE_BRICKS);
                BlockPos absArena = h.absolutePos(arenaPos);
                boolean handled1 = BeyondDeepestDarkCompat.handleAncientFallenDeath(level, absArena.getX(), absArena.getY(), absArena.getZ());
                h.assertTrue(handled1, "death handler should activate in merged mode");
                h.assertTrue(h.getBlockState(arenaPos).is(Blocks.STONE_BRICKS),
                        "Ancient Fallen death must never overwrite arena blocks with fallen_sword_death");

                ResourceLocation discId = BeyondDeepestDarkCompat.rl("soulandflamesmusicdisc");
                AABB dropBox = new AABB(absArena).inflate(4);
                long discsAfterFirst = level.getEntitiesOfClass(ItemEntity.class, dropBox,
                        ie -> Upstream.is(ie.getItem(), discId)).size();
                h.assertTrue(discsAfterFirst == 1, "first kill should award 1 one-time music disc, got " + discsAfterFirst);
                level.getEntitiesOfClass(ItemEntity.class, dropBox).forEach(net.minecraft.world.entity.Entity::discard);

                boolean handled2 = BeyondDeepestDarkCompat.handleAncientFallenDeath(level, absArena.getX(), absArena.getY(), absArena.getZ());
                h.assertTrue(handled2, "rematch kill handler must run");
                long discsAfterRematch = level.getEntitiesOfClass(ItemEntity.class, dropBox,
                        ie -> Upstream.is(ie.getItem(), discId)).size();
                h.assertTrue(discsAfterRematch == 0, "rematch must NOT duplicate one-time trophy disc, got " + discsAfterRematch);
            } finally {
                defeatedField.setBoolean(profileData, false);
                profileData.setDirty();
            }
        } catch (ReflectiveOperationException e) {
            h.fail("WorldProfileData reset failed: " + e);
            return;
        } finally {
            TestSupport.remove(player);
            BeyondDeepestDarkCompat.onServerStopped(null);
        }
        h.succeed();
    }

    @GameTest(template = "platform", batch = "compat_group3")
    public static void beyondProfileUpgradeAndRollbackSafety(GameTestHelper h) {
        // Test profile state transitions strictly via isolated CompoundTag instances without mutating live save data.
        CompoundTag coreTag = new CompoundTag();
        coreTag.putString("profile", WorldProfileData.PROFILE_CORE);
        WorldProfileData coreData = WorldProfileData.load(coreTag);

        // Switching to merged_bdd WITHOUT explicit opt-in upgrade must be refused and keep 'core'.
        String blocked = coreData.reconcile(WorldProfileData.PROFILE_MERGED_BDD, false);
        h.assertTrue(blocked != null && blocked.contains("refusing"), "expected upgrade refusal warning, got " + blocked);
        h.assertTrue(WorldProfileData.PROFILE_CORE.equals(coreData.profile()), "refused upgrade must not rewrite profile");

        // Switching to merged_bdd WITH explicit opt-in upgrade succeeds cleanly.
        String upgraded = coreData.reconcile(WorldProfileData.PROFILE_MERGED_BDD, true);
        h.assertTrue(upgraded == null, "explicit upgrade should succeed cleanly, got " + upgraded);
        h.assertTrue(WorldProfileData.PROFILE_MERGED_BDD.equals(coreData.profile()), "expected upgraded profile merged_bdd");

        // Turning merge off on a merged save reports mismatch rather than silently rewriting profile.
        String rollbackWarn = coreData.reconcile(WorldProfileData.PROFILE_CORE, true);
        h.assertTrue(rollbackWarn != null && rollbackWarn.contains("refusing"),
                "disabling merge on a merged save must warn rather than silently rewrite, got " + rollbackWarn);
        h.succeed();
    }
}
