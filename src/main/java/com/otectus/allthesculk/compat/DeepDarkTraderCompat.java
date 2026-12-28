package com.otectus.allthesculk.compat;

import com.otectus.allthesculk.Upstream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.BasicItemListing;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * Adds a small, capped, progression-safe exchange to Deep Dark Trader using verified Call from the Depths,
 * Arda's Sculks, and optional Deeper and Darker Delight supplies. Native offers and saved trades stay untouched.
 */
public final class DeepDarkTraderCompat {
    private DeepDarkTraderCompat() {}

    public static final ResourceLocation TRADER_PROFESSION = Upstream.rl("deep_dark_trader", "deep_dark_trader_villager");

    @SubscribeEvent
    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (!Integrations.Entry.DEEP_DARK_TRADER.isActive()) return;
        ResourceLocation profId = ForgeRegistries.VILLAGER_PROFESSIONS.getKey(event.getType());
        if (!TRADER_PROFESSION.equals(profId)) return;

        addBuy(event.getTrades().get(1), Upstream.rl(Upstream.CALL, "marble_block"), 12, 1, 8, 2);
        addBuy(event.getTrades().get(1), Upstream.rl(Upstream.ARDA, "black_birch_log"), 12, 1, 8, 2);

        addSell(event.getTrades().get(2), 2, Upstream.rl(Upstream.CALL, "jawsappleeat"), 6, 6, 5);
        if (Integrations.Entry.DELIGHT.isActive()) {
            addSell(event.getTrades().get(2), 3, Upstream.rl("deeperdelight", "silent_bone_broth"), 2, 6, 5);
        }

        addSell(event.getTrades().get(3), 3, Upstream.rl(Upstream.CALL, "marble_bricks"), 4, 8, 10);
    }

    private static void addBuy(List<VillagerTrades.ItemListing> list, ResourceLocation itemId, int costCount,
                               int emeraldCount, int maxUses, int xp) {
        if (list == null) return;
        Item item = ForgeRegistries.ITEMS.getValue(itemId);
        if (item == null || item == Items.AIR) return;
        list.add(new BasicItemListing(new ItemStack(item, costCount), new ItemStack(Items.EMERALD, emeraldCount),
                maxUses, xp, 0.05F));
    }

    private static void addSell(List<VillagerTrades.ItemListing> list, int emeraldCount, ResourceLocation itemId,
                                int itemCount, int maxUses, int xp) {
        if (list == null) return;
        Item item = ForgeRegistries.ITEMS.getValue(itemId);
        if (item == null || item == Items.AIR) return;
        list.add(new BasicItemListing(new ItemStack(Items.EMERALD, emeraldCount), new ItemStack(item, itemCount),
                maxUses, xp, 0.05F));
    }
}
