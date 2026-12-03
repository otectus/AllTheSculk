package com.otectus.allthesculk.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.allthesculk.registry.ATSRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * Gives a loot table to template containers of one block type that are verifiably empty: no {@code LootTable} and
 * no (or an empty) {@code Items} list. Containers with fixed template items are never touched, because a
 * {@code LootTable} tag would replace their fixed contents when first opened. Used for the four empty supply barrels
 * in Arda's Sculk Golem arena (evidence/template_audit.txt).
 */
public final class FillEmptyContainerProcessor extends StructureProcessor {
    public static final Codec<FillEmptyContainerProcessor> CODEC = RecordCodecBuilder.create(i -> i.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(p -> p.block),
            ResourceLocation.CODEC.fieldOf("loot_table").forGetter(p -> p.lootTable)
    ).apply(i, FillEmptyContainerProcessor::new));

    private final Block block;
    private final ResourceLocation lootTable;

    public FillEmptyContainerProcessor(Block block, ResourceLocation lootTable) {
        this.block = block;
        this.lootTable = lootTable;
    }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos,
            StructureTemplate.StructureBlockInfo original, StructureTemplate.StructureBlockInfo current,
            StructurePlaceSettings settings) {
        if (!current.state().is(block)) return current;
        CompoundTag nbt = current.nbt();
        if (nbt == null || nbt.contains("LootTable", Tag.TAG_STRING)) return current;
        if (nbt.contains("Items", Tag.TAG_LIST) && !nbt.getList("Items", Tag.TAG_COMPOUND).isEmpty()) return current;
        CompoundTag filled = nbt.copy();
        filled.remove("Items");
        filled.putString("LootTable", lootTable.toString());
        filled.putLong("LootTableSeed", Mth.getSeed(current.pos()));
        return new StructureTemplate.StructureBlockInfo(current.pos(), current.state(), filled);
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return ATSRegistries.FILL_EMPTY_CONTAINER.get();
    }
}
