package com.otectus.allthesculk.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Marker target for {@link com.otectus.allthesculk.mixin.ATSMixinPlugin}, which strips DarkerMagic's client-only
 * {@code supplyRenderer()} method from {@code WardenMageArmorItem} on dedicated servers before frame computation.
 */
@Pseudo
@Mixin(targets = "net.rev.darkermagic.item.WardenMageArmorItem", remap = false)
public abstract class WardenMageArmorServerMixin {}
