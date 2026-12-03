package com.otectus.allthesculk.boss;

import com.otectus.allthesculk.ATSConfig;
import com.otectus.allthesculk.Feedback;
import com.otectus.allthesculk.registry.ATSRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Progress of one dormant core. Three distinct renewals:
 * <ul>
 *   <li><b>Golem</b>: wake it with sculk catalysts, then let it drink experience, like a catalyst: mob deaths within
 *       {@code golemAbsorbRadius} blocks, or a player sneak-using it empty-handed (50 points per use).</li>
 *   <li><b>Shadow</b>: offer trophies of the Otherside's hunted creatures (several kinds), then keep a vigil: the core
 *       must stay dark (block light at most {@code hunterMaxLight}) for a full day.</li>
 *   <li><b>Radioactive</b>: feed it radioactive mushrooms and surround it with radioactive blocks; it charges over
 *       time, faster with more of them (up to three times).</li>
 * </ul>
 */
public class DormantCoreBlockEntity extends BlockEntity {
    public static final TagKey<Item> TROPHIES = TagKey.create(Registries.ITEM, com.otectus.allthesculk.AllTheSculk.id("hunter_trophies"));
    public static final TagKey<Item> FUEL = TagKey.create(Registries.ITEM, com.otectus.allthesculk.AllTheSculk.id("radioactive_fuel"));
    public static final TagKey<Block> IRRADIATING = TagKey.create(Registries.BLOCK, com.otectus.allthesculk.AllTheSculk.id("irradiating"));
    private static final int XP_PER_USE = 50;
    /** Loaded golem cores per dimension, so mob deaths find them without scanning. */
    static final Map<ResourceKey<Level>, Set<BlockPos>> GOLEM_CORES = new ConcurrentHashMap<>();

    private int catalysts;
    private int experience;
    private final Map<String, Integer> offerings = new TreeMap<>();
    private int vigilSeconds;
    private int fuel;
    private double irradiationSeconds;
    private int lastIrradiating;

