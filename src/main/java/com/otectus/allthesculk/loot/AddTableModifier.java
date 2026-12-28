package com.otectus.allthesculk.loot;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.compat.Integrations;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * Additive, table-scoped bonus loot: rolls {@code table} and appends the result. Scope comes from the modifier's
 * conditions (always a {@code forge:loot_table_id}); existing pools and other mods' modifiers are untouched.
 * Rolled with {@code getRandomItemsRaw}, so global modifiers are not re-entered. Gated by the COMMON
 * {@code bonusLoot} switch; a data pack can also disable one roll by overriding its JSON.
 */
public final class AddTableModifier extends LootModifier {
    public static final Supplier<Codec<AddTableModifier>> CODEC = Suppliers.memoize(() -> RecordCodecBuilder.create(i ->
            codecStart(i)
                    .and(ResourceLocation.CODEC.fieldOf("table").forGetter(m -> m.table))
                    .and(Codec.STRING.optionalFieldOf("chance_config", "").forGetter(m -> m.chanceConfig))
                    .apply(i, AddTableModifier::new)));

    private final ResourceLocation table;
    private final String chanceConfig;

    public AddTableModifier(LootItemCondition[] conditions, ResourceLocation table) {
        this(conditions, table, "");
    }

    public AddTableModifier(LootItemCondition[] conditions, ResourceLocation table, String chanceConfig) {
        super(conditions);
        this.table = table;
        this.chanceConfig = chanceConfig == null ? "" : chanceConfig;
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if ("dungeons_regional_supply".equals(chanceConfig)) {
            if (!Integrations.Entry.DUNGEONS_AND_VILLAGES.isActive()) return loot;
            if (context.getRandom().nextDouble() >= ATSConfig.dungeonsRegionalSupplyChance()) return loot;
        } else if ("regrowth_ecological_bridge".equals(chanceConfig)) {
            if (!Integrations.Entry.REGROWTH.isActive() || !ATSConfig.regrowthEcologicalBridge()) return loot;
        } else if (!ATSConfig.BONUS_LOOT.get()) {
            return loot;
        }
        context.getResolver().getLootTable(table).getRandomItemsRaw(context, loot::add);
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
