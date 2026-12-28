package com.otectus.allthesculk.mixin.compat;

import com.otectus.allthesculk.compat.SculkHordeCompat;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sculk Horde 0.12.7 checks {@code ModList.isLoaded("deeper_and_darker")} (with underscores), missing Deeper and Darker
 * and equivalent Call/Arda sculk creatures. Supplies explicit tag-based recognition via {@code #allthesculk:sculk_horde_allies}.
 */
@Pseudo
@Mixin(targets = "com.github.sculkhorde.misc.ModColaborationHelper", remap = false)
public abstract class SculkHordeAllyMixin {
    @Inject(method = "doesEntityBelongToDeeperAndDarkerMod(Lnet/minecraft/world/entity/LivingEntity;)Z",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void allthesculk$checkIntegratedSculkAllies(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (SculkHordeCompat.isHordeAllied(entity)) {
            cir.setReturnValue(true);
        }
    }
}
