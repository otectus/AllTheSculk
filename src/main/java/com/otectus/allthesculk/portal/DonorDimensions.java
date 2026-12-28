package com.otectus.allthesculk.portal;

import com.mojang.brigadier.tree.CommandNode;
import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.AllTheSculk;
import com.otectus.allthesculk.Upstream;
import com.otectus.allthesculk.compat.BeyondDeepestDarkCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * Call from the Depths' and Arda's Sculks' own dimensions. By default ({@code removeDonorDimensions}) they are removed
 * from every world as it loads ({@code WorldDimensionsMixin}): region files stay on disk, nothing else is deleted.
 * A player whose save still points into one of them is moved to their respawn point, or the world spawn, on login.
 * Arda's operator command into its dimension is unregistered. With removal off, the old sealed behaviour applies.
 */
public final class DonorDimensions {
    private DonorDimensions() {}

    public static final Set<ResourceKey<LevelStem>> STEMS = Upstream.DONOR_DIMENSIONS.stream()
            .map(k -> ResourceKey.create(Registries.LEVEL_STEM, k.location())).collect(Collectors.toUnmodifiableSet());
    private static final Set<String> IDS = Upstream.DONOR_DIMENSIONS.stream().map(k -> k.location().toString()).collect(Collectors.toUnmodifiableSet());
    private static final List<ResourceKey<LevelStem>> REMOVED_THIS_SESSION = new CopyOnWriteArrayList<>();

    public static boolean removing() {
        return ATSConfig.donorDimensionsRemoved();
    }

    public static void noteRemoved(List<ResourceKey<LevelStem>> stems) {
        for (ResourceKey<LevelStem> s : stems) {
            if (!REMOVED_THIS_SESSION.contains(s)) REMOVED_THIS_SESSION.add(s);
            AllTheSculk.LOGGER.info("[allthesculk] removed dimension {} (region files are left on disk)", s.location());
        }
    }

    /** True when the server runs without the donor dimensions (removed, or already absent). */
    public static boolean absent(MinecraftServer server) {
        return Upstream.DONOR_DIMENSIONS.stream().allMatch(k -> server.getLevel(k) == null);
    }

    public static boolean inDonor(Player player) {
        return Upstream.DONOR_DIMENSIONS.contains(player.level().dimension())
                || BeyondDeepestDarkCompat.isInLegacyMergedDimension(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        if (!removing()) return;
        // Arda's /teleportssculks (permission 4, integrated servers) only leads into its removed dimension.
        removeRootCommand(event.getDispatcher().getRoot(), "teleportssculks");
    }

    @SuppressWarnings("unchecked")
    private static void removeRootCommand(CommandNode<?> root, String name) {
        if (root.getChild(name) == null) return;
        try {
            for (String field : new String[]{"children", "literals", "arguments"}) {
                Field f = CommandNode.class.getDeclaredField(field);
                f.setAccessible(true);
                ((Map<String, ?>) f.get(root)).remove(name);
            }
            AllTheSculk.LOGGER.info("[allthesculk] unregistered /{} (its dimension is removed)", name);
        } catch (ReflectiveOperationException | RuntimeException e) {
            AllTheSculk.LOGGER.warn("[allthesculk] could not unregister /{}: {}", name, e.toString());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        REMOVED_THIS_SESSION.clear();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (removing()) {
            savedDimension(player).filter(IDS::contains).ifPresent(dim -> {
                Vec3 to = relocate(player);
                player.sendSystemMessage(Component.translatable("message.allthesculk.dimension_removed", dim)
                        .withStyle(ChatFormatting.GOLD));
                AllTheSculk.LOGGER.info("[allthesculk] moved {} out of removed dimension {} to {}", player.getGameProfile().getName(), dim, to);
            });
        }
        if ((!removing() && Upstream.DONOR_DIMENSIONS.contains(player.level().dimension()) && ATSConfig.SEAL_DONOR_PORTALS.get())
                || BeyondDeepestDarkCompat.isInLegacyMergedDimension(player)) {
            player.sendSystemMessage(Component.translatable("message.allthesculk.in_donor_dimension",
                    player.level().dimension().location().toString()).withStyle(ChatFormatting.GOLD));
        }
    }

    /**
     * The dimension the player's save names, read from the file the server just loaded (playerdata, or level.dat's
     * host player in single player). Vanilla silently substitutes the Overworld at the same coordinates.
     */
    public static Optional<String> savedDimension(ServerPlayer player) {
        MinecraftServer server = player.server;
        try {
            Path file = server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(player.getStringUUID() + ".dat");
            CompoundTag tag = null;
            if (Files.isRegularFile(file)) {
                tag = NbtIo.readCompressed(file.toFile());
            }
            if ((tag == null || !tag.contains("Dimension")) && server.isSingleplayerOwner(player.getGameProfile())) {
                Path levelDat = server.getWorldPath(LevelResource.LEVEL_DATA_FILE);
                if (Files.isRegularFile(levelDat)) {
                    CompoundTag data = NbtIo.readCompressed(levelDat.toFile()).getCompound("Data");
                    if (data.contains("Player")) tag = data.getCompound("Player");
                }
            }
            return tag != null && tag.contains("Dimension") ? Optional.of(tag.getString("Dimension")) : Optional.empty();
        } catch (Exception e) {
            AllTheSculk.LOGGER.warn("[allthesculk] could not read saved dimension of {}: {}", player.getGameProfile().getName(), e.toString());
            return Optional.empty();
        }
    }

    /** Respawn point if it is in an existing dimension and still valid, otherwise the world spawn on solid ground. */
    public static Vec3 relocate(ServerPlayer player) {
        ServerLevel respawnLevel = player.server.getLevel(player.getRespawnDimension());
        BlockPos respawn = player.getRespawnPosition();
        if (respawn != null && respawnLevel != null) {
            Optional<Vec3> v = Player.findRespawnPositionAndUseSpawnBlock(respawnLevel, respawn, player.getRespawnAngle(),
                    player.isRespawnForced(), true);
            if (v.isPresent()) {
                player.teleportTo(respawnLevel, v.get().x, v.get().y, v.get().z, player.getYRot(), player.getXRot());
                return v.get();
            }
        }
        ServerLevel overworld = player.server.overworld();
        BlockPos ground = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, overworld.getSharedSpawnPos());
        Vec3 dest = Vec3.atBottomCenterOf(ground);
        player.teleportTo(overworld, dest.x, dest.y, dest.z, player.getYRot(), player.getXRot());
        player.fallDistance = 0;
        return dest;
    }

    /** Escape for the opt-out case (dimensions kept): returns empty when the player is not in a donor dimension. */
    public static Optional<Vec3> escape(ServerPlayer player) {
        return inDonor(player) ? Optional.of(relocate(player)) : Optional.empty();
    }

    static boolean isHome(Level level) {
        return level.dimension().equals(Level.OVERWORLD) || level.dimension().equals(Upstream.OTHERSIDE);
    }
}
