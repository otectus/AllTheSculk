#!/usr/bin/env python3
"""Feature-order cycle check over resolved per-biome feature lists (from /allthesculk inventory).
Mirrors FeatureSorter: nodes are (step, feature); every biome contributes edges between consecutive entries of
its flattened step lists. Prints each cycle with the biomes that contribute its edges. Usage: feature_cycles.py inventory.json"""
import json, sys, collections
inv = json.load(open(sys.argv[1]))['otherside_biomes_resolved']
edges = collections.defaultdict(set)
for biome, data in inv.items():
    flat = [(i, f) for i, step in enumerate(data['features']) for f in step]
    for a, b in zip(flat, flat[1:]):
        edges[(a, b)].add(biome)
graph = collections.defaultdict(set)
for (a, b) in edges:
    graph[a].add(b)
color, stack, cycles = {}, [], []
sys.setrecursionlimit(10000)
def dfs(n):
    color[n] = 1; stack.append(n)
    for m in graph[n]:
        if color.get(m) == 1:
            cycles.append(stack[stack.index(m):] + [m])
        elif m not in color:
            dfs(m)
    stack.pop(); color[n] = 2
for n in list(graph):
    if n not in color:
        dfs(n)
print(f'{len(cycles)} cycle(s)')
for c in cycles[:10]:
    print(' -> '.join(f'{s}:{f}' for s, f in c))
    for a, b in zip(c, c[1:]):
        print('    ', a[1], '->', b[1], 'from', sorted(x.split(':')[1] for x in edges[(a, b)]))
sys.exit(1 if cycles else 0)
