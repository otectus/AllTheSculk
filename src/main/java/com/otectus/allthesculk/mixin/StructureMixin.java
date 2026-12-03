package com.otectus.allthesculk.mixin;

import com.otectus.allthesculk.world.OthersideGen;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Otherside structure exclusion. Biome tags are additive, so Arda's additions of its biomes to vanilla
 * {@code has_structure/*} tags (mineshafts, nether fossils, buried treasure, ruined nether portals, ocean monuments)
 * cannot be subtracted by data alone without wiping other mods' entries. Structures in
 * {@code #allthesculk:excluded_from_otherside} simply never start on the Otherside generator; every other
 * dimension, and every other structure, is unaffected. Also covers /locate, which goes through the same method.
 */
@Mixin(Structure.class)
public abstract class StructureMixin {
    @Inject(method = "findValidGenerationPoint", at = @At("HEAD"), cancellable = true)
    private void allthesculk$excludeFromOtherside(Structure.GenerationContext context,
                                                  CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir) {
        if (OthersideGen.excluded((Structure) (Object) this, context)) {
            cir.setReturnValue(Optional.empty());
        }
    }
}
