"""Client assets for All the Sculk (called by gen_data.py): English lang, the Echo Reliquary model and its original
16x16 texture (drawn here pixel by pixel; no upstream art is used or redistributed)."""
import struct
import zlib

ATS = 'allthesculk'

LANG = {
    'item.allthesculk.echo_reliquary': 'Echo Reliquary',
    'item.allthesculk.echo_reliquary.tooltip': 'A keepsake of a sculk crystal from the Otherside. It does nothing but hum.',

    # Portal and travel messages
    'message.allthesculk.key.opened': 'The Depths key opens the way to the Otherside.',
    'message.allthesculk.key.invalid_frame': 'Not a complete reinforced deepslate frame (2-21 wide and tall, interior empty).',
    'message.allthesculk.key.already_open': 'This frame is already open.',
    'message.allthesculk.key.obstructed': 'Something blocks the inside of the frame.',
    'message.allthesculk.key.wrong_dimension': 'The Depths key only opens frames in the Overworld or the Otherside.',
    'message.allthesculk.heart_not_igniter': 'The Heart of the Deep is the heart of the Depths key: craft the key to open this frame.',
    'message.allthesculk.legacy_igniter': 'The Sculk World is gone. Its portals now lead to the Otherside: use the Depths key.',
    'message.allthesculk.legacy_portal_cleared': 'This portal led to a dimension that no longer exists. It has faded.',
    'message.allthesculk.dimension_removed': 'You were in %s, a dimension that no longer exists. You have been returned to safe ground.',
    'message.allthesculk.legacy_portal_relit': 'This old portal has been relit and now leads to the Otherside. Step out and back in.',
    'message.allthesculk.donor_sealed': 'This portal\'s dimension is sealed; the Otherside is the only sculk dimension. Relight the frame with the Depths key.',
    'message.allthesculk.no_safe_exit': 'No safe exit near %s %s %s (lava, acid or a protected structure). You stay here: try another frame or clear the far side.',
    'message.allthesculk.in_donor_dimension': 'You are in %s, a sealed legacy dimension. Walk back through its portal, or',
    'message.allthesculk.escape_link': '[click to return to your spawn point]',
    'message.allthesculk.escape_disabled': 'The escape command is disabled on this server.',
    'message.allthesculk.escape_not_needed': 'You are not in a sealed dimension.',
    'message.allthesculk.escaped': 'Returned to the Overworld.',

    # Advancements (Call's key advancement keeps its ID with updated text)
    'advancements.allthesculk.call_key.title': 'Strange Biomass',
    'advancements.allthesculk.call_key.description': 'Find a piece of the Depths key in an Ancient City',
    'advancements.allthesculk.first_ingredient.title': 'All the Sculk',
    'advancements.allthesculk.first_ingredient.description': 'The Depths key: a Sculk Piece from Ancient City chests, the Heart of the Deep from a Warden, and an echo shard split into fragments',
    'advancements.allthesculk.craft_key.title': 'Tooth, Heart and Handle',
    'advancements.allthesculk.craft_key.description': 'Craft the Depths key: Sculk Piece top right, Heart of the Deep centre, Echo Shard Fragment bottom left',
    'advancements.allthesculk.open_the_way.title': 'Open the Way',
    'advancements.allthesculk.open_the_way.description': 'Use the Depths key on an Ancient City\'s reinforced deepslate frame',
    'advancements.allthesculk.enter_otherside.title': 'The Only Sculk Dimension',
    'advancements.allthesculk.enter_otherside.description': 'Enter the Otherside. Every boss can be your first',
    'advancements.allthesculk.explore_deeperdarker.title': 'Deeplands and Echoes',
    'advancements.allthesculk.explore_deeperdarker.description': 'Visit a Deeper and Darker biome in the Otherside',
    'advancements.allthesculk.explore_callfromthedepth.title': 'The Call Answered',
    'advancements.allthesculk.explore_callfromthedepth.description': 'Visit a Call from the Depths biome in the Otherside',
    'advancements.allthesculk.explore_sculks_of_arda.title': 'Arda\'s Woods',
    'advancements.allthesculk.explore_sculks_of_arda.description': 'Visit an Arda\'s Sculks biome in the Otherside',
    'advancements.allthesculk.all_habitats.title': 'All the Sculk',
    'advancements.allthesculk.all_habitats.description': 'Visit all 21 biomes of the Otherside',
    'advancements.allthesculk.boss_stalker.title': 'Something in the Vases',
    'advancements.allthesculk.boss_stalker.description': 'Defeat a Stalker, which wakes in Ancient Temples',
    'advancements.allthesculk.boss_agony_soul.title': 'Agony Laid to Rest',
    'advancements.allthesculk.boss_agony_soul.description': 'Defeat the Agony Soul: take the Agony key from the Sacrificial Bastion\'s chest to its sacrificial stone',
    'advancements.allthesculk.boss_marble_guardian.title': 'Sorrow in Marble',
    'advancements.allthesculk.boss_marble_guardian.description': 'Defeat the Injured Marble Guardian: the Marble Forge holds the Sorrow key and its Sorrow stone',
    'advancements.allthesculk.boss_deep_darkest_spawn.title': 'Over the Abyss',
    'advancements.allthesculk.boss_deep_darkest_spawn.description': 'Defeat the Deep Darkest Spawn: the Depths Temple corridor holds the Abyss key for its Darkstone altar',
    'advancements.allthesculk.boss_sculk_golem.title': 'Critical Awakening',
    'advancements.allthesculk.boss_sculk_golem.description': 'Defeat the Sculk Golem in its sacred obsidian hall',
    'advancements.allthesculk.boss_shadow_hunter.title': 'Hunter Hunted',
    'advancements.allthesculk.boss_shadow_hunter.description': 'Defeat the Shadow Hunter in its crystal arena',
    'advancements.allthesculk.boss_radioactive_warden.title': 'Half-Life',
    'advancements.allthesculk.boss_radioactive_warden.description': 'Defeat the Radioactive Warden in the balsa woods',
    'advancements.allthesculk.echo_reliquary.title': 'Worth Bringing Home',
    'advancements.allthesculk.echo_reliquary.description': 'Turn a spare Sculk Crystal into an Echo Reliquary',

    # Lang-driven tooltips (client/ClientTooltips): tooltip.allthesculk.<namespace>.<path>[.1|.2]
    'tooltip.allthesculk.callfromthedepth_.depth': 'Opens a reinforced deepslate frame into the Otherside. Reusable.',
    'tooltip.allthesculk.callfromthedepth_.depth.1': 'Craft: Sculk Piece (top right), Heart of the Deep (centre), Echo Shard Fragment (bottom left).',
    'tooltip.allthesculk.callfromthedepth_.depth.2': 'Sculk Pieces and echo shards come from Ancient City chests; every Warden drops a Heart.',
    'tooltip.allthesculk.sculks_of_arda.sculk_piece': 'Depths key ingredient (the tooth).',
    'tooltip.allthesculk.deeperdarker.heart_of_the_deep.1': 'Depths key ingredient (the heart). Dropped by every Warden.',
    'tooltip.allthesculk.callfromthedepth_.echoshardfragment': 'Depths key ingredient (the handle). One echo shard splits into nine; nine make a shard.',
    'tooltip.allthesculk.deeperdarker.heart_of_the_deep': 'Otherside portals open with the Depths key, not the Heart itself.',
    'tooltip.allthesculk.deeperdarker.sculk_bone': 'Deeper and Darker\'s sculk bone: Sonorous Staff, Soul Elytra, Echoing Lure.',
    'tooltip.allthesculk.sculks_of_arda.warden_claws': 'Arda\'s sculk bone (warden claws): sculk arms, arrows, bone blocks and glass.',
    'tooltip.allthesculk.callfromthedepth_.agonykey': 'Use on the sacrificial stone in an Ancient Sacrificial Bastion to call the Agony Soul.',
    'tooltip.allthesculk.callfromthedepth_.agonykey.1': 'Consumed. Craft a Hollow Agony Key and fill it with kills to fight again.',
    'tooltip.allthesculk.callfromthedepth_.sorrowkey': 'Use on the Sorrow stone at the heart of a Marble Forge to wake the Injured Marble Guardian.',
    'tooltip.allthesculk.callfromthedepth_.sorrowkey.1': 'Consumed. Temper an Unforged Sorrow Key in a blast furnace to fight again.',
    'tooltip.allthesculk.callfromthedepth_.abysskey': 'Use on the Darkstone altar of a Depths Temple. Bring a Soul Lamp.',
    'tooltip.allthesculk.callfromthedepth_.abysskey.1': 'Consumed. Attune a Dim Abyss Key in total darkness to fight again.',
    'tooltip.allthesculk.callfromthedepth_.soullight': 'Needed against the Deep Darkest Spawn\'s tentacles. Lost-soul sand lies on the lost souls biome floor.',
    'tooltip.allthesculk.sculks_of_arda.sculk_crystal': 'Mined from sculk crystal clusters in Arda\'s biomes. A spare one makes an Echo Reliquary.',
    'tooltip.allthesculk.callfromthedepth_.deepstone': 'Legacy rock. The Otherside is made of sculk stone; deepstone comes from smelting rotted depth stone.',
    'tooltip.allthesculk.callfromthedepth_.deepdiamondore': 'Legacy ore: no longer generates in the Otherside. Drops its own diamond.',
    'tooltip.allthesculk.sculks_of_arda.diamond_sculk_ore': 'Legacy ore: chest finds now give sculk stone diamond ore. Drops its own diamond.',
    'tooltip.allthesculk.callfromthedepth_.silenttreeplanks': 'Stairs (despite the internal name).',
}



