package com.otectus.allthesculk.boss;

import com.otectus.allthesculk.Feedback;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.compat.SpellbooksCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Finishing Call's renewal keys:
 * <ul>
 *   <li>Hollow Agony Key: each hostile creature the carrier kills in the Otherside adds one soul.</li>
 *   <li>Dim Abyss Key: each second the carrier spends at block light 0 in the Otherside (feet and eyes) adds one.</li>
 * </ul>
 * Only the first matching key in the inventory charges, so a player finishes keys one at a time. A full key becomes
 * Call's own key in the same slot.
 */
public final class KeyAttunement {
    private KeyAttunement() {}

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !(victim instanceof Enemy) || !victim.level().dimension().equals(Upstream.OTHERSIDE)) return;
        if (SpellbooksCompat.isPlayerSummon(victim)) return;
        ServerPlayer player = SpellbooksCompat.resolveKillCreditPlayer(event.getSource());
        if (player == null) return;
        charge(player, RenewalItem.Kind.AGONY, 1);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
        if (!player.level().dimension().equals(Upstream.OTHERSIDE) || player.isSpectator()) return;
        BlockPos feet = player.blockPosition();
        BlockPos eyes = BlockPos.containing(player.getEyePosition());
        if (player.level().getBrightness(LightLayer.BLOCK, feet) == 0 && player.level().getBrightness(LightLayer.BLOCK, eyes) == 0) {
            charge(player, RenewalItem.Kind.ABYSS, 1);
        }
    }

    private static void charge(ServerPlayer player, RenewalItem.Kind kind, int amount) {
        Inventory inv = player.getInventory();
        for (int slot = 0; slot < inv.getContainerSize(); slot++) {
            ItemStack stack = inv.getItem(slot);
            if (!(stack.getItem() instanceof RenewalItem item) || item.kind() != kind) continue;
            int need = item.needed();
            int before = RenewalItem.charge(stack);
            int now = Math.min(need, before + amount);
            RenewalItem.setCharge(stack, now);
            int quarter = Math.max(1, need / 4);
            if (now >= need) {
                ResultSwap.finish(player, inv, slot, stack, kind);
            } else if (now / quarter != before / quarter) {
                Feedback.actionBar(player, "message.allthesculk.key_progress." + kind.name().toLowerCase(java.util.Locale.ROOT), now, need);
                player.level().playSound(null, player.blockPosition(), SoundEvents.SCULK_CLICKING, SoundSource.PLAYERS, 0.6F, 1.4F);
            }
            return;
        }
    }

    static final class ResultSwap {
        static void finish(ServerPlayer player, Inventory inv, int slot, ItemStack stack, RenewalItem.Kind kind) {
            Boss boss = kind == RenewalItem.Kind.AGONY ? Boss.AGONY_SOUL : Boss.DEEP_DARKEST_SPAWN;
            ItemStack key = new ItemStack(ForgeRegistries.ITEMS.getValue(boss.summonItem));
            if (stack.getCount() > 1) {
                stack.shrink(1);
                RenewalItem.setCharge(stack, 0);
                if (!inv.add(key)) player.drop(key, false);
            } else {
                inv.setItem(slot, key);
            }
            Feedback.actionBar(player, "message.allthesculk.key_finished." + kind.name().toLowerCase(java.util.Locale.ROOT));
            Renewal.award(player, boss);
        }
    }
}
