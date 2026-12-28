#!/usr/bin/env python3
"""Generates All the Sculk's integrated data pack from the reviewed tables in this file.

Run from the repository root:  python3 -I tools/gen_data.py
Reads the pinned upstream archives' extracted data (.extract/, see docs/DEPENDENCIES.md) only where an upstream
definition must be reproduced to be repaired or extended (the Otherside noise settings, two broken Call biomes,
the Arda recipe that becomes optional, upstream placements copied onto cavern-safe placements). Everything
under the OWNED directories is deleted and rewritten, so edit the tables here rather than the generated JSON.
"""
import json
import pathlib
import re
import shutil
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
EXTRACT = ROOT / '.extract'
OUT = ROOT / 'src' / 'main' / 'resources'
DATA = OUT / 'data'
BUILTIN = OUT / 'builtin_packs'

DD, CALL, ARDA, ATS = 'deeperdarker', 'callfromthedepth_', 'sculks_of_arda', 'allthesculk'
RS, DDC = 'resonant_synthesis', 'deeper_and_darker_to_cataclysm'  # migrated into builtin_packs/

OWNED = [
    DATA / ATS, DATA / DD, DATA / CALL, DATA / ARDA, DATA / 'minecraft', DATA / 'forge',
    BUILTIN,
    OUT / 'assets' / ATS / 'lang', OUT / 'assets' / ATS / 'models', OUT / 'assets' / ATS / 'blockstates',
    OUT / 'assets' / ATS / 'textures', OUT / 'assets' / ATS / 'allthesculk_music',
]
LEGACY_OWNED = [DATA / RS, DATA / DDC]

WRITTEN = []


def lenient(path):
    return json.loads(re.sub(r',(\s*[\]}])', r'\1', pathlib.Path(path).read_text(encoding='utf-8')))


def upstream(mod_dir, ns, kind, path):
    return lenient(EXTRACT / mod_dir / 'data' / ns / kind / (path + '.json'))


def write(rel, obj):
    p = OUT / rel
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')
    WRITTEN.append(rel)


def bp_meta(pack_id, description):
    write(f'builtin_packs/{pack_id}/pack.mcmeta', {'pack': {'description': description, 'pack_format': 15}})


def bp(pack_id, ns, kind, path, obj):
    write(f'builtin_packs/{pack_id}/data/{ns}/{kind}/{path}.json', obj)


def d(ns, kind, path, obj):
    write(f'data/{ns}/{kind}/{path}.json', obj)


# ---------------------------------------------------------------------------------------------------------------
# 1. Biomes, families and habitats
# ---------------------------------------------------------------------------------------------------------------
DD_BIOMES = ['deeplands', 'overcast_columns', 'echoing_forest', 'blooming_caverns']
CALL_BIOMES = ['deepdepth', 'deepforest', 'forgottenforest', 'deepamethistforest', 'skulkswamp', 'strongsculkswamp',
               'deeprot', 'lostsoulsbiome', 'deepmagma']
ARDA_BIOMES = ['sculk_plains', 'sculk_deserts', 'black_birch_forest', 'sculk_woods', 'wisterya_forest',
               'mushroom_sculk_forest', 'radioactive_balsa_forest', 'soul_sculk_plains']
ALL = [f'{DD}:{b}' for b in DD_BIOMES] + [f'{CALL}:{b}' for b in CALL_BIOMES] + [f'{ARDA}:{b}' for b in ARDA_BIOMES]

# Ecological settings from the handoff's allocation table (rows suggest neighbours, not regions).
HABITATS = {
    'open_ground': [f'{DD}:deeplands', f'{DD}:overcast_columns', f'{CALL}:deepdepth', f'{ARDA}:sculk_plains', f'{ARDA}:sculk_deserts'],
    'temperate_woods': [f'{DD}:echoing_forest', f'{CALL}:deepforest', f'{CALL}:forgottenforest', f'{ARDA}:black_birch_forest',
                        f'{ARDA}:sculk_woods', f'{ARDA}:wisterya_forest'],
    'crystal_fungal_caverns': [f'{DD}:blooming_caverns', f'{CALL}:deepamethistforest', f'{ARDA}:mushroom_sculk_forest'],
    'wet_decay': [f'{CALL}:skulkswamp', f'{CALL}:strongsculkswamp', f'{CALL}:deeprot', f'{ARDA}:radioactive_balsa_forest'],
    'soul_and_heat': [f'{CALL}:lostsoulsbiome', f'{CALL}:deepmagma', f'{ARDA}:soul_sculk_plains'],
}
assert sorted(sum(HABITATS.values(), [])) == sorted(ALL), 'every biome belongs to exactly one habitat'

# Climate grid: rows = humidity band (arid -> wet), columns = temperature band (cold -> hot).
# Each cell is an exact rectangle between measured quintiles of the Otherside router's temperature and vegetation
# noise (evidence/biomes/climate-*.json, five seeds), so each cell covers ~4% of the map. Deeper and Darker's four
# native biomes hold two cells each; every other biome one. Neighbouring cells alternate authors where the ecology
# allows, so a traveller crosses between authors many times.
T_BOUNDS = [-2.0, -0.3116, -0.0935, 0.0966, 0.3143, 2.0]
H_BOUNDS = [-2.0, -0.2073, -0.0650, 0.0587, 0.2012, 2.0]
GRID = [
    [f'{CALL}:lostsoulsbiome', f'{DD}:deeplands', f'{ARDA}:sculk_deserts', f'{DD}:overcast_columns', f'{CALL}:deepmagma'],
    [f'{ARDA}:soul_sculk_plains', f'{CALL}:deepdepth', f'{DD}:deeplands', f'{ARDA}:sculk_plains', f'{DD}:overcast_columns'],
    [f'{CALL}:forgottenforest', f'{DD}:blooming_caverns', f'{ARDA}:black_birch_forest', f'{CALL}:deepforest', f'{CALL}:deeprot'],
    [f'{ARDA}:mushroom_sculk_forest', f'{CALL}:deepamethistforest', f'{DD}:echoing_forest', f'{ARDA}:sculk_woods', f'{ARDA}:radioactive_balsa_forest'],
    [f'{DD}:blooming_caverns', f'{ARDA}:wisterya_forest', f'{CALL}:skulkswamp', f'{DD}:echoing_forest', f'{CALL}:strongsculkswamp'],
]
assert sorted(set(sum(GRID, []))) == sorted(ALL), 'all 21 biomes appear in the climate grid'


def opt_tag(values):
    out = []
    for v in values:
        ns = v.lstrip('#').split(':')[0]
        out.append(v if ns in ('minecraft', ATS) else {'id': v, 'required': False})
    return out


def tags_biomes():
    d(ATS, 'tags/worldgen/biome', 'otherside', {'replace': False, 'values': opt_tag(ALL)})
    for fam, lst in (('deeperdarker', DD_BIOMES), ('callfromthedepth', CALL_BIOMES), ('sculks_of_arda', ARDA_BIOMES)):
        ns = {'deeperdarker': DD, 'callfromthedepth': CALL, 'sculks_of_arda': ARDA}[fam]
        d(ATS, 'tags/worldgen/biome', f'otherside/{fam}', {'replace': False, 'values': opt_tag([f'{ns}:{b}' for b in lst])})
    for h, lst in HABITATS.items():
        d(ATS, 'tags/worldgen/biome', f'habitat/{h}', {'replace': False, 'values': opt_tag(lst)})
    # Deeper and Darker's Ancient Temple: deeplands only upstream (~28% of the unmodified Otherside, measured).
    # Adding its open-ground neighbours keeps the same host share (7 of 25 climate cells = 28%).
    d(DD, 'tags/worldgen/biome', 'has_structure/ancient_temple', {'replace': False, 'values': [f'#{ATS}:habitat/open_ground']})


def dimension():
    entries = []
    for r, row in enumerate(GRID):
        for c, biome in enumerate(row):
            entries.append({'biome': biome, 'parameters': {
                'temperature': [T_BOUNDS[c], T_BOUNDS[c + 1]], 'humidity': [H_BOUNDS[r], H_BOUNDS[r + 1]],
                'continentalness': 0.0, 'erosion': 0.0, 'depth': 0.0, 'weirdness': 0.0, 'offset': 0.0}})
    base = upstream('deeperdarker', DD, 'dimension', 'otherside')
    base['generator']['biome_source'] = {'type': 'minecraft:multi_noise', 'biomes': entries}
    assert base['type'] == 'deeperdarker:otherside' and base['generator']['settings'] == 'deeperdarker:otherside'
    d(DD, 'dimension', 'otherside', base)


# ---------------------------------------------------------------------------------------------------------------
# 2. Surface rules: donor topsoil only on the floor surface of its own habitat; Otherside rock everywhere below.
# ---------------------------------------------------------------------------------------------------------------
def floor(depth_add):
    return {'type': 'minecraft:stone_depth', 'offset': 0, 'surface_type': 'floor', 'add_surface_depth': depth_add,
            'secondary_depth_range': 0}


def block(name, props=None):
    s = {'Name': name}
    if props:
        s['Properties'] = props
    return {'type': 'minecraft:block', 'result_state': s}


def when_biome(biomes, then):
    return {'type': 'minecraft:condition', 'if_true': {'type': 'minecraft:biome', 'biome_is': biomes}, 'then_run': then}


def seq(*rules):
    return {'type': 'minecraft:sequence', 'sequence': list(rules)}


def cond(c, then):
    return {'type': 'minecraft:condition', 'if_true': c, 'then_run': then}


# biome -> (top block, under-surface block or None). Under-surface = the few blocks below the floor surface.
SURFACES = {
    f'{CALL}:deepforest': (f'{CALL}:deepgrass', None),
    f'{CALL}:forgottenforest': (f'{CALL}:deepgrass', None),
    f'{CALL}:deepamethistforest': ('minecraft:sculk', 'minecraft:calcite'),
    f'{CALL}:strongsculkswamp': (f'{CALL}:swampblock', None),
    f'{CALL}:deeprot': (f'{CALL}:rotteddepthstone', f'{CALL}:rotteddepthstone'),
    f'{CALL}:deepmagma': (f'{CALL}:heatedstone', f'{CALL}:heatedstone'),
    f'{ARDA}:sculk_plains': (f'{ARDA}:sculk_grass_block', 'minecraft:sculk'),
    f'{ARDA}:sculk_woods': (f'{ARDA}:sculk_grass_block', 'minecraft:sculk'),
    f'{ARDA}:mushroom_sculk_forest': (f'{ARDA}:mycelium_sculk_grass', 'minecraft:sculk'),
    f'{ARDA}:soul_sculk_plains': (f'{ARDA}:soul_sculk_grass', 'minecraft:sculk'),
    f'{ARDA}:sculk_deserts': (f'{ARDA}:ancient_sand', 'minecraft:sculk'),
    f'{ARDA}:black_birch_forest': (f'{ARDA}:sculk_moss_block', 'minecraft:sculk'),
    f'{ARDA}:wisterya_forest': (f'{ARDA}:wisterya_sculk_grass', 'minecraft:sculk'),
    f'{ARDA}:radioactive_balsa_forest': (f'{ARDA}:radioactive_sculk_grass_block', f'{ARDA}:radioactive_sculk'),
}


def build_otherside_noise_settings(extra_surfaces=()):
    ns = upstream('deeperdarker', DD, 'worldgen/noise_settings', 'otherside')
    rules = ns['surface_rule']['sequence']
    assert rules[0]['then_run']['result_state']['Name'] == 'minecraft:bedrock' and len(rules) == 7
    added = []
    for biome, (top, under) in SURFACES.items():
        parts = [cond(floor(False), block(top))]
        if under:
            parts.append(cond(floor(True), block(under)))
        added.append(when_biome([biome], seq(*parts)))
    # Lost souls: soil floor with lost-soul sand patches, so the Soul Lamp chain never depends on a feature roll.
    added.append(when_biome([f'{CALL}:lostsoulsbiome'], cond(floor(False), seq(
        cond({'type': 'minecraft:noise_threshold', 'noise': 'minecraft:surface', 'min_threshold': -0.25, 'max_threshold': 0.25},
             block(f'{CALL}:lostsoulssand')),
        block(f'{CALL}:lostsoulssoil')))))
    for biome, (top, under) in extra_surfaces:
        parts = [cond(floor(False), block(top))]
        if under:
            parts.append(cond(floor(True), block(under)))
        added.append(when_biome([biome], seq(*parts)))
    ns['surface_rule']['sequence'] = rules[:2] + added + rules[2:]
    return ns


def noise_settings():
    d(DD, 'worldgen/noise_settings', 'otherside', build_otherside_noise_settings())


# ---------------------------------------------------------------------------------------------------------------
# 3. Upstream repairs
# ---------------------------------------------------------------------------------------------------------------
# Arda's Sculks ships no sounds, so its biomes were silent. Each gets an ambient loop and mood sounds from the
# biome it borders most in the climate grid (fallback music too, used only when the client music director is off).
ARDA_AMBIENCE = {
    'sculk_plains': f'{CALL}:dark_depth_ambient', 'sculk_deserts': f'{CALL}:dark_depth_ambient',
    'black_birch_forest': f'{CALL}:darkest_silence_ambient', 'sculk_woods': f'{CALL}:darkest_silence_ambient',
    'wisterya_forest': f'{CALL}:darkest_silence_ambient', 'mushroom_sculk_forest': f'{CALL}:darkest_silence_ambient',
    'soul_sculk_plains': f'{CALL}:darkest_silence_ambient', 'radioactive_balsa_forest': f'{CALL}:dark_rot_ambient',
}
ARDA_FALLBACK_MUSIC = {
    'sculk_plains': f'{DD}:music.otherside.deeplands', 'sculk_deserts': f'{DD}:music.otherside.overcast_columns',
    'black_birch_forest': f'{DD}:music.otherside.echoing_forest', 'sculk_woods': f'{DD}:music.otherside.echoing_forest',
    'wisterya_forest': f'{CALL}:memory', 'mushroom_sculk_forest': f'{DD}:music.otherside.echoing_forest',
    'soul_sculk_plains': f'{CALL}:hymn_for_the_lost_souls', 'radioactive_balsa_forest': f'{CALL}:forgotten_chants',
}


def arda_ambience():
    for b, loop in ARDA_AMBIENCE.items():
        biome = upstream('sculks_of_arda', ARDA, 'worldgen/biome', b)
        eff = biome['effects']
        eff['ambient_sound'] = loop
        eff['mood_sound'] = {'sound': f'{DD}:ambient.otherside.additions', 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.0}
        eff['music'] = {'sound': ARDA_FALLBACK_MUSIC[b], 'min_delay': 12000, 'max_delay': 24000, 'replace_current_music': False}
        # Overworld carvers target #minecraft:overworld_carver_replaceables and cannot carve sculk_stone.
        biome['carvers'] = {'air': [f'{DD}:cave']}
        d(ARDA, 'worldgen/biome', b, biome)


def repairs():
    for name in CALL_BIOMES:
        b = lenient(EXTRACT / 'callfromthedepth' / 'data' / CALL / 'worldgen' / 'biome' / f'{name}.json')
        if name == 'strongsculkswamp':
            # strongsculkswamp: trailing comma after minecraft:ore_copper made the whole feature list fail to decode.
            b['features'] = [[f for f in step if f] if isinstance(step, list) else step for step in b['features']]
        elif name == 'deepamethistforest':
            # deepamethistforest: callfromthedepth_:sculkcreeper is not registered (the defaulted entity registry would
            # resolve it to a pig). Arda's registered sculk creeper takes its place at a moderate weight.
            b['spawners']['monster'] = [{'type': f'{ARDA}:sculk_creeper', 'weight': 8, 'minCount': 1, 'maxCount': 2}]
            # Its music names callfromthedepth_:memories_pain, which Call never registers; Call's registered track is "memory".
            assert b['effects']['music']['sound'] == f'{CALL}:memories_pain'
            b['effects']['music']['sound'] = f'{CALL}:memory'
        # Overworld carvers target #minecraft:overworld_carver_replaceables and cannot carve sculk_stone.
        b['carvers'] = {'air': [f'{DD}:cave']}
        d(CALL, 'worldgen/biome', name, b)


# ---------------------------------------------------------------------------------------------------------------
# 4. Features: redundancy removal, retargeted donor deposits, cavern-safe placements, shared Otherside ores
# ---------------------------------------------------------------------------------------------------------------
STEPS = ['raw_generation', 'lakes', 'local_modifications', 'underground_structures', 'surface_structures', 'strongholds',
         'underground_ores', 'underground_decoration', 'fluid_springs', 'vegetal_decoration', 'top_layer_modification']
