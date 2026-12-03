package com.otectus.allthesculk.registry;

import com.mojang.serialization.Codec;
import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.content.EchoReliquaryItem;
import com.otectus.allthesculk.loot.AddTableModifier;
import com.otectus.allthesculk.loot.CanonicalAwardModifier;
import com.otectus.allthesculk.world.CavernJigsawStructure;
import com.otectus.allthesculk.world.FillEmptyContainerProcessor;
import com.otectus.allthesculk.boss.Boss;
import com.otectus.allthesculk.boss.CoreKind;
import com.otectus.allthesculk.boss.DormantCoreBlock;
import com.otectus.allthesculk.boss.DormantCoreBlockEntity;
import com.otectus.allthesculk.boss.DormantCoreItem;
import com.otectus.allthesculk.boss.RenewalItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ATSRegistries {
    private ATSRegistries() {}

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, AllTheSculk.MOD_ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, AllTheSculk.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, AllTheSculk.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AllTheSculk.MOD_ID);
    private static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, AllTheSculk.MOD_ID);
    private static final DeferredRegister<StructureProcessorType<?>> PROCESSORS =
            DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, AllTheSculk.MOD_ID);
    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, AllTheSculk.MOD_ID);

    public static final RegistryObject<Item> ECHO_RELIQUARY = ITEMS.register("echo_reliquary",
            () -> new EchoReliquaryItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> HOLLOW_AGONY_KEY = ITEMS.register("hollow_agony_key",
            () -> new RenewalItem(RenewalItem.Kind.AGONY, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> UNFORGED_SORROW_KEY = ITEMS.register("unforged_sorrow_key",
            () -> new RenewalItem(RenewalItem.Kind.SORROW, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> DIM_ABYSS_KEY = ITEMS.register("dim_abyss_key",
            () -> new RenewalItem(RenewalItem.Kind.ABYSS, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> ECHOING_LURE = ITEMS.register("echoing_lure",
            () -> new RenewalItem(RenewalItem.Kind.LURE, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<DormantCoreBlock> GOLEM_CORE = core(CoreKind.GOLEM, MapColor.COLOR_CYAN, 3);
    public static final RegistryObject<DormantCoreBlock> SHADOW_CORE = core(CoreKind.SHADOW, MapColor.COLOR_BLACK, 0);
    public static final RegistryObject<DormantCoreBlock> RADIOACTIVE_CORE = core(CoreKind.RADIOACTIVE, MapColor.COLOR_LIGHT_GREEN, 5);
    public static final RegistryObject<Item> GOLEM_CORE_ITEM = coreItem(GOLEM_CORE, Boss.SCULK_GOLEM);
    public static final RegistryObject<Item> SHADOW_CORE_ITEM = coreItem(SHADOW_CORE, Boss.SHADOW_HUNTER);
    public static final RegistryObject<Item> RADIOACTIVE_CORE_ITEM = coreItem(RADIOACTIVE_CORE, Boss.RADIOACTIVE_WARDEN);
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<DormantCoreBlockEntity>> DORMANT_CORE_BE = BLOCK_ENTITIES.register("dormant_core",
            () -> BlockEntityType.Builder.of(DormantCoreBlockEntity::new, GOLEM_CORE.get(), SHADOW_CORE.get(), RADIOACTIVE_CORE.get()).build(null));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.allthesculk"))
            .icon(() -> new ItemStack(ECHOING_LURE.get()))
            .displayItems((params, out) -> {
                out.accept(ECHO_RELIQUARY.get());
                out.accept(HOLLOW_AGONY_KEY.get());
                out.accept(UNFORGED_SORROW_KEY.get());
                out.accept(DIM_ABYSS_KEY.get());
                out.accept(ECHOING_LURE.get());
                out.accept(GOLEM_CORE_ITEM.get());
                out.accept(SHADOW_CORE_ITEM.get());
                out.accept(RADIOACTIVE_CORE_ITEM.get());
            }).build());

    private static RegistryObject<DormantCoreBlock> core(CoreKind kind, MapColor color, int light) {
        return BLOCKS.register(kind.blockName, () -> new DormantCoreBlock(kind, BlockBehaviour.Properties.of().mapColor(color)
                .strength(-1.0F, 3_600_000.0F).noLootTable().sound(SoundType.SCULK_CATALYST).lightLevel(s -> light)
                .pushReaction(PushReaction.BLOCK)));
    }

    private static RegistryObject<Item> coreItem(RegistryObject<DormantCoreBlock> block, Boss boss) {
        return ITEMS.register(boss.core.blockName, () -> new DormantCoreItem(block.get(), boss, new Item.Properties().rarity(Rarity.EPIC)));
    }

    public static final RegistryObject<StructureType<CavernJigsawStructure>> CAVERN_JIGSAW =
            STRUCTURE_TYPES.register("cavern_jigsaw", () -> () -> CavernJigsawStructure.CODEC);

    public static final RegistryObject<StructureProcessorType<FillEmptyContainerProcessor>> FILL_EMPTY_CONTAINER =
            PROCESSORS.register("fill_empty_container", () -> () -> FillEmptyContainerProcessor.CODEC);

    public static final RegistryObject<Codec<AddTableModifier>> ADD_TABLE =
            LOOT_MODIFIERS.register("add_table", AddTableModifier.CODEC);
    public static final RegistryObject<Codec<CanonicalAwardModifier>> CANONICAL_AWARD =
            LOOT_MODIFIERS.register("canonical_award", CanonicalAwardModifier.CODEC);

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        TABS.register(modBus);
        STRUCTURE_TYPES.register(modBus);
        PROCESSORS.register(modBus);
        LOOT_MODIFIERS.register(modBus);
    }
}
