package com.otectus.allthesculk.mixin;

import com.otectus.allthesculk.world.FeatureOrder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Wraps the generator's lazily built feature order in {@link FeatureOrder.Guard}. The guard returns vanilla's order
 * unchanged and only acts when vanilla reports a feature order cycle on the Otherside generator (see
 * {@link FeatureOrder}). The subclass (and so the noise settings) is not known yet while this constructor runs,
 * which is why the check happens when the order is first needed.
 */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorMixin implements FeatureOrder.Access {
    @Shadow @Final @Mutable private Supplier<List<FeatureSorter.StepFeatureData>> featuresPerStep;

    @Unique private FeatureOrder.Guard allthesculk$featureOrder;

    @Inject(method = "<init>(Lnet/minecraft/world/level/biome/BiomeSource;Ljava/util/function/Function;)V", at = @At("RETURN"))
    private void allthesculk$guardFeatureOrder(BiomeSource biomeSource, Function<Holder<Biome>, BiomeGenerationSettings> settings,
                                               CallbackInfo ci) {
        allthesculk$featureOrder = new FeatureOrder.Guard((ChunkGenerator) (Object) this, featuresPerStep, biomeSource,
                b -> settings.apply(b).features());
        featuresPerStep = allthesculk$featureOrder;
    }

    @Override
    public List<FeatureOrder.Relaxed> allthesculk$relaxedFeatureOrder() {
        allthesculk$featureOrder.get();
        return allthesculk$featureOrder.relaxed();
    }
}
