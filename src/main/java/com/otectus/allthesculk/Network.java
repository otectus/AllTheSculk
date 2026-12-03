package com.otectus.allthesculk;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.otectus.allthesculk.material.MaterialRecords;
import com.otectus.allthesculk.material.MaterialSnapshot;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * One clientbound packet: the validated material records, sent on {@link OnDatapackSyncEvent} (player join and
 * /reload). Forge fires that event before the recipe and tag packets, so the client has the records when JEI rebuilds.
 */
public final class Network {
    private Network() {}

    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(AllTheSculk.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record MaterialSync(Map<ResourceLocation, String> json) {
        static void encode(MaterialSync msg, FriendlyByteBuf buf) {
            buf.writeMap(msg.json, FriendlyByteBuf::writeResourceLocation, (b, s) -> b.writeUtf(s, 262144));
        }

        static MaterialSync decode(FriendlyByteBuf buf) {
            return new MaterialSync(buf.readMap(FriendlyByteBuf::readResourceLocation, b -> b.readUtf(262144)));
        }

        static void handle(MaterialSync msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                Map<ResourceLocation, MaterialRecords.Record> out = new LinkedHashMap<>();
                msg.json.forEach((id, s) -> MaterialRecords.Record.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(s)).result()
                        .ifPresent(r -> out.put(id, r)));
                MaterialSnapshot.accept(out);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public static void register() {
        CHANNEL.registerMessage(0, MaterialSync.class, MaterialSync::encode, MaterialSync::decode, MaterialSync::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    static void onDatapackSync(OnDatapackSyncEvent event) {
        Map<ResourceLocation, String> json = new LinkedHashMap<>();
        MaterialRecords.get().records().forEach((id, r) -> MaterialRecords.Record.CODEC.encodeStart(JsonOps.INSTANCE, r).result()
                .ifPresent(j -> json.put(id, j.toString())));
        MaterialSync msg = new MaterialSync(json);
        if (event.getPlayer() != null) {
            CHANNEL.send(PacketDistributor.PLAYER.with(event::getPlayer), msg);
        } else {
            CHANNEL.send(PacketDistributor.ALL.noArg(), msg);
        }
    }
}
