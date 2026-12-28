package com.otectus.allthesculk.portal;

import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.Feedback;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.compat.BeyondDeepestDarkCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * The single ignition route. Intercepts right-clicks on blocks at the narrowest point that covers all three
 * igniters (each upstream igniter acts in {@code Item#useOn}, which a cancelled RightClickBlock never reaches):
 * <ul>
 *   <li>Call's Depths key ({@code callfromthedepth_:depth}): runs Deeper and Darker's Otherside frame validation and
 *       portal creation instead of Call's own Depth portal. Reusable by default; one successful use lights one
 *       portal and sends one feedback event.</li>
 *   <li>Deeper and Darker's Heart of the Deep: still a crafting material; only a click that would light a valid
 *       frame is refused (unless {@code heartIgnites} is enabled).</li>
 *   <li>Arda's {@code sculk_world} igniter: legacy item, every block click refused with a pointer to the key.
 *       Cancelling also suppresses Arda's {@code PortalFixSculkWorldProcedure}, which listens to the same event.</li>
 * </ul>
 * No other item, block or mod portal is touched. No dispenser or procedure ignition exists in the pinned JARs.
 *
 * <p>Upstream entry points this replaces (pinned archives, SRG / official names):</p>
 * <ul>
 *   <li>{@code net.mcreator.callfromthedepth.item.DepthItem#m_6225_ (useOn)
 *       (Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;} then
 *       {@code DepthPortalBlock.portalSpawn(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V}.</li>
 *   <li>{@code com.kyanite.deeperdarker.content.items.WardenHeartItem#useOn} (same descriptor) then
 *       {@code OthersidePortalBlock.spawnPortal(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;)Z},
 *       which this class calls directly for the key.</li>
 *   <li>{@code sculk.of.ixra.item.SculkWorldItem#m_6225_ (useOn)} (same descriptor) then
 *       {@code SculkWorldPortalBlock.portalSpawn(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V}, and
 *       {@code sculk.of.ixra.procedures.PortalFixSculkWorldProcedure.onRightClickBlock(
 *       Lnet/minecraftforge/event/entity/player/PlayerInteractEvent$RightClickBlock;)V} (a Forge-bus listener).</li>
 * </ul>
 * All three run after a {@code RightClickBlock} event at HIGH priority is cancelled, so no mixin is needed.
 */
public final class KeyIgnition {
    private static final double WITNESS_RADIUS = 16.0;

    private KeyIgnition() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (Upstream.is(stack, Upstream.DEPTHS_KEY)) {
            handleKey(event, stack);
        } else if (Upstream.is(stack, Upstream.ARDA_IGNITER)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            if (event.getEntity() instanceof ServerPlayer player) {
                Feedback.actionBar(player, "message.allthesculk.legacy_igniter");
            }
        } else if (Upstream.is(stack, Upstream.HEART_OF_THE_DEEP) && !ATSConfig.heartIgnites()) {
            BlockPos target = event.getPos().relative(event.getHitVec().getDirection());
            Level level = event.getLevel();
            if (OthersidePortals.block().isPortal(level, target) != null) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.FAIL);
                if (event.getEntity() instanceof ServerPlayer player) {
                    Feedback.actionBar(player, "message.allthesculk.heart_not_igniter");
                }
            }
        }
    }

    private static void handleKey(PlayerInteractEvent.RightClickBlock event, ItemStack stack) {
        event.setCanceled(true);
        Level level = event.getLevel();
        if (level.isClientSide) {
            // The use packet is sent regardless; the server decides. SUCCESS swings the arm and stops the off-hand pass.
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        event.setCancellationResult(InteractionResult.CONSUME);
        if (!(event.getEntity() instanceof ServerPlayer player) || !(level instanceof ServerLevel serverLevel)) return;
        Direction face = event.getHitVec().getDirection();
        BlockPos target = event.getPos().relative(face);
        if (!player.mayUseItemAt(target, face, stack)) return;
        if (!level.dimension().equals(Level.OVERWORLD) && !level.dimension().equals(Upstream.OTHERSIDE)) {
            Feedback.actionBar(player, "message.allthesculk.key.wrong_dimension");
            return;
        }
        BlockState at = level.getBlockState(target);
        if (LegacyPortals.isDonorPortal(at)) {
            if (LegacyPortals.relight(serverLevel, target)) {
                lit(serverLevel, player, stack, event, target);
            } else {
                Feedback.actionBar(player, "message.allthesculk.key.invalid_frame");
            }
            return;
        }
        if (BeyondDeepestDarkCompat.isMergedActive(serverLevel) && LegacyPortals.isBeyondPortal(at)) {
            if (LegacyPortals.relightBeyondPortal(serverLevel, target)) {
                lit(serverLevel, player, stack, event, target);
            } else {
                Feedback.actionBar(player, "message.allthesculk.key.invalid_frame");
            }
            return;
        }
        if (OthersidePortals.isPortal(at) || OthersidePortals.isPortal(level.getBlockState(event.getPos()))) {
            Feedback.actionBar(player, "message.allthesculk.key.already_open");
            Feedback.award(player, "route/open_the_way", "opened");
            return;
        }
        if (!at.isAir()) {
            Feedback.actionBar(player, "message.allthesculk.key.obstructed");
            return;
        }
        if (OthersidePortals.block().spawnPortal(serverLevel, target)) {
            lit(serverLevel, player, stack, event, target);
        } else {
            Feedback.actionBar(player, "message.allthesculk.key.invalid_frame");
        }
    }

    private static void lit(ServerLevel level, ServerPlayer player, ItemStack stack, PlayerInteractEvent.RightClickBlock event, BlockPos target) {
        level.playSound(null, target, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 6.0F, 0.8F);
        if (ATSConfig.KEY_CONSUMES_DURABILITY.get() && !player.getAbilities().instabuild) {
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(event.getHand()));
        }
        Feedback.actionBar(player, "message.allthesculk.key.opened");
        Feedback.award(player, "route/open_the_way", "opened");
        Vec3 center = Vec3.atCenterOf(target);
        double maxDistSq = WITNESS_RADIUS * WITNESS_RADIUS;
        for (ServerPlayer witness : level.players()) {
            if (witness != player && !witness.isSpectator()
                    && witness.position().distanceToSqr(center) <= maxDistSq) {
                Feedback.award(witness, "route/open_the_way", "opened");
            }
        }
    }
}
