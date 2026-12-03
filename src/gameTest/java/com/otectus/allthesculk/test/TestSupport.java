package com.otectus.allthesculk.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

final class TestSupport {
    private TestSupport() {}

    static ItemStack stack(String id, int count) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(id)), count);
    }

    /** A real ServerPlayer with a buffered connection (never logged in), placed in the test level. */
    static ServerPlayer player(GameTestHelper h, String name, BlockPos rel) {
        ServerLevel level = h.getLevel();
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), name));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        new ServerGamePacketListenerImpl(level.getServer(), connection, player);
        BlockPos pos = h.absolutePos(rel);
        player.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        level.addNewPlayer(player);
        return player;
    }

    static void remove(ServerPlayer player) {
        ((ServerLevel) player.level()).removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
    }

    /**
     * Reinforced deepslate frame with an empty 2x3 interior along X. {@code base} is the relative position of the
     * interior's lower-left block; the frame's bottom row sits one block below it.
     */
    static void frame(GameTestHelper h, BlockPos base) {
        for (int x = -1; x <= 2; x++) {
            h.setBlock(base.offset(x, -1, 0), Blocks.REINFORCED_DEEPSLATE);
            h.setBlock(base.offset(x, 3, 0), Blocks.REINFORCED_DEEPSLATE);
        }
        for (int y = 0; y < 3; y++) {
            h.setBlock(base.offset(-1, y, 0), Blocks.REINFORCED_DEEPSLATE);
            h.setBlock(base.offset(2, y, 0), Blocks.REINFORCED_DEEPSLATE);
            h.setBlock(base.offset(0, y, 0), Blocks.AIR);
            h.setBlock(base.offset(1, y, 0), Blocks.AIR);
        }
    }

    /** Right-click on the top face of the frame block below {@code base}, through the real server interaction path. */
    static InteractionResult useOnFrame(GameTestHelper h, ServerPlayer player, BlockPos base, InteractionHand hand) {
        BlockPos clicked = h.absolutePos(base.below());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(clicked).add(0, 0.5, 0), Direction.UP, clicked, false);
        return player.gameMode.useItemOn(player, h.getLevel(), player.getItemInHand(hand), hand, hit);
    }

    static boolean isOthersidePortal(GameTestHelper h, BlockPos rel) {
        return ForgeRegistries.BLOCKS.getKey(h.getBlockState(rel).getBlock()).toString().equals("deeperdarker:otherside_portal");
    }
}
