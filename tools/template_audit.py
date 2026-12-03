#!/usr/bin/env python3
"""Summarise structure templates: size, palette block counts, block entities (loot tables, spawners, fixed items).
Usage: template_audit.py <extract_root> [filter-substring]"""
import sys, pathlib, collections, json
sys.path.insert(0, str(pathlib.Path(__file__).parent))
import nbt
root = pathlib.Path(sys.argv[1]); flt = sys.argv[2] if len(sys.argv) > 2 else ''
for p in sorted(root.glob('*/data/*/structures/**/*.nbt')):
    rel = str(p.relative_to(root))
    if flt and flt not in rel: continue
    d = nbt.load(p)
    pal = d.get('palette') or (d.get('palettes') or [[]])[0]
    counts = collections.Counter()
    bes = []
    for b in d.get('blocks', []):
        st = pal[b['state']]; name = st['Name']; counts[name] += 1
        if 'nbt' in b:
            n = b['nbt']; info = {'pos': b['pos'], 'block': name}
            if 'LootTable' in n: info['LootTable'] = n['LootTable']
            if 'Items' in n and n['Items']: info['Items'] = [(i.get('id'), i.get('Count')) for i in n['Items']]
            if 'SpawnData' in n: info['SpawnData'] = n['SpawnData'].get('entity', {}).get('id')
            if 'final_state' in n: info['jigsaw'] = {k: n.get(k) for k in ('name','target','pool','final_state')}
            if 'metadata' in n: info['metadata'] = n['metadata']
            if len(info) > 2 or name not in ('minecraft:jigsaw',): bes.append(info)
    ents = collections.Counter(e.get('nbt', {}).get('id') for e in d.get('entities', []))
    print(f"== {rel} size={d.get('size')} blocks={sum(counts.values())} entities={dict(ents)}")
    interesting = {k: v for k, v in counts.items() if not k.startswith('minecraft:') or k in (
        'minecraft:spawner','minecraft:chest','minecraft:barrel','minecraft:reinforced_deepslate','minecraft:sculk_shrieker',
        'minecraft:structure_block','minecraft:jigsaw','minecraft:command_block','minecraft:trapped_chest','minecraft:sculk_catalyst')}
    print('   palette:', dict(sorted(interesting.items(), key=lambda kv: -kv[1])))
    for be in bes:
        if be['block'] == 'minecraft:jigsaw' and 'jigsaw' in be:
            continue
        print('   BE', json.dumps(be, default=str)[:400])
