package com.otectus.allthesculk.test;

import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.boss.ArenaRegrowth;
import com.otectus.allthesculk.boss.Boss;
import com.otectus.allthesculk.boss.CoreKind;
import com.otectus.allthesculk.boss.DormantCoreBlockEntity;
import com.otectus.allthesculk.boss.RenewalItem;
import com.otectus.allthesculk.boss.StalkerLure;
import com.otectus.allthesculk.content.RetiredItems;
import com.otectus.allthesculk.registry.ATSRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import static com.otectus.allthesculk.test.TestSupport.*;

/** Boss renewal (all seven), the altar double-summon guard, and the retired Arda igniter. */
@GameTestHolder(AllTheSculk.MOD_ID)
@PrefixGameTestTemplate(false)
public class RenewalGameTests {
    private static final BlockPos C = new BlockPos(8, 2, 8);

    private static boolean isBlock(GameTestHelper h, BlockPos rel, ResourceLocation id) {
        return id.equals(ForgeRegistries.BLOCKS.getKey(h.getBlockState(rel).getBlock()));
    }

    /** A pocket of air in the Otherside, far from the test area, with its chunk kept loaded. */
    private static BlockPos othersidePocket(ServerLevel otherside, int x) {
        BlockPos base = new BlockPos(x, 60, 9000);
        otherside.setChunkForced(base.getX() >> 4, base.getZ() >> 4, true);
        // A sealed stone shell around a small air pocket: no block light can reach inside.
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-4, -2, -4), base.offset(4, 5, 4))) {
            boolean inside = Math.abs(p.getX() - base.getX()) <= 2 && Math.abs(p.getZ() - base.getZ()) <= 2
                    && p.getY() >= base.getY() && p.getY() <= base.getY() + 3;
            otherside.setBlock(p, inside ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState(), 3);
        }
        return base;
    }

    @GameTest(template = "platform", batch = "renew_agony")
    public static void hollowAgonyKeyFillsWithOthersideKills(GameTestHelper h) {
        ServerLevel otherside = h.getLevel().getServer().getLevel(Upstream.OTHERSIDE);
        BlockPos pocket = othersidePocket(otherside, 9000);
        ServerPlayer p = player(h, "Reaper", C);
        p.teleportTo(otherside, pocket.getX() + 0.5, pocket.getY(), pocket.getZ() + 0.5, 0, 0);
        ItemStack key = new ItemStack(ATSRegistries.HOLLOW_AGONY_KEY.get());
        int need = ((RenewalItem) key.getItem()).needed();
        RenewalItem.setCharge(key, need - 1);
        p.getInventory().setItem(3, key);
        Zombie z = EntityType.ZOMBIE.create(otherside);
        z.moveTo(pocket.getX() + 1.5, pocket.getY(), pocket.getZ() + 0.5);
        otherside.addFreshEntity(z);
        z.hurt(p.damageSources().playerAttack(p), 1000F);
        ItemStack now = p.getInventory().getItem(3);
        h.assertTrue(Upstream.is(now, Boss.AGONY_SOUL.summonItem), "full key became an Agony Key: " + now);
        otherside.setChunkForced(pocket.getX() >> 4, pocket.getZ() >> 4, false);
        remove(p);
        h.succeed();
    }

    @GameTest(template = "platform", batch = "renew_abyss", timeoutTicks = 200)
    public static void dimAbyssKeyAttunesInTotalDarkness(GameTestHelper h) {
        ServerLevel otherside = h.getLevel().getServer().getLevel(Upstream.OTHERSIDE);
        BlockPos pocket = othersidePocket(otherside, 9100);
        ServerPlayer p = player(h, "Dark", C);
        p.teleportTo(otherside, pocket.getX() + 0.5, pocket.getY(), pocket.getZ() + 0.5, 0, 0);
        ItemStack key = new ItemStack(ATSRegistries.DIM_ABYSS_KEY.get());
        RenewalItem.setCharge(key, ((RenewalItem) key.getItem()).needed() - 1);
        p.getInventory().setItem(0, key);
        h.startSequence()
                // Feet and eyes, as KeyAttunement checks: the seed is random, so the pocket may replace a light source
                // at eye level whose removal the light engine has not processed yet.
                .thenWaitUntil(() -> {
                    int feet = otherside.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, p.blockPosition());
                    int eyes = otherside.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, BlockPos.containing(p.getEyePosition()));
                    h.assertTrue(feet == 0 && eyes == 0, "pocket is dark (feet " + feet + ", eyes " + eyes + ")");
                })
                .thenExecute(() -> {
                    p.tickCount = 20;
                    MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
                    h.assertTrue(Upstream.is(p.getInventory().getItem(0), Boss.DEEP_DARKEST_SPAWN.summonItem),
                            "attuned into an Abyss Key: " + p.getInventory().getItem(0));
                    otherside.setChunkForced(pocket.getX() >> 4, pocket.getZ() >> 4, false);
                    remove(p);
                })
                .thenSucceed();
    }

    @GameTest(template = "platform")
    public static void sorrowKeyIsTemperedInABlastFurnace(GameTestHelper h) {
        var recipe = h.getLevel().getRecipeManager().byKey(AllTheSculk.id("renewal/sorrow_key_tempering")).orElseThrow();
        h.assertTrue(recipe.getType() == RecipeType.BLASTING, "blasting recipe");
        h.assertTrue(((net.minecraft.world.item.crafting.AbstractCookingRecipe) recipe).getCookingTime() == 12000, "ten minutes");
        h.assertTrue(Upstream.is(recipe.getResultItem(h.getLevel().registryAccess()), Boss.MARBLE_GUARDIAN.summonItem), "makes a Sorrow Key");
        for (String r : new String[]{"hollow_agony_key", "unforged_sorrow_key", "dim_abyss_key", "echoing_lure"}) {
            h.assertTrue(h.getLevel().getRecipeManager().byKey(AllTheSculk.id("renewal/" + r)).isPresent(), "craftable: " + r);
        }
        h.succeed();
    }

    private static DormantCoreBlockEntity core(GameTestHelper h, BlockPos rel, CoreKind kind) {
        var block = switch (kind) {
            case GOLEM -> ATSRegistries.GOLEM_CORE.get();
            case SHADOW -> ATSRegistries.SHADOW_CORE.get();
            case RADIOACTIVE -> ATSRegistries.RADIOACTIVE_CORE.get();
        };
        h.setBlock(rel, block);
        return (DormantCoreBlockEntity) h.getBlockEntity(rel);
    }

    private static void use(GameTestHelper h, ServerPlayer p, BlockPos rel, ItemStack held) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockPos abs = h.absolutePos(rel);
        p.gameMode.useItemOn(p, h.getLevel(), held, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
    }

    @GameTest(template = "platform")
    public static void golemCoreWakesWithCatalystsAndDrinksExperience(GameTestHelper h) {
        DormantCoreBlockEntity c = core(h, C, CoreKind.GOLEM);
        ServerPlayer p = player(h, "Feeder", C.offset(0, 0, 2));
        h.assertTrue(c.absorb(100) == 0, "asleep cores take no experience");
        for (int i = 0; i < ATSConfig.GOLEM_CATALYSTS.get(); i++) use(h, p, C, new ItemStack(Items.SCULK_CATALYST));
        h.assertTrue(c.awake(), "woken by catalysts");
        c.absorb(ATSConfig.GOLEM_EXPERIENCE.get());
        h.assertTrue(isBlock(h, C, Boss.SCULK_GOLEM.activator), "regrew into Arda's golem spawner");
        h.setBlock(C, Blocks.AIR);
        remove(p);
        h.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 100)
    public static void shadowCoreNeedsTrophiesThenAVigil(GameTestHelper h) {
        DormantCoreBlockEntity c = core(h, C, CoreKind.SHADOW);
        ServerPlayer p = player(h, "Hunter", C.offset(0, 0, 2));
        String[] kinds = {"deeperdarker:sculk_bone", "deeperdarker:soul_dust", "sculks_of_arda:warden_claws", "callfromthedepth_:lostsoulitem"};
        int total = ATSConfig.HUNTER_TROPHIES.get(), distinct = ATSConfig.HUNTER_DISTINCT_TROPHIES.get();
        h.assertTrue(distinct == kinds.length, "test assumes the default kind count");
        // A full stack of one kind takes all but one place per missing kind, so the core can always finish.
        ItemStack first = stack(kinds[0], total);
        use(h, p, C, first);
        h.assertTrue(c.saveWithoutMetadata().getCompound("Offerings").getInt(kinds[0]) == total - (distinct - 1),
                "one kind leaves room for the others: " + c.saveWithoutMetadata());
        h.assertTrue(first.getCount() == distinct - 1, "the rest of the stack is returned");
        ItemStack again = stack(kinds[0], total);
        use(h, p, C, again);
        h.assertTrue(again.getCount() == total, "the same kind is refused while other kinds are missing");
        for (int i = 1; i < kinds.length; i++) use(h, p, C, stack(kinds[i], total));
        CompoundTag t = c.saveWithoutMetadata().getCompound("Offerings");
        h.assertTrue(t.getAllKeys().size() == distinct && t.getAllKeys().stream().mapToInt(t::getInt).sum() == total,
                "offered exactly " + total + " of " + distinct + " kinds: " + t);
        // A core saved in the old stuck state (the whole total from one kind) accepts new kinds again.
        h.setBlock(C, Blocks.AIR);
        DormantCoreBlockEntity c2 = core(h, C, CoreKind.SHADOW);
        CompoundTag stuck = c2.saveWithoutMetadata();
        CompoundTag one = new CompoundTag();
        one.putInt(kinds[0], total);
        stuck.put("Offerings", one);
        c2.load(stuck);
        for (int i = 1; i < kinds.length; i++) use(h, p, C, stack(kinds[i], 4));
        CompoundTag t2 = c2.saveWithoutMetadata();
        h.assertTrue(t2.getCompound("Offerings").getAllKeys().size() == distinct, "stuck core unlocked: " + t2);
        t2.putInt("Vigil", ATSConfig.HUNTER_VIGIL_SECONDS.get() - 1);
        c2.load(t2);
        remove(p);
        h.succeedWhen(() -> h.assertTrue(isBlock(h, C, Boss.SHADOW_HUNTER.activator), "vigil completes in the dark"));
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void radioactiveCoreChargesAmongRadioactiveBlocks(GameTestHelper h) {
        DormantCoreBlockEntity c = core(h, C, CoreKind.RADIOACTIVE);
        ServerPlayer p = player(h, "Irradiator", C.offset(0, 0, 3));
        use(h, p, C, stack("sculks_of_arda:radioactive_mushroom", ATSConfig.RADIOACTIVE_FUEL.get()));
        var rad = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("sculks_of_arda", "radioactive_sculk"));
        int placed = 0;
        for (int dx = -2; dx <= 2 && placed < ATSConfig.RADIOACTIVE_MIN_BLOCKS.get(); dx++) {
            for (int dz = -2; dz <= 2 && placed < ATSConfig.RADIOACTIVE_MIN_BLOCKS.get(); dz++) {
                if (dx == 0 && dz == 0) continue;
                h.setBlock(C.offset(dx, -1, dz), rad);
                placed++;
            }
        }
        CompoundTag t = c.saveWithoutMetadata();
        t.putDouble("Irradiation", ATSConfig.RADIOACTIVE_SECONDS.get() - 1);
        c.load(t);
        remove(p);
        h.succeedWhen(() -> h.assertTrue(isBlock(h, C, Boss.RADIOACTIVE_WARDEN.activator), "irradiation completes"));
    }

    @GameTest(template = "platform")
    public static void coresArePlacedOnceAndOnlyAtArenas(GameTestHelper h) {
        BlockPos abs = h.absolutePos(C);
        h.assertTrue(ArenaRegrowth.placeCore(h.getLevel(), abs, CoreKind.GOLEM), "core placed at the anchor");
        h.assertTrue(!ArenaRegrowth.placeCore(h.getLevel(), abs, CoreKind.GOLEM), "never a second core on the same anchor");
        // A boss that first appears outside its arena (spawn egg, command) gets no anchor.
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(Boss.SHADOW_HUNTER.entities.get(0));
        Entity hunter = type.spawn(h.getLevel(), h.absolutePos(C.offset(4, 0, 4)), MobSpawnType.COMMAND);
        h.assertTrue(hunter != null && hunter.getPersistentData().getBoolean("allthesculk:arena_checked")
                && !hunter.getPersistentData().contains("allthesculk:arena"), "no anchor outside the arena");
        hunter.discard();
        h.setBlock(C, Blocks.AIR);
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void altarRefusesSecondSummonWhileBossIsAwake(GameTestHelper h) {
        h.setBlock(C, ForgeRegistries.BLOCKS.getValue(Boss.AGONY_SOUL.activator));
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(Boss.AGONY_SOUL.entities.get(0));
        Entity boss = type.spawn(h.getLevel(), h.absolutePos(C.offset(6, 0, 6)), MobSpawnType.COMMAND);
        ServerPlayer p = player(h, "Greedy", C.offset(0, 0, 2));
        ItemStack key = stack(Boss.AGONY_SOUL.summonItem.toString(), 1);
        use(h, p, C, key);
        h.assertTrue(Upstream.is(p.getMainHandItem(), Boss.AGONY_SOUL.summonItem), "key kept: the summon was refused");
        // Off-hand boss keys must also be blocked while the boss is awake.
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, stack(Boss.AGONY_SOUL.summonItem.toString(), 1));
        BlockPos abs = h.absolutePos(C);
        p.gameMode.useItemOn(p, h.getLevel(), p.getOffhandItem(), InteractionHand.OFF_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        h.assertTrue(Upstream.is(p.getOffhandItem(), Boss.AGONY_SOUL.summonItem), "off-hand key kept: the summon was refused");
        if (boss != null) boss.discard();
        remove(p);
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void lureNeedsATempleAndAwakenedVaseReleasesAStalker(GameTestHelper h) {
        h.setBlock(C, ForgeRegistries.BLOCKS.getValue(Boss.STALKER.activator));
        ServerPlayer p = player(h, "Lurer", C.offset(0, 0, 2));
        use(h, p, C, new ItemStack(ATSRegistries.ECHOING_LURE.get()));
        h.assertTrue(p.getMainHandItem().getCount() == 1 && !StalkerLure.awakened(h.getLevel(), h.absolutePos(C)), "refused outside an Ancient Temple");
        StalkerLure.awaken(h.getLevel(), h.absolutePos(C), h.getLevel().getGameTime() + 1000);
        p.gameMode.destroyBlock(h.absolutePos(C));
        h.assertTrue(isBlock(h, C, Boss.STALKER.activator), "a ripening vase cannot be broken");
        StalkerLure.awaken(h.getLevel(), h.absolutePos(C), h.getLevel().getGameTime() - 1);
        p.gameMode.destroyBlock(h.absolutePos(C));
        h.assertTrue(h.getBlockState(C).isAir(), "vase broken");
        var stalkers = h.getLevel().getEntities(ForgeRegistries.ENTITY_TYPES.getValue(Boss.STALKER.entities.get(0)),
                new net.minecraft.world.phys.AABB(h.absolutePos(C)).inflate(3), e -> true);
        h.assertTrue(!stalkers.isEmpty(), "a Stalker was released");
        stalkers.forEach(Entity::discard);
        remove(p);
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void ardaIgniterIsRetired(GameTestHelper h) {
        h.assertTrue(h.getLevel().getRecipeManager().byKey(new ResourceLocation("sculks_of_arda", "ancient_world_portal_igniter_craft")).isEmpty(),
                "igniter recipe removed");
        ServerPlayer p = player(h, "Collector", C);
        p.getInventory().setItem(5, stack(Upstream.ARDA_IGNITER.toString(), 1));
        p.tickCount = 20;
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
        h.assertTrue(p.getInventory().getItem(5).isEmpty(), "held igniter deleted");
        ItemEntity drop = new ItemEntity(h.getLevel(), p.getX(), p.getY(), p.getZ(), stack(Upstream.ARDA_IGNITER.toString(), 1));
        h.assertTrue(!h.getLevel().addFreshEntity(drop), "dropped igniter never appears");
        h.assertTrue(RetiredItems.isRetired(stack(Upstream.ARDA_IGNITER.toString(), 1)), "tagged as retired");
        remove(p);
        h.succeed();
    }

    static ChunkPos chunk(BlockPos p) {
        return new ChunkPos(p);
    }
}
