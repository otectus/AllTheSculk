package com.otectus.allthesculk.test;

import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.diag.Status;
import com.otectus.allthesculk.material.MaterialRecords;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.otectus.allthesculk.test.TestSupport.stack;

/** Recipes, first-entry loot sources, award-time canonicalisation, bonus loot, advancements and status. */
@GameTestHolder(AllTheSculk.MOD_ID)
@PrefixGameTestTemplate(false)
public class ContentGameTests {

    private static Optional<CraftingRecipe> craft(GameTestHelper h, int w, int hgt, String... grid) {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player p, int i) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player p) { return true; }
        };
        TransientCraftingContainer c = new TransientCraftingContainer(menu, w, hgt);
        for (int i = 0; i < grid.length; i++) if (grid[i] != null) c.setItem(i, stack(grid[i], 1));
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, c, h.getLevel());
    }

    private static ItemStack result(GameTestHelper h, Optional<CraftingRecipe> r) {
        return r.map(x -> x.getResultItem(h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "platform")
    public static void keyRecipeExactInputsAndMirroring(GameTestHelper h) {
        String piece = "sculks_of_arda:sculk_piece", body = "deeperdarker:heart_of_the_deep", frag = "callfromthedepth_:echoshardfragment";
        Optional<CraftingRecipe> normal = craft(h, 3, 3, null, null, piece, null, body, null, frag, null, null);
        h.assertTrue(normal.isPresent() && normal.get().getId().equals(Upstream.KEY_RECIPE), "key recipe id " + normal.map(Recipe::getId));
        ItemStack out = result(h, normal);
        h.assertTrue(Upstream.is(out, Upstream.DEPTHS_KEY) && out.getCount() == 1, "exactly one Depths key: " + out);
        Optional<CraftingRecipe> mirrored = craft(h, 3, 3, piece, null, null, null, body, null, null, null, frag);
        h.assertTrue(Upstream.is(result(h, mirrored), Upstream.DEPTHS_KEY), "mirrored shape also crafts the key");
        // The pre-integration vanilla-only recipe (sculk catalyst, bones, echo shard) no longer makes a key.
        Optional<CraftingRecipe> old = craft(h, 3, 3, null, "minecraft:sculk_catalyst", "minecraft:bone", null, "minecraft:bone",
                "minecraft:echo_shard", "minecraft:bone", null, null);
        h.assertTrue(!Upstream.is(result(h, old), Upstream.DEPTHS_KEY), "old vanilla-only route is gone");
        // The Warden Carapace is no longer the body.
        h.assertTrue(craft(h, 3, 3, null, null, piece, null, "deeperdarker:warden_carapace", null, frag, null, null).isEmpty(), "carapace is not the heart");
        // Missing one ingredient: no key.
        h.assertTrue(craft(h, 3, 3, null, null, piece, null, body, null, null, null, null).isEmpty(), "two of three is not a key");
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void echoShardSplitConservesValueBothWays(GameTestHelper h) {
        ItemStack split = result(h, craft(h, 3, 3, "minecraft:echo_shard", null, null, null, null, null, null, null, null));
        h.assertTrue(split.getCount() == 9 && Upstream.is(split, Upstream.ECHO_FRAGMENT), "1 shard -> 9 fragments: " + split);
        String f = "callfromthedepth_:echoshardfragment";
        ItemStack back = result(h, craft(h, 3, 3, f, f, f, f, f, f, f, f, f));
        h.assertTrue(back.getCount() == 1 && back.is(net.minecraft.world.item.Items.ECHO_SHARD), "9 fragments -> 1 shard: " + back);
        // No competing one-slot recipe for an echo shard in the baseline set.
        long competing = h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(r -> r.getIngredients().stream().filter(i -> !i.isEmpty()).count() == 1)
                .filter(r -> r.getIngredients().stream().anyMatch(i -> i.test(new ItemStack(net.minecraft.world.item.Items.ECHO_SHARD))))
                .count();
        h.assertTrue(competing == 1, "exactly one single-ingredient echo shard recipe, found " + competing);
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void optionalRecipesAndNoRecoveryLoops(GameTestHelper h) {
        String n = "minecraft:iron_nugget", p = "sculks_of_arda:sculk_piece", d = "deeperdarker:soul_dust", full = "callfromthedepth_:fullsoul";
        ItemStack lamp = result(h, craft(h, 3, 3, n, p, n, d, full, d, n, p, n));
        h.assertTrue(lamp.getCount() == 1 && ForgeRegistries.ITEMS.getKey(lamp.getItem()).toString().equals("callfromthedepth_:soullight"), "alt soul lamp " + lamp);
        ItemStack nativeLamp = result(h, craft(h, 3, 3, n, n, n, n, full, n, n, n, n));
        h.assertTrue(ForgeRegistries.ITEMS.getKey(nativeLamp.getItem()).toString().equals("callfromthedepth_:soullight"), "native lamp kept");
        String m = "callfromthedepth_:marble_block", g = "deeperdarker:grime_brick";
        ItemStack bricks = result(h, craft(h, 2, 2, m, g, g, m));
        h.assertTrue(bricks.getCount() == 1 && ForgeRegistries.ITEMS.getKey(bricks.getItem()).toString().equals("callfromthedepth_:marble_bricks"), "mixed masonry " + bricks);
        // Nothing turns marble bricks back into marble or grime.
        for (Recipe<?> r : h.getLevel().getRecipeManager().getRecipes()) {
            boolean usesBricks = r.getIngredients().stream().anyMatch(i -> i.test(stack("callfromthedepth_:marble_bricks", 1)));
            ItemStack out = r.getResultItem(h.getLevel().registryAccess());
            String outId = String.valueOf(ForgeRegistries.ITEMS.getKey(out.getItem()));
            h.assertTrue(!(usesBricks && (outId.equals(m) || outId.equals("callfromthedepth_:marble_gem") || outId.equals(g))),
                    "recovery loop via " + r.getId());
        }
        ItemStack reliquary = result(h, craft(h, 3, 3, "sculks_of_arda:sculk_crystal", d, "callfromthedepth_:echoshardfragment", null, null, null, null, null, null));
        h.assertTrue(ForgeRegistries.ITEMS.getKey(reliquary.getItem()).equals(AllTheSculk.id("echo_reliquary")), "reliquary " + reliquary);
        // The reliquary is inert: no recipe consumes it.
        h.assertTrue(h.getLevel().getRecipeManager().getRecipes().stream().noneMatch(r -> r.getIngredients().stream()
                .anyMatch(i -> i.test(reliquary))), "no recipe uses the reliquary");
        h.succeed();
    }

    private static Map<String, Integer> roll(GameTestHelper h, String table, int times) {
        MinecraftServer server = h.getLevel().getServer();
        LootTable t = server.getLootData().getLootTable(new ResourceLocation(table));
        Map<String, Integer> out = new HashMap<>();
        for (int i = 0; i < times; i++) {
            LootParams params = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(BlockPos.ZERO)))
                    .create(LootContextParamSets.CHEST);
            for (ItemStack s : t.getRandomItems(params)) out.merge(String.valueOf(ForgeRegistries.ITEMS.getKey(s.getItem())), s.getCount(), Integer::sum);
        }
        return out;
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void keyIngredientSourcesWithoutCheats(GameTestHelper h) {
        Map<String, Integer> loot = roll(h, "minecraft:chests/ancient_city", 400);
        h.assertTrue(loot.getOrDefault("sculks_of_arda:sculk_piece", 0) > 0, "sculk piece: " + loot.get("sculks_of_arda:sculk_piece"));
        h.assertTrue(loot.getOrDefault("minecraft:echo_shard", 0) > 0, "echo shard");
        // Every Warden drops the Heart of the Deep (Deeper and Darker's modifier on minecraft:entities/warden).
        var warden = net.minecraft.world.entity.EntityType.WARDEN.create(h.getLevel());
        warden.moveTo(Vec3.atCenterOf(h.absolutePos(new BlockPos(4, 2, 4))));
        LootTable wl = h.getLevel().getServer().getLootData().getLootTable(new ResourceLocation("minecraft", "entities/warden"));
        boolean heart = false;
        for (int i = 0; i < 5 && !heart; i++) {
            LootParams lp = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.THIS_ENTITY, warden)
                    .withParameter(LootContextParams.ORIGIN, warden.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, h.getLevel().damageSources().generic()).create(LootContextParamSets.ENTITY);
            heart = wl.getRandomItems(lp).stream().anyMatch(s -> Upstream.is(s, Upstream.HEART_OF_THE_DEEP));
        }
        warden.discard();
        h.assertTrue(heart, "a Warden drops the Heart of the Deep");
        // Award-time canonicalisation: Arda's ordinary ore blocks become Deeper and Darker's sculk stone ores.
        for (String dup : List.of("sculks_of_arda:diamond_sculk_ore", "sculks_of_arda:gold_sculk_ore", "sculks_of_arda:emerald_sculk_ore")) {
            h.assertTrue(!loot.containsKey(dup), "duplicate awarded: " + dup);
        }
        h.assertTrue(loot.keySet().stream().anyMatch(k -> k.startsWith("deeperdarker:sculk_stone_") && k.endsWith("_ore")), "canonical ores awarded: " + loot.keySet());
        h.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = 200)
    public static void bonusSuppliesAreAdditiveAndModest(GameTestHelper h) {
        Map<String, Integer> citadel = roll(h, "minecraft:chests/deep_citadel_loot_hight", 200);
        h.assertTrue(citadel.getOrDefault("sculks_of_arda:sculk_piece", 0) + citadel.getOrDefault("deeperdarker:soul_dust", 0) > 0, "bonus rolls present");
        h.assertTrue(citadel.getOrDefault("sculks_of_arda:sculk_piece", 0) < 200 * 3, "modest: at most one roll per chest");
        Map<String, Integer> golem = roll(h, AllTheSculk.id("chests/arda_golem_supplies").toString(), 20);
        h.assertTrue(!golem.isEmpty(), "golem supply barrels table rolls");
        Map<String, Integer> temple = roll(h, "deeperdarker:chests/ancient_temple_storage", 200);
        h.assertTrue(temple.keySet().stream().anyMatch(k -> k.contains("marble") || k.contains("granulite") || k.contains("crystal_tiles")),
                "temple storage bonus stone appears: " + temple.keySet());
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void advancementsTeachTheRoute(GameTestHelper h) {
        var adv = h.getLevel().getServer().getAdvancements();
        Advancement key = adv.getAdvancement(new ResourceLocation("callfromthedepth_", "key"));
        h.assertTrue(key != null && key.getCriteria().containsKey("has_sculk_piece") && key.getCriteria().containsKey("has_heart_of_the_deep")
                        && key.getCriteria().containsKey("has_echo_shard"),
                "Call's key advancement keeps its ID and triggers on any ingredient");
        h.assertTrue(key.getRequirements().length == 1, "any one ingredient completes it");
        for (String boss : List.of("stalker", "agony_soul", "marble_guardian", "deep_darkest_spawn", "sculk_golem", "shadow_hunter", "radioactive_warden")) {
            Advancement a = adv.getAdvancement(AllTheSculk.id("bosses/" + boss));
            h.assertTrue(a != null && a.getParent() != null && a.getParent().getId().equals(AllTheSculk.id("route/enter_otherside")),
                    "boss " + boss + " depends only on entering the Otherside");
        }
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void statusReportsNoProblems(GameTestHelper h) {
        Status.Report r = Status.build(h.getLevel().getServer());
        h.assertTrue(r.problems().isEmpty(), "problems: " + r.problems());
        h.assertTrue(MaterialRecords.get().records().size() >= 9 && MaterialRecords.get().lastErrors().isEmpty(), "material records valid");
        h.succeed();
    }

    static boolean hasIngredient(Recipe<?> r, ItemStack s) {
        for (Ingredient i : r.getIngredients()) if (i.test(s)) return true;
        return false;
    }
}
