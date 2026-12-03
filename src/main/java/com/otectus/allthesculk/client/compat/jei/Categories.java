package com.otectus.allthesculk.client.compat.jei;

import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.registry.ATSRegistries;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

final class Categories {
    private Categories() {}

    static final RecipeType<JeiRecipes.Portal> PORTAL = RecipeType.create("allthesculk", "otherside_portal", JeiRecipes.Portal.class);
    static final RecipeType<JeiRecipes.Encounter> ENCOUNTER = RecipeType.create("allthesculk", "boss_encounter", JeiRecipes.Encounter.class);
    static final RecipeType<JeiRecipes.Renewal> RENEWAL = RecipeType.create("allthesculk", "boss_renewal", JeiRecipes.Renewal.class);
    static final RecipeType<JeiRecipes.Material> MATERIAL = RecipeType.create("allthesculk", "material_equalization", JeiRecipes.Material.class);

    static final class Portal extends TextCategory<JeiRecipes.Portal> {
        Portal(IGuiHelper gui) {
            super(gui, PORTAL, "jei.allthesculk.portal", JeiRecipes.stack(Upstream.DEPTHS_KEY), 50);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, JeiRecipes.Portal r, IFocusGroup focuses) {
            b.addSlot(RecipeIngredientRole.CATALYST, 1, 1).setBackground(slot, -1, -1).addItemStack(r.key());
            b.addSlot(RecipeIngredientRole.INPUT, 21, 1).setBackground(slot, -1, -1).addItemStack(r.frame());
        }

        @Override
        List<Component> lines(JeiRecipes.Portal r) {
            return List.of(Component.translatable("jei.allthesculk.portal.frame"), Component.translatable("jei.allthesculk.portal.use"));
        }
    }

    static final class Encounter extends TextCategory<JeiRecipes.Encounter> {
        Encounter(IGuiHelper gui) {
            super(gui, ENCOUNTER, "jei.allthesculk.summon", new ItemStack(Items.SCULK_SHRIEKER), 64);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, JeiRecipes.Encounter r, IFocusGroup focuses) {
            if (!r.trigger().isEmpty()) b.addSlot(RecipeIngredientRole.INPUT, 1, 1).setBackground(slot, -1, -1).addItemStack(r.trigger());
            b.addSlot(RecipeIngredientRole.CATALYST, 21, 1).setBackground(slot, -1, -1).addItemStack(r.activator());
            b.addSlot(RecipeIngredientRole.RENDER_ONLY, 68, 1).setBackground(slot, -1, -1).addItemStack(r.bossIcon());
            int x = 94;
            for (ItemStack reward : r.rewards()) {
                b.addSlot(RecipeIngredientRole.OUTPUT, x, 1).setBackground(slot, -1, -1).addItemStack(reward);
                x += 19;
            }
        }

        @Override
        public void draw(JeiRecipes.Encounter r, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            arrow.draw(g, 42, 1);
            super.draw(r, slots, g, mx, my);
        }

        @Override
        List<Component> lines(JeiRecipes.Encounter r) {
            return List.of(Component.translatable("boss.allthesculk." + r.boss().key).withStyle(ChatFormatting.DARK_RED),
                    Component.translatable("jei.allthesculk.summon.where", JeiRecipes.place(r.boss())), r.how());
        }
    }

    static final class Renewal extends TextCategory<JeiRecipes.Renewal> {
        Renewal(IGuiHelper gui) {
            super(gui, RENEWAL, "jei.allthesculk.renewal", new ItemStack(ATSRegistries.ECHOING_LURE.get()), 64);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, JeiRecipes.Renewal r, IFocusGroup focuses) {
            int x = 1;
            for (List<ItemStack> in : r.inputs()) {
                b.addSlot(RecipeIngredientRole.INPUT, x, 1).setBackground(slot, -1, -1).addItemStacks(in);
                x += 19;
            }
            b.addSlot(RecipeIngredientRole.CATALYST, 46, 1).setBackground(slot, -1, -1).addItemStack(r.station());
            b.addSlot(RecipeIngredientRole.OUTPUT, 96, 1).setBackground(slot, -1, -1).addItemStack(r.output());
        }

        @Override
        public void draw(JeiRecipes.Renewal r, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            arrow.draw(g, 68, 1);
            super.draw(r, slots, g, mx, my);
        }

        @Override
        List<Component> lines(JeiRecipes.Renewal r) {
            return List.of(Component.translatable("boss.allthesculk." + r.boss().key).withStyle(ChatFormatting.DARK_AQUA), r.how(),
                    Component.translatable("jei.allthesculk.summon.where", JeiRecipes.place(r.boss())));
        }
    }

    static final class Material extends TextCategory<JeiRecipes.Material> {
        Material(IGuiHelper gui) {
            super(gui, MATERIAL, "jei.allthesculk.materials", JeiRecipes.stack(Upstream.rl(Upstream.DD, "sculk_stone_diamond_ore")), 110);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, JeiRecipes.Material r, IFocusGroup focuses) {
            int x = 1;
            for (ItemStack s : r.sources().subList(0, Math.min(5, r.sources().size()))) {
                b.addSlot(RecipeIngredientRole.INPUT, x, 1).setBackground(slot, -1, -1).addItemStack(s);
                x += 19;
            }
            if (!r.canonical().isEmpty()) b.addSlot(RecipeIngredientRole.OUTPUT, 152, 1).setBackground(slot, -1, -1).addItemStack(r.canonical());
            if (!r.exceptions().isEmpty()) b.addInvisibleIngredients(RecipeIngredientRole.CATALYST).addItemStacks(r.exceptions());
        }

        @Override
        public void draw(JeiRecipes.Material r, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            if (!r.canonical().isEmpty()) arrow.draw(g, 124, 1);
            super.draw(r, slots, g, mx, my);
        }

        @Override
        List<Component> lines(JeiRecipes.Material r) {
            List<Component> out = new ArrayList<>();
            out.add(Component.literal(r.record().family()).withStyle(ChatFormatting.DARK_GREEN));
            out.add(r.canonical().isEmpty() ? Component.translatable("jei.allthesculk.materials.distinct")
                    : Component.translatable("jei.allthesculk.materials.canonical").append(" ").append(r.canonical().getHoverName()));
            if (!r.exceptions().isEmpty()) {
                Component names = Component.literal(String.join(", ", r.exceptions().stream().map(s -> s.getHoverName().getString()).toList()));
                out.add(Component.translatable("jei.allthesculk.materials.exceptions").append(": ").append(names));
            }
            out.add(Component.literal(r.record().treatment()).withStyle(ChatFormatting.GRAY));
            return out;
        }
    }
}
