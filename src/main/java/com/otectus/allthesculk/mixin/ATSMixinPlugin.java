package com.otectus.allthesculk.mixin;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Gates optional compatibility mixins so they only apply when needed and never touch ATSConfig or Minecraft classes
 * during Mixin bootstrap.
 */
public final class ATSMixinPlugin implements IMixinConfigPlugin {
    private static final String WARDEN_MAGE_TARGET = "net.rev.darkermagic.item.WardenMageArmorItem";
    private static final String WARDEN_MAGE_MIXIN = "com.otectus.allthesculk.mixin.compat.WardenMageArmorServerMixin";
    private static final String SCULK_HORDE_MIXIN = "com.otectus.allthesculk.mixin.compat.SculkHordeAllyMixin";
    private static final String BEYOND_PORTAL_MIXIN = "com.otectus.allthesculk.mixin.compat.DarkbeyondPortalBlockMixin";
    private static final String BEYOND_FALLEN_MIXIN = "com.otectus.allthesculk.mixin.compat.AncientfallenDeathMixin";

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (WARDEN_MAGE_MIXIN.equals(mixinClassName)) {
            return FMLEnvironment.dist == Dist.DEDICATED_SERVER
                    && LoadingModList.get().getModFileById("darkermagic") != null;
        }
        if (SCULK_HORDE_MIXIN.equals(mixinClassName)) {
            return LoadingModList.get().getModFileById("sculkhorde") != null;
        }
        if (BEYOND_PORTAL_MIXIN.equals(mixinClassName) || BEYOND_FALLEN_MIXIN.equals(mixinClassName)) {
            return LoadingModList.get().getModFileById("beyond_deepest_dark") != null;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        // darkermagic 1.4.0 declares supplyRenderer() returning GeoArmorRenderer<?> without Dist.CLIENT isolation,
        // pulling HumanoidModel during server frame calculation. Dedicated servers never render armor models.
        if (WARDEN_MAGE_TARGET.equals(targetClassName)
                && WARDEN_MAGE_MIXIN.equals(mixinClassName)
                && FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
            targetClass.methods.removeIf(m -> "supplyRenderer".equals(m.name));
        }
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
