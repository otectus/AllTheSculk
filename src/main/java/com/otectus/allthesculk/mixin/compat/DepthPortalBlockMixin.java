package com.otectus.allthesculk.mixin.compat;

import com.otectus.allthesculk.portal.LegacyPortals;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.mcreator.callfromthedepth.block.DepthPortalBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Call from the Depths' portal block. Upstream {@code entityInside} looks up {@code callfromthedepth_:depth} and calls
 * {@code changeDimension} with the result, which is null once that dimension is removed. Names: official in the
 * development environment, SRG ({@code m_7892_}) in production; remap is off because the target is a mod class.
 */
@Mixin(value = DepthPortalBlock.class, remap = false)
public abstract class DepthPortalBlockMixin {
    @Inject(method = {"entityInside", "m_7892_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void allthesculk$contact(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (LegacyPortals.onContact(level, pos, entity)) ci.cancel();
    }
}
