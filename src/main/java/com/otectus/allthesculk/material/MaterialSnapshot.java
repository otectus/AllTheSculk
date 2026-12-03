package com.otectus.allthesculk.material;

import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * The material records as the client last received them (from {@link com.otectus.allthesculk.Network}). Plain data,
 * safe on both sides; the JEI plugin listens for updates.
 */
public final class MaterialSnapshot {
    private MaterialSnapshot() {}

    private static volatile Map<ResourceLocation, MaterialRecords.Record> records = Map.of();
    private static final List<Consumer<Map<ResourceLocation, MaterialRecords.Record>>> LISTENERS = new CopyOnWriteArrayList<>();

    public static Map<ResourceLocation, MaterialRecords.Record> get() {
        return records;
    }

    public static void accept(Map<ResourceLocation, MaterialRecords.Record> received) {
        records = Map.copyOf(received);
        LISTENERS.forEach(l -> l.accept(records));
    }

    public static void listen(Consumer<Map<ResourceLocation, MaterialRecords.Record>> listener) {
        LISTENERS.add(listener);
    }
}