LANG.update({
    'itemGroup.allthesculk': 'All the Sculk',
    # Boss names (messages, JEI)
    'boss.allthesculk.stalker': 'Stalker', 'boss.allthesculk.agony_soul': 'Agony Soul',
    'boss.allthesculk.marble_guardian': 'Injured Marble Guardian', 'boss.allthesculk.deep_darkest_spawn': 'Deep Darkest Spawn',
    'boss.allthesculk.sculk_golem': 'Sculk Golem', 'boss.allthesculk.shadow_hunter': 'Shadow Hunter',
    'boss.allthesculk.radioactive_warden': 'Radioactive Warden',
    # Renewal items
    'item.allthesculk.hollow_agony_key': 'Hollow Agony Key',
    'item.allthesculk.hollow_agony_key.tooltip': 'Carry it into the Otherside and kill hostile creatures: each death adds a soul. Full, it becomes an Agony Key.',
    'item.allthesculk.unforged_sorrow_key': 'Unforged Sorrow Key',
    'item.allthesculk.unforged_sorrow_key.tooltip': 'Temper it in a blast furnace for ten minutes (about 15 coal) to forge a Sorrow Key.',
    'item.allthesculk.dim_abyss_key': 'Dim Abyss Key',
    'item.allthesculk.dim_abyss_key.tooltip': 'Carry it through total darkness in the Otherside (no torch, lantern or glowing block nearby). Attuned, it becomes an Abyss Key.',
    'item.allthesculk.echoing_lure': 'Echoing Lure',
    'item.allthesculk.echoing_lure.tooltip': 'Use on an ancient vase inside an Ancient Temple. Once it has finished echoing, breaking the vase releases a Stalker.',
    'item.allthesculk.echoing_lure.time': 'Echoes for %s min %s s',
    'item.allthesculk.progress.kills': 'Souls: %s / %s',
    'item.allthesculk.progress.darkness': 'Darkness: %s / %s min',
    # Cores
    'block.allthesculk.dormant_golem_core': 'Dormant Golem Core',
    'block.allthesculk.dormant_golem_core.tooltip': 'Wake it with sculk catalysts, then let it drink experience: mob deaths nearby, or sneak-use it empty-handed.',
    'block.allthesculk.dormant_shadow_core': 'Dormant Shadow Core',
    'block.allthesculk.dormant_shadow_core.tooltip': 'Offer trophies of hunted Otherside creatures, of several kinds, then keep it in darkness for a full day.',
    'block.allthesculk.dormant_radioactive_core': 'Dormant Radioactive Core',
    'block.allthesculk.dormant_radioactive_core.tooltip': 'Feed it radioactive mushrooms and surround it with radioactive blocks; more blocks charge it faster.',
    'message.allthesculk.core.placed.golem': 'The Sculk Golem is gone. Its hall keeps a dormant core where the spawner stood.',
    'message.allthesculk.core.placed.shadow': 'The Shadow Hunter is gone. A dormant core waits where it rose.',
    'message.allthesculk.core.placed.radioactive': 'The Radioactive Warden is gone. A dormant core hums where it awoke.',
    'message.allthesculk.core.golem_catalysts': 'Dormant Golem Core: sculk catalysts %s / %s',
    'message.allthesculk.core.golem_xp': 'Golem Core: experience %s / %s (mob deaths nearby, or sneak-use empty-handed)',
    'message.allthesculk.core.shadow_offerings': 'Shadow Core: trophies %s / %s, kinds %s / %s',
    'message.allthesculk.core.shadow_other_kind': 'Shadow Core: offer a different kind of trophy (%s more kinds needed)',
    'message.allthesculk.core.shadow_vigil': 'Shadow Core vigil: %s / %s min in darkness (block light %s or less)',
    'message.allthesculk.core.radioactive_fuel': 'Radioactive Core: radioactive mushrooms %s / %s',
    'message.allthesculk.core.radioactive_charge': 'Radioactive Core: %s / %s min charged, %s radioactive blocks nearby (need %s)',
    'message.allthesculk.core.wrong_place': 'This core only takes root inside the %s\'s arena.',
    'message.allthesculk.renewed': 'The %s can be fought again.',
    'message.allthesculk.boss_awake': 'The %s is already awake nearby.',
    'message.allthesculk.key_progress.agony': 'Hollow Agony Key: %s / %s souls',
    'message.allthesculk.key_progress.abyss': 'Dim Abyss Key: %s / %s seconds of darkness',
    'message.allthesculk.key_finished.agony': 'The Hollow Agony Key is full: it is an Agony Key now.',
    'message.allthesculk.key_finished.abyss': 'The Dim Abyss Key is attuned: it is an Abyss Key now.',
    'message.allthesculk.lure.not_vase': 'The lure needs an ancient vase.',
    'message.allthesculk.lure.not_temple': 'Only vases inside an Ancient Temple answer the lure.',
    'message.allthesculk.lure.already': 'This vase is already echoing.',
    'message.allthesculk.lure.nearby': 'Another vase nearby is already echoing.',
    'message.allthesculk.lure.placed': 'The vase begins to echo. In about %s minutes something will answer.',
    'message.allthesculk.lure.ripening': 'The vase is still echoing (%s min %s s).',
    'advancements.allthesculk.encore.title': 'Encore',
    'advancements.allthesculk.encore.description': 'Renew a boss: refill a key, regrow an arena core or lure a Stalker',
    'tooltip.allthesculk.deeperdarker.ancient_vase': 'In an Ancient Temple, an Echoing Lure makes a vase hide a Stalker.',
    # JEI
    'jei.allthesculk.place.stalker': 'Ancient Temple (Deeper and Darker)',
    'jei.allthesculk.place.agony_soul': 'Ancient Sacrificial Bastion (Call from the Depths)',
    'jei.allthesculk.place.marble_guardian': 'Marble Forge (Call from the Depths)',
    'jei.allthesculk.place.deep_darkest_spawn': 'Depths Temple (Call from the Depths)',
    'jei.allthesculk.place.sculk_golem': 'Sculk Golem\'s hall (Arda\'s Sculks)',
    'jei.allthesculk.place.shadow_hunter': 'Shadow Hunter\'s arena (Arda\'s Sculks)',
    'jei.allthesculk.place.radioactive_warden': 'Radioactive Warden\'s grove, balsa forest (Arda\'s Sculks)',
    'jei.allthesculk.portal': 'Otherside Portal',
    'jei.allthesculk.portal.frame': 'Reinforced deepslate frame, interior 2-21 wide and tall',
    'jei.allthesculk.portal.use': 'Use the key on the frame. Reusable.',
    'jei.allthesculk.summon': 'Boss Encounters',
    'jei.allthesculk.summon.where': 'Found in: %s',
    'jei.allthesculk.summon.stalker': 'Break naturally placed ancient vases (about 1 in 20 hides a Stalker).',
    'jei.allthesculk.summon.altar': 'Use the key on the altar block.',
    'jei.allthesculk.summon.spawner': 'Wakes when a player comes near (or right-click it).',
    'jei.allthesculk.renewal': 'Boss Renewal',
    'jei.allthesculk.renewal.lure': 'Use on a vase in an Ancient Temple, wait %s min, break it.',
    'jei.allthesculk.renewal.kills': 'Carry it and kill %s hostile creatures in the Otherside.',
    'jei.allthesculk.renewal.tempering': 'Blast furnace, %s min (about 15 coal).',
    'jei.allthesculk.renewal.darkness': 'Carry it for %s min at block light 0 in the Otherside.',
    'jei.allthesculk.renewal.experience': 'Appears after the fight. Feed %s catalysts, then %s experience.',
    'jei.allthesculk.renewal.vigil': 'Appears after the fight. Offer %s trophies (%s kinds), then %s min of darkness.',
    'jei.allthesculk.renewal.irradiation': 'Appears after the fight. Feed %s mushrooms, %s+ radioactive blocks within 4, %s min.',
    'jei.allthesculk.materials': 'Material Equalization',
    'jei.allthesculk.materials.canonical': 'Generated and awarded as:',
    'jei.allthesculk.materials.distinct': 'Kept as distinct materials',
    'jei.allthesculk.materials.exceptions': 'Exceptions keep their own form',
    'jei.allthesculk.info.depth': 'The only way into the Otherside. Craft it from a Sculk Piece (Ancient City chests), the Heart of the Deep (every Warden drops one) and an Echo Shard Fragment (split an echo shard). Use it on a reinforced deepslate frame. It is not used up, so you can always relight a portal home.',
    'jei.allthesculk.info.heart_of_the_deep': 'Dropped by every Warden. It is the heart of the Depths key; on its own it no longer opens portals.',
    'jei.allthesculk.info.echoshardfragment': 'One echo shard splits into nine fragments and nine fragments make a shard again. A fragment is the handle of the Depths key.',
    'jei.allthesculk.info.sculk_piece': 'Found in Ancient City chests and dropped by Arda\'s sculk creatures. It is the tooth of the Depths key.',
    'jei.allthesculk.info.agonykey': 'Opens the Agony Soul\'s fight at the sacrificial stone of an Ancient Sacrificial Bastion. Each bastion holds one; afterwards, craft a Hollow Agony Key.',
    'jei.allthesculk.info.sorrowkey': 'Wakes the Injured Marble Guardian at the Sorrow stone of a Marble Forge. Each forge holds one; afterwards, temper an Unforged Sorrow Key.',
    'jei.allthesculk.info.abysskey': 'Calls the Deep Darkest Spawn at the Darkstone altar of a Depths Temple. Bring a Soul Lamp. Each temple holds one; afterwards, attune a Dim Abyss Key.',
    'jei.allthesculk.info.hollow_agony_key': 'Fill it with souls: carry it in the Otherside and kill hostile creatures. Becomes an Agony Key.',
    'jei.allthesculk.info.unforged_sorrow_key': 'Temper it in a blast furnace for ten minutes. Becomes a Sorrow Key.',
    'jei.allthesculk.info.dim_abyss_key': 'Carry it through total darkness in the Otherside: no torches, lanterns or glowing blocks near you. Becomes an Abyss Key.',
    'jei.allthesculk.info.echoing_lure': 'Use on an ancient vase inside an Ancient Temple. After five minutes, breaking that vase always releases a Stalker. One echoing vase at a time per area.',
    'jei.allthesculk.info.dormant_golem_core': 'Left where the Sculk Golem\'s spawner stood after each fight. Feed it four sculk catalysts, then experience (mob deaths within 10 blocks, or sneak-use it empty-handed). It becomes the spawner again.',
    'jei.allthesculk.info.dormant_shadow_core': 'Left where the Shadow Hunter\'s spawner stood. Offer sixteen trophies of at least four kinds (bones, claws, soul dust, slime balls, shards...), then keep the core dark for a Minecraft day.',
    'jei.allthesculk.info.dormant_radioactive_core': 'Left where the Radioactive Warden\'s spawner stood. Feed it eight radioactive mushrooms and keep at least eight radioactive blocks within four blocks; it charges in ten minutes, faster with more.',
    'jei.allthesculk.info.echo_reliquary': 'A display piece for a spare Sculk Crystal. It does nothing.',
    'jei.allthesculk.info.legacy_ore': 'No longer generates in the Otherside: ordinary ore there is Deeper and Darker\'s sculk stone ore. Placed blocks keep their own drops.',
    'jei.allthesculk.info.mage_journal': 'Follow clues from Overworld mage houses and Call\'s Ancient Libraries in the Otherside to find Forgotten Portal ruins and Eldritch relics.',
    'jei.allthesculk.info.sculk_rod': 'Channels Eldritch sculk magic. Look inside Forgotten Portal ruins hidden across open and crystal-fungal caverns of the Otherside.',
    'jei.allthesculk.info.volume_of_the_deep': 'An Eldritch spellbook fitted for Curios slots. Found alongside spellbound ruins and Forgotten Portals in the Otherside.',
    'jei.allthesculk.info.sculk_marrow': 'Cut Deeper and Darker\'s Sculk Bone (dropped by the Shattered, distinct from Arda\'s Sculk Bone / Warden Claws) on a Farmer\'s Delight cutting board to prepare Hush Stew.',
    'jei.allthesculk.info.hush_stew': 'Cook Sculk Marrow, glowing roots, potato, and carrot in a Cooking Pot for Hushed stealth nourishment.',
    'jei.allthesculk.info.ignitium_soul_elytra_chestplate': 'Fuses a Cataclysm Ignitium Chestplate with Deeper and Darker\'s Soul Elytra in the Mechanical Fusion Anvil. Warden Chestplates upgraded via Ignitium Smithing feed straight into this fusion.',
    'jei.allthesculk.info.mechanical_fusion_anvil': 'Fuses an Ignitium Chestplate (including one smithed from Warden Armor) with Soul Elytra into an Ignitium Soul Elytra Chestplate.',
    'jei.allthesculk.info.echo_ingot': 'Compact Netherite Ingot with 100 mB Molten Echo (melted from 4 Echo Shards, or 9 Echo Shard Fragments compacted losslessly per shard).',
    'jei.allthesculk.info.echo_cake': 'Blaze Burner special cake fuel built from Sculk Flour, Egg, Sugar, and 250 mB Molten Echo (distinct from Resonant Synthesis Resonarium and Sculk Cake).',
    'jei.allthesculk.info.beyond_prism': 'Ancient Prism (Beyond Deepest Dark merged profile): attunes inside the Otherside to locate the nearest Ancient Tomb instead of opening a separate dimension. The Depths key opens the integrated Otherside.',
    'jei.allthesculk.info.purged_sacrifice': 'Use on a Sacrificial Table inside an Ancient Tomb to summon the Ancient Fallen (merged profile guards against duplicate summons and preserves the arena for rematches).',
    'jei.allthesculk.info.sacrificial_table': 'Altar at the heart of an Ancient Tomb. Offer a Purged Sacrifice to challenge or rematch the Ancient Fallen.',
    'boss.allthesculk.ancient_fallen': 'Ancient Fallen',
    'message.allthesculk.ancient_fallen_summoning': 'A sacrificial ritual is already awakening nearby.',
    'message.allthesculk.beyond.prism_wrong_dim': 'The Depths key opens the Otherside frame; attune the Ancient Prism inside the Otherside to locate Ancient Tombs.',
    'message.allthesculk.beyond.prism_none': 'The Ancient Prism hums quietly: no Ancient Tomb answered within range.',
    'message.allthesculk.beyond.prism_found': 'Ancient Tomb resonates %s blocks %s (%s, ~, %s).',
    'advancements.allthesculk.compat.explore_beyond_deepest_dark.title': 'Beyond the Integrated Dark',
    'advancements.allthesculk.compat.explore_beyond_deepest_dark.description': 'Discover the six Beyond Deepest Dark biomes woven into the Otherside',
    'advancements.allthesculk.compat.boss_ancient_fallen.title': 'Fallen Sovereign',
    'advancements.allthesculk.compat.boss_ancient_fallen.description': 'Defeat the Ancient Fallen summoned at a Sacrificial Table in the Otherside',
    'advancements.allthesculk.compat.spellbooks_library_hint.title': 'Whispers in the Stacks',
    'advancements.allthesculk.compat.spellbooks_library_hint.description': 'In an Ancient Library, decipher a trail toward a Forgotten Portal hidden in open or crystal-fungal caverns of the Otherside',
    'advancements.allthesculk.compat.delight_marrow_trail.title': 'Hollowed Marrow',
    'advancements.allthesculk.compat.delight_marrow_trail.description': 'Slice Deeper and Darker\'s Sculk Bone on a cutting board to extract Sculk Marrow for Hush Stew',
})

