package com.otectus.allthesculk.client;

import com.otectus.allthesculk.client.music.MusicDirector;
import com.otectus.allthesculk.client.music.MusicProfiles;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

/** Client-only wiring, reached through an {@code FMLEnvironment.dist} check so the server never loads it. */
public final class ClientSetup {
    private ClientSetup() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterClientReloadListenersEvent e) -> e.registerReloadListener(MusicProfiles.INSTANCE));
        MinecraftForge.EVENT_BUS.register(ClientTooltips.class);
        MinecraftForge.EVENT_BUS.register(MusicDirector.class);
        if (DevHooks.AUTO_CONFIRM) MinecraftForge.EVENT_BUS.register(DevHooks.class);
    }
}
