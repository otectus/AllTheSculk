"""Minimal read-only NBT parser for gzipped structure templates (stdlib only)."""
import gzip, struct, io

def _read(f, tag):
    if tag == 1: return struct.unpack('>b', f.read(1))[0]
    if tag == 2: return struct.unpack('>h', f.read(2))[0]
    if tag == 3: return struct.unpack('>i', f.read(4))[0]
    if tag == 4: return struct.unpack('>q', f.read(8))[0]
    if tag == 5: return struct.unpack('>f', f.read(4))[0]
    if tag == 6: return struct.unpack('>d', f.read(8))[0]
    if tag == 7:
        n = struct.unpack('>i', f.read(4))[0]; return f.read(n)
    if tag == 8:
        n = struct.unpack('>H', f.read(2))[0]; return f.read(n).decode('utf-8', 'replace')
    if tag == 9:
        t = f.read(1)[0]; n = struct.unpack('>i', f.read(4))[0]
        return [_read(f, t) for _ in range(n)]
    if tag == 10:
        d = {}
        while True:
            t = f.read(1)[0]
            if t == 0: return d
            n = struct.unpack('>H', f.read(2))[0]; name = f.read(n).decode('utf-8', 'replace')
            d[name] = _read(f, t)
    if tag == 11:
        n = struct.unpack('>i', f.read(4))[0]; return list(struct.unpack('>%di' % n, f.read(4 * n)))
    if tag == 12:
        n = struct.unpack('>i', f.read(4))[0]; return list(struct.unpack('>%dq' % n, f.read(8 * n)))
    raise ValueError('bad tag %d' % tag)

def load(path):
    raw = open(path, 'rb').read()
    try: raw = gzip.decompress(raw)
    except OSError: pass
    f = io.BytesIO(raw)
    t = f.read(1)[0]; n = struct.unpack('>H', f.read(2))[0]; f.read(n)
    return _read(f, t)


# --- minimal writer (used to author GameTest templates) ---
def _w(f, tag, v):
    if tag == 1: f.write(struct.pack('>b', v))
    elif tag == 3: f.write(struct.pack('>i', v))
    elif tag == 8:
        b = v.encode('utf-8'); f.write(struct.pack('>H', len(b))); f.write(b)
    elif tag == 9:
        et, items = v
        f.write(bytes([et])); f.write(struct.pack('>i', len(items)))
        for it in items: _w(f, et, it)
    elif tag == 10:
        for name, (t, val) in v.items():
            f.write(bytes([t])); nb = name.encode('utf-8'); f.write(struct.pack('>H', len(nb))); f.write(nb); _w(f, t, val)
        f.write(b'\x00')
    else: raise ValueError(tag)

def save(path, root):
    """root: dict name -> (tag, value); lists as (9, (elemtag, [values]))."""
    buf = io.BytesIO(); buf.write(b'\x0a'); buf.write(struct.pack('>H', 0)); _w(buf, 10, root)
    open(path, 'wb').write(gzip.compress(buf.getvalue()))
