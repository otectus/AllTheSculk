package com.otectus.allthesculk.client;

import com.otectus.allthesculk.AllTheSculk;
import net.minecraft.advancements.Advancement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Development only ({@code src/devClient}: loaded by {@code runClient}, never part of the jar), inert unless
 * {@code -Dallthesculk.showcase=<script file>} ({@code -Pshowcase=...}): plays a shot list in a single-player
 * world and saves the game's own framebuffer ({@link Screenshot#grab}) to {@code screenshots/}. Never captures the
 * desktop. Script lines (blank lines and {@code #} comments ignored):
 * <pre>
 * wait N                                  wait N client ticks
 * cmd COMMAND                             run a command on the integrated server as the player (permission 4)
 * hud on|off
 * vista_biome BIOME_ID                    frame an open view inside the nearest Otherside area of that biome
 * vista_box X1 Y1 Z1 X2 Y2 Z2 [AX AY AZ]  frame a view inside a box (e.g. a structure), facing AX AY AZ if given
 * advancements ADVANCEMENT_ID             open the advancements screen on that tab
 * jei_types NS:CATEGORY ...               open JEI on recipe categories
 * jei_recipes ITEM_ID / jei_uses ITEM_ID  open JEI on an item
 * face ENTITY_TYPE MIN MAX                 frame the nearest entity of that type from MIN-MAX blocks away
 * toasts_clear                            drop queued advancement/recipe toasts
 * mouse_park                              move the cursor to the top-left corner (no hover tooltips)
 * guiscale N                              set the GUI scale
 * close                                   close any screen
 * shot NAME                               save screenshots/NAME.png
 * quit
 * </pre>
 */
@Mod.EventBusSubscriber(modid = AllTheSculk.MOD_ID, value = Dist.CLIENT)
public final class DevShowcase {
    private DevShowcase() {}

    static final String SCRIPT = System.getProperty("allthesculk.showcase");
    private static List<String> lines;
    private static int index;
    private static int waiting;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || SCRIPT == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null || mc.screen != null && lines == null) return;
        if (lines == null) {
            try {
                lines = new ArrayList<>(Files.readAllLines(Path.of(SCRIPT)));
            } catch (Exception e) {
                AllTheSculk.LOGGER.error("[allthesculk/showcase] cannot read {}: {}", SCRIPT, e.toString());
                lines = List.of();
            }
            waiting = 100;
        }
        if (waiting > 0) {
            waiting--;
            return;
        }
        while (index < lines.size()) {
            String line = lines.get(index++).trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            try {
                if (run(mc, line)) return;
            } catch (Exception e) {
                AllTheSculk.LOGGER.error("[allthesculk/showcase] '{}' failed: {}", line, e.toString());
            }
        }
    }

    /** Returns true when the script should yield until a later tick. */
    private static boolean run(Minecraft mc, String line) {
        AllTheSculk.LOGGER.info("[allthesculk/showcase] {}", line);
        String[] a = line.split("\\s+");
        MinecraftServer server = mc.getSingleplayerServer();
        switch (a[0]) {
            case "wait" -> {
                waiting = Integer.parseInt(a[1]);
                return true;
            }
            case "cmd" -> {
                String cmd = line.substring(4).trim();
                server.submit(() -> {
                    ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
                    server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), cmd);
                }).join();
            }
            case "hud" -> mc.options.hideGui = a[1].equals("off");
            case "vista_biome" -> {
                ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, new ResourceLocation(a[1]));
                server.submit(() -> vistaBiome(server, mc, key)).join();
            }
            case "vista_box" -> {
                int[] v = new int[a.length - 1];
                for (int i = 1; i < a.length; i++) v[i - 1] = Integer.parseInt(a[i]);
                Vec3 aim = v.length >= 9 ? new Vec3(v[6] + 0.5, v[7] + 0.5, v[8] + 0.5) : null;
                server.submit(() -> vistaBox(server, mc, v[0], v[1], v[2], v[3], v[4], v[5], aim)).join();
            }
            case "advancements" -> {
                var adv = mc.player.connection.getAdvancements();
                AdvancementsScreen screen = new AdvancementsScreen(adv);
                mc.setScreen(screen);
                Advancement tab = adv.getAdvancements().get(new ResourceLocation(a[1]));
                if (tab != null) adv.setSelectedTab(tab, true);
            }
            case "jei_types", "jei_recipes", "jei_uses" -> {
                if (ModList.get().isLoaded("jei")) com.otectus.allthesculk.client.compat.jei.JeiShowcase.open(a[0], a);
            }
            case "face" -> {
                ResourceLocation type = new ResourceLocation(a[1]);
                double min = Double.parseDouble(a[2]), max = Double.parseDouble(a[3]);
                server.submit(() -> face(server, mc, type, min, max)).join();
            }
            case "toasts_clear" -> mc.getToasts().clear();
            case "chat_clear" -> mc.gui.getChat().clearMessages(false);
            case "mouse_park" -> {
                try {
                    for (String f : new String[]{"xpos", "ypos"}) {
                        var field = net.minecraft.client.MouseHandler.class.getDeclaredField(f);
                        field.setAccessible(true);
                        field.setDouble(mc.mouseHandler, 1.0);
                    }
                } catch (ReflectiveOperationException e) {
                    AllTheSculk.LOGGER.warn("[allthesculk/showcase] mouse_park: {}", e.toString());
                }
            }
            case "guiscale" -> {
                mc.options.guiScale().set(Integer.parseInt(a[1]));
                mc.resizeDisplay();
            }
            case "close" -> mc.setScreen(null);
            case "shot" -> {
                Screenshot.grab(new File(mc.gameDirectory, "."), a[1] + ".png", mc.getMainRenderTarget(),
                        c -> AllTheSculk.LOGGER.info("[allthesculk/showcase] {}", c.getString()));
            }
            case "quit" -> mc.stop();
            default -> AllTheSculk.LOGGER.warn("[allthesculk/showcase] unknown step {}", a[0]);
        }
        return false;
    }

    // ---- Framing ---------------------------------------------------------------------------------------------

    private record View(Vec3 eye, float yaw, float pitch, double score) {}

    private static void vistaBiome(MinecraftServer server, Minecraft mc, ResourceKey<Biome> key) {
        ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation("deeperdarker", "otherside")));
        var found = level.findClosestBiome3d(h -> h.is(key), sp.blockPosition(), 6400, 32, 64);
        if (found == null) {
            AllTheSculk.LOGGER.warn("[allthesculk/showcase] biome {} not found", key.location());
            return;
        }
        BlockPos c = found.getFirst();
        Predicate<BlockPos> inBiome = p -> level.getBiome(p).is(key);
        View v = search(level, c.getX() - 96, 8, c.getZ() - 96, c.getX() + 96, 110, c.getZ() + 96, null, inBiome);
        place(sp, level, v, key.location().toString());
    }

    private static void vistaBox(MinecraftServer server, Minecraft mc, int x1, int y1, int z1, int x2, int y2, int z2, Vec3 aim) {
        ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
        ServerLevel level = (ServerLevel) sp.level();
        Vec3 target = aim != null ? aim : new Vec3((x1 + x2) / 2.0, (y1 + y2) / 2.0, (z1 + z2) / 2.0);
        View v = search(level, x1, y1, z1, x2, y2, z2, target, p -> true);
        place(sp, level, v, "box");
    }

    private static void face(MinecraftServer server, Minecraft mc, ResourceLocation type, double min, double max) {
        ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
        ServerLevel level = (ServerLevel) sp.level();
        var targets = level.getEntities((net.minecraft.world.entity.Entity) null, sp.getBoundingBox().inflate(96),
                e -> type.equals(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType())));
        if (targets.isEmpty()) {
            AllTheSculk.LOGGER.warn("[allthesculk/showcase] no {} within 96 blocks of {}", type, sp.blockPosition().toShortString());
            return;
        }
        var e = targets.get(0);
        Vec3 aim = e.position().add(0, e.getBbHeight() * 0.55, 0);
        View best = null;
        for (double d = min; d <= max; d += 1.5) {
            for (int ang = 0; ang < 360; ang += 15) {
                for (double h = 1; h <= 7; h += 1.5) {
                    Vec3 eye = new Vec3(aim.x - Math.sin(Math.toRadians(ang)) * d, e.getY() + h, aim.z + Math.cos(Math.toRadians(ang)) * d);
                    if (!open(level, BlockPos.containing(eye)) || !open(level, BlockPos.containing(eye).below())) continue;
                    Vec3 n = aim.subtract(eye);
                    double dist = n.length();
                    n = n.normalize();
                    if (clear(level, eye, n, dist) < dist - 1.5) continue;
                    float yaw = (float) (Mth.atan2(-n.x, n.z) * Mth.RAD_TO_DEG);
                    float pitch = (float) (-Mth.atan2(n.y, Math.sqrt(n.x * n.x + n.z * n.z)) * Mth.RAD_TO_DEG);
                    double behind = clear(level, eye, n, 48);
                    double score = -Math.abs(dist - (min + max) / 2) * 2 - Math.abs(pitch - 12) * 0.3 + Math.min(behind, 40) * 0.3;
                    if (best == null || score > best.score) best = new View(eye, yaw, pitch, score);
                }
            }
        }
        AllTheSculk.LOGGER.info("[allthesculk/showcase] {} found at {} (alive={}, invisible={})", type, e.blockPosition().toShortString(), e.isAlive(), e.isInvisible());
        place(sp, level, best, type.toString());
    }

    private static void place(ServerPlayer sp, ServerLevel level, View v, String what) {
        if (v == null) {
            AllTheSculk.LOGGER.warn("[allthesculk/showcase] no open view for {}", what);
            return;
        }
        sp.teleportTo(level, v.eye.x, v.eye.y - sp.getEyeHeight(), v.eye.z, v.yaw, v.pitch);
        AllTheSculk.LOGGER.info("[allthesculk/showcase] view for {} at {} yaw {} pitch {} score {}", what,
                BlockPos.containing(v.eye).toShortString(), Math.round(v.yaw), Math.round(v.pitch), Math.round(v.score));
    }

    private static boolean open(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isAir() || !s.blocksMotion() && s.getFluidState().isEmpty();
    }

    /** Distance (blocks, max {@code max}) a ray travels from {@code from} along {@code dir} before hitting a solid block. */
    private static double clear(Level level, Vec3 from, Vec3 dir, double max) {
        for (double d = 1; d <= max; d += 1) {
            if (!open(level, BlockPos.containing(from.add(dir.scale(d))))) return d;
        }
        return max;
    }

    private static Vec3 dir(float yaw, float pitch) {
        float y = yaw * Mth.DEG_TO_RAD, p = pitch * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(y) * Mth.cos(p), -Mth.sin(p), Mth.cos(y) * Mth.cos(p));
    }

    /**
     * Samples camera positions every 5 blocks; keeps air pockets with at least 5 blocks of headroom. Without a target the
     * score favours headroom and the longest open sight line (camera looks that way, slightly down); with a target it
     * favours an unobstructed line to the target at a moderate distance.
     */
    private static View search(ServerLevel level, int x1, int y1, int z1, int x2, int y2, int z2, Vec3 target, Predicate<BlockPos> ok) {
        View best = null;
        int step = Math.max(5, Math.max(Math.abs(x2 - x1), Math.abs(z2 - z1)) / 32);
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x += step) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z += step) {
                level.getChunk(x >> 4, z >> 4);
                int y = Math.min(Math.max(y1, y2), level.getMaxBuildHeight() - 3);
                while (y > Math.max(Math.min(y1, y2), level.getMinBuildHeight() + 2)) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!open(level, p) || open(level, p.below())) {
                        y--;
                        continue;
                    }
                    int head = 0;
                    while (head < 60 && open(level, p.above(head))) head++;
                    if (head >= 5 && ok.test(p)) {
                        Vec3 eye = new Vec3(x + 0.5, y + Math.min(4.0, head / 2.5), z + 0.5);
                        View v = target == null ? scoreFree(level, eye, head) : scoreAim(level, eye, head, target);
                        if (v != null && (best == null || v.score > best.score)) best = v;
                    }
                    y -= Math.max(1, head);
                }
            }
        }
        return best;
    }

    private static View scoreFree(ServerLevel level, Vec3 eye, int head) {
        View best = null;
        for (int i = 0; i < 16; i++) {
            float yaw = i * 22.5F;
            double straight = clear(level, eye, dir(yaw, 0), 64);
            double down = clear(level, eye, dir(yaw, 12), 64);
            double left = clear(level, eye, dir(yaw - 25, 4), 64), right = clear(level, eye, dir(yaw + 25, 4), 64);
            // Nothing may block the frame within 7 blocks (trees and walls right at the lens).
            double near = 64;
            for (int dy = -30; dy <= 30; dy += 15) for (int dp = -8; dp <= 24; dp += 8) near = Math.min(near, clear(level, eye, dir(yaw + dy, dp), 8));
            if (near < 7) continue;
            double score = Math.min(straight, 56) + Math.min(down, 48) * 0.6 + Math.min(left, right) * 0.7 + Math.min(head, 24) * 1.5;
            if (best == null || score > best.score) best = new View(eye, yaw, 12, score);
        }
        return best;
    }

    private static View scoreAim(ServerLevel level, Vec3 eye, int head, Vec3 target) {
        Vec3 d = target.subtract(eye);
        double dist = d.length();
        if (dist < 10 || dist > 70) return null;
        Vec3 n = d.normalize();
        double clearTo = clear(level, eye, n, dist);
        if (clearTo < dist * 0.9) return null;
        float yaw = (float) (Mth.atan2(-n.x, n.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (-Mth.atan2(n.y, Math.sqrt(n.x * n.x + n.z * n.z)) * Mth.RAD_TO_DEG);
        double score = 100 - Math.abs(dist - 32) + Math.min(head, 20) - Math.abs(pitch) * 0.5;
        return new View(eye, yaw, pitch, score);
    }
}