# ---------------------------------------------------------------------------------------------------------------------
# Music profile (assets/allthesculk/allthesculk_music/otherside.json)
# ---------------------------------------------------------------------------------------------------------------------
DD, CALL, ARDA = 'deeperdarker', 'callfromthedepth_', 'sculks_of_arda'
AMBIENT_TARGET_LUFS = -18.0   # about where vanilla's own music sits
BOSS_TARGET_LUFS = -16.0
# event -> measured file (evidence/music_loudness.tsv keys)
EVENT_FILE = {f'{DD}:music.otherside.deeplands': f'{DD}:music.otherside.deeplands',
              f'{DD}:music.otherside.echoing_forest': f'{DD}:music.otherside.echoing_forest',
              f'{DD}:music.otherside.overcast_columns': f'{DD}:music.otherside.overcast_columns',
              'minecraft:music.overworld.deep_dark': 'minecraft:ancestry'}
POOLS = {
    'open_ground': [(f'{DD}:music.otherside.deeplands', 3), (f'{DD}:music.otherside.overcast_columns', 2),
                    ('minecraft:music.overworld.deep_dark', 2), (f'{CALL}:memory', 1)],
    'temperate_woods': [(f'{DD}:music.otherside.echoing_forest', 3), (f'{CALL}:forgotten_chants', 2), (f'{CALL}:memory', 2),
                        (f'{DD}:music.otherside.deeplands', 1)],
    'crystal_fungal_caverns': [(f'{DD}:music.otherside.echoing_forest', 2), ('minecraft:music.overworld.deep_dark', 2),
                               (f'{CALL}:lost_harmony', 2), (f'{CALL}:memory', 1)],
    'wet_decay': [(f'{DD}:music.otherside.overcast_columns', 2), (f'{CALL}:forgotten_chants', 2),
                  ('minecraft:music.overworld.deep_dark', 1), (f'{DD}:music.otherside.echoing_forest', 1)],
    'soul_and_heat': [(f'{CALL}:hymn_for_the_lost_souls', 2), (f'{DD}:music.otherside.overcast_columns', 2),
                      (f'{CALL}:forgotten_chants', 2), (f'{DD}:music.otherside.deeplands', 1)],
}
BOSS_THEMES = [  # entity, sound ('' = silence), range, priority
    (f'{CALL}:agonysoul', f'{CALL}:agony_soul_boss_music_2', 64, 1),
    (f'{CALL}:injured_ancient_guard', f'{CALL}:marble_knight_boss_music', 64, 1),
    (f'{CALL}:deepdarkestspawn', f'{CALL}:sbm1', 72, 1),
    (f'{CALL}:deepdarkestspwansecondphase', f'{CALL}:sbm2', 72, 2),
    (f'{ARDA}:sculk_boss_1_t', f'{CALL}:dark_spawn_revelations', 64, 1),
    (f'{ARDA}:shadow_hunter', f'{CALL}:rn6_lostharmony', 64, 1),
    (f'{ARDA}:radioactive_warden', f'{CALL}:ctf8l2n11s', 64, 1),
    (f'{DD}:stalker', '', 32, 0),
    ('beyond_deepest_dark:ancientfallen', 'beyond_deepest_dark:ancient_fallen_boss_music', 72, 1),
]


