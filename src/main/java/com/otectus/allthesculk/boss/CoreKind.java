package com.otectus.allthesculk.boss;

import com.otectus.allthesculk.Upstream;
import net.minecraft.resources.ResourceLocation;

/** The three Arda arenas whose single-use spawner is replaced by a dormant core after each fight. */
public enum CoreKind {
    GOLEM("dormant_golem_core", Upstream.rl(Upstream.ARDA, "sculk_golem_spawner")),
    SHADOW("dormant_shadow_core", Upstream.rl(Upstream.ARDA, "shadow_hunter_spawner")),
    RADIOACTIVE("dormant_radioactive_core", Upstream.rl(Upstream.ARDA, "radioactive_warden_spawner"));

    public final String blockName;
    public final ResourceLocation spawner;

    CoreKind(String blockName, ResourceLocation spawner) {
        this.blockName = blockName;
        this.spawner = spawner;
    }
}
