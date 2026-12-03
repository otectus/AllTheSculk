package com.otectus.allthesculk.mixin;

import com.otectus.allthesculk.portal.DonorDimensions;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Removes Call from the Depths' and Arda's Sculks' dimensions when a world's dimensions are baked. {@code bake} merges
 * the data-pack dimensions with the ones stored in level.dat, and runs for new worlds, loaded worlds, the integrated
 * server and dedicated servers alike, so filtering its result removes the two dimensions everywhere. The next save
 * drops them from level.dat; their region folders are left untouched on disk.
 */
@Mixin(WorldDimensions.class)
public abstract class WorldDimensionsMixin {
    @Inject(method = "bake", at = @At("RETURN"), cancellable = true)
    private void allthesculk$removeDonorDimensions(Registry<LevelStem> dataPackDimensions,
                                                   CallbackInfoReturnable<WorldDimensions.Complete> cir) {
        WorldDimensions.Complete baked = cir.getReturnValue();
        Registry<LevelStem> dims = baked.dimensions();
        if (!DonorDimensions.removing() || DonorDimensions.STEMS.stream().noneMatch(dims::containsKey)) return;
        MappedRegistry<LevelStem> kept = new MappedRegistry<>(Registries.LEVEL_STEM, dims.registryLifecycle());
        dims.holders().forEach(h -> {
            if (!DonorDimensions.STEMS.contains(h.key())) kept.register(h.key(), h.value(), dims.lifecycle(h.value()));
        });
        DonorDimensions.noteRemoved(DonorDimensions.STEMS.stream().filter(dims::containsKey).toList());
        cir.setReturnValue(new WorldDimensions.Complete(kept.freeze(), baked.specialWorldProperty()));
    }
}
