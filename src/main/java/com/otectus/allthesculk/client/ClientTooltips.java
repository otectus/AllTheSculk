package com.otectus.allthesculk.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Integration hints on upstream items, defined entirely in lang files: an item {@code ns:path} gets the lines
 * {@code tooltip.allthesculk.ns.path}, {@code ...path.1}, {@code ...path.2} when they exist. This explains the key's
 * ingredients, the single destination, legacy igniters, look-alike materials and how to start each local
 * encounter, without a guide mod and without overriding any upstream name.
 */
public final class ClientTooltips {
    private ClientTooltips() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(event.getItemStack().getItem());
        if (id == null) return;
        String base = "tooltip.allthesculk." + id.getNamespace() + "." + id.getPath();
        for (String key : new String[]{base, base + ".1", base + ".2"}) {
            if (I18n.exists(key)) event.getToolTip().add(Component.translatable(key).withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