VANILLA_ORES = ['minecraft:ore_coal_upper', 'minecraft:ore_coal_lower', 'minecraft:ore_iron_upper', 'minecraft:ore_iron_middle',
                'minecraft:ore_iron_small', 'minecraft:ore_gold', 'minecraft:ore_gold_lower', 'minecraft:ore_redstone',
                'minecraft:ore_redstone_lower', 'minecraft:ore_diamond', 'minecraft:ore_diamond_large', 'minecraft:ore_diamond_buried',
                'minecraft:ore_lapis', 'minecraft:ore_lapis_buried', 'minecraft:ore_copper', 'minecraft:underwater_magma']
DD_SCULK_ORES = ['coal', 'iron', 'copper', 'gold', 'redstone', 'emerald', 'lapis', 'diamond']
CALL_GENERIC_ORES = ['deepcoalore', 'deepdiamondore', 'deepironore', 'depthstoneemeraldore', 'depthstonegoldore',
                     'depthstonelapisore', 'cio', 'ddo', 'dio']
ARDA_GENERIC_ORES = ['deep_granulite_diamond_ore', 'deep_granulite_gold_ore', 'deep_granulite_emerald_ore']
# Deepstone/deepslate-targeted features that are inert on sculk stone; replaced by retargeted copies below.
CALL_RETARGETED = {  # placed id -> (new count or None, step)
    'marblespawn': (None, 'surface_structures'),
    'lostsoulsandgeode': (None, 'surface_structures'),
    'heatedsculkspawn': (16, 'surface_structures'),
    'heatedsculkspawn_2': (8, 'surface_structures'),
    'rottenstonespawn': (16, 'surface_structures'),
    'swampsculkspawn': (16, 'surface_structures'),
    'sculkgeode': (None, 'surface_structures'),
    'immemorial_debris': (None, 'underground_ores'),
}
ARDA_RETARGETED = {  # placed id -> (count, height range, size override or None)
    'deep_granulite_stone': (4, (8, 72), 48),
    'sacred_obsidian_ore': (3, (6, 56), 6),
}
AIRS = ['minecraft:air', 'minecraft:cave_air']  # carved caves hold cave_air, noise caves air
OTHERSIDE_ROCK = {'predicate_type': 'minecraft:block_match', 'block': f'{DD}:sculk_stone'}

# Heightmap-placed features (every heightmap reports the roof in the Otherside). biome floor predicates for trees.
ARDA_TREES = {
    'sculk_plains_tree': [f'{ARDA}:sculk_grass_block', 'minecraft:sculk'],
    'sculk_woods_tree': [f'{ARDA}:sculk_grass_block', 'minecraft:sculk'],
    'mushroom_sculk_forest_tree': [f'{ARDA}:mycelium_sculk_grass', 'minecraft:sculk'],
    'soul_sculk_plains_tree': [f'{ARDA}:soul_sculk_grass', 'minecraft:sculk'],
    'sculk_deserts_tree': [f'{ARDA}:ancient_sand', 'minecraft:sculk'],
    'black_birch_forest_tree': [f'{ARDA}:sculk_moss_block', 'minecraft:sculk'],
    'wisterya_forest_tree': [f'{ARDA}:wisterya_sculk_grass', 'minecraft:sculk'],
    'radioactive_balsa_forest_tree': [f'{ARDA}:radioactive_sculk_grass_block', f'{ARDA}:radioactive_sculk'],
}
ARDA_SURFACE_PATCHES = ['sculk_vines', 'tall_sculk_grass', 'tall_sculk_mushroom', 'wisterya_tall_grass', 'black_birch_tall_grass',
                        'sculk_spawn_p', 'soul_sculk_spawn_p', 'radioactive_sculk_spawn_p', 'sculk_world_feature_1']
CALL_HEIGHTMAPPED = ['retrr', 'swsw', 'swampstrong']


def count_of(placement):
    for m in placement:
        if m['type'] == 'minecraft:count' and isinstance(m.get('count'), int):
            return m['count']
    return 1


def rarity_of(placement):
    for m in placement:
        if m['type'] == 'minecraft:rarity_filter':
            return m['chance']
    return None


def coel(count, rarity=None):
    out = []
    if rarity:
        out.append({'type': 'minecraft:rarity_filter', 'chance': rarity})
    out.append({'type': 'minecraft:count_on_every_layer', 'count': count})
    return out


def features():
    call_tag, arda_tag = f'#{ATS}:otherside/callfromthedepth', f'#{ATS}:otherside/sculks_of_arda'
    # 4a. Remove redundant generic ores (one budget per mineral and habitat: Deeper and Darker's sculk stone ores).
    d(ATS, 'forge/biome_modifier', 'otherside/remove_redundant_ores', {
        'type': 'forge:remove_features', 'biomes': [*ALL[4:]],
        'features': VANILLA_ORES + [f'{CALL}:{f}' for f in CALL_GENERIC_ORES] + [f'{ARDA}:{f}' for f in ARDA_GENERIC_ORES],
        'steps': ['surface_structures', 'underground_ores']})
    # 4b. Remove inert deepstone/deepslate deposits and roof-placed features (replaced below).
    d(ATS, 'forge/biome_modifier', 'otherside/remove_replaced_features', {
        'type': 'forge:remove_features', 'biomes': [*ALL[4:]],
        'features': [f'{CALL}:{f}' for f in CALL_RETARGETED] + [f'{ARDA}:{f}' for f in ARDA_RETARGETED]
                    + [f'{ARDA}:{f}' for f in ARDA_TREES] + [f'{ARDA}:{f}' for f in ARDA_SURFACE_PATCHES]
                    + [f'{CALL}:{f}' for f in CALL_HEIGHTMAPPED]
                    + [f'{ARDA}:wisterya_rock', f'{ARDA}:ancient_granite', f'{ARDA}:ancient_stone', f'{ARDA}:sculk_light'],
        'steps': STEPS})
    # 4c. Deeper and Darker's ordinary ores everywhere they were missing (same placed IDs, same step and order).
    hot = [f'{CALL}:deepmagma']
    d(ATS, 'forge/biome_modifier', 'otherside/add_sculk_stone_ores', {
        'type': 'forge:add_features', 'biomes': [b for b in ALL[4:] if b not in hot], 'step': 'underground_ores',
        'features': [f'{DD}:sculk_{o}' for o in DD_SCULK_ORES]})
    d(ATS, 'forge/biome_modifier', 'otherside/add_sculk_stone_ores_hot', {
        'type': 'forge:add_features', 'biomes': hot, 'step': 'underground_ores',
        'features': [f'{DD}:sculk_{o}' for o in DD_SCULK_ORES if o not in ('coal', 'iron', 'gold')]})

    # 4d. Call's distinctive deposits retargeted onto sculk stone, in the biomes and steps that had them.
    trace = json.loads((ROOT / 'evidence' / 'worldgen_trace_baseline.json').read_text())
    for name, (count, step) in CALL_RETARGETED.items():
        biomes = [b for b in ALL if any(f'{CALL}:{name}' in s for s in trace['final'][b])]
        cfg = upstream('callfromthedepth', CALL, 'worldgen/configured_feature', name)
        pl = upstream('callfromthedepth', CALL, 'worldgen/placed_feature', name)['placement']
        if cfg['type'] == 'minecraft:ore':
            extra = []
            for t in cfg['config']['targets']:
                tgt = t['target'].get('block') or t['target'].get('block_state', {}).get('Name')
                if tgt == f'{CALL}:deepstone':
                    extra.append({'target': OTHERSIDE_ROCK, 'state': t['state']})
            cfg['config']['targets'] = extra + [t for t in cfg['config']['targets']]
        else:  # netherrack_replace_blobs
            assert cfg['type'] == 'minecraft:netherrack_replace_blobs' and cfg['config']['target']['Name'] == f'{CALL}:deepstone'
            cfg['config']['target'] = {'Name': f'{DD}:sculk_stone'}
        if count is not None:
            pl = [dict(m, count=count) if m['type'] == 'minecraft:count' else m for m in pl]
        d(ATS, 'worldgen/configured_feature', f'otherside/call_{name}', cfg)
        d(ATS, 'worldgen/placed_feature', f'otherside/call_{name}', {'feature': f'{ATS}:otherside/call_{name}', 'placement': pl})
        d(ATS, 'forge/biome_modifier', f'otherside/call_{name}', {
            'type': 'forge:add_features', 'biomes': biomes, 'step': step, 'features': f'{ATS}:otherside/call_{name}'})

    # 4e. Arda's granulite host and sacred obsidian, as deposits in sculk stone. Upstream biome modifiers apply
    #     before this pack's, so within one step Arda's granulite ores would run before their host exists. The host
    #     is placed one step earlier (underground_structures); sculkerite, amethyst, ancient debris and ancient
    #     magma then find it during underground_ores.
    for name, (count, (lo, hi), size) in ARDA_RETARGETED.items():
        cfg = upstream('sculks_of_arda', ARDA, 'worldgen/configured_feature', name)
        cfg['config']['targets'] = [{'target': OTHERSIDE_ROCK, 'state': cfg['config']['targets'][0]['state']}]
        if size:
            cfg['config']['size'] = size
        d(ATS, 'worldgen/configured_feature', f'otherside/arda_{name}', cfg)
        d(ATS, 'worldgen/placed_feature', f'otherside/arda_{name}', {'feature': f'{ATS}:otherside/arda_{name}', 'placement': [
            {'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
            {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': lo}, 'max_inclusive': {'absolute': hi}}},
            {'type': 'minecraft:biome'}]})
    d(ATS, 'forge/biome_modifier', 'otherside/arda_deposits', {
        'type': 'forge:add_features', 'biomes': [f'{ARDA}:{b}' for b in ARDA_BIOMES], 'step': 'underground_structures',
        'features': [f'{ATS}:otherside/arda_{n}' for n in ARDA_RETARGETED]})
    # 4i. Vanilla's deep dark sculk patch (in Call's deepdepth/deepforest lists) places from the bottom to y=256.
    #     Above the Otherside roof it still "spreads" off the bedrock below and writes sculk sensors/shriekers into
    #     y=128, outside the 0-127 build range (block entities that fail to load). The Otherside copy uses the same
    #     configured feature, clamped to the dimension.
    patch_biomes = [b for b in ALL if any('minecraft:sculk_patch_deep_dark' in s for s in trace['final'][b])]
    d(ATS, 'worldgen/placed_feature', 'otherside/sculk_patch_deep_dark', {'feature': 'minecraft:sculk_patch_deep_dark', 'placement': [
        {'type': 'minecraft:count', 'count': 96}, {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': 1}, 'max_inclusive': {'absolute': 120}}},
        {'type': 'minecraft:biome'}]})
    d(ATS, 'forge/biome_modifier', 'otherside/remove_unclamped_sculk_patch', {
        'type': 'forge:remove_features', 'biomes': patch_biomes, 'features': 'minecraft:sculk_patch_deep_dark', 'steps': 'underground_ores'})
    d(ATS, 'forge/biome_modifier', 'otherside/add_clamped_sculk_patch', {
        'type': 'forge:add_features', 'biomes': patch_biomes, 'step': 'underground_ores', 'features': f'{ATS}:otherside/sculk_patch_deep_dark'})
    # 4h. Three upstream features are added to every biome in the game (forge:any). In the Otherside they stay in
    #     their own habitat: Call's swamp block in the swamps, Arda's granite walls and sculk eyes in Arda's biomes.
    #     This keeps hazards local and keeps a single feature order across all 21 biomes (upstream modifiers apply
    #     before this pack's, so a leaked feature would otherwise sit on both sides of the shared sculk stone ores).
    swamps = [f'{CALL}:skulkswamp', f'{CALL}:strongsculkswamp']
    d(ATS, 'forge/biome_modifier', 'otherside/localize_call_swamp_block', {
        'type': 'forge:remove_features', 'biomes': [b for b in ALL if b not in swamps],
        'features': f'{CALL}:swampblock', 'steps': 'underground_ores'})
    d(ATS, 'forge/biome_modifier', 'otherside/localize_arda_wall_features', {
        'type': 'forge:remove_features', 'biomes': [b for b in ALL if not b.startswith(ARDA)],
        'features': [f'{ARDA}:ancient_granite_wall', f'{ARDA}:sculk_eye_block'], 'steps': 'underground_ores'})

    # 4f. Cavern-safe copies of roof-placed vegetation: same configured feature, placed on every cave floor.
    # Trees: Arda's configured trees need 6-18 free blocks of trunk. TreeFeature skips a tree whose full height is
    # not free, so most cave floors would stay bare. The Otherside copies set the vanilla min_clipped_height on the
    # feature size: the trunk is shortened to the cave's headroom (never through the roof) down to that minimum.
    for tree, floors in ARDA_TREES.items():
        cfg = upstream('sculks_of_arda', ARDA, 'worldgen/configured_feature', tree)
        base = cfg['config']['trunk_placer']['base_height']
        cfg['config']['minimum_size']['min_clipped_height'] = max(3, min(base, 4))
        d(ATS, 'worldgen/configured_feature', f'otherside/arda_{tree}', cfg)
        pl = upstream('sculks_of_arda', ARDA, 'worldgen/placed_feature', tree)['placement']
        n = max(1, min(8, round(count_of(pl) / 2)))  # per cave layer; upstream counts are per surface column
        d(ATS, 'worldgen/placed_feature', f'otherside/arda_{tree}', {'feature': f'{ATS}:otherside/arda_{tree}', 'placement': coel(n) + [
            {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:all_of', 'predicates': [
                {'type': 'minecraft:matching_blocks', 'offset': [0, -1, 0], 'blocks': floors},
                {'type': 'minecraft:matching_blocks', 'offset': [0, 3, 0], 'blocks': AIRS}]}},
            {'type': 'minecraft:biome'}]})
    for patch in ARDA_SURFACE_PATCHES:
        pl = upstream('sculks_of_arda', ARDA, 'worldgen/placed_feature', patch)['placement']
        d(ATS, 'worldgen/placed_feature', f'otherside/arda_{patch}', {'feature': f'{ARDA}:{patch}',
            'placement': coel(max(1, min(3, count_of(pl))), rarity_of(pl)) + [{'type': 'minecraft:biome'}]})
    for f in CALL_HEIGHTMAPPED:
        pl = upstream('callfromthedepth', CALL, 'worldgen/placed_feature', f)['placement']
        d(ATS, 'worldgen/placed_feature', f'otherside/call_{f}', {'feature': f'{CALL}:{f}',
            'placement': coel(max(1, min(3, count_of(pl))), rarity_of(pl)) + [{'type': 'minecraft:biome'}]})
    # Re-add the cavern-safe copies only where the originals were (same step as originals: vegetal / surface).
    for prefix, names, ns, step in (('arda_', list(ARDA_TREES) + ARDA_SURFACE_PATCHES, ARDA, 'vegetal_decoration'),
                                    ('call_', CALL_HEIGHTMAPPED, CALL, None)):
        by_step = {}
        for n in names:
            biomes = [b for b in ALL if any(f'{ns}:{n}' in s for s in trace['final'][b])]
            if not biomes:
                continue
            st = step or next(STEPS[i] for b in biomes for i, s in enumerate(trace['final'][b]) if f'{ns}:{n}' in s)
            key = (st, tuple(biomes))
            by_step.setdefault(key, []).append(f'{ATS}:otherside/{prefix}{n}')
        for i, ((st, biomes), feats) in enumerate(sorted(by_step.items())):
            d(ATS, 'forge/biome_modifier', f'otherside/{prefix}cavern_{i:02d}', {
                'type': 'forge:add_features', 'biomes': list(biomes), 'step': st, 'features': feats})

    # 4g. Arda's wisterya rocks and tree, budgeted as vegetation instead of 3/4/7-chunk structures. Placed with
    #     Call from the Depths' template feature (a mandatory dependency) using Arda's installed templates.
    # Call's template feature rotates around the template corner, so a rotated 16-wide template can reach two chunks
    # out and its writes beyond the 3x3 generation window are dropped ("Detected setBlock in a far chunk"). The tree
    # (16x22x16) is therefore placed unrotated and centred; the small rocks rotate freely within one chunk.
    for name, template, count, rarity, off, rotate in (('wisterya_rock', 'wisteryarock1', 1, 2, [-3, 0, -3], True),
                                                       ('wisterya_rock_2', 'wisteryarock2', 1, 3, [-4, 0, -4], True),
                                                       ('wisterya_tree', 'wisa1', 1, 4, [-8, 0, -8], False)):
        d(ATS, 'worldgen/configured_feature', f'otherside/arda_{name}', {'type': f'{CALL}:structure_feature', 'config': {
            'structure': f'{ARDA}:{template}', 'random_rotation': rotate, 'random_mirror': False,
            'ignored_blocks': ['minecraft:structure_block', 'minecraft:structure_void', 'minecraft:air'], 'offset': off}})
        clearance = 22 if 'tree' in name else 6
        d(ATS, 'worldgen/placed_feature', f'otherside/arda_{name}', {'feature': f'{ATS}:otherside/arda_{name}', 'placement': coel(count, rarity) + [
            {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:all_of', 'predicates': [
                {'type': 'minecraft:matching_blocks', 'offset': [0, -1, 0], 'blocks': [f'{ARDA}:wisterya_sculk_grass', 'minecraft:sculk']},
                {'type': 'minecraft:matching_blocks', 'offset': [0, clearance, 0], 'blocks': AIRS}]}},
            {'type': 'minecraft:biome'}]})
    d(ATS, 'forge/biome_modifier', 'otherside/arda_wisterya_vegetation', {
        'type': 'forge:add_features', 'biomes': f'{ARDA}:wisterya_forest', 'step': 'vegetal_decoration',
        'features': [f'{ATS}:otherside/arda_{n}' for n in ('wisterya_rock', 'wisterya_rock_2', 'wisterya_tree')]})


