#!/usr/bin/env python3
"""Rewrite SRG member names (m_NNN_, f_NNN_) to Mojang official names in decompiled sources.
Usage: remap_srg.py <srg_to_official.tsrg> <dir>  (edits .java files in place)."""
import re, sys, pathlib
tsrg, root = sys.argv[1], pathlib.Path(sys.argv[2])
names = {}
for line in open(tsrg, encoding='utf-8'):
    if not line.startswith('\t') or line.startswith('\t\t'):
        continue
    parts = line.strip().split(' ')
    if len(parts) == 3:   # method: srg desc official
        names[parts[0]] = parts[2]
    elif len(parts) == 2:  # field: srg official
        names[parts[0]] = parts[1]
pat = re.compile(r'\b([mf]_\d+_)\b')
n = 0
for f in root.rglob('*.java'):
    s = f.read_text(encoding='utf-8', errors='replace')
    t = pat.sub(lambda m: names.get(m.group(1), m.group(1)), s)
    if t != s:
        f.write_text(t, encoding='utf-8'); n += 1
print(f'remapped {n} files, {len(names)} names')
