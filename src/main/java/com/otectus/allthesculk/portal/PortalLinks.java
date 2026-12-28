package com.otectus.allthesculk.portal;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistent portal pairing, stored with the Overworld's saved data ({@code data/allthesculk_portal_links.dat}).
 * <ul>
 *   <li>{@code links}: portal to the portal it last led to, recorded in both directions after every crossing.</li>
 *   <li>{@code anchors}: per player, the Overworld portal they last entered through and the Otherside portal they
 *       arrived at. Returning through that arrival portal goes back to the origin even if another city's portal is
 *       nearer or another player re-linked the arrival portal since.</li>
 * </ul>
 * Entries are validated on use (the target must still hold an Otherside portal block) and dropped when stale.
 */
public final class PortalLinks extends SavedData {
    private static final String NAME = "allthesculk_portal_links";

    public record Anchor(PortalKey origin, PortalKey arrival) {}

    private final Map<PortalKey, PortalKey> links = new HashMap<>();
    private final Map<UUID, Anchor> anchors = new HashMap<>();

    public static PortalLinks get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(PortalLinks::load, PortalLinks::new, NAME);
    }

    public Optional<PortalKey> link(PortalKey from) {
        return Optional.ofNullable(links.get(from));
    }

    public Optional<Anchor> anchor(UUID player) {
        return Optional.ofNullable(anchors.get(player));
    }

    public void recordCrossing(PortalKey from, PortalKey to) {
        links.put(from, to);
        links.put(to, from);
        setDirty();
    }

    public void recordAnchor(UUID player, PortalKey origin, PortalKey arrival) {
        anchors.put(player, new Anchor(origin, arrival));
        setDirty();
    }

    public void forget(PortalKey stale) {
        boolean changed = links.remove(stale) != null;
        changed |= links.values().removeIf(stale::equals);
        changed |= anchors.values().removeIf(a -> a.origin().equals(stale) || a.arrival().equals(stale));
        if (changed) setDirty();
    }

    public int linkCount() {
        return links.size();
    }

    public int anchorCount() {
        return anchors.size();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("version", 1);
        ListTag linkList = new ListTag();
        links.forEach((from, to) -> {
            CompoundTag e = new CompoundTag();
            e.put("from", from.save());
            e.put("to", to.save());
            linkList.add(e);
        });
        tag.put("links", linkList);
        ListTag anchorList = new ListTag();
        anchors.forEach((uuid, anchor) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("player", uuid);
            e.put("origin", anchor.origin().save());
            e.put("arrival", anchor.arrival().save());
            anchorList.add(e);
        });
        tag.put("anchors", anchorList);
        return tag;
    }

    public static PortalLinks load(CompoundTag tag) {
        PortalLinks data = new PortalLinks();
        for (Tag t : tag.getList("links", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            Optional<PortalKey> from = PortalKey.tryLoad(e.getCompound("from"));
            Optional<PortalKey> to = PortalKey.tryLoad(e.getCompound("to"));
            if (from.isPresent() && to.isPresent()) data.links.put(from.get(), to.get());
        }
        for (Tag t : tag.getList("anchors", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            if (!e.hasUUID("player")) continue;
            Optional<PortalKey> origin = PortalKey.tryLoad(e.getCompound("origin"));
            Optional<PortalKey> arrival = PortalKey.tryLoad(e.getCompound("arrival"));
            if (origin.isPresent() && arrival.isPresent()) {
                data.anchors.put(e.getUUID("player"), new Anchor(origin.get(), arrival.get()));
            }
        }
        return data;
    }
}
