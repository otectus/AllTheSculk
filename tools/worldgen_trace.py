#!/usr/bin/env python3
"""Static trace of post-biome-modifier feature lists for the Otherside biome set.
Reads extracted upstream data (and optionally this mod's src/main/resources) and reports, per biome and step,
the final placed-feature list, plus placement modifiers and configured-feature types of every referenced feature.
Usage: worldgen_trace.py <extract_root> [--with <resources_dir>] [--json out.json]
This is a static model of Forge's ADD/REMOVE phases; it is evidence, not a substitute for the in-game check."""
import json, sys, pathlib, re, collections, argparse
ap = argparse.ArgumentParser(); ap.add_argument('root'); ap.add_argument('--with', dest='extra'); ap.add_argument('--json')
a = ap.parse_args()
roots = [pathlib.Path(a.root) / m for m in ('deeperdarker', 'callfromthedepth', 'sculks_of_arda')]
if a.extra: roots.append(pathlib.Path(a.extra))
STEPS = ['raw_generation','lakes','local_modifications','underground_structures','surface_structures','strongholds',
         'underground_ores','underground_decoration','fluid_springs','vegetal_decoration','top_layer_modification']
def lenient(text):
    return json.loads(re.sub(r',(\s*[\]}])', r'\1', text))
def files(kind):
    out = {}
    for r in roots:
        for p in sorted((r / 'data').glob(f'*/{kind}/**/*.json')):
            ns = p.relative_to(r / 'data').parts[0]
            rel = p.relative_to(r / 'data' / ns / kind).with_suffix('')
            out[f'{ns}:{rel.as_posix()}'] = p   # later roots override earlier (pack order)
    return out
def tagfiles(kind):
    out = collections.defaultdict(list)
    for r in roots:
        for p in sorted((r / 'data').glob(f'*/tags/{kind}/**/*.json')):
            ns = p.relative_to(r / 'data').parts[0]
            rel = p.relative_to(r / 'data' / ns / 'tags' / kind).with_suffix('')
            out[f'{ns}:{rel.as_posix()}'].append(lenient(p.read_text()))
    return out
def norm(i): return i if ':' in i else 'minecraft:' + i
biome_tags = tagfiles('worldgen/biome')
def resolve_biomes(spec, all_biomes, seen=()):
    if isinstance(spec, dict):
        t = spec.get('type')
        if t == 'forge:any': return set(all_biomes) | {'<every biome incl. overworld>'}
        return {'<%s>' % t}
    if isinstance(spec, str): spec = [spec]
    out = set()
    for s in spec:
        if isinstance(s, dict): s = s.get('id', '')
        if s.startswith('#'):
            t = norm(s[1:])
            for d in biome_tags.get(t, []):
                for v in d.get('values', []):
                    v = v['id'] if isinstance(v, dict) else v
                    if v not in seen: out |= resolve_biomes(v, all_biomes, seen + (v,))
        else: out.add(norm(s))
    return out
biomes = {k: p for k, p in files('worldgen/biome').items()}
OTHERSIDE = ['deeperdarker:deeplands','deeperdarker:overcast_columns','deeperdarker:echoing_forest','deeperdarker:blooming_caverns',
  'callfromthedepth_:deepdepth','callfromthedepth_:deepforest','callfromthedepth_:forgottenforest','callfromthedepth_:deepamethistforest',
  'callfromthedepth_:skulkswamp','callfromthedepth_:strongsculkswamp','callfromthedepth_:deeprot','callfromthedepth_:lostsoulsbiome','callfromthedepth_:deepmagma',
  'sculks_of_arda:sculk_plains','sculks_of_arda:sculk_deserts','sculks_of_arda:black_birch_forest','sculks_of_arda:sculk_woods',
  'sculks_of_arda:wisterya_forest','sculks_of_arda:mushroom_sculk_forest','sculks_of_arda:radioactive_balsa_forest','sculks_of_arda:soul_sculk_plains']
final = {}
for b in OTHERSIDE:
    d = lenient(biomes[b].read_text())
    final[b] = [[norm(f) for f in (s if isinstance(s, list) else [s])] for s in d.get('features', [])]
    while len(final[b]) < 11: final[b].append([])
mods = files('forge/biome_modifier')
leaks = []
adds, removes = [], []
for mid, p in mods.items():
    d = lenient(p.read_text()); t = d.get('type')
    tb = resolve_biomes(d.get('biomes', []), OTHERSIDE)
    feats = d.get('features', []); feats = [feats] if isinstance(feats, str) else feats
    if t == 'forge:add_features':
        adds.append((mid, tb, STEPS.index(d['step']), [norm(f) for f in feats]))
        if '<every biome incl. overworld>' in tb: leaks.append((mid, d['step'], feats))
    elif t == 'forge:remove_features':
        steps = d.get('steps', STEPS); steps = [steps] if isinstance(steps, str) else steps
        removes.append((mid, tb, [STEPS.index(s) for s in steps], set(norm(f) for f in feats)))
for mid, tb, si, feats in adds:
    for b in OTHERSIDE:
        if b in tb:
            for f in feats:
                if f not in final[b][si]: final[b][si].append(f)
for mid, tb, sis, feats in removes:
    for b in OTHERSIDE:
        if b in tb:
            for si in sis: final[b][si] = [f for f in final[b][si] if f not in feats]
placed = files('worldgen/placed_feature'); configured = files('worldgen/configured_feature')
def describe(pf):
    if pf.startswith('minecraft:'): return {'vanilla': True}
    p = placed.get(pf)
    if not p: return {'missing_placed': True}
    d = lenient(p.read_text())
    cf = d['feature']; cfd = None
    if isinstance(cf, str):
        cp = configured.get(norm(cf)); cfd = lenient(cp.read_text()) if cp else None
    else: cfd = cf
    pl = [m.get('type') + (':' + str(m.get('heightmap')) if 'heightmap' in m else '') for m in d.get('placement', [])]
    info = {'feature': cf if isinstance(cf, str) else '<inline>', 'type': cfd.get('type') if cfd else '<missing configured>', 'placement': pl}
    if cfd and cfd.get('type') in ('minecraft:ore', 'minecraft:scattered_ore'):
        info['targets'] = [(t['target'], t['state']['Name']) for t in cfd['config'].get('targets', [])]
    return info
out = {'final': final, 'leaks_into_every_biome': leaks, 'features': {}}
for b in OTHERSIDE:
    for si, lst in enumerate(final[b]):
        for f in lst: out['features'].setdefault(f, describe(f))
if a.json: pathlib.Path(a.json).write_text(json.dumps(out, indent=1, default=list))
for b in OTHERSIDE:
    print('==', b)
    for si, lst in enumerate(final[b]):
        if lst: print('  ', STEPS[si], lst)
print('\n== modifiers adding to every biome (forge:any)')
for l in leaks: print('  ', l)
print('\n== feature details')
for f, i in sorted(out['features'].items()):
    if not i.get('vanilla'): print('  ', f, i)
