package com.otectus.allthesculk.client.compat.jei;

import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Shared layout: a row of slots on top, wrapped explanatory text below; the full text is also the tooltip. */
abstract class TextCategory<T> implements IRecipeCategory<T> {
    static final int WIDTH = 170;
    protected final IGuiHelper gui;
    private final RecipeType<T> type;
    private final Component title;
    private final IDrawable icon;
    private final int height;
    protected final IDrawable slot;
    protected final IDrawable arrow;
    protected static final int TEXT_Y = 24;

    TextCategory(IGuiHelper gui, RecipeType<T> type, String titleKey, ItemStack icon, int height) {
        this.gui = gui;
        this.type = type;
        this.title = Component.translatable(titleKey);
        this.icon = gui.createDrawableItemStack(icon);
        this.height = height;
        this.slot = gui.getSlotDrawable();
        this.arrow = gui.getRecipeArrow();
    }

    abstract List<Component> lines(T recipe);

    @Override
    public RecipeType<T> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public void draw(T recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        int y = TEXT_Y;
        for (FormattedCharSequence line : wrapped(recipe, font)) {
            if (y + font.lineHeight > height) break;
            g.drawString(font, line, 0, y, 0xFF404040, false);
            y += font.lineHeight;
        }
    }

    List<FormattedCharSequence> wrapped(T recipe, Font font) {
        List<FormattedCharSequence> out = new ArrayList<>();
        for (Component c : lines(recipe)) out.addAll(font.split(c, WIDTH));
        return out;
    }

    @Override
    public List<Component> getTooltipStrings(T recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
        return mouseY >= TEXT_Y ? lines(recipe) : List.of();
    }
}