def music_profile(root):
    loud = {}
    for line in (root / 'evidence' / 'music_loudness.tsv').read_text().splitlines()[1:]:
        tid, lufs, _peak, _dur = line.split('\t')
        loud[tid] = float(lufs)
    def gain(event, target):
        key = EVENT_FILE.get(event, event)
        if key not in loud:
            if event.startswith('beyond_deepest_dark:'):
                return 0.7
            raise SystemExit(f'no loudness measurement for {event}')
        return round(min(1.0, 10 ** ((target - loud[key]) / 20)), 3)
    tracks = {}
    for pool in POOLS.values():
        for ev, _w in pool:
            tracks[ev] = {'gain': gain(ev, AMBIENT_TARGET_LUFS), 'lufs': loud[EVENT_FILE.get(ev, ev)]}
    for _e, ev, _r, _p in BOSS_THEMES:
        if ev:
            key = EVENT_FILE.get(ev, ev)
            tracks[ev] = {'gain': gain(ev, BOSS_TARGET_LUFS), 'lufs': loud.get(key, -15.0)}
    return {
        'dimensions': [f'{DD}:otherside'],
        'timing': {'first_delay': [8, 20], 'gap': [30, 90], 'fade_in': 4, 'fade_out': 8, 'habitat_switch': 20,
                   'boss_fade_in': 2, 'boss_fade_out': 6, 'boss_linger': 8, 'boss_resume': [10, 20]},
        'tracks': tracks,
        'pools': [{'habitat': f'{ATS}:habitat/{h}', 'tracks': [{'sound': ev, 'weight': w} for ev, w in lst]} for h, lst in POOLS.items()],
        'fallback': f'{ATS}:habitat/open_ground',
        'bosses': [{'entity': e, 'sound': ev, 'range': r, 'priority': pr} for e, ev, r, pr in BOSS_THEMES],
    }


