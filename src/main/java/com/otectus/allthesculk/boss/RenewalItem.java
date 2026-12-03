package com.otectus.allthesculk.boss;

import com.otectus.allthesculk.ATSConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Renewal items. Call's boss keys are consumed by their altars, so each can be made again: crafted hollow from its
 * landmark's region, then finished by a distinct effort. Charge is stored on the stack ({@code allthesculk:charge}).
 */
public class RenewalItem extends Item {
    public enum Kind { AGONY, SORROW, ABYSS, LURE }

    public static final String CHARGE = "allthesculk:charge";
    private final Kind kind;

    public RenewalItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    /** Charge needed (kills or seconds); 0 for items finished elsewhere (blast furnace, vase). */
    public int needed() {
        try {
            return switch (kind) {
                case AGONY -> ATSConfig.AGONY_KILLS.get();
                case ABYSS -> ATSConfig.ABYSS_DARKNESS_SECONDS.get();
                default -> 0;
            };
        } catch (IllegalStateException notLoaded) {
            return kind == Kind.AGONY ? 40 : kind == Kind.ABYSS ? 900 : 0;
        }
    }

    public static int charge(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(CHARGE) : 0;
    }

    public static void setCharge(ItemStack stack, int value) {
        stack.getOrCreateTag().putInt(CHARGE, value);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return needed() > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int need = needed();
        return need <= 0 ? 0 : Math.round(13.0F * Mth.clamp(charge(stack) / (float) need, 0, 1));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return kind == Kind.AGONY ? 0xC23B3B : 0x2E6E8E;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String base = "item.allthesculk." + switch (kind) {
            case AGONY -> "hollow_agony_key";
            case SORROW -> "unforged_sorrow_key";
            case ABYSS -> "dim_abyss_key";
            case LURE -> "echoing_lure";
        };
        tooltip.add(Component.translatable(base + ".tooltip").withStyle(ChatFormatting.GRAY));
        int need = needed();
        if (kind == Kind.AGONY) {
            tooltip.add(Component.translatable("item.allthesculk.progress.kills", charge(stack), need).withStyle(ChatFormatting.DARK_RED));
        } else if (kind == Kind.ABYSS) {
            tooltip.add(Component.translatable("item.allthesculk.progress.darkness", charge(stack) / 60, need / 60).withStyle(ChatFormatting.DARK_AQUA));
        } else if (kind == Kind.LURE) {
            int sec;
            try {
                sec = ATSConfig.LURE_RIPEN_SECONDS.get();
            } catch (IllegalStateException notLoaded) {
                sec = 300; // server config not loaded on this side (the default)
            }
            tooltip.add(Component.translatable("item.allthesculk.echoing_lure.time", sec / 60, sec % 60).withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
