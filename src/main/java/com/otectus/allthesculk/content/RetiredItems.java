package com.otectus.allthesculk.content;

import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Items retired by the integration ({@code #allthesculk:retired}; by default Arda's Sculk World igniter, whose
 * dimension is removed). They cannot be crafted, are absent from creative tabs and JEI, and any stack a player meets
 * is deleted: in their inventory, in a container they open, carried on the cursor, or dropped as an item entity.
 * The item stays registered because Arda's own code looks it up on every right click.
 */
public final class RetiredItems {
    private RetiredItems() {}

    public static final TagKey<Item> TAG = TagKey.create(Registries.ITEM, AllTheSculk.id("retired"));
    private static final int SCAN_INTERVAL = 20;

    public static boolean isRetired(ItemStack stack) {
        if (stack.isEmpty()) return false;
        // The static ID covers the window before tags are bound (creative tab building at startup).
        return stack.is(TAG) || Upstream.is(stack, Upstream.ARDA_IGNITER);
    }

    public static List<ItemStack> displayStacks() {
        List<ItemStack> out = new ArrayList<>();
        for (Item item : ForgeRegistries.ITEMS) {
            ItemStack s = new ItemStack(item);
            if (isRetired(s)) out.add(s);
        }
        return out;
    }

    /** Mod bus: strip retired items from every creative tab. */
    public static void onBuildTabs(BuildCreativeModeTabContentsEvent event) {
        List<ItemStack> remove = new ArrayList<>();
        for (Map.Entry<ItemStack, CreativeModeTab.TabVisibility> e : event.getEntries()) {
            if (isRetired(e.getKey())) remove.add(e.getKey());
        }
        remove.forEach(event.getEntries()::remove);
        if (!remove.isEmpty()) AllTheSculk.LOGGER.info("[allthesculk] hid {} retired item(s) from creative tab {}", remove.size(), event.getTabKey().location());
    }

    @SubscribeEvent
    public static void onItemEntity(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof ItemEntity item && isRetired(item.getItem())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % SCAN_INTERVAL != 0) return;
        int removed = purge(player.getInventory());
        AbstractContainerMenu menu = player.containerMenu;
        if (menu != player.inventoryMenu) {
            for (Slot slot : menu.slots) {
                if (slot.container != player.getInventory() && isRetired(slot.getItem())) {
                    removed += slot.getItem().getCount();
                    slot.set(ItemStack.EMPTY);
                }
            }
        }
        if (isRetired(menu.getCarried())) {
            removed += menu.getCarried().getCount();
            menu.setCarried(ItemStack.EMPTY);
        }
        if (removed > 0) {
            menu.broadcastChanges();
            AllTheSculk.LOGGER.debug("[allthesculk] deleted {} retired item(s) held by {}", removed, player.getGameProfile().getName());
        }
    }

    private static int purge(Container container) {
        int removed = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack s = container.getItem(i);
            if (isRetired(s)) {
                removed += s.getCount();
                container.setItem(i, ItemStack.EMPTY);
            }
        }
        return removed;
    }
}