# ---------------------------------------------------------------------------------------------------------------------
# Original 16x16 textures for the renewal items and cores
# ---------------------------------------------------------------------------------------------------------------------
PALETTE = {'.': (0, 0, 0, 0), 'k': (21, 26, 31, 255), 'd': (44, 52, 60, 255), 's': (74, 86, 97, 255), 'g': (196, 158, 64, 255),
           'G': (238, 206, 112, 255), 'c': (18, 120, 132, 255), 'C': (52, 196, 204, 255), 'w': (190, 250, 248, 255),
           'r': (130, 30, 34, 255), 'R': (205, 70, 64, 255), 'm': (214, 210, 200, 255), 'M': (245, 243, 236, 255),
           'v': (60, 28, 92, 255), 'V': (122, 72, 180, 255), 'l': (88, 160, 40, 255), 'L': (176, 236, 84, 255),
           'b': (10, 12, 16, 255), 'o': (120, 80, 50, 255)}
KEY_SHAPE = [
    '................', '..........kkk...', '.........kXXXk..', '........kXYYXk..', '........kXYYXk..', '........kXXXk...',
    '.......kXkkk....', '......kXk.......', '.....kXk........', '....kXk.........', '...kXXk.........', '..kXkXXk........',
    '..kXk.kk........', '...kk...........', '................', '................']
