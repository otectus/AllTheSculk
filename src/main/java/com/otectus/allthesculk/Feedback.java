package com.otectus.allthesculk;

import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Player-facing messages (all translatable) and programmatic advancement criteria. */
public final class Feedback {
    private Feedback() {}

    public static void actionBar(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args), true);
    }

    public static void chat(ServerPlayer player, Component message) {
        player.sendSystemMessage(message);
    }

    public static void warn(ServerPlayer player, String key, Object... args) {
        player.sendSystemMessage(Component.translatable(key, args).withStyle(ChatFormatting.GOLD));
    }

    /** Grants one criterion of an {@code allthesculk} advancement whose trigger is {@code minecraft:impossible}. */
    public static void award(ServerPlayer player, String path, String criterion) {
        Advancement adv = player.server.getAdvancements().getAdvancement(AllTheSculk.id(path));
        if (adv == null) return;
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(adv);
        if (!progress.isDone()) player.getAdvancements().award(adv, criterion);
    }
}
