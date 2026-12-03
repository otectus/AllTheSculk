package com.otectus.allthesculk.client.compat.jei;

import com.otectus.allthesculk.AllTheSculk;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Development only ({@code src/devClient}, never part of the jar): opens JEI pages for
 * {@link com.otectus.allthesculk.client.DevShowcase}. A JEI plugin of its own, so the shipped plugin needs no hook.
 */
@JeiPlugin
public final class JeiShowcase implements IModPlugin {
    private static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return AllTheSculk.id("jei_showcase");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    public static void open(String verb, String[] args) {
        IJeiRuntime rt = runtime;
        if (rt == null) return;
        if (verb.equals("jei_types")) {
            List<RecipeType<?>> types = new ArrayList<>();
            for (int i = 1; i < args.length; i++) {
                ResourceLocation id = new ResourceLocation(args[i]);
                rt.getRecipeManager().getRecipeType(id).ifPresent(types::add);
            }
            if (!types.isEmpty()) rt.getRecipesGui().showTypes(types);
            return;
        }
        ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(args[1])));
        RecipeIngredientRole role = verb.equals("jei_recipes") ? RecipeIngredientRole.OUTPUT : RecipeIngredientRole.INPUT;
        rt.getRecipesGui().show(rt.getJeiHelpers().getFocusFactory().createFocus(role, VanillaTypes.ITEM_STACK, stack));
    }
}