# ---------------------------------------------------------------------------------------------------------------
# 5. Spawn ecology (additive and scoped to Otherside biomes; native lists stay as they were)
# ---------------------------------------------------------------------------------------------------------------
def spawn(t, w, lo, hi):
    return {'type': t, 'weight': w, 'minCount': lo, 'maxCount': hi}


def spawns():
    # Common native Otherside mobs across the landscape, at low weight next to each biome's own residents.
    d(ATS, 'forge/biome_modifier', 'otherside/spawns_native_otherside', {
        'type': 'forge:add_spawns', 'biomes': ALL[4:],
        'spawners': [spawn(f'{DD}:shattered', 4, 1, 2), spawn(f'{DD}:sculk_snapper', 3, 1, 2), spawn(f'{DD}:sculk_centipede', 2, 1, 2)]})
    # A small set of compatible neighbours in Deeper and Darker's biomes.
    for biome, spawners in ((f'{DD}:deeplands', [spawn(f'{ARDA}:sculk_creeper', 4, 1, 1), spawn(f'{ARDA}:sculk_skeleton', 4, 1, 2)]),
                            (f'{DD}:echoing_forest', [spawn(f'{ARDA}:sculk_fox', 5, 1, 2), spawn(f'{CALL}:riper', 3, 1, 1)]),
                            (f'{DD}:blooming_caverns', [spawn(f'{ARDA}:agile_slime', 4, 1, 2)]),
                            (f'{DD}:overcast_columns', [spawn(f'{CALL}:mushroom', 4, 1, 2), spawn(f'{ARDA}:sculk_ghost', 2, 1, 1)])):
        d(ATS, 'forge/biome_modifier', f'otherside/spawns_{biome.split(":")[1]}',
          {'type': 'forge:add_spawns', 'biomes': biome, 'spawners': spawners})
    # Call's deep_hunter spawn entry names an unregistered entity; the defaulted registry resolves it to a pig.
    d(ATS, 'forge/biome_modifier', 'otherside/remove_unregistered_spawn_fallback', {
        'type': 'forge:remove_spawns', 'biomes': [f'{CALL}:deepforest', f'{CALL}:deepdepth'], 'entity_types': 'minecraft:pig'})


# ---------------------------------------------------------------------------------------------------------------
# 6. Structures: same IDs, cavern placement adapter, habitat tags, spacing and exclusions
# ---------------------------------------------------------------------------------------------------------------
# id -> (habitat tags, terrain adaptation, cavern params, (spacing, separation) or None to keep, exclusion set or None)
STRUCTURES = {
    f'{CALL}:ancientaqueduct': (['temperate_woods', 'wet_decay'], 'beard_box', {'min_floor_y': 18, 'max_floor_y': 50}, None, None),
    f'{CALL}:ruined_ancientaqueduct': (['temperate_woods', 'wet_decay'], 'beard_box', {'min_floor_y': 18, 'max_floor_y': 50}, None, None),
    f'{CALL}:ancientcitadel': (['open_ground', 'temperate_woods', 'soul_and_heat'], 'beard_box', {'clearance': 24}, (56, 16), f'{CALL}:ancientprison'),
    f'{CALL}:ancientgates': (['open_ground'], 'beard_box', {}, None, None),
    f'{CALL}:ruinedancientgates': (['open_ground'], 'beard_box', {}, None, None),
    f'{CALL}:ancientlibrary': (['open_ground', 'wet_decay', 'soul_and_heat'], 'beard_box', {'clearance': 12}, None, None),
    f'{CALL}:ancientmotherstatue': (['open_ground', 'temperate_woods'], 'beard_box', {}, None, None),
    f'{CALL}:ancientportal': (['open_ground', 'wet_decay'], 'beard_box', {}, None, None),
    f'{CALL}:ancientprison': (['open_ground', 'soul_and_heat', 'wet_decay'], 'beard_box', {'clearance': 24}, (83, 25), None),
    f'{CALL}:ancientshrine': (['open_ground', 'temperate_woods', 'wet_decay'], 'beard_box', {}, None, None),
    f'{CALL}:ancienttower': (['open_ground', 'temperate_woods'], 'beard_box', {'clearance': 16}, None, None),
    f'{CALL}:deepvillage': (['open_ground', 'temperate_woods'], 'beard_box', {'clearance': 12}, None, None),
    # Boss landmarks: separate placements, deliberate minimum separation, exclusion zones between arenas.
    f'{CALL}:ancientsacrificialbastion': (['soul_and_heat', 'temperate_woods'], 'beard_box', {'clearance': 20}, (40, 16), f'{CALL}:depthstemple'),
    f'{CALL}:marbleforge': (['soul_and_heat'], 'beard_box', {'clearance': 20}, (40, 16), f'{CALL}:ancientsacrificialbastion'),
    f'{CALL}:depthstemple': (['soul_and_heat'], 'beard_box', {'clearance': 20}, (40, 16), f'{ARDA}:sculk_golem_boss_structure'),
    f'{ARDA}:sculk_golem_boss_structure': (['open_ground', 'temperate_woods'], 'beard_box', {'clearance': 16}, None, f'{ARDA}:shadow_hunter_structure'),
    f'{ARDA}:shadow_hunter_structure': (['temperate_woods', 'crystal_fungal_caverns'], 'beard_box', {'clearance': 16}, None, f'{ARDA}:radioactive_warden_structure'),
    # Single host biome (~4% of the mixed map): Arda's 72-chunk spacing put the nearest arena ~3.7 km out on the
    # test seed, so it gets a denser grid than the other two Arda arenas (evidence/locate_*.txt).
    f'{ARDA}:radioactive_warden_structure': ([f'{ARDA}:radioactive_balsa_forest'], 'beard_box', {'clearance': 16}, (36, 12), f'{CALL}:marbleforge'),
    # Arda exploration landmarks
    f'{ARDA}:b_house_spawn': (['open_ground', 'temperate_woods', 'crystal_fungal_caverns'], 'beard_box', {}, None, None),
    f'{ARDA}:sacred_obsidian_build': (['open_ground', 'temperate_woods', 'crystal_fungal_caverns'], 'beard_box', {}, (16, 5), None),
    f'{ARDA}:sculk_outpost': (['open_ground', 'temperate_woods', 'crystal_fungal_caverns'], 'beard_box', {'floor_offset': -2}, None, None),
    f'{ARDA}:sculk_ruined_portal_1': (['open_ground', 'temperate_woods', 'crystal_fungal_caverns'], 'beard_box', {}, None, None),
    f'{ARDA}:sculk_temple': (['open_ground', 'temperate_woods', 'crystal_fungal_caverns'], 'beard_box', {}, None, None),
}
EXCLUDED = ['minecraft:mineshaft', 'minecraft:mineshaft_mesa', 'minecraft:buried_treasure', 'minecraft:nether_fossil',
            'minecraft:monument', 'minecraft:ruined_portal_nether', f'{ARDA}:wisterya_rock_spawn', f'{ARDA}:wisterya_rock_2_spawn',
            f'{ARDA}:wisterya_tree_spawn']


def structures():
    for sid, (habitats, terrain, cavern, spacing, exclusion) in STRUCTURES.items():
        ns, path = sid.split(':')
        mod_dir = 'callfromthedepth' if ns == CALL else 'sculks_of_arda'
        s = upstream(mod_dir, ns, 'worldgen/structure', path)
        assert s['type'] == 'minecraft:jigsaw', sid
        orig = s['biomes']
        tags = [h if ':' in h else f'#{ATS}:habitat/{h}' for h in habitats]
        orig_list = [orig] if isinstance(orig, str) else orig
        d(ATS, 'tags/worldgen/biome', f'has_structure/{ns}/{path}', {'replace': False, 'values': opt_tag(tags + orig_list)})
        s['biomes'] = f'#{ATS}:has_structure/{ns}/{path}'
        s['type'] = f'{ATS}:cavern_jigsaw'
        s['terrain_adaptation'] = terrain
        s['otherside'] = dict({
            'min_floor_y': 18, 'max_floor_y': 80, 'clearance': 8, 'floor_offset': -1,
            'min_y': 6, 'max_y': 114, 'min_open_columns': 3, 'require_perimeter_open': True,
        }, **cavern)
        d(ns, 'worldgen/structure', path, s)
        if spacing or exclusion:
            ss = upstream(mod_dir, ns, 'worldgen/structure_set', path)
            if spacing:
                ss['placement']['spacing'], ss['placement']['separation'] = spacing
            if exclusion:
                ss['placement']['exclusion_zone'] = {'other_set': exclusion, 'chunk_count': 6}
            d(ns, 'worldgen/structure_set', path, ss)
        # Strip minecraft:air from block_ignore so template air carves solid sculk_stone/gloomslate rooms.
        pool_path = s['start_pool'].split(':')[1]
        pool = upstream(mod_dir, ns, 'worldgen/template_pool', pool_path)
        pool_changed = False
        for elem in pool.get('elements', []):
            el = elem.get('element', {})
            procs = el.get('processors')
            if isinstance(procs, dict):
                kept_procs = []
                for pr in procs.get('processors', []):
                    if pr.get('processor_type') == 'minecraft:block_ignore' and 'blocks' in pr:
                        filtered = [b for b in pr['blocks'] if b.get('Name') != 'minecraft:air']
                        if len(filtered) != len(pr['blocks']):
                            pr['blocks'] = filtered
                            pool_changed = True
                        if filtered:
                            kept_procs.append(pr)
                    else:
                        kept_procs.append(pr)
                procs['processors'] = kept_procs
        if sid == f'{ARDA}:sculk_golem_boss_structure':
            # The four verifiably empty supply barrels in the Sculk Golem arena receive a cross-mod supply table.
            pool['elements'][0]['element']['processors']['processors'].append(
                {'processor_type': f'{ATS}:fill_empty_container', 'block': 'minecraft:barrel', 'loot_table': f'{ATS}:chests/arda_golem_supplies'})
            pool_changed = True
        if pool_changed:
            d(ns, 'worldgen/template_pool', pool_path, pool)
    d(ATS, 'tags/worldgen/structure', 'excluded_from_otherside', {'replace': False, 'values': [{'id': e, 'required': False} for e in EXCLUDED]})


# ---------------------------------------------------------------------------------------------------------------
# 7. Recipes, tags, advancements, loot
# ---------------------------------------------------------------------------------------------------------------
def cfg_cond(option):
    return [{'type': f'{ATS}:config', 'option': option}]


def recipes():
    # The single key: diagonal tooth (upper right), heart (centre), handle (lower left). Same ID, same output.
    # The Heart of the Deep drops from every Warden (Deeper and Darker's warden_heart_from_warden modifier).
    d(CALL, 'recipes', 'depthkeycraft', {'type': 'minecraft:crafting_shaped', 'category': 'misc',
        'pattern': ['  T', ' B ', 'H  '],
        'key': {'T': {'item': f'{ARDA}:sculk_piece'}, 'B': {'item': f'{DD}:heart_of_the_deep'}, 'H': {'item': f'{CALL}:echoshardfragment'}},
        'result': {'item': f'{CALL}:depth', 'count': 1}})
    d(ATS, 'recipes', 'echo_shard_split', {'conditions': cfg_cond('echoShardSplit'), 'type': 'minecraft:crafting_shapeless',
        'category': 'misc', 'ingredients': [{'item': 'minecraft:echo_shard'}], 'result': {'item': f'{CALL}:echoshardfragment', 'count': 9}})
    d(ATS, 'recipes', 'alternative_soul_lamp', {'conditions': cfg_cond('alternativeSoulLamp'), 'type': 'minecraft:crafting_shaped',
        'category': 'equipment', 'pattern': ['NPN', 'DFD', 'NPN'],
        'key': {'N': {'item': 'minecraft:iron_nugget'}, 'P': {'item': f'{ARDA}:sculk_piece'}, 'D': {'item': f'{DD}:soul_dust'},
                'F': {'item': f'{CALL}:fullsoul'}},
        'result': {'item': f'{CALL}:soullight', 'count': 1}})
    d(ATS, 'recipes', 'mixed_marble_bricks', {'conditions': cfg_cond('mixedMasonry'), 'type': 'minecraft:crafting_shaped',
        'category': 'building', 'pattern': ['MG', 'GM'],
        'key': {'M': {'item': f'{CALL}:marble_block'}, 'G': {'item': f'{DD}:grime_brick'}},
        'result': {'item': f'{CALL}:marble_bricks', 'count': 1}})
    d(ATS, 'recipes', 'echo_reliquary', {'conditions': cfg_cond('echoReliquary'), 'type': 'minecraft:crafting_shapeless',
        'category': 'misc', 'ingredients': [{'item': f'{ARDA}:sculk_crystal'}, {'item': f'{DD}:soul_dust'}, {'item': f'{CALL}:echoshardfragment'}],
        'result': {'item': f'{ATS}:echo_reliquary', 'count': 1}})
    # Call's deepstone is legacy rock in the Otherside: one equal-value alternative input for its brick ingot.
    d(ATS, 'recipes', 'compat/depthbrick_from_cobbled_sculk_stone', {'type': 'minecraft:smelting', 'category': 'misc',
        'ingredient': {'item': f'{DD}:cobbled_sculk_stone'}, 'result': f'{CALL}:depthbrick', 'experience': 0.1, 'cookingtime': 200})
    # Arda's Sculk World igniter is retired (its dimension is removed): the recipe no longer loads.
    r = upstream('sculks_of_arda', ARDA, 'recipes', 'ancient_world_portal_igniter_craft')
    d(ARDA, 'recipes', 'ancient_world_portal_igniter_craft', dict({'conditions': [{'type': 'forge:false'}]}, **r))
    renewal_recipes()


# Boss renewal: each consumable key or lure is crafted from its own landmark's region, then finished by a distinct
# effort (kills, blast-furnace tempering, darkness). Arda's arenas regrow from dormant cores placed by the mod.
RENEWAL_RECIPES = {
    'hollow_agony_key': (['FGF', 'LSL', ' L '], {'F': f'{CALL}:echoshardfragment', 'G': 'minecraft:gold_ingot',
                                                 'L': f'{CALL}:lostsoulitem', 'S': f'{CALL}:fullsoul'}),
    'unforged_sorrow_key': ([' M ', 'MSM', ' H '], {'M': f'{CALL}:marble_gem', 'S': f'{CALL}:immemorialscrap',
                                                   'H': f'{CALL}:heatedstone'}),
    'dim_abyss_key': (['RLR', ' E ', ' L '], {'R': f'{CALL}:soulrose', 'L': f'{CALL}:lostsoulitem', 'E': 'minecraft:echo_shard'}),
    'echoing_lure': (['DBD', 'BEB', 'DBD'], {'D': f'{DD}:soul_dust', 'B': f'{DD}:sculk_bone', 'E': 'minecraft:echo_shard'}),
}
ATS_ITEMS = ['echo_reliquary', 'hollow_agony_key', 'unforged_sorrow_key', 'dim_abyss_key', 'echoing_lure',
             'dormant_golem_core', 'dormant_shadow_core', 'dormant_radioactive_core']
SORROW_BLAST_TICKS = 12000  # 10 minutes in a blast furnace: about 15 coal or 1.5 coal blocks of fuel


