package com.otectus.allthesculk.loot;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.otectus.allthesculk.ATSConfig;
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
            codecStart(i).and(ResourceLocation.CODEC.fieldOf("table").forGetter(m -> m.table))
                    .apply(i, AddTableModifier::new)));

    private final ResourceLocation table;

    public AddTableModifier(LootItemCondition[] conditions, ResourceLocation table) {
        super(conditions);
        this.table = table;
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!ATSConfig.BONUS_LOOT.get()) return loot;
        context.getResolver().getLootTable(table).getRandomItemsRaw(context, loot::add);
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
