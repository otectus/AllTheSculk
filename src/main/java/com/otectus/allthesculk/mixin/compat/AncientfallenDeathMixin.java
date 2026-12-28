package com.otectus.allthesculk.mixin.compat;

import com.otectus.allthesculk.compat.BeyondDeepestDarkCompat;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces Beyond Deepest Dark's destructive {@code AncientfallenPriGibieliSushchnostiProcedure} when the opt-in
 * merged profile is active so {@code beyond_deepest_dark:fallen_sword_death} never overwrites arena blocks or
 * repeats one-time trophy discs, and {@code stopsound @a} is avoided.
 */
@Pseudo
@Mixin(targets = "net.mcreator.beyonddeepestdark.procedures.AncientfallenPriGibieliSushchnostiProcedure", remap = false)
public abstract class AncientfallenDeathMixin {
    @Inject(method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDD)V", at = @At("HEAD"), cancellable = true, remap = false)
    private static void allthesculk$onDeath(LevelAccessor world, double x, double y, double z, CallbackInfo ci) {
        if (BeyondDeepestDarkCompat.handleAncientFallenDeath(world, x, y, z)) {
            ci.cancel();
        }
    }
}
