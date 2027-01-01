"""Palette transfer for the accepted L pipeline.

Uses OKLab lightness endpoints; L retains chroma and hue except for sRGB gamut
fitting.
"""
from PIL import Image
from PIL import UnidentifiedImageError
from io import BytesIO
import zlib


def pixels(image):
    return list(image.get_flattened_data() if hasattr(image, 'get_flattened_data') else image.getdata())

def palette(image, fixed=()):
    fixed = set(fixed)
    return sorted({p[:3] for i, p in enumerate(pixels(image)) if p[3] and i not in fixed},
                  key=lambda c: (.2126*c[0]+.7152*c[1]+.0722*c[2], c))

def lab(rgb):
    def linear(c):
        c /= 255
        return c/12.92 if c <= .04045 else ((c+.055)/1.055)**2.4
    r, g, b = map(linear, rgb)
    l = (.4122214708*r+.5363325363*g+.0514459929*b)**(1/3)
    m = (.2119034982*r+.6806995451*g+.1073969566*b)**(1/3)
    s = (.0883024619*r+.2817188376*g+.6299787005*b)**(1/3)
    return (.2104542553*l+.793617785*m-.0040720468*s,
            1.9779984951*l-2.428592205*m+.4505937099*s,
            .0259040371*l+.7827717662*m-.808675766*s)

def linear_rgb(L, a, b):
    l = (L+.3963377774*a+.2158037573*b)**3
    m = (L-.1055613458*a-.0638541728*b)**3
    s = (L-.0894841775*a-1.291485548*b)**3
    return (4.0767416621*l-3.3077115913*m+.2309699292*s,
            -1.2684380046*l+2.6097574011*m-.3413193965*s,
            -.0041960863*l-.7034186147*m+1.707614701*s)

def rgb(L, a, b):
    value = linear_rgb(L, a, b)
    if min(value) < -1e-7 or max(value) > 1+1e-7:
        lo, hi = 0., 1.
        for _ in range(24):
            mid = (lo+hi)/2
            test = linear_rgb(L, a*mid, b*mid)
            if min(test) >= 0 and max(test) <= 1:
                lo = mid
            else:
                hi = mid
        value = linear_rgb(L, a*lo, b*lo)
    def encode(c):
        c = min(1, max(0, c))
        return round(255*(12.92*c if c <= .0031308 else 1.055*c**(1/2.4)-.055))
    return tuple(map(encode, value))

def extent(values):
    values = list(values)
    return min(values), max(values)

def fit(value, old, new):
    t = (value-old[0])/(old[1]-old[0]) if old[1]-old[0] > 1e-7 else .5
    return new[0]+t*(new[1]-new[0])

def normalize(colors, reference):
    original = [lab(c) for c in colors]
    target = [lab(c) for c in reference]
    lightness = extent(c[0] for c in original), extent(c[0] for c in target)
    result = []
    for L, a, b in original:
        L = fit(L, *lightness)
        result.append(rgb(L, a, b))
    # Retain the source palette's entries, including any rounded duplicates.
    return result

def sample(colors, t):
    pos = t*(len(colors)-1)
    i = min(int(pos), max(0, len(colors)-2))
    f = pos-i
    return tuple(round(a*(1-f)+b*f) for a, b in zip(colors[i], colors[min(i+1,len(colors)-1)]))

def blend(a, b, t=.5):
    assert a.size == b.size
    pa, pb = pixels(a), pixels(b)
    assert all(x[3] == y[3] for x, y in zip(pa, pb))
    out = Image.new('RGBA', a.size)
    out.putdata([(*[int(x + (y - x)*t + .5) for x, y in zip(p[:3], q[:3])], p[3])
                 for p, q in zip(pa, pb)])
    return out


def recolor(shape, colors, fixed=(), *, ramp=None):
    fixed = set(fixed)
    # Preserve shade positions when the sprite uses only part of a shared ramp.
    own = palette(shape, fixed) if ramp is None else ramp
    lookup = {c: sample(colors, i/(len(own)-1) if len(own)>1 else .5) for i,c in enumerate(own)}
    old = pixels(shape)
    out = Image.new('RGBA', shape.size)
    out.putdata([p if i in fixed else (*lookup[p[:3]],p[3]) if p[3] else (0,0,0,0) for i,p in enumerate(old)])
    assert out.getchannel('A').tobytes() == shape.getchannel('A').tobytes()
    assert all(pixels(out)[i] == old[i] for i in fixed)
    return out

def recolor_smooth(shape, source, base_ingot, tone):
    """D: source ingot interior mean color with the base smooth's shading."""
    from collections import Counter

    data = pixels(source)
    w, h = source.size
    interior = Counter(p[:3] for i, p in enumerate(data) if p[3] and
                       0 < i % w < w-1 and 0 < i // w < h-1 and
                       all(data[j][3] for j in (i-1, i+1, i-w, i+w)))
    if not interior:
        interior = Counter(p[:3] for p in data if p[3])
    mean = tuple(sum(lab(c)[j]*n for c, n in interior.items())/sum(interior.values())
                 for j in range(3))
    levels = {c: lab(c)[0] for c in palette(shape)}
    lo, hi = min(levels.values()), max(levels.values())
    tone_l = [lab(p[:3])[0] for p in pixels(tone) if p[3]]
    tone_mean = sum(tone_l)/len(tone_l)
    def span(image):
        values = [lab(c)[0] for c in palette(image)]
        return max(values)-min(values)
    base_span = span(base_ingot)
    ratio = span(source)/base_span if base_span > 1e-7 else 0.
    lookup = {}
    for c, lightness in levels.items():
        t = (lightness-lo)/(hi-lo) if hi > lo else .5
        base_l = min(tone_l)+t*(max(tone_l)-min(tone_l))
        target_l = max(0, min(1, mean[0]+(base_l-tone_mean)*ratio))
        lookup[c] = rgb(target_l, mean[1], mean[2])
    out = Image.new('RGBA', shape.size)
    out.putdata([(*lookup[p[:3]], p[3]) if p[3] else p for p in pixels(shape)])
    return out


def load(path):
    try:
        return Image.open(path).convert('RGBA')
    except UnidentifiedImageError:
        # Some original TFC shears have a bad iCCP checksum, while their pixel
        # chunks are valid. Keep the original file; ignore only that invalid
        # optional color profile in memory for pixel decoding only.
        raw = path.read_bytes()
        if raw[:8] != b'\x89PNG\r\n\x1a\n':
            raise
        clean = bytearray(raw[:8])
        offset,removed = 8,False
        while offset < len(raw):
            length = int.from_bytes(raw[offset:offset+4],'big')
            chunk = raw[offset:offset+12+length]
            if len(chunk) != length+12:
                raise
            valid = zlib.crc32(chunk[4:-4]) == int.from_bytes(chunk[-4:],'big')
            if not valid:
                if chunk[4:8] != b'iCCP':
                    raise
                removed = True
            else:
                clean.extend(chunk)
            offset += length+12
        if not removed:
            raise
        return Image.open(BytesIO(clean)).convert('RGBA')

