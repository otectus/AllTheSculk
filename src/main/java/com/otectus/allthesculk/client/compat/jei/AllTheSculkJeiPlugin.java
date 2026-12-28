package com.otectus.allthesculk.client.compat.jei;

import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.boss.Boss;
import com.otectus.allthesculk.compat.BeyondDeepestDarkCompat;
import com.otectus.allthesculk.compat.Integrations;
import com.otectus.allthesculk.content.RetiredItems;
import com.otectus.allthesculk.material.MaterialRecords;
import com.otectus.allthesculk.material.MaterialSnapshot;
import com.otectus.allthesculk.registry.ATSRegistries;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Map;

/**
 * JEI integration (client only, loaded by JEI's annotation scan). Four categories: Otherside Portal, Boss
 * Encounters (how each of the seven fights starts, where, and what it drops), Boss Renewal (how each is fought again)
 * and Material Equalization (the reviewed duplicate -> canonical records, kept live from the server). Info pages
 * for the key route, boss keys, renewal items, cores and legacy ores. Retired items are removed from the list.
 * Crafting, blasting and smelting recipes (key, shard split, optional recipes, renewal items) appear through JEI's
 * own vanilla categories.
 */
@JeiPlugin
public final class AllTheSculkJeiPlugin implements IModPlugin {
    private static IJeiRuntime runtime;
    private static List<JeiRecipes.Material> shownMaterials = List.of();
    private static boolean listening;
    private Categories.Portal portal;
    private Categories.Encounter encounter;
    private Categories.Renewal renewal;
    private static Categories.Material material;

    @Override
    public ResourceLocation getPluginUid() {
        return AllTheSculk.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration reg) {
        IGuiHelper gui = reg.getJeiHelpers().getGuiHelper();
        portal = new Categories.Portal(gui);
        encounter = new Categories.Encounter(gui);
        renewal = new Categories.Renewal(gui);
        material = new Categories.Material(gui);
        reg.addRecipeCategories(portal, encounter, renewal, material);
    }

    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        List<JeiRecipes.Portal> portals = JeiRecipes.portals();
        List<JeiRecipes.Encounter> encounters = JeiRecipes.encounters();
        List<JeiRecipes.Renewal> renewals = JeiRecipes.renewals();
        portal.measure(portals);
        encounter.measure(encounters);
        renewal.measure(renewals);
        reg.addRecipes(Categories.PORTAL, portals);
        reg.addRecipes(Categories.ENCOUNTER, encounters);
        reg.addRecipes(Categories.RENEWAL, renewals);
        shownMaterials = JeiRecipes.materials(currentRecords());
        material.measure(shownMaterials);
        reg.addRecipes(Categories.MATERIAL, shownMaterials);

