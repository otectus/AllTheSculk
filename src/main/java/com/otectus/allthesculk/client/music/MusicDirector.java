package com.otectus.allthesculk.client.music;

import com.otectus.allthesculk.ATSConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * The Otherside's single music controller (client only). In a profile's dimensions it replaces biome music:
 * <ul>
 *   <li><b>Habitat playlists.</b> The player's biome selects a pool by biome tag (the five habitats). Each pool
 *       mixes tracks from Deeper and Darker, Call from the Depths and vanilla's Deep Dark. A track already playing
 *       carries on across biome borders; only after the player has stayed {@code habitat_switch} seconds in a habitat
 *       whose pool does not contain it does it fade out. The next pick avoids the last two tracks.</li>
 *   <li><b>Level matching.</b> Each track plays at a gain measured from its EBU R128 loudness (evidence/music_loudness.tsv),
 *       so loud and quiet masters sit closer together. Fades in and out, silence between tracks.</li>
 *   <li><b>Boss themes.</b> The nearest living boss in range (any of the seven) crossfades its looping theme in;
 *       phases switch themes; the theme lingers briefly after the boss dies or is left behind. The Stalker's entry is
 *       silence: music fades out while it hunts. Upstream boss music (positional, once) is replaced by these.</li>
 *   <li><b>Courtesy.</b> Ambient music fades out while a jukebox record plays nearby, survives {@code /stopsound}
 *       (restarts after a gap) and stops at once when leaving the dimension or the world.</li>
 * </ul>
 * Every other sound is untouched: biome ambient loops and mood sounds still come from the biomes.
 */
public final class MusicDirector {
    private MusicDirector() {}

    private static final RandomSource RANDOM = RandomSource.create();
    private static final boolean TRACE = Boolean.getBoolean("allthesculk.musicTrace");

    private static void trace(String fmt, Object... args) {
        if (TRACE) com.otectus.allthesculk.AllTheSculk.LOGGER.info("[allthesculk/music] t=" + ticks + " " + fmt, args);
    }
    private static long ticks;
    private static MusicProfile active;
    private static DirectedMusic ambient;
    private static DirectedMusic boss;
    private static ResourceLocation bossSound;
    private static long bossLastSeen = Long.MIN_VALUE / 2;
    private static boolean bossSilence;
    private static long nextAmbientAt = -1;
    private static ResourceLocation habitat;
    private static ResourceLocation candidate;
    private static long candidateSince;
    private static final Deque<ResourceLocation> RECENT = new ArrayDeque<>();
    private static SoundInstance record;

