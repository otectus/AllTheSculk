package com.otectus.allthesculk.registry;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.AllTheSculk;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;

import java.util.Map;
import java.util.function.Supplier;

/** Recipe/advancement condition {@code {"type": "allthesculk:config", "option": "<name>"}} backed by COMMON config. */
public record ConfigCondition(String option) implements ICondition {
    public static final ResourceLocation ID = AllTheSculk.id("config");

    private static final Map<String, Supplier<ForgeConfigSpec.BooleanValue>> OPTIONS = Map.of(
            "echoShardSplit", () -> ATSConfig.ECHO_SHARD_SPLIT,
            "alternativeSoulLamp", () -> ATSConfig.ALTERNATIVE_SOUL_LAMP,
            "mixedMasonry", () -> ATSConfig.MIXED_MASONRY,
            "echoReliquary", () -> ATSConfig.ECHO_RELIQUARY,
            "bonusLoot", () -> ATSConfig.BONUS_LOOT);

    @Override
    public ResourceLocation getID() {
        return ID;
    }

    @Override
    public boolean test(IContext context) {
        Supplier<ForgeConfigSpec.BooleanValue> value = OPTIONS.get(option);
        if (value == null) {
            AllTheSculk.LOGGER.error("[allthesculk] unknown config option '{}' in allthesculk:config condition", option);
            return false;
        }
        return value.get().get();
    }

    public static final class Serializer implements IConditionSerializer<ConfigCondition> {
        public static final Serializer INSTANCE = new Serializer();

        @Override
        public void write(JsonObject json, ConfigCondition value) {
            json.addProperty("option", value.option());
        }

        @Override
        public ConfigCondition read(JsonObject json) {
            String option = GsonHelper.getAsString(json, "option");
            if (!OPTIONS.containsKey(option)) throw new JsonSyntaxException("Unknown allthesculk:config option " + option + "; known: " + OPTIONS.keySet());
            return new ConfigCondition(option);
        }

        @Override
        public ResourceLocation getID() {
            return ID;
        }
    }
}
