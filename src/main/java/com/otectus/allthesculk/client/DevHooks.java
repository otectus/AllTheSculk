package com.otectus.allthesculk.client;

import com.otectus.allthesculk.AllTheSculk;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Development and CI only; inert unless {@code -Dallthesculk.devAutoConfirm=true}: confirms vanilla's confirmation
 * screens (e.g. the experimental-settings warning a world with data-pack dimensions shows on open) so a scripted
 * Quick Play run can reach the world. Logs each screen's title.
 */
public final class DevHooks {
    private DevHooks() {}

    static final boolean AUTO_CONFIRM = Boolean.getBoolean("allthesculk.devAutoConfirm");

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !AUTO_CONFIRM) return;
        if (Minecraft.getInstance().screen instanceof ConfirmScreen screen) {
            try {
                var field = ConfirmScreen.class.getDeclaredField("callback");
                field.setAccessible(true);
                AllTheSculk.LOGGER.info("[allthesculk/dev] confirming screen: {}", screen.getTitle().getString());
                ((BooleanConsumer) field.get(screen)).accept(true);
            } catch (ReflectiveOperationException e) {
                AllTheSculk.LOGGER.warn("[allthesculk/dev] could not confirm screen: {}", e.toString());
            }
        }
    }
}
