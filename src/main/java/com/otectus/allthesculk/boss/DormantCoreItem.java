package com.otectus.allthesculk.boss;

import com.otectus.allthesculk.Feedback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Item form of a dormant core, for recovery by operators. It can only be placed inside its own boss arena, so
 * a boss never appears outside its landmark. The mod places cores itself after each fight.
 */
public class DormantCoreItem extends BlockItem {
    private final Boss boss;

    public DormantCoreItem(DormantCoreBlock block, Boss boss, Properties properties) {
        super(block, properties);
        this.boss = boss;
    }

    @Override
    public InteractionResult place(BlockPlaceContext ctx) {
        if (ctx.getLevel() instanceof ServerLevel level
                && !level.structureManager().getStructureWithPieceAt(ctx.getClickedPos(), boss.structure).isValid()) {
            if (ctx.getPlayer() instanceof ServerPlayer p) Feedback.actionBar(p, "message.allthesculk.core.wrong_place", Component.translatable("boss.allthesculk." + boss.key));
            return InteractionResult.FAIL;
        }
        return super.place(ctx);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.allthesculk." + boss.core.blockName + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
}
