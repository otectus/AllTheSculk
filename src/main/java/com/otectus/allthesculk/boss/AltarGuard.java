package com.otectus.allthesculk.boss;

import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.Feedback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Call's altars accept any number of keys, so a second key used during a fight would summon a second boss (and
 * consume the key). A summon is refused while that altar's boss, any phase, is alive within {@code summonGuardRadius}.
 */
public final class AltarGuard {
    private AltarGuard() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        var blockId = ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos).getBlock());
        Boss.byActivator(blockId).filter(b -> b.summonItem != null).ifPresent(boss -> {
            if (!boss.summonItem.equals(ForgeRegistries.ITEMS.getKey(event.getEntity().getMainHandItem().getItem()))) return;
            if (!awake(level, pos, boss)) return;
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            if (event.getEntity() instanceof ServerPlayer p) {
                Feedback.actionBar(p, "message.allthesculk.boss_awake", Component.translatable("boss.allthesculk." + boss.key));
            }
        });
    }

    public static boolean awake(Level level, BlockPos pos, Boss boss) {
        int r = ATSConfig.SUMMON_GUARD_RADIUS.get();
        return r > 0 && !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(r), e -> e.isAlive() && boss.matches(e)).isEmpty();
    }
}
