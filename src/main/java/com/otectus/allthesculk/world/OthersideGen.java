package com.otectus.allthesculk.world;

import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.Optional;

/**
 * Identifies the Otherside generator by its noise settings ({@code deeperdarker:otherside}) rather than by
 * dimension, because structure placement only sees the chunk generator. Any dimension a pack author builds on
 * those settings is treated the same way.
 */
public final class OthersideGen {
    private OthersideGen() {}

    /** Structures that must not start in the Otherside (vanilla structures Arda tags onto its biomes, Arda's
     *  wisterya vegetation-as-structures that the integration places as features instead). Data-driven. */
    public static final TagKey<Structure> EXCLUDED = TagKey.create(Registries.STRUCTURE, AllTheSculk.id("excluded_from_otherside"));

    public static boolean isOtherside(ChunkGenerator generator) {
        return generator instanceof NoiseBasedChunkGenerator noise && noise.generatorSettings().is(Upstream.OTHERSIDE_NOISE);
    }

    /** Called from the structure mixin for every candidate start; cheap (one tag lookup) and side-effect free. */
    public static boolean excluded(Structure structure, Structure.GenerationContext context) {
        if (!isOtherside(context.chunkGenerator())) return false;
        Optional<Holder.Reference<Structure>> holder = context.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getResourceKey(structure)
                .flatMap(key -> context.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(key));
        return holder.isPresent() && holder.get().is(EXCLUDED);
    }
}
