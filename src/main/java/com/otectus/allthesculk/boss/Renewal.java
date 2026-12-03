package com.otectus.allthesculk.boss;

import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Feedback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shared feedback when a boss becomes fightable again. */
public final class Renewal {
    private Renewal() {}

    /** How each boss is renewed (shown in tooltips and JEI). */
    public enum Method { LURE, KILLS, TEMPERING, DARKNESS, EXPERIENCE, VIGIL, IRRADIATION }

    public static void announce(ServerLevel level, BlockPos pos, Boss boss) {
        level.playSound(null, pos, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 2.0F, 0.6F);
        level.playSound(null, pos, SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.5F, 0.8F);
        level.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 40, 0.6, 0.8, 0.6, 0.05);
        Component name = Component.translatable("boss.allthesculk." + boss.key);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(48))) {
            p.sendSystemMessage(Component.translatable("message.allthesculk.renewed", name).withStyle(ChatFormatting.DARK_AQUA));
            Feedback.award(p, "bosses/encore", "renewed");
        }
        AllTheSculk.LOGGER.info("[allthesculk] {} renewed at {} in {}", boss.key, pos.toShortString(), level.dimension().location());
    }

    public static void award(ServerPlayer player, Boss boss) {
        Feedback.award(player, "bosses/encore", "renewed");
        player.level().playSound(null, player.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.PLAYERS, 1.0F, 1.2F);
        ((ServerLevel) player.level()).sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1, player.getZ(), 16, 0.4, 0.6, 0.4, 0.02);
        AllTheSculk.LOGGER.debug("[allthesculk] {} key finished by {}", boss.key, player.getGameProfile().getName());
    }

    public static Vec3 center(BlockPos pos) {
        return Vec3.atCenterOf(pos);
    }
}
