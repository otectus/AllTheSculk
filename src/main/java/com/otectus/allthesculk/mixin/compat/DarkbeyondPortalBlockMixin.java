package com.otectus.allthesculk.mixin.compat;

import com.otectus.allthesculk.compat.BeyondDeepestDarkCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Guards Beyond Deepest Dark's native {@code DarkbeyondPortalBlock#entityInside} when the opt-in merged profile
 * is active: old portals in the Overworld or Otherside relight into the Otherside, while portals inside
 * {@code beyond_deepest_dark:darkbeyond} remain open for player recovery.
 */
@Pseudo
@Mixin(targets = "net.mcreator.beyonddeepestdark.block.DarkbeyondPortalBlock", remap = false)
public abstract class DarkbeyondPortalBlockMixin {
    @Inject(method = {"entityInside", "m_7892_"}, at = @At("HEAD"), cancellable = true, remap = false)
    private void allthesculk$contact(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (BeyondDeepestDarkCompat.onLegacyPortalContact(level, pos, entity)) {
            ci.cancel();
        }
    }
}
