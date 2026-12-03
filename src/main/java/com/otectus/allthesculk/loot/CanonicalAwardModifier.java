package com.otectus.allthesculk.loot;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Award-time canonicalisation: in the loot tables selected by its conditions, replaces each mapped duplicate
 * stack with its canonical equivalent, preserving the count. Never applies to block drops (Silk Touch, Fortune and
 * a placed legacy block's own drops stay exactly as upstream defines them), and never to stacks carrying NBT, so
 * no damage, enchantment or name is lost. The mapping is validated at load: a canonical output may not itself be
 * mapped (no cycles or chains).
 */
public final class CanonicalAwardModifier extends LootModifier {
    private static final Codec<Map<Item, Item>> MAPPING = ExtraCodecs.validate(
            Codec.unboundedMap(BuiltInRegistries.ITEM.byNameCodec(), BuiltInRegistries.ITEM.byNameCodec()),
            m -> m.keySet().stream().anyMatch(m::containsValue)
                    ? DataResult.error(() -> "canonical mapping must not chain: an output is also mapped " + m)
                    : DataResult.success(m));

    public static final Supplier<Codec<CanonicalAwardModifier>> CODEC = Suppliers.memoize(() -> RecordCodecBuilder.create(i ->
            codecStart(i).and(MAPPING.fieldOf("mapping").forGetter(m -> m.mapping))
                    .apply(i, CanonicalAwardModifier::new)));

    private final Map<Item, Item> mapping;

    public CanonicalAwardModifier(LootItemCondition[] conditions, Map<Item, Item> mapping) {
        super(conditions);
        this.mapping = Map.copyOf(mapping);
    }

    public Map<Item, Item> mapping() {
        return mapping;
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (context.hasParam(LootContextParams.BLOCK_STATE)) return loot;
        for (int i = 0; i < loot.size(); i++) {
            ItemStack stack = loot.get(i);
            Item target = mapping.get(stack.getItem());
            if (target != null && !stack.hasTag()) {
                loot.set(i, new ItemStack(target, stack.getCount()));
            }
        }
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