def renewal_recipes():
    for item, (pattern, key) in RENEWAL_RECIPES.items():
        d(ATS, 'recipes', f'renewal/{item}', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern,
            'key': {k: {'item': v} for k, v in key.items()}, 'result': {'item': f'{ATS}:{item}', 'count': 1}})
    d(ATS, 'recipes', 'renewal/sorrow_key_tempering', {'type': 'minecraft:blasting', 'category': 'misc',
        'ingredient': {'item': f'{ATS}:unforged_sorrow_key'}, 'result': f'{CALL}:sorrowkey', 'experience': 5.0,
        'cookingtime': SORROW_BLAST_TICKS})


# ---------------------------------------------------------------------------------------------------------------
# 7b. Conditional built-in compatibility packs (builtin_packs/<id>/, loaded only when target mods & flags apply)
# ---------------------------------------------------------------------------------------------------------------
def mod_loaded(modid, recipe):
    return dict({'conditions': [{'type': 'forge:mod_loaded', 'modid': modid}]}, **recipe)


def compat_packs_group1():
    def shapeless(ingredients, result, count=1):
        return {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                'ingredients': [{'item': i} for i in ingredients], 'result': {'item': result, 'count': count}}

    def chest_item(i, w, lo, hi):
        return {'type': 'minecraft:item', 'name': i, 'weight': w,
                'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]}

    # 1. Dungeons And Villages: Deeper and Darker
    pid = 'compat_dungeons_dd'
    bp_meta(pid, 'All the Sculk: Dungeons and Villages D&D cavern placement and regional supply rolls')
    dungeons_specs = [
        ('dungeon_deeperdarker_gloom', 'pv:dungeon_deeperdarker_gloom/centers', 116,
         [f'{DD}:overcast_columns', f'#{ATS}:habitat/wet_decay', f'{CALL}:deepdepth'],
         {'min_floor_y': 18, 'max_floor_y': 78, 'clearance': 14, 'floor_offset': -1, 'min_y': 6, 'max_y': 114,
          'min_open_columns': 3, 'require_perimeter_open': True},
         654367, 28, 14, f'{DD}:ancient_temple'),
        ('dungeon_deeperdarker_hard', 'pv:dungeon_deeperdarker_hard/centers', 116,
         [f'{DD}:blooming_caverns', f'#{ATS}:habitat/crystal_fungal_caverns'],
         {'min_floor_y': 18, 'max_floor_y': 80, 'clearance': 10, 'floor_offset': -1, 'min_y': 6, 'max_y': 114,
          'min_open_columns': 3, 'require_perimeter_open': True},
         78423248, 26, 12, 'pv:dungeon_deeperdarker_sculk'),
        ('dungeon_deeperdarker_sculk', 'pv:dungeon_deeperdarker_sculk/centers', 116,
         [f'{DD}:blooming_caverns', f'#{ATS}:habitat/open_ground'],
         {'min_floor_y': 18, 'max_floor_y': 76, 'clearance': 16, 'floor_offset': -1, 'min_y': 6, 'max_y': 114,
          'min_open_columns': 3, 'require_perimeter_open': True},
         48645418, 32, 16, f'{DD}:ancient_temple'),
        ('village_deeperdarker_echoing', 'pv:village_deeperdarker_echoing/centers', 40,
         [f'{DD}:echoing_forest', f'#{ATS}:habitat/temperate_woods'],
         {'min_floor_y': 18, 'max_floor_y': 80, 'clearance': 12, 'floor_offset': -1, 'min_y': 6, 'max_y': 114,
          'min_open_columns': 3, 'require_perimeter_open': True},
         5373248, 56, 28, f'{CALL}:deepvillage'),
    ]
    for name, pool, max_dist, biomes, cavern, salt, spacing, sep, excl in dungeons_specs:
        bp(pid, ATS, 'tags/worldgen/biome', f'has_structure/pv/{name}', {'replace': False, 'values': opt_tag(biomes)})
        bp(pid, 'pv', 'worldgen/structure', name, {
            'type': f'{ATS}:cavern_jigsaw',
            'biomes': f'#{ATS}:has_structure/pv/{name}',
            'step': 'surface_structures',
            'spawn_overrides': {},
            'terrain_adaptation': 'beard_box',
            'start_pool': pool,
            'size': 7,
            'start_height': {'absolute': 64},
            'max_distance_from_center': max_dist,
            'use_expansion_hack': False,
            'otherside': cavern,
        })
        bp(pid, 'pv', 'worldgen/structure_set', name, {
            'structures': [{'structure': f'pv:{name}', 'weight': 1}],
            'placement': {
                'type': 'minecraft:random_spread', 'salt': salt, 'spacing': spacing, 'separation': sep,
                'exclusion_zone': {'other_set': excl, 'chunk_count': 6},
            },
        })
    bp(pid, ATS, 'loot_tables', 'compat/dungeons_regional_supply', {
        'type': 'minecraft:chest',
        'pools': [{'rolls': 1, 'entries': [
            chest_item(f'{CALL}:marble_block', 3, 2, 4),
            chest_item(f'{ARDA}:black_birch_planks', 3, 2, 6),
            chest_item(f'{DD}:echo_planks', 3, 2, 6),
            chest_item(f'{CALL}:jawsappleeat', 2, 1, 2),
            chest_item('minecraft:torch', 2, 3, 8),
        ]}],
    })
    dung_glm = []
    for key, target in (('gloom', 'pv:dungeon/gloom_dungeon'), ('hard', 'pv:dungeon/hard_dungeon'), ('sculk', 'pv:dungeon/sculk_dungeon')):
        mod_path = f'compat/dungeons_{key}_supply'
        bp(pid, ATS, 'loot_modifiers', mod_path, {
            'type': f'{ATS}:add_table',
            'conditions': [{'condition': 'forge:loot_table_id', 'loot_table_id': target}],
            'table': f'{ATS}:compat/dungeons_regional_supply',
            'chance_config': 'dungeons_regional_supply',
        })
        dung_glm.append(f'{ATS}:{mod_path}')
    bp(pid, 'forge', 'loot_modifiers', 'global_loot_modifiers', {'replace': False, 'entries': dung_glm})

    # 2. Resonant Synthesis
    pid = 'compat_resonant_synthesis'
    bp_meta(pid, 'All the Sculk: Resonant Synthesis substrate ore extension and Create recipe guards')
    rs_recipes = [
        ('crafting/deeper_alloy', {'type': 'minecraft:crafting_shaped', 'category': 'misc',
            'key': {'S': {'item': 'minecraft:sculk'}, 'N': {'item': f'{RS}:nugget_of_the_deeper'}},
            'pattern': ['SN', 'NS'], 'result': {'item': f'{RS}:deeper_alloy', 'count': 1}}),
        ('crafting/deeper_shaft', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['A', 'A'],
            'key': {'A': {'item': f'{RS}:deeper_alloy'}}, 'result': {'item': f'{RS}:deeper_shaft', 'count': 8}}),
        ('crafting/deeper_cogwheel', shapeless([f'{RS}:deeper_shaft', f'{DD}:echo_planks'], f'{RS}:deeper_cogwheel')),
        ('crafting/deeper_large_cogwheel', shapeless([f'{RS}:deeper_cogwheel', f'{DD}:echo_planks'], f'{RS}:deeper_large_cogwheel')),
        ('crafting/deeper_large_cogwheel_from_shaft',
            shapeless([f'{RS}:deeper_shaft', f'{DD}:echo_planks', f'{DD}:echo_planks'], f'{RS}:deeper_large_cogwheel')),
        ('crafting/deeper_press', {'type': 'minecraft:crafting_shaped', 'pattern': ['S', 'C', 'B'],
            'key': {'S': {'item': f'{RS}:deeper_shaft'}, 'C': {'item': f'{RS}:deeper_casing'},
                    'B': {'item': f'{RS}:block_of_the_deeper'}},
            'result': {'item': f'{RS}:deeper_press', 'count': 1}}),
        ('crafting/otherside_tank', {'type': 'minecraft:crafting_shaped', 'pattern': ['P', 'T', 'P'],
            'key': {'P': {'item': f'{RS}:otherside_sheet'}, 'T': {'item': 'create:fluid_tank'}},
            'result': {'item': f'{RS}:otherside_tank', 'count': 1}}),
    ]
    for path, rec in rs_recipes:
        bp(pid, RS, 'recipes', path, mod_loaded('create', rec))
    resonant_host_biomes = [
        f'{CALL}:deepdepth', f'{CALL}:deepforest', f'{CALL}:deepamethistforest', f'{CALL}:deeprot',
        f'{CALL}:skulkswamp', f'{CALL}:strongsculkswamp',
        f'{ARDA}:sculk_plains', f'{ARDA}:sculk_deserts', f'{ARDA}:black_birch_forest',
        f'{ARDA}:sculk_woods', f'{ARDA}:wisterya_forest', f'{ARDA}:mushroom_sculk_forest',
    ]
    bp(pid, ATS, 'forge/biome_modifier', 'z_compat/resonant_otherside_ores', {
        'type': 'forge:add_features',
        'biomes': resonant_host_biomes,
        'features': [f'{RS}:otherside_sculk_ore', f'{RS}:sculk_stone_otherside_ore'],
        'step': 'underground_ores',
    })

    # 3. Deeper and Darker: Spellbooks
    pid = 'compat_spellbooks'
    bp_meta(pid, 'All the Sculk: Spellbooks Otherside Forgotten Portal cavern placement and Call library hint')
    bp(pid, 'darkermagic', 'tags/worldgen/biome', 'has_structure/forgotten_portal', {
        'replace': False,
        'values': opt_tag([f'{DD}:deeplands', f'#{ATS}:habitat/open_ground', f'#{ATS}:habitat/crystal_fungal_caverns']),
    })
    bp(pid, 'darkermagic', 'worldgen/structure', 'forgotten_portal', {
        'type': f'{ATS}:cavern_jigsaw',
        'start_pool': 'darkermagic:forgotten_portal/start_pool',
        'size': 2,
        'max_distance_from_center': 80,
        'biomes': '#darkermagic:has_structure/forgotten_portal',
        'step': 'underground_structures',
        'terrain_adaptation': 'beard_box',
        'start_height': {'type': 'minecraft:uniform', 'min_inclusive': {'above_bottom': 18}, 'max_inclusive': {'above_bottom': 95}},
        'use_expansion_hack': False,
        'spawn_overrides': {},
        'otherside': {'min_floor_y': 18, 'max_floor_y': 84, 'clearance': 10, 'floor_offset': -1,
                      'min_y': 6, 'max_y': 114, 'min_open_columns': 3, 'require_perimeter_open': True},
    })
    bp(pid, 'darkermagic', 'worldgen/structure_set', 'forgotten_portal', {
        'structures': [{'structure': 'darkermagic:forgotten_portal', 'weight': 1}],
        'placement': {
            'type': 'minecraft:random_spread', 'salt': 1642136474, 'spacing': 30, 'separation': 12,
            'exclusion_zone': {'other_set': f'{DD}:ancient_temple', 'chunk_count': 6},
        },
    })
    bp(pid, ATS, 'advancements', 'compat/spellbooks_library_hint', {
        'parent': f'{ATS}:route/enter_otherside',
        'display': {
            'icon': {'item': 'darkermagic:mage_journal'},
            'title': {'translate': f'advancements.{ATS}.compat.spellbooks_library_hint.title'},
            'description': {'translate': f'advancements.{ATS}.compat.spellbooks_library_hint.description'},
            'frame': 'goal', 'show_toast': True, 'announce_to_chat': True, 'hidden': False,
        },
        'criteria': {
            'in_library': {
                'trigger': 'minecraft:location',
                'conditions': {'player': [{'condition': 'minecraft:entity_properties', 'entity': 'this',
                    'predicate': {'location': {'dimension': f'{DD}:otherside', 'structure': f'{CALL}:ancientlibrary'}}}]},
            }
        },
    })

    # 4. Deeper and Darker to Cataclysm Progression + optional tool dependency guards
    pid = 'compat_cataclysm_progression'
    bp_meta(pid, 'All the Sculk: Cataclysm Progression optional tool dependency guards')
    for tool in ('axe', 'hoe', 'pickaxe', 'shovel'):
        bp(pid, DDC, 'recipes', f'ignitium{tool}', mod_loaded('cataclysm_tools', {
            'type': 'minecraft:smithing_transform',
            'template': {'item': 'cataclysm:ignitium_upgrade_smithing_template'},
            'base': {'item': f'{DD}:warden_{tool}'},
            'addition': {'item': 'cataclysm:ignitium_ingot'},
            'result': {'item': f'cataclysm_tools:ignitium_{tool}'},
        }))
    # cataclysm_tools 2.0.0 omits cataclysm_tools:ignitium_sword; disable upstream's broken ignitiumsword recipe cleanly.
    bp(pid, DDC, 'recipes', 'ignitiumsword', {'conditions': [{'type': 'forge:false'}]})
    for tool in ('axe', 'hoe', 'pickaxe', 'shovel', 'sword'):
        bp(pid, DDC, 'recipes', f'altignitium{tool}', mod_loaded('cataclysm_weaponery', {
            'type': 'minecraft:smithing_transform',
            'template': {'item': 'cataclysm:ignitium_upgrade_smithing_template'},
            'base': {'item': f'{DD}:warden_{tool}'},
            'addition': {'item': 'cataclysm:ignitium_ingot'},
            'result': {'item': f'cataclysm_weaponery:ignitium_{tool}'},
        }))

    pid = 'compat_cataclysm_netherite_removal'
    bp_meta(pid, 'All the Sculk: deterministic removal of direct Netherite to Ignitium/Cursium bypass recipes')
    disabled = {'conditions': [{'type': 'forge:false'}]}
    for mat in ('cursium', 'ignitium'):
        for piece in ('boots', 'chestplate', 'helmet', 'leggings'):
            bp(pid, 'cataclysm', 'recipes', f'smithing/{mat}_{piece}', disabled)
    for tool in ('axe', 'hoe', 'pickaxe', 'shovel', 'sword'):
        bp(pid, 'cataclysm_tools', 'recipes', f'ignitium_{tool}', disabled)
        bp(pid, 'cataclysm_weaponery', 'recipes', f'ignitium_{tool}_recipe', disabled)
    for tool in ('axe', 'hoe', 'pickaxe', 'shovel'):
        bp(pid, 'cataclysm_tools', 'recipes', f'ignitium_{tool}_recipe', disabled)

    # 5. Deeper and Darker Delight
    pid = 'compat_delight'
    bp_meta(pid, 'All the Sculk: Deeper and Darker Delight regional kitchen supplies and marrow trail')
    bp(pid, ATS, 'loot_tables', 'compat/delight_kitchen_supplies', {
        'type': 'minecraft:chest',
        'pools': [{'rolls': 1, 'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.45}], 'entries': [
            chest_item('deeperdelight:sculk_marrow', 4, 1, 2),
            chest_item('deeperdelight:gloomy_cactus_flesh', 4, 1, 3),
            chest_item('deeperdelight:soul_salt', 3, 1, 3),
            chest_item('deeperdelight:echo_bark', 3, 1, 3),
            chest_item(f'{DD}:glowing_roots', 3, 1, 3),
            chest_item('deeperdelight:silent_bone_broth', 1, 1, 1),
        ]}],
    })
    delight_glm = []
    for key, target in (('call_village_kitchen', 'minecraft:chests/rare'),
                        ('sculk_dungeon_kitchen', 'pv:dungeon/sculk_dungeon'),
                        ('gloom_dungeon_kitchen', 'pv:dungeon/gloom_dungeon')):
        mod_path = f'compat/delight_{key}'
        bp(pid, ATS, 'loot_modifiers', mod_path, {
            'type': f'{ATS}:add_table',
            'conditions': [{'condition': 'forge:loot_table_id', 'loot_table_id': target}],
            'table': f'{ATS}:compat/delight_kitchen_supplies',
        })
        delight_glm.append(f'{ATS}:{mod_path}')
    bp(pid, 'forge', 'loot_modifiers', 'global_loot_modifiers', {'replace': False, 'entries': delight_glm})
    bp(pid, ATS, 'advancements', 'compat/delight_marrow_trail', {
        'parent': f'{ATS}:route/enter_otherside',
        'display': {
            'icon': {'item': 'deeperdelight:sculk_marrow'},
            'title': {'translate': f'advancements.{ATS}.compat.delight_marrow_trail.title'},
            'description': {'translate': f'advancements.{ATS}.compat.delight_marrow_trail.description'},
            'frame': 'task', 'show_toast': True, 'announce_to_chat': True, 'hidden': False,
        },
        'criteria': has_any([f'{DD}:sculk_bone']),
    })

    # 7. EMC for Deeper and Darker progression guard
    pid = 'compat_emc_guard'
    bp_meta(pid, 'All the Sculk: ProjectE progression protection preserving ordinary D&D materials')
    ordinary_dd_emc = {
        f'{DD}:echo_soil': 1, f'{DD}:cobbled_gloomslate': 2, f'{DD}:cobbled_sculk_stone': 2,
        f'{DD}:blooming_sculk_stone': 4, f'{DD}:gloomy_grass': 1, f'{DD}:glowing_grass': 1,
        f'{DD}:glowing_roots': 1, f'{DD}:sculk_tendrils': 4, f'{DD}:sculk_vines': 4,
        f'{DD}:gloomy_sculk': 16, f'{DD}:gloomy_geyser': 16, f'{DD}:bloom_berries': 16,
        f'{DD}:glowing_flowers': 16, f'{DD}:ice_lily': 16, f'{DD}:gloomy_cactus': 16,
        f'{DD}:blooming_moss_block': 12, f'{DD}:sculk_gleam': 8, f'{DD}:grime_ball': 16,
        f'{DD}:sculk_bone': 144, f'{DD}:soul_dust': 192, f'{DD}:crystallized_amber': 32,
        f'{DD}:sculk_jaw': 64, f'{DD}:sculk_transmitter': 512, f'{DD}:soul_crystal': 512,
        f'{DD}:resonarium': 768, f'{DD}:warden_carapace': 1024, f'{DD}:blooming_stem': 32,
        f'{DD}:stripped_blooming_stem': 32, f'{DD}:echo_log': 32, f'{DD}:stripped_echo_log': 32,
    }
    bp(pid, DD, 'pe_custom_conversions', 'deeperdarker_default', {
        'replace': True,
        'comment': 'All the Sculk PROTECTED EMC policy: keeps ordinary D&D material values and removes progression skips (Heart, Ancient Vase, Warden template).',
        'values': {'before': ordinary_dd_emc},
    })
    protected_free = {
        f'{DD}:heart_of_the_deep': 'free',
        f'{CALL}:depth': 'free',
        f'{ARDA}:sculk_world': 'free',
        f'{ARDA}:sculk_piece': 'free',
        f'{CALL}:echoshardfragment': 'free',
        f'{DD}:warden_upgrade_smithing_template': 'free',
        f'{DD}:ancient_vase': 'free',
        f'{CALL}:agonykey': 'free',
        f'{CALL}:sorrowkey': 'free',
        f'{CALL}:abysskey': 'free',
        f'{ATS}:hollow_agony_key': 'free',
        f'{ATS}:unforged_sorrow_key': 'free',
        f'{ATS}:dim_abyss_key': 'free',
        f'{ATS}:echoing_lure': 'free',
        f'{ATS}:golem_core': 'free',
        f'{ATS}:shadow_core': 'free',
        f'{ATS}:radioactive_core': 'free',
        f'{ARDA}:sculk_golem_spawner': 'free',
        f'{ARDA}:shadow_hunter_spawner': 'free',
        f'{ARDA}:radioactive_warden_spawner': 'free',
        'minecraft:spawner': 'free',
    }
    bp(pid, ATS, 'pe_custom_conversions', 'progression_guard', {
        'replace': True,
        'comment': 'Zeroes progression-skipping stacks after inheritance under ATS PROTECTED policy.',
        'values': {'after': protected_free},
    })