        info(reg, Upstream.DEPTHS_KEY, "depth");
        info(reg, Upstream.HEART_OF_THE_DEEP, "heart_of_the_deep");
        info(reg, Upstream.ECHO_FRAGMENT, "echoshardfragment");
        info(reg, Upstream.SCULK_PIECE, "sculk_piece");
        info(reg, Boss.AGONY_SOUL.summonItem, "agonykey");
        info(reg, Boss.MARBLE_GUARDIAN.summonItem, "sorrowkey");
        info(reg, Boss.DEEP_DARKEST_SPAWN.summonItem, "abysskey");
        reg.addItemStackInfo(new ItemStack(ATSRegistries.HOLLOW_AGONY_KEY.get()), Component.translatable("jei.allthesculk.info.hollow_agony_key"));
        reg.addItemStackInfo(new ItemStack(ATSRegistries.UNFORGED_SORROW_KEY.get()), Component.translatable("jei.allthesculk.info.unforged_sorrow_key"));
        reg.addItemStackInfo(new ItemStack(ATSRegistries.DIM_ABYSS_KEY.get()), Component.translatable("jei.allthesculk.info.dim_abyss_key"));
        reg.addItemStackInfo(new ItemStack(ATSRegistries.ECHOING_LURE.get()), Component.translatable("jei.allthesculk.info.echoing_lure"));
        reg.addItemStackInfo(new ItemStack(ATSRegistries.GOLEM_CORE_ITEM.get()), Component.translatable("jei.allthesculk.info.dormant_golem_core"));
        reg.addItemStackInfo(new ItemStack(ATSRegistries.SHADOW_CORE_ITEM.get()), Component.translatable("jei.allthesculk.info.dormant_shadow_core"));
        reg.addItemStackInfo(new ItemStack(ATSRegistries.RADIOACTIVE_CORE_ITEM.get()), Component.translatable("jei.allthesculk.info.dormant_radioactive_core"));
        reg.addItemStackInfo(new ItemStack(ATSRegistries.ECHO_RELIQUARY.get()), Component.translatable("jei.allthesculk.info.echo_reliquary"));
        List<ItemStack> legacy = shownMaterials.stream().filter(m -> !m.canonical().isEmpty()).flatMap(m -> m.sources().stream()).toList();
        if (!legacy.isEmpty()) reg.addItemStackInfo(legacy, Component.translatable("jei.allthesculk.info.legacy_ore"));
        if (Integrations.Entry.SPELLBOOKS.isActive()) {
            info(reg, Upstream.rl("darkermagic", "mage_journal"), "mage_journal");
            info(reg, Upstream.rl("darkermagic", "sculk_rod"), "sculk_rod");
            info(reg, Upstream.rl("darkermagic", "volume_of_the_deep"), "volume_of_the_deep");
        }
        if (Integrations.Entry.DELIGHT.isActive()) {
            info(reg, Upstream.rl("deeperdelight", "sculk_marrow"), "sculk_marrow");
            info(reg, Upstream.rl("deeperdelight", "hush_stew"), "hush_stew");
        }
        if (Integrations.Entry.SOUL_ELYTRA_FUSION.isActive()) {
            info(reg, Upstream.rl("deeperenderelytra", "ignitium_soul_elytra_chestplate"), "ignitium_soul_elytra_chestplate");
            info(reg, Upstream.rl("cataclysm", "mechanical_fusion_anvil"), "mechanical_fusion_anvil");
        }
        if (Integrations.Entry.CREATE_DEEP_DARK.isActive()) {
            info(reg, Upstream.rl("create_deep_dark", "echo_ingot"), "echo_ingot");
            info(reg, Upstream.rl("create_deep_dark", "echo_cake"), "echo_cake");
        }
        if (Integrations.Entry.BEYOND_DEEPEST_DARK.isActive()) {
            info(reg, BeyondDeepestDarkCompat.ANCIENT_PRISM, "beyond_prism");
            info(reg, BeyondDeepestDarkCompat.PURGED_SACRIFICE, "purged_sacrifice");
            info(reg, BeyondDeepestDarkCompat.SACRIFICIAL_TABLE, "sacrificial_table");
        }
    }

    private static void info(IRecipeRegistration reg, ResourceLocation item, String key) {
        ItemStack s = JeiRecipes.stack(item);
        if (!s.isEmpty()) reg.addItemStackInfo(s, Component.translatable("jei.allthesculk.info." + key));
    }

    private static Map<ResourceLocation, MaterialRecords.Record> currentRecords() {
        Map<ResourceLocation, MaterialRecords.Record> synced = MaterialSnapshot.get();
        return synced.isEmpty() ? MaterialRecords.get().records() : synced;
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        reg.addRecipeCatalyst(JeiRecipes.stack(Upstream.DEPTHS_KEY), Categories.PORTAL);
        reg.addRecipeCatalyst(new ItemStack(Items.REINFORCED_DEEPSLATE), Categories.PORTAL);
        for (Boss b : Boss.values()) {
            ItemStack activator = JeiRecipes.stack(b.activator);
            if (!activator.isEmpty()) reg.addRecipeCatalyst(activator, Categories.ENCOUNTER);
        }
        reg.addRecipeCatalyst(new ItemStack(ATSRegistries.GOLEM_CORE_ITEM.get()), Categories.RENEWAL);
        reg.addRecipeCatalyst(new ItemStack(ATSRegistries.SHADOW_CORE_ITEM.get()), Categories.RENEWAL);
        reg.addRecipeCatalyst(new ItemStack(ATSRegistries.RADIOACTIVE_CORE_ITEM.get()), Categories.RENEWAL);
        reg.addRecipeCatalyst(new ItemStack(Items.BLAST_FURNACE), Categories.RENEWAL);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        List<ItemStack> retired = RetiredItems.displayStacks();
        if (!retired.isEmpty()) jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, retired);
        if (!listening) {
            listening = true;
            MaterialSnapshot.listen(records -> {
                IJeiRuntime rt = runtime;
                if (rt == null) return;
                rt.getRecipeManager().hideRecipes(Categories.MATERIAL, shownMaterials);
                shownMaterials = JeiRecipes.materials(records);
                if (material != null) material.measure(shownMaterials);
                rt.getRecipeManager().addRecipes(Categories.MATERIAL, shownMaterials);
            });
        }
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }
}