    private static boolean enabled() {
        try {
            return ATSConfig.MUSIC_DIRECTOR.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    /** Cancel every MUSIC sound the director did not start while it is in charge; remember jukebox records. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance s = event.getSound();
        if (s == null || active == null) return;
        if (s.getSource() == SoundSource.RECORDS) {
            record = s;
        } else if (s.getSource() == SoundSource.MUSIC && !(s instanceof DirectedMusic)) {
            trace("replaced upstream music {}", s.getLocation());
            event.setSound(null);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (TRACE && ++screenTicks % 100 == 0) {
            trace("screen={} level={}", mc.screen == null ? "-" : mc.screen.getClass().getName(), mc.level == null ? "-" : mc.level.dimension().location());
        }
        if (mc.level == null || mc.player == null) {
            reset(true);
            return;
        }
        MusicProfile profile = enabled() ? MusicProfiles.INSTANCE.forDimension(mc.level.dimension()) : null;
        if (profile != active) {
            reset(false);
            active = profile;
            if (active != null) nextAmbientAt = ticks + seconds(active.timing().firstMin(), active.timing().firstMax());
            trace("profile {} in {}", active == null ? "off" : active.summary(), mc.level.dimension().location());
        }
        if (active == null || mc.isPaused()) return;
        ticks++;
        MusicProfile.Timing t = active.timing();

        // Bosses (every 10 ticks)
        if (ticks % 10 == 0) {
            MusicProfile.BossTheme theme = nearestBoss(mc, active);
            if (theme != null) {
                if (ticks - bossLastSeen > 10) trace("boss near: {} -> {}", theme.entity(), theme.sound() == null ? "silence" : theme.sound());
                bossLastSeen = ticks;
                bossSilence = theme.sound() == null;
                if (!bossSilence && (boss == null || !theme.sound().equals(bossSound) || boss.isStopped())) startBoss(theme.sound(), t);
                if (bossSilence && boss != null) {
                    boss.fadeTo(0, t.bossFadeOut());
                    boss = null;
                    bossSound = null;
                }
                fadeAmbient(t.bossFadeIn() + 1);
            }
        }
        boolean bossTime = ticks - bossLastSeen <= t.bossLinger() * 20;
        if (!bossTime && (boss != null || bossSilence)) {
            trace("boss over: {} fades", bossSilence ? "silence" : bossSound);
            if (boss != null) boss.fadeTo(0, t.bossFadeOut());
            boss = null;
            bossSound = null;
            bossSilence = false;
            nextAmbientAt = ticks + seconds(t.resumeMin(), t.resumeMax());
        }
        // Restart a theme the sound engine stopped (e.g. /stopsound, which Call's own altars also run) while the fight goes on.
        if (boss != null && bossTime && !boss.fadingOut() && ticks - bossStartedAt > 40 && !mc.getSoundManager().isActive(boss)) {
            trace("boss theme {} was stopped externally: restarting", bossSound);
            startBoss(bossSound, t);
        }

        // Records playing nearby
        boolean recordPlaying = record != null && mc.getSoundManager().isActive(record);
        if (!recordPlaying) record = null;
        if (recordPlaying && ambient != null) trace("record playing: ambient ducks");
        if (recordPlaying) fadeAmbient(3);

        // Habitat with hysteresis
        ResourceLocation now = habitatAt(mc, active);
        if (habitat == null) {
            habitat = now;
        } else if (!now.equals(habitat)) {
            if (!now.equals(candidate)) {
                candidate = now;
                candidateSince = ticks;
            } else if (ticks - candidateSince >= t.habitatSwitch() * 20) {
                trace("habitat {} -> {}", habitat, now);
                habitat = now;
                candidate = null;
            }
        } else {
            candidate = null;
        }

        // Ambient playlist
        if (ambient != null && (ambient.isStopped() || !mc.getSoundManager().isActive(ambient) && ticks - startedAt > 40)) {
            trace("ambient {} ended", ambient.getLocation());
            ambient = null;
            nextAmbientAt = ticks + gap(t);
        }
        MusicProfile.Pool pool = active.pool(habitat);
        if (ambient != null && !ambient.fadingOut() && pool != null && !pool.contains(ambient.getLocation())) {
            trace("ambient {} fades: not in {}", ambient.getLocation(), habitat);
            ambient.fadeTo(0, t.fadeOut());
            ambient = null;
            nextAmbientAt = ticks + seconds(5, 10);
        }
        if (ambient == null && !bossTime && !recordPlaying && pool != null && ticks >= nextAmbientAt) {
            ResourceLocation pick = pick(pool);
            if (pick != null) {
                ambient = new DirectedMusic(pick, active.gain(pick), false, false);
                ambient.fadeTo(1, t.fadeIn());
                mc.getSoundManager().play(ambient);
                trace("ambient start {} gain={} habitat={} active={}", pick, active.gain(pick), habitat, mc.getSoundManager().isActive(ambient));
                startedAt = ticks;
                RECENT.addFirst(pick);
                while (RECENT.size() > 2) RECENT.removeLast();
            }
        }
    }

    private static long startedAt;
    private static long screenTicks;
    private static long bossStartedAt;

    private static void startBoss(ResourceLocation sound, MusicProfile.Timing t) {
        Minecraft mc = Minecraft.getInstance();
        if (boss != null) boss.fadeTo(0, 2);
        boss = new DirectedMusic(sound, active.gain(sound), true, true);
        bossStartedAt = ticks;
        boss.fadeTo(1, t.bossFadeIn());
        bossSound = sound;
        mc.getSoundManager().play(boss);
        trace("boss theme start {} gain={}", sound, active.gain(sound));
    }

    private static void fadeAmbient(float seconds) {
        if (ambient != null) {
            ambient.fadeTo(0, seconds);
            ambient = null;
        }
        nextAmbientAt = Math.max(nextAmbientAt, ticks + 20);
    }

    private static void reset(boolean immediate) {
        Minecraft mc = Minecraft.getInstance();
        for (DirectedMusic m : new DirectedMusic[]{ambient, boss}) {
            if (m == null) continue;
            if (immediate) {
                m.kill();
                mc.getSoundManager().stop(m);
            } else {
                m.fadeTo(0, 1.0F);
            }
        }
        ambient = null;
        boss = null;
        bossSound = null;
        bossSilence = false;
        bossLastSeen = Long.MIN_VALUE / 2;
        habitat = null;
        candidate = null;
        record = null;
        active = null;
    }

    private static ResourceLocation habitatAt(Minecraft mc, MusicProfile profile) {
        Holder<Biome> biome = mc.level.getBiome(mc.player.blockPosition());
        for (MusicProfile.Pool p : profile.pools()) if (biome.is(p.tag())) return p.habitat();
        return profile.fallback();
    }

    private static MusicProfile.BossTheme nearestBoss(Minecraft mc, MusicProfile profile) {
        if (profile.bosses().isEmpty()) return null;
        MusicProfile.BossTheme best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity living) || !living.isAlive()) continue;
            MusicProfile.BossTheme theme = profile.bosses().get(ForgeRegistries.ENTITY_TYPES.getKey(e.getType()));
            if (theme == null) continue;
            double d = e.distanceToSqr(mc.player);
            if (d > theme.range() * theme.range()) continue;
            if (best == null || theme.priority() > best.priority() || theme.priority() == best.priority() && d < bestDist) {
                best = theme;
                bestDist = d;
            }
        }
        return best;
    }

    private static ResourceLocation pick(MusicProfile.Pool pool) {
        List<MusicProfile.Entry> available = pool.tracks().stream()
                .filter(e -> ForgeRegistries.SOUND_EVENTS.containsKey(e.sound()))
                .toList();
        if (available.isEmpty()) return null;
        List<MusicProfile.Entry> choices = available.stream().filter(e -> !RECENT.contains(e.sound())).toList();
        if (choices.isEmpty()) choices = available;
        int total = choices.stream().mapToInt(MusicProfile.Entry::weight).sum();
        if (total <= 0) return null;
        int r = RANDOM.nextInt(total);
        for (MusicProfile.Entry e : choices) {
            r -= e.weight();
            if (r < 0) return e.sound();
        }
        return choices.get(0).sound();
    }

    private static long gap(MusicProfile.Timing t) {
        double scale;
        try {
            scale = ATSConfig.MUSIC_GAP_SCALE.get();
        } catch (IllegalStateException e) {
            scale = 1.0;
        }
        return Math.round(seconds(t.gapMin(), t.gapMax()) * scale);
    }

    private static long seconds(float min, float max) {
        return Math.round((min + RANDOM.nextFloat() * Math.max(0, max - min)) * 20);
    }

    /** For the status overlay in tests: what the director is doing right now. */
    public static String describe() {
        return active == null ? "inactive" : "habitat=" + habitat + " ambient=" + (ambient == null ? "-" : ambient.getLocation())
                + " boss=" + (bossSilence ? "silence" : bossSound == null ? "-" : bossSound);
    }
}
