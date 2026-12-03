package com.otectus.allthesculk.boss;

import com.otectus.allthesculk.registry.ATSRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * A dormant arena core. Placed by the mod where an Arda boss spawner stood once its boss is gone; indestructible
 * in survival; becomes the original Arda spawner again when its renewal is complete.
 */
public class DormantCoreBlock extends BaseEntityBlock {
    private final CoreKind kind;

    public DormantCoreBlock(CoreKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public CoreKind kind() {
        return kind;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DormantCoreBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ATSRegistries.DORMANT_CORE_BE.get(), DormantCoreBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        return level.getBlockEntity(pos) instanceof DormantCoreBlockEntity core ? core.interact(player, hand) : InteractionResult.PASS;
    }

    @Override
    public float getExplosionResistance() {
        return 3_600_000.0F;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) != 0) return;
        ParticleOptions p = switch (kind) {
            case GOLEM -> ParticleTypes.SCULK_SOUL;
            case SHADOW -> ParticleTypes.SMOKE;
            case RADIOACTIVE -> ParticleTypes.GLOW;
        };
        level.addParticle(p, pos.getX() + random.nextDouble(), pos.getY() + 1.0, pos.getZ() + random.nextDouble(), 0, 0.02, 0);
    }

    @Override
    public boolean canBeReplaced(BlockState state, net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return false;
    }

    public static boolean isCore(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof DormantCoreBlock;
    }
}
