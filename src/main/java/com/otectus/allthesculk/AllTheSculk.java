package com.otectus.allthesculk;

import com.mojang.logging.LogUtils;
import com.otectus.allthesculk.boss.AltarGuard;
import com.otectus.allthesculk.boss.ArenaRegrowth;
import com.otectus.allthesculk.boss.KeyAttunement;
import com.otectus.allthesculk.boss.StalkerLure;
import com.otectus.allthesculk.compat.BeyondDeepestDarkCompat;
import com.otectus.allthesculk.compat.ConditionalPacks;
import com.otectus.allthesculk.compat.DeepDarkTraderCompat;
import com.otectus.allthesculk.compat.SpellbooksCompat;
import com.otectus.allthesculk.compat.WardenCompat;
import com.otectus.allthesculk.compat.WorldProfileData;
import com.otectus.allthesculk.content.RetiredItems;
import com.otectus.allthesculk.command.ATSCommand;
import com.otectus.allthesculk.diag.Status;
import com.otectus.allthesculk.material.MaterialRecords;
import com.otectus.allthesculk.portal.DonorDimensions;
import com.otectus.allthesculk.portal.KeyIgnition;
import com.otectus.allthesculk.portal.PortalTravel;
import com.otectus.allthesculk.registry.ATSRegistries;
import com.otectus.allthesculk.registry.ConfigCondition;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import org.slf4j.Logger;

@Mod(AllTheSculk.MOD_ID)
public final class AllTheSculk {
    public static final String MOD_ID = "allthesculk";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    public AllTheSculk() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ATSConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ATSConfig.SERVER_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ATSConfig.CLIENT_SPEC);

        ATSRegistries.register(modBus);
        modBus.addListener((RegisterEvent e) -> {
            if (e.getRegistryKey().equals(ForgeRegistries.Keys.RECIPE_SERIALIZERS)) {
                CraftingHelper.register(ConfigCondition.Serializer.INSTANCE);
            }
        });
        modBus.addListener(RetiredItems::onBuildTabs);
        modBus.addListener(ConditionalPacks::onAddPackFinders);
        Network.register();

        IEventBus forge = MinecraftForge.EVENT_BUS;
        forge.register(KeyIgnition.class);
        forge.register(PortalTravel.class);
        forge.register(DonorDimensions.class);
        forge.register(RetiredItems.class);
        forge.register(KeyAttunement.class);
        forge.register(ArenaRegrowth.class);
        forge.register(AltarGuard.class);
        forge.register(StalkerLure.class);
        forge.register(SpellbooksCompat.class);
        forge.register(DeepDarkTraderCompat.class);
        forge.register(WardenCompat.class);
        forge.register(BeyondDeepestDarkCompat.class);
        forge.addListener(Network::onDatapackSync);
        forge.addListener((RegisterCommandsEvent e) -> ATSCommand.register(e.getDispatcher()));
        forge.addListener((AddReloadListenerEvent e) -> e.addListener(MaterialRecords.get()));
        forge.addListener(AllTheSculk::onServerStarted);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            com.otectus.allthesculk.client.ClientSetup.init(modBus);
        }
        DevAutoStop.install();
    }

    private static void onServerStarted(ServerStartedEvent event) {
        String profileWarning = WorldProfileData.get(event.getServer()).reconcileAndCheckMismatch();
        if (profileWarning != null) {
            LOGGER.warn("[allthesculk] world profile warning: {}", profileWarning);
        }
        if (!ATSConfig.LOG_DIAGNOSTICS.get()) return;
        Status.Report report = Status.build(event.getServer());
        report.lines().forEach(l -> LOGGER.info("[allthesculk] {}", l));
        if (report.problems().isEmpty()) {
            LOGGER.info("[allthesculk] status: no problems found");
        } else {
            report.problems().forEach(p -> LOGGER.warn("[allthesculk] problem: {}", p));
        }
    }

    /**
     * Dev/CI only, inert unless the system properties are set:
     * {@code -Dallthesculk.devCommands="cmd1;cmd2"} runs console commands once the server has started, and
     * {@code -Dallthesculk.autostopTicks=N} then stops the server cleanly N ticks later (worlds are saved).
     */
    static void run(net.minecraft.server.MinecraftServer server, String cmd) {
        LOGGER.info("[allthesculk] dev command: {}", cmd);
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), cmd);
    }

    static final class DevAutoStop {
        private static int remaining = -1;

        static void install() {
            String commands = System.getProperty("allthesculk.devCommands");
            if (commands != null) {
                // "cmd" runs when the server has started; "@N:cmd" runs N ticks later (e.g. once a client has joined).
                java.util.List<String> immediate = new java.util.ArrayList<>();
                java.util.TreeMap<Integer, java.util.List<String>> later = new java.util.TreeMap<>();
                for (String raw : commands.split(";")) {
                    String cmd = raw.trim();
                    if (cmd.isEmpty()) continue;
                    if (cmd.startsWith("@") && cmd.indexOf(':') > 1) {
                        later.computeIfAbsent(Integer.parseInt(cmd.substring(1, cmd.indexOf(':'))), k -> new java.util.ArrayList<>())
                                .add(cmd.substring(cmd.indexOf(':') + 1));
                    } else {
                        immediate.add(cmd);
                    }
                }
                int[] tick = {0};
                MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent e) -> immediate.forEach(c -> run(e.getServer(), c)));
                MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
                    if (e.phase != TickEvent.Phase.END || later.isEmpty()) return;
                    java.util.List<String> due = later.remove(++tick[0]);
                    if (due != null) due.forEach(c -> run(e.getServer(), c));
                });
            }
            String value = System.getProperty("allthesculk.autostopTicks");
            if (value == null) return;
            int ticks = Integer.parseInt(value);
            MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent e) -> remaining = ticks);
            MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent e) -> {
                if (e.phase != TickEvent.Phase.END || remaining < 0) return;
                if (remaining-- == 0) {
                    LOGGER.info("[allthesculk] autostop reached; halting server");
                    e.getServer().halt(false);
                }
            });
        }
    }
}