def compat_packs_group2():
    def item(i, w, lo, hi):
        return {'type': 'minecraft:item', 'name': i, 'weight': w,
                'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]}

    # 8. Deep Dark: Regrowth (strip forge:any Overworld-only features from Otherside + non-spreading ecological supply bridge)
    pid = 'compat_regrowth_ecology'
    bp_meta(pid, 'All the Sculk: Deep Dark Regrowth Otherside compatibility and non-spreading ecological supply bridge')
    regrowth_ns = 'deep_dark_regrowth'
    bp(pid, ATS, 'forge/biome_modifier', 'z_compat/regrowth_strip_otherside_ores', {
        'type': 'forge:remove_features',
        'biomes': f'#{ATS}:otherside',
        'steps': 'underground_ores',
        'features': [f'{regrowth_ns}:{f}' for f in (
            'corrupted_combusted_soul_crystal_block', 'corrupted_deepslate', 'enlightened_deepslate',
            'fake_sculk_sensor', 'fluorescent_moss', 'galm_hole', 'overloaded_sculk',
            'sculk_biter', 'sculk_ribs', 'sculk_ribs_medium', 'sculk_ribs_small', 'sculk_soil',
        )],
    })
    bp(pid, ATS, 'forge/biome_modifier', 'z_compat/regrowth_strip_otherside_structures', {
        'type': 'forge:remove_features',
        'biomes': f'#{ATS}:otherside',
        'steps': 'underground_structures',
        'features': [f'{regrowth_ns}:{f}' for f in (
            'creeper_structure_remnants', 'illager_structure_remnants', 'time_capsule_chamber',
            'warden_structure_remnants', 'wither_structure_remnants',
        )],
    })
    bp(pid, ATS, 'forge/biome_modifier', 'z_compat/regrowth_strip_otherside_vegetal', {
        'type': 'forge:remove_features',
        'biomes': f'#{ATS}:otherside',
        'steps': 'vegetal_decoration',
        'features': [f'{regrowth_ns}:{f}' for f in (
            'apatine_plant', 'exxo_growth', 'fernus', 'galm_fang',
            'galm_traps_spawner', 'galm_traps_spawner_2', 'galm_traps_spawner_3',
            'galm_traps_spawner_4', 'galm_traps_spawner_5', 'galm_traps_spawner_6',
            'galmium', 'galmium_bush', 'galmium_claws', 'galmium_sprouts', 'galmium_sprouts_2',
            'infected_mushroom', 'large_fernus', 'large_galm_fang', 'large_infected_mushroom',
            'long_sculk_tendril', 'pulse_flower', 'sculk_sprouts', 'sculk_tendril',
            'sculk_traps_spawner', 'sculk_traps_spawner_2', 'sculk_traps_spawner_3',
            'sculk_traps_spawner_4', 'sculk_traps_spawner_5', 'sculk_traps_spawner_6',
            'short_infected_mushroom', 'soul_crystal', 'spectating_galmium', 'spiky_galmium', 'vilethorn',
        )],
    })
    bp(pid, ATS, 'loot_tables', 'compat/regrowth_ecological_collectibles', {
        'type': 'minecraft:chest',
        'pools': [{'rolls': 1, 'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.25}], 'entries': [
            item('deep_dark_regrowth:ghost_flowers', 3, 1, 2),
            item('deep_dark_regrowth:phantasmal_flower', 3, 1, 2),
            item('deep_dark_regrowth:fluorescent_moss', 3, 1, 3),
            item('deep_dark_regrowth:mossy_fluorite', 2, 1, 2),
        ]}],
    })
    regrowth_glm = []
    for key, target in (('library_collectibles', 'minecraft:chests/library_1'),
                        ('fountain_collectibles', f'{DD}:chests/ancient_temple_fountain')):
        mod_path = f'compat/regrowth_{key}'
        bp(pid, ATS, 'loot_modifiers', mod_path, {
            'type': f'{ATS}:add_table',
            'conditions': [{'condition': 'forge:loot_table_id', 'loot_table_id': target}],
            'table': f'{ATS}:compat/regrowth_ecological_collectibles',
            'chance_config': 'regrowth_ecological_bridge',
        })
        regrowth_glm.append(f'{ATS}:{mod_path}')
    bp(pid, 'forge', 'loot_modifiers', 'global_loot_modifiers', {'replace': False, 'entries': regrowth_glm})

    # 9. Create: Deep Dark (conditional lossless 9 fragments -> 1 shard Create compacting bridge)
    pid = 'compat_create_deep_dark'
    bp_meta(pid, 'All the Sculk: Create Deep Dark conditional lossless fragment compacting')
    bp(pid, ATS, 'recipes', 'compat/compact_echo_shard_from_fragments', {
        'conditions': [
            {'type': 'forge:mod_loaded', 'modid': 'create'},
            {'type': 'allthesculk:config', 'option': 'echoShardSplit'},
        ],
        'type': 'create:compacting',
        'ingredients': [{'item': f'{CALL}:echoshardfragment'} for _ in range(9)],
        'results': [{'item': 'minecraft:echo_shard', 'count': 1}],
    })

    # 11. Sculk Horde (essential structure protection + explicit sculk faction entity tag)
    pid = 'compat_sculk_horde'
    bp_meta(pid, 'All the Sculk: Sculk Horde portal/altar protection and integrated entity faction tag')
    protected_blocks = [
        'minecraft:reinforced_deepslate',
        f'{DD}:otherside_portal',
        f'{CALL}:depth_portal',
        f'{ARDA}:sculk_world_portal',
        f'{DD}:ancient_vase',
        f'{CALL}:stone_of_sacrificial',
        f'{CALL}:corruptedstone',
        f'{CALL}:darkstone',
        f'{ARDA}:sculk_golem_spawner',
        f'{ARDA}:shadow_hunter_spawner',
        f'{ARDA}:radioactive_warden_spawner',
        f'{ATS}:dormant_golem_core',
        f'{ATS}:dormant_shadow_core',
        f'{ATS}:dormant_radioactive_core',
    ]
    bp(pid, 'sculkhorde', 'tags/blocks', 'not_infestable', {'replace': False, 'values': opt_tag(protected_blocks)})
    horde_allies = (
        [f'{DD}:{e}' for e in ('angler_fish', 'sculk_centipede', 'sculk_leech', 'sculk_snapper',
                               'shattered', 'shriek_worm', 'sludge', 'stalker')]
        + [f'{CALL}:{e}' for e in ('agonysoul', 'citadelguardian', 'deepdarkestspawn', 'deepdarkestspwansecondphase',
                                   'injured_ancient_guard', 'jaws', 'mushroom', 'riper', 'roteater', 'rotwalker',
                                   'screamer', 'seeker', 'tentacle', 'tentacleofalientation',
                                   'tentacleofblindness', 'tentacleofdespair', 'tentacleofvenom')]
        + [f'{ARDA}:{e}' for e in ('agile_slime', 'radioactive_warden', 'sculk_boss_1_t', 'sculk_creaking',
                                   'sculk_creeper', 'sculk_enderman', 'sculk_fish', 'sculk_fox', 'sculk_ghost',
                                   'sculk_skeleton', 'shadow_hunter', 'tiny_agile_slime')]
    )
    bp(pid, ATS, 'tags/entity_types', 'sculk_horde_allies', {'replace': False, 'values': opt_tag(horde_allies)})