TEXTURES = {
    'item/hollow_agony_key': (KEY_SHAPE, {'X': 'r', 'Y': 'k'}),
    'item/unforged_sorrow_key': (KEY_SHAPE, {'X': 's', 'Y': 'd'}),
    'item/dim_abyss_key': (KEY_SHAPE, {'X': 'v', 'Y': 'b'}),
    'item/echoing_lure': ([
        '................', '.......kk.......', '......kCCk......', '.....kCwwCk.....', '.....kCwCCk.....', '......kCCk......',
        '.......kk.......', '......kddk......', '.....kdssdk.....', '....kdsccsdk....', '....kdcCCcdk....', '....kdsccsdk....',
        '.....kdssdk.....', '......kddk......', '.......kk.......', '................'], {}),
}
CORE_FACE = [
    'kkkkkkkkkkkkkkkk', 'kddddddddddddddk', 'kdsssssssssssssdk'[:16], 'kdsAAAAAAAAAAsdk', 'kdsABBBBBBBBAsdk', 'kdsABkkkkkkBAsdk',
    'kdsABkCCCCkBAsdk', 'kdsABkCwwCkBAsdk', 'kdsABkCwwCkBAsdk', 'kdsABkCCCCkBAsdk', 'kdsABkkkkkkBAsdk', 'kdsABBBBBBBBAsdk',
    'kdsAAAAAAAAAAsdk', 'kdssssssssssssdk', 'kddddddddddddddk', 'kkkkkkkkkkkkkkkk']
