package com.otectus.allthesculk;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;

/**
 * Every upstream registry ID the integration code relies on, in one place. Looked up by ID in the live registries
 * so a missing or renamed upstream entry shows up in {@code /allthesculk status} instead of as a class-load error.
 */
public final class Upstream {
    private Upstream() {}

    public static final String DD = "deeperdarker";
    public static final String CALL = "callfromthedepth_";
    public static final String ARDA = "sculks_of_arda";

    public static final ResourceKey<Level> OTHERSIDE = ResourceKey.create(Registries.DIMENSION, rl(DD, "otherside"));
    public static final ResourceKey<Level> CALL_DEPTH = ResourceKey.create(Registries.DIMENSION, rl(CALL, "depth"));
    public static final ResourceKey<Level> ARDA_WORLD = ResourceKey.create(Registries.DIMENSION, rl(ARDA, "sculk_world"));
    public static final Set<ResourceKey<Level>> DONOR_DIMENSIONS = Set.of(CALL_DEPTH, ARDA_WORLD);
    public static final ResourceKey<NoiseGeneratorSettings> OTHERSIDE_NOISE =
            ResourceKey.create(Registries.NOISE_SETTINGS, rl(DD, "otherside"));

    // Entry route
    public static final ResourceLocation DEPTHS_KEY = rl(CALL, "depth");
    public static final ResourceLocation HEART_OF_THE_DEEP = rl(DD, "heart_of_the_deep");
    public static final ResourceLocation ARDA_IGNITER = rl(ARDA, "sculk_world");
    public static final ResourceLocation SCULK_PIECE = rl(ARDA, "sculk_piece");
    public static final ResourceLocation WARDEN_CARAPACE = rl(DD, "warden_carapace");
    public static final ResourceLocation ECHO_FRAGMENT = rl(CALL, "echoshardfragment");
    public static final ResourceLocation KEY_RECIPE = rl(CALL, "depthkeycraft");

    // Portals
    public static final ResourceLocation OTHERSIDE_PORTAL = rl(DD, "otherside_portal");
    public static final ResourceLocation DEPTH_PORTAL = rl(CALL, "depth_portal");
    public static final ResourceLocation SCULK_WORLD_PORTAL = rl(ARDA, "sculk_world_portal");

    // Same English name, different uses (see docs/MATERIALS.md)
    public static final ResourceLocation DD_SCULK_BONE = rl(DD, "sculk_bone");
    public static final ResourceLocation ARDA_WARDEN_CLAWS = rl(ARDA, "warden_claws");

    public static ResourceLocation rl(String ns, String path) {
        return new ResourceLocation(ns, path);
    }

    public static Item item(ResourceLocation id) {
        return ForgeRegistries.ITEMS.getValue(id);
    }

    public static Block block(ResourceLocation id) {
        return ForgeRegistries.BLOCKS.getValue(id);
    }

    public static boolean is(ItemStack stack, ResourceLocation id) {
        return !stack.isEmpty() && id.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    public static boolean is(BlockState state, ResourceLocation id) {
        return id.equals(ForgeRegistries.BLOCKS.getKey(state.getBlock()));
    }

    /** True when every ID above resolves to a real registry entry (ITEMS/BLOCKS default to air when missing). */
    public static boolean present(ResourceLocation id, boolean isBlock) {
        return isBlock ? ForgeRegistries.BLOCKS.containsKey(id) : ForgeRegistries.ITEMS.containsKey(id);
    }
}
