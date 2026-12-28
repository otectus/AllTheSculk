package com.otectus.allthesculk.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.Optional;

/** A portal identified by its dimension and the minimum corner of its portal-block rectangle. */
public record PortalKey(ResourceKey<Level> dimension, BlockPos pos) {
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("dim", dimension.location().toString());
        tag.putLong("pos", pos.asLong());
        return tag;
    }

    public static Optional<PortalKey> tryLoad(CompoundTag tag) {
        ResourceLocation dim = ResourceLocation.tryParse(tag.getString("dim"));
        if (dim == null || !tag.contains("pos")) return Optional.empty();
        return Optional.of(new PortalKey(ResourceKey.create(Registries.DIMENSION, dim), BlockPos.of(tag.getLong("pos"))));
    }

    public static PortalKey load(CompoundTag tag) {
        return tryLoad(tag).orElseGet(() -> new PortalKey(Level.OVERWORLD, BlockPos.of(tag.getLong("pos"))));
    }

    @Override
    public String toString() {
        return dimension.location() + " " + pos.toShortString();
    }
}