CORES = {
    'block/dormant_golem_core': {'A': 'c', 'B': 'd', 'C': 'C', 'w': 'w'},
    'block/dormant_shadow_core': {'A': 'v', 'B': 'b', 'C': 'V', 'w': 'b'},
    'block/dormant_radioactive_core': {'A': 'l', 'B': 'd', 'C': 'L', 'w': 'w'},
}


def render(shape, subst):
    rows = []
    for row in shape:
        row = row.ljust(16, '.')[:16]
        rows.append([PALETTE[subst.get(ch, ch)] for ch in row])
    return rows

def png(pixels, w=16, h=16):
    raw = b''.join(b'\x00' + bytes(sum((list(pixels[y][x]) for x in range(w)), [])) for y in range(h))

    def chunk(t, data):
        c = t + data
        return struct.pack('>I', len(data)) + c + struct.pack('>I', zlib.crc32(c) & 0xffffffff)
    return b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)) + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b'')


def reliquary():
    """A small deepslate-and-gold reliquary holding a teal crystal (original art)."""
    T = (0, 0, 0, 0)
    pal = {'.': T, 'k': (21, 26, 31, 255), 'd': (44, 52, 60, 255), 's': (74, 86, 97, 255), 'g': (196, 158, 64, 255),
           'G': (238, 206, 112, 255), 'c': (18, 120, 132, 255), 'C': (52, 196, 204, 255), 'w': (190, 250, 248, 255)}
    art = [
        '................',
        '.......kk.......',
        '......kwCk......',
        '.....kCwCCk.....',
        '.....kCCCck.....',
        '....kcCCCcck....',
        '....kcCwCcck....',
        '.....kcCcck.....',
        '...kkkkcckkkk...',
        '..kGgggggggggk..',
        '..kgssssssssgk..',
        '..kgsddCCddsgk..',
        '..kgsddccddsgk..',
        '..kgssssssssgk..',
        '..kGgggggggggk..',
        '...kkkkkkkkkk...',
    ]
    return [[pal[ch] for ch in row] for row in art]


