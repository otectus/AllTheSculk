#!/usr/bin/env python3
"""Lists every sound event in the three pinned mods with its files, stream flag and Ogg duration (seconds).
Usage: sound_audit.py <extract_root> [--music]   (--music: streamed or long (>=60 s) events only)"""
import json, pathlib, struct, sys
root = pathlib.Path(sys.argv[1]); only_music = '--music' in sys.argv

def ogg_seconds(path):
    data = path.read_bytes()
    rate = None
    i = data.find(b'\x01vorbis')
    if i >= 0:
        rate = struct.unpack('<I', data[i + 12:i + 16])[0]
    last = data.rfind(b'OggS')
    if last < 0 or not rate:
        return None
    granule = struct.unpack('<q', data[last + 6:last + 14])[0]
    return round(granule / rate, 1)

for mod in ('deeperdarker', 'callfromthedepth', 'sculks_of_arda'):
    for sj in sorted((root / mod / 'assets').glob('*/sounds.json')):
        ns = sj.parent.name
        for name, ev in json.loads(sj.read_text()).items():
            files = []
            for s in ev.get('sounds', []):
                n = s if isinstance(s, str) else s['name']
                stream = isinstance(s, dict) and s.get('stream', False)
                if isinstance(s, dict) and s.get('type') == 'event':
                    files.append((n, stream, 'event')); continue
                fns, fp = (n.split(':') + [None])[:2] if ':' in n else (ns, n)
                f = root / mod / 'assets' / fns / 'sounds' / (fp + '.ogg')
                files.append((n, stream, ogg_seconds(f) if f.exists() else 'MISSING'))
            dur = max([d for _, _, d in files if isinstance(d, float)] or [0])
            if only_music and not (any(st for _, st, _ in files) or dur >= 60):
                continue
            print(f'{ns}:{name}\tcat={ev.get("category", "-")}\tdur={dur}\t' + '; '.join(f'{n}{"(stream)" if st else ""}={d}' for n, st, d in files))
