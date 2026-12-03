package com.otectus.allthesculk.client.music;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * A non-positional MUSIC-category sound whose volume the director fades. Volume = level-matching gain x fade, read
 * by the sound engine every tick. Fading to zero stops it. It may start silent (needed for fade-ins).
 */
final class DirectedMusic extends AbstractSoundInstance implements TickableSoundInstance {
    private final float gain;
    private float fade;
    private float target;
    private float step;
    private boolean stopped;
    final boolean boss;

    DirectedMusic(ResourceLocation event, float gain, boolean loop, boolean boss) {
        super(event, SoundSource.MUSIC, RandomSource.create());
        this.gain = Mth.clamp(gain, 0.0F, 1.0F);
        this.looping = loop;
        this.boss = boss;
        this.delay = 0;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.x = 0;
        this.y = 0;
        this.z = 0;
        this.volume = 0.0F;
    }

    /** Fade to {@code to} (0..1) over {@code seconds}. */
    void fadeTo(float to, float seconds) {
        target = Mth.clamp(to, 0.0F, 1.0F);
        step = seconds <= 0 ? 1.0F : 1.0F / (seconds * 20.0F);
    }

    boolean fadingOut() {
        return target == 0.0F;
    }

    @Override
    public void tick() {
        if (fade < target) fade = Math.min(target, fade + step);
        else if (fade > target) fade = Math.max(target, fade - step);
        volume = gain * fade;
        if (target == 0.0F && fade == 0.0F) stopped = true;
    }

    @Override
    public boolean isStopped() {
        return stopped;
    }

    void kill() {
        stopped = true;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