def compat_packs_group3():
    bdd = 'beyond_deepest_dark'

    # 15a. Echo recipe collision guard (active whenever beyond_deepest_dark is loaded, unmerged or merged):
    # Keeps 1 echo_shard -> 9 echoshardfragment intact and preserves lossless 1 echoshardfragment -> 1 echonugget.
    rpid = 'compat_beyond_deepest_dark_recipes'
    bp_meta(rpid, 'All the Sculk: resolve Echo Shard split collision with Beyond Deepest Dark')
    bp(rpid, bdd, 'recipes', 'echonuggetcraft', {
        'conditions': cfg_cond('echoShardSplit'),
        'type': 'minecraft:crafting_shapeless',
        'category': 'misc',
        'ingredients': [{'item': f'{CALL}:echoshardfragment'}],
        'result': {'item': f'{bdd}:echonugget', 'count': 1},
    })
    bp(rpid, ATS, 'recipes', 'compat/beyond_echonugget_from_shard_fallback', {
        'conditions': [{'type': 'forge:not', 'value': cfg_cond('echoShardSplit')[0]}],
        'type': 'minecraft:crafting_shapeless',
        'category': 'misc',
        'ingredients': [{'item': 'minecraft:echo_shard'}],
        'result': {'item': f'{bdd}:echonugget', 'count': 9},
    })

    # 15b. Beyond Deepest Dark: opt-in merged Otherside expansion (27 biomes, zero reads from .extract/optional/)
    pid = 'compat_beyond_deepest_dark_merged'
    bp_meta(pid, 'All the Sculk: opt-in Beyond Deepest Dark Otherside expansion (27 biomes)')

    bdd_biomes = ['darkwaters', 'deepabyss', 'echocaverns', 'forgottenvalley', 'frozendepths', 'quietwoods']
    bdd_all = [f'{bdd}:{b}' for b in bdd_biomes]

    # Biome and habitat tags
    bp(pid, ATS, 'tags/worldgen/biome', 'otherside', {'replace': False, 'values': opt_tag(bdd_all)})
    bp(pid, ATS, 'tags/worldgen/biome', f'otherside/{bdd}', {'replace': False, 'values': opt_tag(bdd_all)})
    bdd_habitats = {
        'open_ground': [f'{bdd}:deepabyss'],
        'temperate_woods': [f'{bdd}:quietwoods'],
        'crystal_fungal_caverns': [f'{bdd}:echocaverns', f'{bdd}:frozendepths'],
        'wet_decay': [f'{bdd}:darkwaters', f'{bdd}:forgottenvalley'],
    }
    for hab, vals in bdd_habitats.items():
        bp(pid, ATS, 'tags/worldgen/biome', f'habitat/{hab}', {'replace': False, 'values': opt_tag(vals)})

    # Block protection, carvers, structure locator target, and Sculk Horde ally integration
    bp(pid, ATS, 'tags/worldgen/structure', 'beyond_ancient_tomb',
       {'replace': False, 'values': opt_tag([f'{bdd}:ancienttomb'])})
    bp(pid, ATS, 'tags/blocks', 'portal_protected', {'replace': False, 'values': opt_tag([
        f'{bdd}:sacrificialtable', f'{bdd}:ancientbinderstone', f'{bdd}:ancientblindnessstone', f'{bdd}:ancientvibrationstone',
    ])})
    bp(pid, 'sculkhorde', 'tags/blocks', 'not_infestable', {'replace': False, 'values': opt_tag([
        f'{bdd}:sacrificialtable', f'{bdd}:ancientbinderstone', f'{bdd}:ancientblindnessstone', f'{bdd}:ancientvibrationstone',
    ])})
    bp(pid, DD, 'tags/blocks', 'otherside_carver_replaceables', {'replace': False, 'values': opt_tag([
        f'{bdd}:petrifiedsculk', f'{bdd}:darkwetsculk', f'{bdd}:quietmossstone', f'{bdd}:quietstone',
        f'{bdd}:sculkmossmud', f'{bdd}:sculkmud', f'{bdd}:frozensculk', f'{bdd}:echostone',
        f'{bdd}:fadedsculk', f'{bdd}:mutesculk', 'minecraft:ice',
    ])})
    bp(pid, ATS, 'tags/entity_types', 'sculk_horde_allies', {'replace': False, 'values': opt_tag([
        f'{bdd}:{e}' for e in (
            'attractor', 'fadedwarden', 'outlander', 'sculkhound', 'sculkjellyfish',
            'ancientsculkjellyfish', 'frozensculkjellyfish', 'sculkfrog', 'sculkserpent',
            'leper', 'ancientcustodian',
        )
    ])})

    # Deterministic 6x5 (30-cell) 27-biome climate grid extending the unmerged 5x5 grid cleanly
    t6_bounds = [-2.0, -0.3608, -0.1607, 0.0, 0.1607, 0.3608, 2.0]
    grid_merged = [
        [f'{bdd}:frozendepths', f'{CALL}:lostsoulsbiome', f'{DD}:deeplands', f'{ARDA}:sculk_deserts', f'{DD}:overcast_columns', f'{CALL}:deepmagma'],
        [f'{ARDA}:soul_sculk_plains', f'{CALL}:deepdepth', f'{bdd}:deepabyss', f'{ARDA}:sculk_plains', f'{DD}:deeplands', f'{bdd}:echocaverns'],
        [f'{CALL}:forgottenforest', f'{DD}:blooming_caverns', f'{ARDA}:black_birch_forest', f'{CALL}:deepforest', f'{bdd}:quietwoods', f'{CALL}:deeprot'],
        [f'{ARDA}:mushroom_sculk_forest', f'{CALL}:deepamethistforest', f'{DD}:echoing_forest', f'{bdd}:forgottenvalley', f'{ARDA}:sculk_woods', f'{ARDA}:radioactive_balsa_forest'],
        [f'{DD}:blooming_caverns', f'{ARDA}:wisterya_forest', f'{CALL}:skulkswamp', f'{bdd}:darkwaters', f'{DD}:echoing_forest', f'{CALL}:strongsculkswamp'],
    ]
    assert sorted(set(sum(grid_merged, []))) == sorted(ALL + bdd_all), 'merged climate grid must cover all 27 biomes'
    entries = []
    for r, row in enumerate(grid_merged):
        for c, biome in enumerate(row):
            entries.append({'biome': biome, 'parameters': {
                'temperature': [t6_bounds[c], t6_bounds[c + 1]], 'humidity': [H_BOUNDS[r], H_BOUNDS[r + 1]],
                'continentalness': 0.0, 'erosion': 0.0, 'depth': 0.0, 'weirdness': 0.0, 'offset': 0.0}})
    merged_dim = upstream('deeperdarker', DD, 'dimension', 'otherside')
    merged_dim['generator']['biome_source'] = {'type': 'minecraft:multi_noise', 'biomes': entries}
    bp(pid, DD, 'dimension', 'otherside', merged_dim)

    bdd_surfaces = [
        (f'{bdd}:echocaverns', (f'{bdd}:petrifiedsculk', f'{bdd}:petrifiedsculk')),
        (f'{bdd}:darkwaters', (f'{bdd}:darkwetsculk', f'{bdd}:darkwetsculk')),
        (f'{bdd}:quietwoods', (f'{bdd}:quietmossstone', f'{bdd}:quietstone')),
        (f'{bdd}:deepabyss', ('minecraft:sculk', f'{bdd}:petrifiedsculk')),
        (f'{bdd}:forgottenvalley', (f'{bdd}:sculkmossmud', f'{bdd}:sculkmud')),
        (f'{bdd}:frozendepths', ('minecraft:ice', f'{bdd}:frozensculk')),
    ]
    bp(pid, DD, 'worldgen/noise_settings', 'otherside', build_otherside_noise_settings(bdd_surfaces))

    # Clean 6 Beyond biome JSONs (deeperdarker:cave carver, vanilla ores and freeze_top_layer stripped)
    def empty_spawners():
        return {k: [] for k in ('monster', 'creature', 'ambient', 'axolotls', 'underground_water_creature', 'water_creature', 'water_ambient', 'misc')}

    def bdd_biome_features(local_mods=None, underground_ores=None):
        steps = [[] for _ in range(11)]
        steps[1] = ['minecraft:lake_lava_underground']
        if local_mods:
            steps[2] = list(local_mods)
        if underground_ores:
            steps[6] = list(underground_ores)
        return steps

    bdd_biome_defs = {
        'darkwaters': (0.1, 0.5, {
            'ambient_sound': f'{bdd}:dark_beyond_ambient_1',
            'music': {'sound': f'{bdd}:absolute_music', 'min_delay': 12000, 'max_delay': 24000, 'replace_current_music': True},
            'foliage_color': 10387789, 'grass_color': 9470285, 'sky_color': -16768205, 'fog_color': -16767693,
            'water_color': 4159204, 'water_fog_color': 329011,
        }, bdd_biome_features()),
        'deepabyss': (-0.1, 1.0, {
            'ambient_sound': f'{bdd}:dark_beyond_ambient_1',
            'music': {'sound': f'{bdd}:dark_light_music', 'min_delay': 12000, 'max_delay': 24000, 'replace_current_music': True},
            'particle': {'options': {'type': f'{bdd}:sculkspores'}, 'probability': 0.04},
            'foliage_color': 10387789, 'grass_color': 9470285, 'sky_color': -15132365, 'fog_color': -15132365,
            'water_color': -15132365, 'water_fog_color': 329011,
        }, bdd_biome_features(underground_ores=['minecraft:sculk_vein'])),
        'echocaverns': (0.0, 0.4, {
            'ambient_sound': f'{bdd}:dark_beyond_ambient_1',
            'additions_sound': {'sound': f'{bdd}:far_scream_1', 'tick_chance': 0.0111},
            'music': {'sound': f'{bdd}:dark_light_music', 'min_delay': 12000, 'max_delay': 24000, 'replace_current_music': True},
            'particle': {'options': {'type': f'{bdd}:deepfog'}, 'probability': 0.1},
            'foliage_color': 10387789, 'grass_color': 9470285, 'sky_color': -14784932, 'fog_color': -14784932,
            'water_color': 4159204, 'water_fog_color': 329011,
        }, bdd_biome_features()),
        'forgottenvalley': (0.2, 0.5, {
            'ambient_sound': f'{bdd}:dark_beyond_ambient_1',
            'music': {'sound': f'{bdd}:absolute_music', 'min_delay': 12000, 'max_delay': 24000, 'replace_current_music': True},
            'particle': {'options': {'type': f'{bdd}:obscurefog'}, 'probability': 0.1},
            'foliage_color': 10387789, 'grass_color': 9470285, 'sky_color': -14521486, 'fog_color': -14521486,
            'water_color': 4159204, 'water_fog_color': 329011,
        }, bdd_biome_features()),
        'frozendepths': (-0.1, 0.5, {
            'ambient_sound': f'{bdd}:dark_beyond_ambient_1',
            'music': {'sound': f'{bdd}:boketto_music', 'min_delay': 12000, 'max_delay': 24000, 'replace_current_music': True},
            'particle': {'options': {'type': 'minecraft:snowflake'}, 'probability': 0.005},
            'foliage_color': 10387789, 'grass_color': 9470285, 'sky_color': -10904660, 'fog_color': 12638463,
            'water_color': 4159204, 'water_fog_color': 329011,
        }, bdd_biome_features(local_mods=['minecraft:amethyst_geode'])),
        'quietwoods': (0.3, 0.5, {
            'ambient_sound': f'{bdd}:dark_beyond_ambient_1',
            'music': {'sound': f'{bdd}:boketto_music', 'min_delay': 12000, 'max_delay': 24000, 'replace_current_music': True},
            'foliage_color': 10387789, 'grass_color': 9470285, 'sky_color': -8443048, 'fog_color': -8442794,
            'water_color': -12961465, 'water_fog_color': 329011,
        }, bdd_biome_features()),
    }
    for name, (temp, downfall, effects, feat_steps) in bdd_biome_defs.items():
        bp(pid, bdd, 'worldgen/biome', name, {
            'has_precipitation': True,
            'temperature': temp,
            'downfall': downfall,
            'effects': effects,
            'spawners': empty_spawners(),
            'spawn_costs': {},
            'carvers': {'air': [f'{DD}:cave']},
            'features': feat_steps,
        })

    # Strip redundant generic Beyond ores, heightmapped echopyramids, and leaked forge:any modifiers
    bp(pid, ATS, 'forge/biome_modifier', 'z_compat/bdd_0_strip_native_replaced', {
        'type': 'forge:remove_features',
        'biomes': f'#{ATS}:otherside/{bdd}',
        'steps': 'surface_structures',
        'features': [f'{bdd}:{f}' for f in (
            'abondeddebrisspawn', 'echoorespawn', 'ironorespawn', 'goldorespawn',
            'diamondorespawn', 'lapisorespawn', 'darksculkfeature', 'fadedsculkbiomespawn',
            'frozensculkfeature', 'obscurestonespawn', 'quietbiomespawnblocks', 'echopyramids',
        )],
    })
    bp(pid, ATS, 'forge/biome_modifier', 'z_compat/bdd_0_strip_leaked_forge_any', {
        'type': 'forge:remove_features',
        'biomes': f'#{ATS}:otherside/{bdd}',
        'steps': 'underground_ores',
        'features': [f'{CALL}:swampblock', f'{ARDA}:ancient_granite_wall', f'{ARDA}:sculk_eye_block'],
    })

    # Ordered Otherside ores, distinctive Beyond deposits retargeted onto deeperdarker:sculk_stone, and cavern echopyramids
    bp(pid, ATS, 'forge/biome_modifier', 'z_compat/bdd_1_clamped_sculk_patch', {
        'type': 'forge:add_features',
        'biomes': f'{bdd}:deepabyss',
        'step': 'underground_ores',
        'features': f'{ATS}:otherside/sculk_patch_deep_dark',
    })
    bp(pid, ATS, 'forge/biome_modifier', 'z_compat/bdd_2_sculk_stone_ores', {
        'type': 'forge:add_features',
        'biomes': f'#{ATS}:otherside/{bdd}',
        'step': 'underground_ores',
        'features': [f'{DD}:sculk_{o}' for o in DD_SCULK_ORES],
    })

    # Retargeted configured & placed features
    bp(pid, ATS, 'worldgen/configured_feature', 'compat/bdd_abondeddebris', {
        'type': 'minecraft:scattered_ore',
        'config': {'size': 3, 'discard_chance_on_air_exposure': 1.0,
                   'targets': [{'target': OTHERSIDE_ROCK, 'state': {'Name': f'{bdd}:abondeddebrisblock'}}]},
    })
    bp(pid, ATS, 'worldgen/placed_feature', 'compat/bdd_abondeddebris', {
        'feature': f'{ATS}:compat/bdd_abondeddebris',
        'placement': [
            {'type': 'minecraft:count', 'count': 2}, {'type': 'minecraft:in_square'},
            {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:trapezoid', 'min_inclusive': {'absolute': 8}, 'max_inclusive': {'absolute': 25}}},
            {'type': 'minecraft:biome'},
        ],
    })
    bp(pid, ATS, 'forge/biome_modifier', 'z_compat/bdd_3_abondeddebris', {
        'type': 'forge:add_features',
        'biomes': [f'{bdd}:{b}' for b in ('darkwaters', 'deepabyss', 'echocaverns', 'forgottenvalley', 'quietwoods')],
        'step': 'underground_ores',
        'features': f'{ATS}:compat/bdd_abondeddebris',
    })

    bp(pid, ATS, 'worldgen/configured_feature', 'compat/bdd_echo_crystal', {
        'type': 'minecraft:ore',
        'config': {'size': 6, 'discard_chance_on_air_exposure': 0.0,
                   'targets': [{'target': OTHERSIDE_ROCK, 'state': {'Name': f'{bdd}:echocrystall'}}]},
    })
    bp(pid, ATS, 'worldgen/placed_feature', 'compat/bdd_echo_crystal', {
        'feature': f'{ATS}:compat/bdd_echo_crystal',
        'placement': [
            {'type': 'minecraft:count', 'count': 10}, {'type': 'minecraft:in_square'},
            {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:trapezoid', 'min_inclusive': {'absolute': 10}, 'max_inclusive': {'absolute': 118}}},
            {'type': 'minecraft:biome'},
        ],
    })
    bp(pid, ATS, 'forge/biome_modifier', 'z_compat/bdd_4_echo_crystal', {
        'type': 'forge:add_features',
        'biomes': f'{bdd}:echocaverns',
        'step': 'underground_ores',
        'features': f'{ATS}:compat/bdd_echo_crystal',
    })

    bp(pid, ATS, 'worldgen/configured_feature', 'compat/bdd_petrified_sculk', {
        'type': 'minecraft:ore',
        'config': {'size': 32, 'discard_chance_on_air_exposure': 0.0,
                   'targets': [{'target': OTHERSIDE_ROCK, 'state': {'Name': f'{bdd}:petrifiedsculk'}}]},
    })
    bp(pid, ATS, 'worldgen/placed_feature', 'compat/bdd_petrified_sculk', {
        'feature': f'{ATS}:compat/bdd_petrified_sculk',
        'placement': [
            {'type': 'minecraft:count', 'count': 6}, {'type': 'minecraft:in_square'},
            {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': 8}, 'max_inclusive': {'absolute': 112}}},
            {'type': 'minecraft:biome'},
        ],
    })
    bp(pid, ATS, 'forge/biome_modifier', 'z_compat/bdd_5_petrified_sculk', {
        'type': 'forge:add_features',
        'biomes': [f'{bdd}:{b}' for b in ('darkwaters', 'deepabyss', 'echocaverns', 'forgottenvalley', 'quietwoods')],
        'step': 'underground_ores',
        'features': f'{ATS}:compat/bdd_petrified_sculk',
    })

    # Per-biome signature substrate blobs in underground_decoration
    blob_specs = [
        ('darkwaters', 'darkwetsculk', (3, 7), 40, (1, 126)),
        ('forgottenvalley', 'fadedsculk', (3, 7), 40, (1, 126)),
        ('frozendepths', 'frozensculk', (5, 9), 40, (1, 126)),
        ('echocaverns', 'echostone', (3, 7), 60, (1, 126)),
        ('quietwoods', 'mutesculk', (3, 7), 45, (3, 124)),
    ]
    for biome_name, block_id, (rlo, rhi), count, (ylo, yhi) in blob_specs:
        fid = f'compat/bdd_blobs_{block_id}'
        bp(pid, ATS, 'worldgen/configured_feature', fid, {
            'type': 'minecraft:netherrack_replace_blobs',
            'config': {
                'target': {'Name': f'{DD}:sculk_stone'},
                'state': {'Name': f'{bdd}:{block_id}'},
                'radius': {'type': 'uniform', 'value': {'min_inclusive': rlo, 'max_inclusive': rhi}},
            },
        })
        bp(pid, ATS, 'worldgen/placed_feature', fid, {
            'feature': f'{ATS}:{fid}',
            'placement': [
                {'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
                {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': ylo}, 'max_inclusive': {'absolute': yhi}}},
                {'type': 'minecraft:biome'},
            ],
        })
        bp(pid, ATS, 'forge/biome_modifier', f'z_compat/bdd_6_blobs_{biome_name}', {
            'type': 'forge:add_features',
            'biomes': f'{bdd}:{biome_name}',
            'step': 'underground_decoration',
            'features': f'{ATS}:{fid}',
        })

    # Cavern-safe echopyramids (replaces heightmapped echopyramids)
    bp(pid, ATS, 'worldgen/configured_feature', 'compat/bdd_echopyramids', {
        'type': 'minecraft:forest_rock',
        'config': {'state': {'Name': f'{bdd}:echocrystall'}},
    })
    bp(pid, ATS, 'worldgen/placed_feature', 'compat/bdd_echopyramids', {
        'feature': f'{ATS}:compat/bdd_echopyramids',
        'placement': coel(1) + [
            {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:all_of', 'predicates': [
                {'type': 'minecraft:matching_blocks', 'offset': [0, -1, 0], 'blocks': [f'{bdd}:petrifiedsculk', f'{DD}:sculk_stone']},
                {'type': 'minecraft:matching_blocks', 'offset': [0, 3, 0], 'blocks': AIRS},
            ]}},
            {'type': 'minecraft:biome'},
        ],
    })
    bp(pid, ATS, 'forge/biome_modifier', 'z_compat/bdd_7_echopyramids', {
        'type': 'forge:add_features',
        'biomes': f'{bdd}:echocaverns',
        'step': 'surface_structures',
        'features': f'{ATS}:compat/bdd_echopyramids',
    })

    # Moderate native Otherside spawns across Beyond biomes
    bp(pid, ATS, 'forge/biome_modifier', 'z_compat/bdd_spawns_otherside', {
        'type': 'forge:add_spawns',
        'biomes': f'#{ATS}:otherside/{bdd}',
        'spawners': [spawn(f'{DD}:shattered', 3, 1, 2), spawn(f'{DD}:sculk_snapper', 2, 1, 1), spawn(f'{DD}:sculk_centipede', 2, 1, 1)],
    })

    # All 8 Beyond Deepest Dark structures adapted cleanly to allthesculk:cavern_jigsaw
    # name -> (biomes, size, dist, step, cavern_overrides, spacing, separation, salt, exclusion_set)
    bdd_structures = [
        ('ancienttomb', [f'{bdd}:deepabyss', f'{bdd}:echocaverns', f'{bdd}:forgottenvalley'], 2, 116, 'underground_structures',
         {'min_floor_y': 16, 'max_floor_y': 64, 'clearance': 24}, 44, 18, 962432619, f'{DD}:ancient_temple'),
        ('abondedancientcity', [f'{bdd}:deepabyss', f'{bdd}:forgottenvalley'], 7, 116, 'underground_decoration',
         {'min_floor_y': 16, 'max_floor_y': 72, 'clearance': 22}, 52, 20, 2101244194, f'{bdd}:ancienttomb'),
        ('abondedancientvillage', [f'{bdd}:deepabyss', f'{bdd}:forgottenvalley', f'{bdd}:quietwoods'], 7, 96, 'surface_structures',
         {'clearance': 16}, 44, 16, 1171856398, f'{bdd}:abondedancientcity'),
        ('ancient_citadel', [f'{bdd}:deepabyss', f'{bdd}:echocaverns'], 7, 116, 'surface_structures',
         {'min_floor_y': 16, 'max_floor_y': 68, 'clearance': 24}, 52, 20, 157001876, f'{bdd}:ancienttomb'),
        ('ancientcatacombs', [f'{bdd}:deepabyss', f'{bdd}:darkwaters', f'{bdd}:echocaverns'], 5, 116, 'surface_structures',
         {'min_floor_y': 14, 'max_floor_y': 52, 'clearance': 14}, 42, 16, 816411357, f'{bdd}:ancient_citadel'),
        ('ancientportal', bdd_all, 1, 64, 'surface_structures',
         {'clearance': 12}, 36, 14, 1044773749, None),
        ('ancientruins', bdd_all, 2, 64, 'surface_structures',
         {'clearance': 10}, 28, 10, 1470030329, None),
        ('crystallcave', [f'{bdd}:frozendepths', f'{bdd}:echocaverns'], 1, 64, 'surface_structures',
         {'min_floor_y': 12, 'max_floor_y': 56, 'clearance': 10}, 26, 10, 980198935, None),
    ]
    for name, biomes, size, dist, step, cavern, spacing, sep, salt, excl in bdd_structures:
        bp(pid, ATS, 'tags/worldgen/biome', f'has_structure/{bdd}/{name}', {'replace': False, 'values': opt_tag(biomes)})
        bp(pid, bdd, 'worldgen/structure', name, {
            'type': f'{ATS}:cavern_jigsaw',
            'biomes': f'#{ATS}:has_structure/{bdd}/{name}',
            'step': step,
            'terrain_adaptation': 'beard_box',
            'spawn_overrides': {},
            'start_pool': f'{bdd}:{name}',
            'size': size,
            'max_distance_from_center': dist,
            'start_height': {'type': 'minecraft:constant', 'value': {'absolute': 32}},
            'use_expansion_hack': False,
            'otherside': dict({
                'min_floor_y': 18, 'max_floor_y': 80, 'clearance': 8, 'floor_offset': -1,
                'min_y': 6, 'max_y': 114, 'min_open_columns': 3, 'require_perimeter_open': True,
            }, **cavern),
        })
        placement = {'type': 'minecraft:random_spread', 'spacing': spacing, 'separation': sep, 'salt': salt}
        if excl:
            placement['exclusion_zone'] = {'other_set': excl, 'chunk_count': 6}
        bp(pid, bdd, 'worldgen/structure_set', name, {
            'structures': [{'structure': f'{bdd}:{name}', 'weight': 1}],
            'placement': placement,
        })

    # Redirect Beyond Deepest Dark dimension advancements onto integrated Otherside + add ATS optional advancements
    bp(pid, bdd, 'advancements', 'darkbeyondentrance', {
        'display': {
            'icon': {'item': f'{bdd}:darkbeyond'},
            'title': {'translate': 'advancements.darkbeyondentrance.title'},
            'description': {'translate': 'advancements.darkbeyondentrance.descr'},
            'frame': 'goal', 'show_toast': True, 'announce_to_chat': True, 'hidden': False,
        },
        'criteria': {'darkbeyondentrance_0': {'trigger': 'minecraft:changed_dimension', 'conditions': {'to': f'{DD}:otherside'}}},
        'rewards': {'experience': 20},
        'parent': f'{bdd}:getabondedsouls',
    })
    bp(pid, bdd, 'advancements', 'leavedarkbeyond', {
        'display': {
            'icon': {'item': f'{bdd}:wardiniumarmor_helmet'},
            'title': {'translate': 'advancements.leavedarkbeyond.title'},
            'description': {'translate': 'advancements.leavedarkbeyond.descr'},
            'frame': 'challenge', 'show_toast': True, 'announce_to_chat': True, 'hidden': False,
        },
        'criteria': {'leavedarkbeyond_0': {'trigger': 'minecraft:changed_dimension', 'conditions': {'from': f'{DD}:otherside'}}},
        'rewards': {'experience': 30},
        'parent': f'{bdd}:getabondedsouls',
    })
    bp(pid, bdd, 'advancements', 'intheendofjourney', {
        'display': {
            'icon': {'item': f'{bdd}:secretmusicdiscepilogue'},
            'title': {'translate': 'advancements.intheendofjourney.title'},
            'description': {'translate': 'advancements.intheendofjourney.descr'},
            'frame': 'challenge', 'show_toast': True, 'announce_to_chat': True, 'hidden': False,
        },
        'criteria': {
            'intheendofjourney_0': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': [f'{bdd}:musicdisccoda'], 'count': {'min': 1, 'max': 1}}]}},
            'intheendofjourney_1': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': [f'{bdd}:infiniteancientsoullamp'], 'count': {'min': 1, 'max': 1}}]}},
            'intheendofjourney_2': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': [f'{bdd}:liberatorblade'], 'count': {'min': 1, 'max': 1}}]}},
            'intheendofjourney_3': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': [f'{bdd}:ancienttotem'], 'count': {'min': 1, 'max': 1}}]}},
            'intheendofjourney_4': {'trigger': 'minecraft:changed_dimension', 'conditions': {'from': f'{DD}:otherside'}},
        },
        'rewards': {'experience': 600, 'recipes': [f'{bdd}:epiloguecraft']},
        'parent': f'{bdd}:thelastnote',
    })

    explore_crit = {b: {'trigger': 'minecraft:location', 'conditions': {'player': [{
        'condition': 'minecraft:entity_properties', 'entity': 'this',
        'predicate': {'location': {'biome': f'{bdd}:{b}', 'dimension': f'{DD}:otherside'}},
    }]}} for b in bdd_biomes}
    bp(pid, ATS, 'advancements', 'compat/explore_beyond_deepest_dark', {
        'parent': f'{ATS}:route/enter_otherside',
        'display': disp(f'{bdd}:darkbeyond', 'compat.explore_beyond_deepest_dark', frame='goal'),
        'criteria': explore_crit,
        'requirements': [list(explore_crit)],
    })
    bp(pid, ATS, 'advancements', 'compat/boss_ancient_fallen', {
        'parent': f'{ATS}:compat/explore_beyond_deepest_dark',
        'display': disp(f'{bdd}:purgedsacrifice', 'compat.boss_ancient_fallen', frame='challenge'),
        'criteria': {'killed': {'trigger': 'minecraft:player_killed_entity',
                                'conditions': {'entity': [{'condition': 'minecraft:entity_properties', 'entity': 'this',
                                                           'predicate': {'type': f'{bdd}:ancientfallen'}}]}}},
    })


def item_tags():
    opt = lambda ids: [{'id': i, 'required': False} for i in ids]
    planks = [f'{ARDA}:{p}' for p in ('sculk_log_planks', 'black_birch_planks', 'wisterya_planks', 'radioactive_balsa_planks')] + [f'{CALL}:silentreeplanks']
    logs = [f'{ARDA}:{p}' for p in ('sculk_log_log', 'black_birch_log', 'wisterya_log', 'radioactive_balsa_log', 'sculk_log_wood',
                                    'black_birch_wood', 'wisterya_wood', 'radioactive_balsa_wood', 'stripped_sculk_log', 'stripped_black_birch_log',
                                    'stripped_wisterya_log', 'stripped_radioactive_balsa_log', 'stripped_sculk_log_wood', 'stripped_black_birch_wood',
                                    'stripped_wisterya_wood', 'stripped_radioactive_balsa_wood', 'sculk_resin_black_birch_log', 'mossy_wistery_log')] \
        + [f'{CALL}:silent_tree', f'{CALL}:strippedsilenttreelog']
    for kind in ('items', 'blocks'):
        d('minecraft', f'tags/{kind}', 'planks', {'replace': False, 'values': opt(planks)})
        d('minecraft', f'tags/{kind}', 'logs', {'replace': False, 'values': opt(logs)})
        d('minecraft', f'tags/{kind}', 'logs_that_burn', {'replace': False, 'values': opt(logs)})
    # Interchangeable deep rock for recipes that only need "stone from the depths".
    d(ATS, 'tags/items', 'deep_rock', {'replace': False, 'values': opt([f'{DD}:cobbled_sculk_stone', f'{DD}:sculk_stone', f'{CALL}:deepstone'])})
    d('minecraft', 'tags/items', 'stone_crafting_materials', {'replace': False, 'values': opt([f'{DD}:cobbled_sculk_stone'])})
    d('minecraft', 'tags/items', 'stone_tool_materials', {'replace': False, 'values': opt([f'{DD}:cobbled_sculk_stone'])})
    # Portal safety: never cleared by an exit portal; hazard fluids refuse an arrival.
    d(ATS, 'tags/blocks', 'portal_protected', {'replace': False, 'values': opt([
        'minecraft:spawner', 'minecraft:chest', 'minecraft:trapped_chest', 'minecraft:barrel', 'minecraft:reinforced_deepslate',
        f'{ARDA}:sculk_golem_spawner', f'{ARDA}:shadow_hunter_spawner', f'{ARDA}:radioactive_warden_spawner', f'{ARDA}:sculk_mob_spawner',
        f'{ARDA}:sculk_chest', f'{CALL}:stone_of_sacrificial', f'{CALL}:corruptedstone', f'{CALL}:darkstone',
        f'{ATS}:dormant_golem_core', f'{ATS}:dormant_shadow_core', f'{ATS}:dormant_radioactive_core'])})
    d(ATS, 'tags/fluids', 'portal_hazard', {'replace': False, 'values': opt([f'{CALL}:poisonwater', f'{CALL}:flowing_poisonwater'])})
    # Retired items: deleted wherever a player meets them, hidden from creative tabs and JEI.
    d(ATS, 'tags/items', 'retired', {'replace': False, 'values': opt([f'{ARDA}:sculk_world'])})
    # Shadow Hunter offerings: trophies of the Otherside's hunted creatures, from all three mods.
    d(ATS, 'tags/items', 'hunter_trophies', {'replace': False, 'values': opt([
        f'{DD}:sculk_bone', f'{DD}:soul_dust', f'{DD}:resonarium', f'{ARDA}:warden_claws', f'{ARDA}:sculk_sensor_part',
        f'{ARDA}:agile_slime_ball', f'{ARDA}:sacred_obsidian_shard', f'{ARDA}:rotten_creaking_shell', f'{CALL}:lostsoulitem',
        f'{CALL}:blockofbones', f'{CALL}:sculkhearth', f'{CALL}:jawsapple'])})
    # Radioactive Warden irradiation: radioactive blocks within 4 blocks of its dormant core.
    d(ATS, 'tags/blocks', 'irradiating', {'replace': False, 'values': opt([
        f'{ARDA}:radioactive_sculk', f'{ARDA}:radioactive_sculk_grass_block', f'{ARDA}:radioactive_balsa_log',
        f'{ARDA}:radioactive_balsa_wood', f'{ARDA}:radioactive_deep_granulite_stone_bricks', f'{ARDA}:radioactive_sculk_sensor'])})
    d(ATS, 'tags/items', 'radioactive_fuel', {'replace': False, 'values': opt([f'{ARDA}:radioactive_mushroom'])})
    # Call's three ritual altars: a summon is refused while that altar's boss is already awake nearby.
    d(ATS, 'tags/blocks', 'boss_altars', {'replace': False, 'values': opt([f'{CALL}:stone_of_sacrificial', f'{CALL}:corruptedstone', f'{CALL}:darkstone'])})
    # Extend Deeper and Darker's Otherside carver block tag with donor biome floor/rock blocks so deeperdarker:cave carves cleanly.
    d(DD, 'tags/blocks', 'otherside_carver_replaceables', {'replace': False, 'values': opt([
        f'{CALL}:deepstone', f'{CALL}:deepgrass', f'{CALL}:rotteddepthstone', f'{CALL}:heatedstone',
        f'{CALL}:swampblock', f'{CALL}:lostsoulssoil', f'{CALL}:lostsoulssand',
        f'{ARDA}:sculk_grass_block', f'{ARDA}:mycelium_sculk_grass', f'{ARDA}:soul_sculk_grass',
        f'{ARDA}:ancient_sand', f'{ARDA}:sculk_moss_block', f'{ARDA}:wisterya_sculk_grass',
        f'{ARDA}:radioactive_sculk_grass_block', f'{ARDA}:radioactive_sculk', f'{ARDA}:deep_granulite_stone'])})


def advancement(path, display, criteria, parent=None, rewards=None, requirements=None, ns=ATS):
    a = {'criteria': criteria}
    if display:
        a['display'] = display
    if parent:
        a['parent'] = parent
    if rewards:
        a['rewards'] = rewards
    if requirements:
        a['requirements'] = requirements
    d(ns, 'advancements', path, a)


def disp(icon, key, frame='task', hidden=False, background=None, toast=True, chat=True):
    out = {'icon': {'item': icon}, 'title': {'translate': f'advancements.{ATS}.{key}.title'},
           'description': {'translate': f'advancements.{ATS}.{key}.description'}, 'frame': frame,
           'show_toast': toast, 'announce_to_chat': chat, 'hidden': hidden}
    if background:
        out['background'] = background
    return out


def has_any(items):
    return {f'has_{i.split(":")[1]}': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': [i]}]}} for i in items}


KEY_ROUTE = [f'{ARDA}:sculk_piece', f'{DD}:heart_of_the_deep', f'{CALL}:echoshardfragment', 'minecraft:echo_shard']
KEY_RECIPES = [f'{CALL}:depthkeycraft', f'{ATS}:echo_shard_split', f'{CALL}:echo']
BOSSES = {
    'stalker': f'{DD}:stalker', 'agony_soul': f'{CALL}:agonysoul', 'marble_guardian': f'{CALL}:injured_ancient_guard',
    'deep_darkest_spawn': f'{CALL}:deepdarkestspwansecondphase', 'sculk_golem': f'{ARDA}:sculk_boss_1_t',
    'shadow_hunter': f'{ARDA}:shadow_hunter', 'radioactive_warden': f'{ARDA}:radioactive_warden',
}
BOSS_ICONS = {'stalker': f'{DD}:soul_crystal', 'agony_soul': f'{CALL}:agonykey', 'marble_guardian': f'{CALL}:sorrowkey',
              'deep_darkest_spawn': f'{CALL}:abysskey', 'sculk_golem': f'{ARDA}:sculk_crystal',
              'shadow_hunter': f'{ARDA}:sculk_piece', 'radioactive_warden': f'{ARDA}:radioactive_sculk_piece'}


def advancements():
    # Call's own key advancement (same ID): picking up any key ingredient teaches the whole route.
    advancement('key', {
        'icon': {'item': f'{CALL}:depth'}, 'title': {'translate': f'advancements.{ATS}.call_key.title'},
        'description': {'translate': f'advancements.{ATS}.call_key.description'}, 'frame': 'task',
        'show_toast': True, 'announce_to_chat': True, 'hidden': False},
        has_any(KEY_ROUTE), parent=f'{CALL}:portal_key', rewards={'experience': 0, 'recipes': KEY_RECIPES},
        requirements=[[f'has_{i.split(":")[1]}' for i in KEY_ROUTE]], ns=CALL)
    # Call's dimension-change advancements keep their IDs and text but now track the Otherside, the dimension
    # the Depths key actually opens (Call's own dimension is sealed).
    for path, key in (('depthsentrance', 'to'), ('sunlight', 'from')):
        a = upstream('callfromthedepth', CALL, 'advancements', path)
        crit = next(iter(a['criteria'].values()))
        assert crit['trigger'] == 'minecraft:changed_dimension' and crit['conditions'][key] == f'{CALL}:depth'
        crit['conditions'][key] = f'{DD}:otherside'
        d(CALL, 'advancements', path, a)
    root = f'{ATS}:route/first_ingredient'
    advancement('route/first_ingredient', disp(f'{CALL}:depth', 'first_ingredient', background='minecraft:textures/block/sculk.png'),
                has_any(KEY_ROUTE), rewards={'recipes': KEY_RECIPES}, requirements=[[f'has_{i.split(":")[1]}' for i in KEY_ROUTE]])
    advancement('route/craft_key', disp(f'{CALL}:depth', 'craft_key'), has_any([f'{CALL}:depth']), parent=root)
    advancement('route/open_the_way', disp(f'{DD}:sculk_stone', 'open_the_way'), {'opened': {'trigger': 'minecraft:impossible'}},
                parent=f'{ATS}:route/craft_key')
    enter = f'{ATS}:route/enter_otherside'
    advancement('route/enter_otherside', disp(f'{DD}:echo_log', 'enter_otherside', frame='goal'),
                {'entered': {'trigger': 'minecraft:changed_dimension', 'conditions': {'to': f'{DD}:otherside'}}},
                parent=f'{ATS}:route/open_the_way')
    for fam, ns, lst, icon in (('deeperdarker', DD, DD_BIOMES, f'{DD}:echo_sapling'), ('callfromthedepth', CALL, CALL_BIOMES, f'{CALL}:soulrose'),
                               ('sculks_of_arda', ARDA, ARDA_BIOMES, f'{ARDA}:sculk_flower')):
        crit = {b: {'trigger': 'minecraft:location', 'conditions': {'player': [{'condition': 'minecraft:entity_properties', 'entity': 'this',
                    'predicate': {'location': {'biome': f'{ns}:{b}', 'dimension': f'{DD}:otherside'}}}]}} for b in lst}
        advancement(f'explore/{fam}', disp(icon, f'explore_{fam}'), crit, parent=enter, requirements=[list(crit)])
    crit = {}
    for fam, ns, lst in (('deeperdarker', DD, DD_BIOMES), ('callfromthedepth', CALL, CALL_BIOMES), ('sculks_of_arda', ARDA, ARDA_BIOMES)):
        for b in lst:
            crit[b] = {'trigger': 'minecraft:location', 'conditions': {'player': [{'condition': 'minecraft:entity_properties', 'entity': 'this',
                       'predicate': {'location': {'biome': f'{ns}:{b}', 'dimension': f'{DD}:otherside'}}}]}}
    advancement('explore/all_habitats', disp(f'{ATS}:echo_reliquary', 'all_habitats', frame='challenge'), crit,
                parent=f'{ATS}:explore/sculks_of_arda')
    for key, entity in BOSSES.items():
        advancement(f'bosses/{key}', disp(BOSS_ICONS[key], f'boss_{key}', frame='challenge'),
                    {'killed': {'trigger': 'minecraft:player_killed_entity', 'conditions': {'entity': [{'condition': 'minecraft:entity_properties',
                     'entity': 'this', 'predicate': {'type': entity}}]}}}, parent=enter)
    advancement('bosses/encore', disp(f'{ATS}:echoing_lure', 'encore', frame='goal'), {'renewed': {'trigger': 'minecraft:impossible'}},
                parent=enter)
    advancement('bonus/echo_reliquary', disp(f'{ATS}:echo_reliquary', 'echo_reliquary'), has_any([f'{ATS}:echo_reliquary']),
                parent=f'{ATS}:explore/sculks_of_arda')
    # Recipe-book unlocks (also make the optional recipes craftable with doLimitedCrafting).
    for rid, items in ((f'{ATS}:alternative_soul_lamp', [f'{CALL}:fullsoul', f'{DD}:soul_dust']),
                       (f'{ATS}:mixed_marble_bricks', [f'{CALL}:marble_block', f'{DD}:grime_brick']),
                       (f'{ATS}:echo_reliquary', [f'{ARDA}:sculk_crystal']),
                       (f'{ATS}:compat/depthbrick_from_cobbled_sculk_stone', [f'{DD}:cobbled_sculk_stone']),
                       (f'{CALL}:echo', [f'{CALL}:echoshardfragment']),
                       (f'{ATS}:renewal/hollow_agony_key', [f'{CALL}:agonykey', f'{CALL}:fullsoul']),
                       (f'{ATS}:renewal/unforged_sorrow_key', [f'{CALL}:sorrowkey', f'{CALL}:marble_gem']),
                       (f'{ATS}:renewal/sorrow_key_tempering', [f'{ATS}:unforged_sorrow_key']),
                       (f'{ATS}:renewal/dim_abyss_key', [f'{CALL}:abysskey', f'{CALL}:soulrose']),
                       (f'{ATS}:renewal/echoing_lure', [f'{DD}:soul_crystal', f'{DD}:sculk_bone'])):
        crit = has_any(items)
        crit['has_the_recipe'] = {'trigger': 'minecraft:recipe_unlocked', 'conditions': {'recipe': rid}}
        a = {'parent': 'minecraft:recipes/root', 'criteria': crit, 'requirements': [list(crit)], 'rewards': {'recipes': [rid]}}
        d(ATS, 'advancements', f'recipes/{rid.replace(":", "/")}', a)


def loot():
    entries = []

    def glm(name, table_id, add_table):
        d(ATS, 'loot_modifiers', name, {'type': f'{ATS}:add_table',
            'conditions': [{'condition': 'forge:loot_table_id', 'loot_table_id': table_id}], 'table': add_table})
        entries.append(f'{ATS}:{name}')

    def table(path, pools):
        d(ATS, 'loot_tables', path, {'type': 'minecraft:chest', 'pools': pools})

    def item(i, w, lo, hi):
        return {'type': 'minecraft:item', 'name': i, 'weight': w,
                'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]}

    def pool(chance, *items, rolls=1):
        return {'rolls': rolls, 'conditions': [{'condition': 'minecraft:random_chance', 'chance': chance}], 'entries': list(items)}

    # Bastion and forge supplies: modest Sculk Pieces and Soul Dust. Native pools, keys and notes are untouched.
    table('bonus/call_supplies', [pool(0.45, item(f'{ARDA}:sculk_piece', 3, 1, 3), item(f'{DD}:soul_dust', 2, 1, 2))])
    glm('bonus/bastion_and_citadel_supplies', 'minecraft:chests/deep_citadel_loot_hight', f'{ATS}:bonus/call_supplies')
    glm('bonus/marble_forge_supplies', 'minecraft:chests/marbleloot', f'{ATS}:bonus/call_supplies')
    # Ancient Temple storage and fountain chests: a rare stack of Call marble or Arda decorative stone.
    table('bonus/temple_building_stone', [pool(0.12, item(f'{CALL}:marble_block', 2, 2, 6), item(f'{CALL}:carved_marble_block', 1, 1, 3),
                                               item(f'{ARDA}:deep_granulite_stone_bricks', 2, 2, 6), item(f'{ARDA}:sculk_crystal_tiles', 1, 1, 4))])
    glm('bonus/temple_storage', f'{DD}:chests/ancient_temple_storage', f'{ATS}:bonus/temple_building_stone')
    glm('bonus/temple_fountain', f'{DD}:chests/ancient_temple_fountain', f'{ATS}:bonus/temple_building_stone')
    # Sculk Golem arena supply barrels (empty upstream): building blocks and food from the other two authors.
    table('chests/arda_golem_supplies', [
        {'rolls': {'type': 'minecraft:uniform', 'min': 2, 'max': 4}, 'entries': [
            item(f'{DD}:echo_planks', 4, 4, 12), item(f'{DD}:sculk_stone_bricks', 4, 4, 12), item(f'{CALL}:marble_bricks', 2, 2, 6),
            item(f'{CALL}:jawsappleeat', 3, 1, 3), item(f'{CALL}:magmamushroomstew', 1, 1, 1), item('minecraft:torch', 3, 4, 12)]}])
    # Award-time canonicalisation of ordinary ore blocks Arda adds to Ancient City chests (records in materials/).
    d(ATS, 'loot_modifiers', 'canonical/ancient_city_ores', {'type': f'{ATS}:canonical_award',
        'conditions': [{'condition': 'forge:loot_table_id', 'loot_table_id': 'minecraft:chests/ancient_city'}],
        'mapping': {f'{ARDA}:diamond_sculk_ore': f'{DD}:sculk_stone_diamond_ore', f'{ARDA}:gold_sculk_ore': f'{DD}:sculk_stone_gold_ore',
                    f'{ARDA}:emerald_sculk_ore': f'{DD}:sculk_stone_emerald_ore'}})
    entries.append(f'{ATS}:canonical/ancient_city_ores')
    d('forge', 'loot_modifiers', 'global_loot_modifiers', {'replace': False, 'entries': entries})


# ---------------------------------------------------------------------------------------------------------------
# 8. Material records (the reviewed mapping, validated at load and shown by /allthesculk material)
# ---------------------------------------------------------------------------------------------------------------
MATERIALS = {
    'diamond_ore_in_sculk_rock': {'canonical': f'{DD}:sculk_stone_diamond_ore', 'sources': [f'{ARDA}:diamond_sculk_ore', f'{CALL}:deepdiamondore'],
        'contexts': ['worldgen', 'chest_loot'], 'treatment': 'Otherside generation uses only sculk stone diamond ore (Call/Arda placements removed); Ancient City chest awards of Arda\'s block become the canonical block. Placed legacy blocks keep their own drops: Call and Arda drop exactly 1 diamond with no Fortune or Silk Touch handling, the canonical block follows vanilla (Fortune, Silk Touch, XP).'},
    'gold_ore_in_sculk_rock': {'canonical': f'{DD}:sculk_stone_gold_ore', 'sources': [f'{ARDA}:gold_sculk_ore', f'{CALL}:depthstonegoldore'],
        'contexts': ['worldgen', 'chest_loot'], 'treatment': 'As diamond. Call\'s heated stone gold ore stays as deepmagma\'s local host variant (exception).',
        'exceptions': [f'{CALL}:heatedstonegoldore']},
    'emerald_ore_in_sculk_rock': {'canonical': f'{DD}:sculk_stone_emerald_ore', 'sources': [f'{ARDA}:emerald_sculk_ore', f'{CALL}:depthstoneemeraldore'],
        'contexts': ['worldgen', 'chest_loot'], 'treatment': 'As diamond.'},
    'iron_coal_lapis_in_sculk_rock': {'canonical': f'{DD}:sculk_stone_iron_ore', 'sources': [f'{CALL}:deepironore'],
        'contexts': ['worldgen'], 'treatment': 'Generation only: Call\'s deepstone iron (and coal/lapis, same treatment) no longer generate in the Otherside; Deeper and Darker\'s sculk stone ores carry those budgets. Heated stone ores stay in deepmagma pockets.',
        'exceptions': [f'{CALL}:heatedstoneironore', f'{CALL}:heatedstonecoalore']},
    'granulite_ores': {'canonical': None, 'sources': [f'{ARDA}:deep_granulite_diamond_ore', f'{ARDA}:deep_granulite_gold_ore', f'{ARDA}:deep_granulite_emerald_ore'],
        'contexts': ['worldgen'], 'treatment': 'Generic minerals in Arda\'s granulite no longer generate as veins in the Otherside (budget held by sculk stone ores). Granulite itself, sculkerite, amethyst and ancient debris in granulite are kept as Arda\'s distinctive deposits, and diamond ore stays as the alternate lining of Arda\'s granulite diamond geodes (a distinctive formation).',
        'exceptions': [f'{ARDA}:deep_granulite_sculkerite_ore', f'{ARDA}:deep_granulite_amethys_ore', f'{ARDA}:deep_granulite_ancient_debris_ore']},
    'base_deep_rock': {'canonical': f'{DD}:sculk_stone', 'sources': [f'{CALL}:deepstone'], 'contexts': ['worldgen', 'recipes'],
        'treatment': 'Sculk stone is the Otherside\'s rock (drops cobbled sculk stone). Call\'s deepstone is legacy: still obtainable by smelting rotted depth stone (deeprot floors), still drops itself; cobbled sculk stone also smelts into Call\'s depth brick and counts as stone for tools and furnaces.'},
    'sculk_bone_lookalikes': {'canonical': None, 'sources': [f'{DD}:sculk_bone', f'{ARDA}:warden_claws'], 'contexts': ['tooltips'],
        'treatment': 'Both are named "Sculk Bone" but feed different recipes (D&D: Sonorous Staff, Soul Elytra, Echoing Lure; Arda: sculk arms, arrows, bone blocks and glass, golden claws). Kept distinct; each carries a tooltip naming its uses.'},
    'woods': {'canonical': None, 'sources': [f'{CALL}:silentreeplanks', f'{ARDA}:sculk_log_planks', f'{ARDA}:black_birch_planks', f'{ARDA}:wisterya_planks', f'{ARDA}:radioactive_balsa_planks', f'{DD}:echo_planks'],
        'contexts': ['recipes', 'tags'], 'treatment': 'Every palette is preserved. Call and Arda planks and logs join minecraft:planks/logs so general wooden recipes accept them; each log still makes its own planks. Call\'s silenttreeplanks is its stairs block (lang "Silent tree stairs"), not a plank duplicate.',
        'exceptions': [f'{CALL}:silenttreeplanks']},
    'geology_with_a_role': {'canonical': None, 'sources': [f'{CALL}:heatedstone', f'{CALL}:marble_block', f'{CALL}:lostsoulssand', f'{ARDA}:deep_granulite_stone', f'{DD}:gloomslate'],
        'contexts': ['worldgen'], 'treatment': 'Distinct materials kept and concentrated: heated stone pockets (deepmagma), marble ore and lost-soul sand (Call habitats; lost-soul sand is also a guaranteed lostsoulsbiome surface), granulite deposits (Arda habitats), gloomslate (overcast columns).'},
}


def materials():
    for name, m in MATERIALS.items():
        rec = {'version': 1, 'family': name, 'sources': m['sources'], 'contexts': m['contexts'], 'treatment': m['treatment']}
        if m.get('canonical'):
            rec['canonical'] = m['canonical']
        if m.get('exceptions'):
            rec['exceptions'] = m['exceptions']
        d(ATS, 'allthesculk/materials', name, rec)


ID_PATTERN = re.compile(r'^#?((?:deeperdarker|callfromthedepth_|sculks_of_arda|allthesculk):[a-z0-9_/.]+)$')


def validate():
    """Every upstream ID written (including core references inside builtin_packs/) must exist in the resolved
    registries (evidence/inventory/*_inventory.json) or be generated here."""
    known = set()
    invs = [json.loads(p.read_text()) for p in sorted((ROOT / 'evidence' / 'inventory').glob('*_inventory.json'))]
    for key, val in [kv for inv in invs for kv in inv.items()]:
        if isinstance(val, dict) and key != 'otherside_biomes_resolved':
            for ns, paths in val.items():
                known |= {f'{ns}:{p}' for p in paths}
        elif isinstance(val, list):
            known |= set(val)
    generated = set()
    for rel in WRITTEN:
        parts = pathlib.PurePosixPath(rel).parts
        if parts[0] == 'data' and len(parts) >= 3:
            ns, sub = parts[1], '/'.join(parts[2:])
        elif parts[0] == 'builtin_packs' and len(parts) >= 5 and parts[2] == 'data':
            ns, sub = parts[3], '/'.join(parts[4:])
        else:
            continue
        for kind in ('loot_modifiers/', 'worldgen/placed_feature/', 'worldgen/configured_feature/', 'loot_tables/', 'recipes/', 'advancements/',
                     'tags/worldgen/biome/', 'tags/worldgen/structure/', 'tags/items/', 'tags/blocks/', 'tags/fluids/', 'tags/entity_types/'):
            if sub.startswith(kind):
                generated.add(f'{ns}:{sub[len(kind):-5]}')
    generated |= {f'{ATS}:{i}' for i in ATS_ITEMS} | {f'{ATS}:item/{i}' for i in ATS_ITEMS} | {f'{ATS}:block/{i}' for i in ATS_ITEMS}
    generated |= {f'{ATS}:item/echo_reliquary', f'{ATS}:echo_reliquary', f'{ATS}:add_table', f'{ATS}:canonical_award', f'{ATS}:cavern_jigsaw', f'{ATS}:fill_empty_container', f'{ATS}:config'}
    upstream_templates = {f'{ns}:{p.stem}' for mod, ns in (('callfromthedepth', CALL), ('sculks_of_arda', ARDA), ('deeperdarker', DD))
                          for p in (EXTRACT / mod / 'data' / ns / 'structures').rglob('*.nbt')}
    upstream_carvers = {f'{ns}:{p.stem}' for mod, ns in (('callfromthedepth', CALL), ('sculks_of_arda', ARDA), ('deeperdarker', DD))
                        for p in (EXTRACT / mod / 'data' / ns / 'worldgen/configured_carver').rglob('*.json')}
    known |= upstream_carvers
    bad = []

    def walk(o, rel):
        if isinstance(o, dict):
            for k, v in o.items():
                walk(v, rel)
        elif isinstance(o, list):
            for v in o:
                walk(v, rel)
        elif isinstance(o, str):
            m = ID_PATTERN.match(o)
            if m and m.group(1) not in known and m.group(1) not in generated and m.group(1) not in upstream_templates:
                bad.append((rel, o))
    for rel in WRITTEN:
        if rel.endswith('.json'):
            walk(json.loads((OUT / rel).read_text()), rel)
    for rel, o in bad:
        print(f'UNKNOWN ID {o} in {rel}')
    return not bad


def main():
    if not EXTRACT.is_dir():
        sys.exit('missing .extract/: extract the pinned upstream jars first (docs/DEPENDENCIES.md)')
    for p in OWNED + LEGACY_OWNED:
        if p.exists():
            shutil.rmtree(p)
    tags_biomes()
    dimension()
    noise_settings()
    repairs()
    arda_ambience()
    features()
    spawns()
    structures()
    recipes()
    compat_packs_group1()
    compat_packs_group2()
    compat_packs_group3()
    item_tags()
    advancements()
    loot()
    materials()
    import gen_assets
    gen_assets.main(OUT, write)
    print(f'wrote {len(WRITTEN)} files')
    if not validate():
        sys.exit(1)


if __name__ == '__main__':
    sys.path.insert(0, str(pathlib.Path(__file__).parent))
    main()