def main(out, write):
    import json
    import pathlib
    root = pathlib.Path(__file__).resolve().parent.parent
    lang_path = out / 'assets' / ATS / 'lang' / 'en_us.json'
    lang_path.parent.mkdir(parents=True, exist_ok=True)
    lang_path.write_text(json.dumps(LANG, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')
    write(f'assets/{ATS}/models/item/echo_reliquary.json', {'parent': 'minecraft:item/generated',
                                                           'textures': {'layer0': f'{ATS}:item/echo_reliquary'}})
    tex = out / 'assets' / ATS / 'textures' / 'item' / 'echo_reliquary.png'
    tex.parent.mkdir(parents=True, exist_ok=True)
    tex.write_bytes(png(reliquary()))
    write(f'assets/{ATS}/allthesculk_music/otherside.json', music_profile(root))
    for name, (shape, subst) in TEXTURES.items():
        p = out / 'assets' / ATS / 'textures' / (name + '.png')
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_bytes(png(render(shape, subst)))
        write(f'assets/{ATS}/models/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{ATS}:{name}'}})
    for name, subst in CORES.items():
        block = name.split('/')[1]
        p = out / 'assets' / ATS / 'textures' / (name + '.png')
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_bytes(png(render(CORE_FACE, subst)))
        write(f'assets/{ATS}/models/block/{block}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{ATS}:block/{block}'}})
        write(f'assets/{ATS}/models/item/{block}.json', {'parent': f'{ATS}:block/{block}'})
        write(f'assets/{ATS}/blockstates/{block}.json', {'variants': {'': {'model': f'{ATS}:block/{block}'}}})