    public DormantCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ATSRegistries.DORMANT_CORE_BE.get(), pos, state);
    }

    public CoreKind kind() {
        return getBlockState().getBlock() instanceof DormantCoreBlock b ? b.kind() : CoreKind.GOLEM;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide && kind() == CoreKind.GOLEM) {
            GOLEM_CORES.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(worldPosition.immutable());
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        unindex();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        unindex();
    }

    private void unindex() {
        if (level != null && !level.isClientSide) {
            Set<BlockPos> set = GOLEM_CORES.get(level.dimension());
            if (set != null) set.remove(worldPosition);
        }
    }

    // ---- Golem -----------------------------------------------------------------------------------------------

    public boolean awake() {
        return catalysts >= ATSConfig.GOLEM_CATALYSTS.get();
    }

    /** Absorbs up to {@code xp} points; returns how many were taken. */
    public int absorb(int xp) {
        if (kind() != CoreKind.GOLEM || !awake()) return 0;
        int take = Math.min(xp, ATSConfig.GOLEM_EXPERIENCE.get() - experience);
        if (take <= 0) return 0;
        experience += take;
        setChanged();
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SCULK_CHARGE_POP, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.02);
        }
        if (experience >= ATSConfig.GOLEM_EXPERIENCE.get()) complete();
        return take;
    }

    // ---- Interaction -----------------------------------------------------------------------------------------

    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        boolean creative = player.getAbilities().instabuild;
        switch (kind()) {
            case GOLEM -> {
                if (!awake() && held.is(Items.SCULK_CATALYST)) {
                    if (!creative) held.shrink(1);
                    catalysts++;
                    feed(SoundEvents.SCULK_CATALYST_BLOOM);
                } else if (awake() && held.isEmpty() && player.isShiftKeyDown()) {
                    int give = Math.min(XP_PER_USE, totalExperience(player));
                    if (creative) give = XP_PER_USE;
                    if (give > 0) {
                        int taken = absorb(give);
                        if (!creative) player.giveExperiencePoints(-taken);
                    }
                }
            }
            case SHADOW -> {
                if (held.is(TROPHIES) && !offered()) {
                    String id = String.valueOf(ForgeRegistries.ITEMS.getKey(held.getItem()));
                    int take = Math.min(held.getCount(), trophyRoom(id));
                    if (take <= 0) {
                        Feedback.actionBar(sp, "message.allthesculk.core.shadow_other_kind",
                                ATSConfig.HUNTER_DISTINCT_TROPHIES.get() - offerings.size());
                        return InteractionResult.CONSUME;
                    }
                    offerings.merge(id, take, Integer::sum);
                    if (!creative) held.shrink(take);
                    feed(SoundEvents.SOUL_ESCAPE);
                }
            }
            case RADIOACTIVE -> {
                if (held.is(FUEL) && fuel < ATSConfig.RADIOACTIVE_FUEL.get()) {
                    int take = Math.min(held.getCount(), ATSConfig.RADIOACTIVE_FUEL.get() - fuel);
                    fuel += take;
                    if (!creative) held.shrink(take);
                    feed(SoundEvents.SCULK_BLOCK_SPREAD);
                }
            }
        }
        status(sp);
        return InteractionResult.CONSUME;
    }

    private static int totalExperience(Player p) {
        int total = 0;
        for (int lvl = 0; lvl < p.experienceLevel; lvl++) {
            total += lvl >= 30 ? 112 + (lvl - 30) * 9 : lvl >= 15 ? 37 + (lvl - 15) * 5 : 7 + lvl * 2;
        }
        return total + Math.round(p.experienceProgress * p.getXpNeededForNextLevel());
    }

    private void feed(net.minecraft.sounds.SoundEvent sound) {
        setChanged();
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    public void status(ServerPlayer player) {
        switch (kind()) {
            case GOLEM -> {
                if (!awake()) Feedback.actionBar(player, "message.allthesculk.core.golem_catalysts", catalysts, ATSConfig.GOLEM_CATALYSTS.get());
                else Feedback.actionBar(player, "message.allthesculk.core.golem_xp", experience, ATSConfig.GOLEM_EXPERIENCE.get());
            }
            case SHADOW -> {
                if (!offered()) Feedback.actionBar(player, "message.allthesculk.core.shadow_offerings", trophies(), ATSConfig.HUNTER_TROPHIES.get(),
                        offerings.size(), ATSConfig.HUNTER_DISTINCT_TROPHIES.get());
                else Feedback.actionBar(player, "message.allthesculk.core.shadow_vigil", vigilSeconds / 60, ATSConfig.HUNTER_VIGIL_SECONDS.get() / 60,
                        ATSConfig.HUNTER_MAX_LIGHT.get());
            }
            case RADIOACTIVE -> {
                if (fuel < ATSConfig.RADIOACTIVE_FUEL.get()) Feedback.actionBar(player, "message.allthesculk.core.radioactive_fuel", fuel, ATSConfig.RADIOACTIVE_FUEL.get());
                else Feedback.actionBar(player, "message.allthesculk.core.radioactive_charge", (int) irradiationSeconds / 60,
                        ATSConfig.RADIOACTIVE_SECONDS.get() / 60, lastIrradiating, ATSConfig.RADIOACTIVE_MIN_BLOCKS.get());
            }
        }
    }

    // ---- Shadow / Radioactive ticking --------------------------------------------------------------------------

    private int trophies() {
        return offerings.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * How many trophies of one kind the core accepts now. Every kind still missing keeps one place in the total, so
     * no order of offerings can fill the total without the required variety (a full stack of one kind used to take
     * every place and leave the core unable to finish). A core saved in that state accepts new kinds again.
     */
    int trophyRoom(String id) {
        int needTotal = Math.max(0, ATSConfig.HUNTER_TROPHIES.get() - trophies());
        int needKinds = Math.max(0, ATSConfig.HUNTER_DISTINCT_TROPHIES.get() - offerings.size());
        if (needKinds > 0 && !offerings.containsKey(id)) return Math.max(1, needTotal - (needKinds - 1));
        return Math.max(0, needTotal - needKinds);
    }

    private boolean offered() {
        return trophies() >= ATSConfig.HUNTER_TROPHIES.get() && offerings.size() >= ATSConfig.HUNTER_DISTINCT_TROPHIES.get();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DormantCoreBlockEntity core) {
        long t = level.getGameTime() + (pos.asLong() & 15);
        switch (core.kind()) {
            case SHADOW -> {
                if (t % 20 != 0 || !core.offered()) return;
                int light = Math.max(level.getBrightness(LightLayer.BLOCK, pos.above()), level.getBrightness(LightLayer.BLOCK, pos));
                if (light <= ATSConfig.HUNTER_MAX_LIGHT.get()) {
                    core.vigilSeconds++;
                    core.setChanged();
                    if (core.vigilSeconds >= ATSConfig.HUNTER_VIGIL_SECONDS.get()) core.complete();
                }
            }
            case RADIOACTIVE -> {
                if (t % 100 != 0 || core.fuel < ATSConfig.RADIOACTIVE_FUEL.get()) return;
                int count = 0;
                for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -4, -4), pos.offset(4, 4, 4))) {
                    if (level.getBlockState(p).is(IRRADIATING)) count++;
                }
                core.lastIrradiating = count;
                int min = ATSConfig.RADIOACTIVE_MIN_BLOCKS.get();
                if (count >= min) {
                    core.irradiationSeconds += 5.0 * Math.min(3.0, count / (double) min);
                    core.setChanged();
                    if (core.irradiationSeconds >= ATSConfig.RADIOACTIVE_SECONDS.get()) core.complete();
                }
            }
            default -> { }
        }
    }

    /** Turns the core back into Arda's original spawner, which then behaves exactly as upstream. */
    public void complete() {
        if (!(level instanceof ServerLevel sl)) return;
        Block spawner = ForgeRegistries.BLOCKS.getValue(kind().spawner);
        if (spawner == null || spawner == net.minecraft.world.level.block.Blocks.AIR) return;
        BlockPos pos = worldPosition.immutable();
        sl.setBlock(pos, spawner.defaultBlockState(), 3);
        Boss.byCore(kind()).ifPresent(b -> Renewal.announce(sl, pos, b));
    }

    // ---- Persistence -----------------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Catalysts", catalysts);
        tag.putInt("Experience", experience);
        CompoundTag off = new CompoundTag();
        offerings.forEach(off::putInt);
        tag.put("Offerings", off);
        tag.putInt("Vigil", vigilSeconds);
        tag.putInt("Fuel", fuel);
        tag.putDouble("Irradiation", irradiationSeconds);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        catalysts = tag.getInt("Catalysts");
        experience = tag.getInt("Experience");
        offerings.clear();
        CompoundTag off = tag.getCompound("Offerings");
        for (String k : off.getAllKeys()) offerings.put(k, off.getInt(k));
        vigilSeconds = tag.getInt("Vigil");
        fuel = tag.getInt("Fuel");
        irradiationSeconds = tag.getDouble("Irradiation");
    }

    public static Set<BlockPos> golemCores(Level level) {
        return GOLEM_CORES.getOrDefault(level.dimension(), new HashSet<>());
    }

    public static ResourceLocation id(CoreKind kind) {
        return com.otectus.allthesculk.AllTheSculk.id(kind.blockName);
    }
}
