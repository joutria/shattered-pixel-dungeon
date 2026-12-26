"""Tiny pixel-art toolkit: a 240x135 canvas that is saved at 4x (960x540).

The scenes are written in the coordinates of a 160x90 stage in the middle of it, so x goes from X0 to X1 - 1 and
y from Y0 to Y1 - 1, and both start below zero."""
import math, os, random
from PIL import Image

X0, X1 = -40, 200
Y0, Y1 = -30, 105
W, H = X1 - X0, Y1 - Y0
AV = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'core', 'src', 'main', 'assets', '')
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]


def hx(c):
    c = c.lstrip('#')
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


class Canvas:
    def __init__(self, fill='#000000'):
        self.im = Image.new('RGB', (W, H), hx(fill))
        self.p = self.im.load()

    def get(self, x, y):
        return self.p[x - X0, y - Y0]

    def set(self, x, y, c):
        if X0 <= x < X1 and Y0 <= y < Y1:
            self.p[x - X0, y - Y0] = hx(c) if isinstance(c, str) else c

    def rect(self, x0, y0, x1, y1, c):
        for y in range(max(Y0, y0), min(Y1, y1 + 1)):
            for x in range(max(X0, x0), min(X1, x1 + 1)):
                self.set(x, y, c)

    def vgrad(self, y0, y1, cols, x0=X0, x1=X1 - 1):
        """Vertical gradient through a list of palette colours, ordered-dithered between neighbours."""
        cols = [hx(c) for c in cols]
        n = len(cols) - 1
        for y in range(y0, y1 + 1):
            t = (y - y0) / max(1, y1 - y0) * n
            i = min(int(t), n - 1)
            f = t - i
            for x in range(x0, x1 + 1):
                self.set(x, y, cols[i + 1] if f * 16 > BAYER[y % 4][x % 4] + 0.5 else cols[i])

    def dither2(self, x, y, a, b, t):
        """Pick a or b for coverage t (0..1) with the Bayer pattern."""
        return b if t * 16 > BAYER[y % 4][x % 4] + 0.5 else a

    def light(self, cx, cy, r, col, strength=0.55, squash=1.0, steps=3, mask=None):
        """Warm (or coloured) pool of light: quantised rings, dithered edges, like hand-placed light."""
        col = hx(col)
        for y in range(max(Y0, int(cy - r)), min(Y1, int(cy + r) + 1)):
            for x in range(max(X0, int(cx - r)), min(X1, int(cx + r) + 1)):
                if mask and not mask(x, y):
                    continue
                d = math.hypot(x - cx, (y - cy) / squash) / r
                if d >= 1:
                    continue
                k = (1 - d) * steps
                lvl = int(k)
                f = k - lvl
                if f > 0.7 or (f > 0.45 and (x + y) % 2 == 0):  # flat bands, a thin checker seam between them
                    lvl += 1
                if lvl <= 0:
                    continue
                t = strength * lvl / steps
                base = self.get(x, y)
                # light multiplies toward the light colour and lifts a little
                lit = tuple(min(255, int(base[i] * (1 - t) + (base[i] * 0.4 + col[i] * 0.75) * t)) for i in range(3))
                self.set(x, y, lit)

    def poly(self, pts, c):
        ys = [p[1] for p in pts]
        for y in range(max(Y0, int(min(ys))), min(Y1, int(max(ys)) + 1)):
            xs = []
            for i in range(len(pts)):
                (x0, y0), (x1, y1) = pts[i], pts[(i + 1) % len(pts)]
                if (y0 <= y + 0.5 < y1) or (y1 <= y + 0.5 < y0):
                    xs.append(x0 + (y + 0.5 - y0) * (x1 - x0) / (y1 - y0))
            xs.sort()
            for j in range(0, len(xs) - 1, 2):
                for x in range(int(round(xs[j])), int(round(xs[j + 1]))):
                    self.set(x, y, c)

    def line(self, x0, y0, x1, y1, c):
        n = max(abs(x1 - x0), abs(y1 - y0), 1)
        for i in range(n + 1):
            self.set(int(round(x0 + (x1 - x0) * i / n)), int(round(y0 + (y1 - y0) * i / n)), c)

    def disc(self, cx, cy, r, c):
        for y in range(int(cy - r) - 1, int(cy + r) + 2):
            for x in range(int(cx - r) - 1, int(cx + r) + 2):
                if (x - cx) ** 2 + (y - cy) ** 2 <= r * r:
                    self.set(x, y, c)

    def sprite(self, img, x0, y0, rim=None, rim_side=-1, rim_t=0.45, shade=None):
        """Paste an RGBA sprite (1-bit alpha; faint alpha pixels become a soft shadow).
        rim: colour of the key light on the side rim_side (-1 left, +1 right)."""
        img = img.convert('RGBA')
        sp = img.load()
        w, h = img.size
        for y in range(h):
            for x in range(w):
                r, g, b, a = sp[x, y]
                if a == 0:
                    continue
                if a < 128:  # baked shadow pixel
                    base = self.get(x0 + x, y0 + y) if X0 <= x0 + x < X1 and Y0 <= y0 + y < Y1 else (0, 0, 0)
                    self.set(x0 + x, y0 + y, mix(base, (0, 0, 0), 0.45))
                    continue
                c = (r, g, b)
                if shade:
                    c = mix(c, hx(shade[0]), shade[1])
                if rim:
                    sides = (-1, 1) if rim_side == 0 else (rim_side,)
                    out_ = lambda xx: xx < 0 or xx >= w or sp[xx, y][3] < 128
                    edge = any(out_(x + sd) for sd in sides)
                    edge2 = not edge and any(out_(x + 2 * sd) for sd in sides)
                    if edge:
                        c = mix(c, hx(rim), rim_t)
                    elif edge2:
                        c = mix(c, hx(rim), rim_t * 0.4)
                self.set(x0 + x, y0 + y, c)

    def save(self, path, scale=4):
        self.im.resize((W * scale, H * scale), Image.NEAREST).save(path, quality=95) if path.endswith('.jpg') \
            else self.im.resize((W * scale, H * scale), Image.NEAREST).save(path)


def avatar(name):
    order = {'warrior': (0, 0), 'mage': (0, 1), 'rogue': (0, 2), 'huntress': (0, 3), 'duelist': (0, 4), 'cleric': (0, 5),
             'sorceress': (1, 0), 'exile': (1, 1), 'necromancer': (1, 2), 'elf': (1, 3), 'gnoll': (1, 4),
             'doctor': (1, 5), 'high_priest': (1, 6), 'conjurer': (1, 7), 'rat_king': (1, 8), 'time_shifter': (1, 9)}
    row, i = order[name]
    sheet = Image.open(AV + ('sprites/avatars.png' if row == 0 else 'custom/avatars_fork.png')).convert('RGBA')
    return sheet.crop((i * 24, 0, i * 24 + 24, 32))


def stars(cv, y1, seed, n=46, cols=('#cfd6ff', '#8f98c9', '#ffffff')):
    rnd = random.Random(seed)
    for _ in range(n):
        x, y = rnd.randrange(X0, X1), rnd.randrange(Y0, y1)
        cv.set(x, y, rnd.choice(cols[:2]))
    for _ in range(4):  # a few bright crosses
        x, y = rnd.randrange(X0 + 6, X1 - 6), rnd.randrange(Y0 + 3, max(Y0 + 4, y1 - 12))
        cv.set(x, y, cols[2])
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            cv.set(x + dx, y + dy, cols[1])


def ridge(cv, y_base, amp, col, seed, rough=0.35):
    """Silhouette band: midpoint-ish noise from a seed, filled down to the bottom."""
    rnd = random.Random(seed)
    n = 256  # a power of two wider than the canvas
    pts = [0.0] * (n + 1)
    step = 32
    for x in range(0, n + 1, step):
        pts[x] = rnd.uniform(-amp, amp)
    while step > 1:
        h = step // 2
        for x in range(h, n + 1, step):
            pts[x] = (pts[x - h] + pts[min(n, x + h)]) / 2 + rnd.uniform(-amp, amp) * rough * step / 32
        step = h
    for x in range(X0, X1):
        for y in range(max(Y0, int(round(y_base + pts[x - X0]))), Y1):
            cv.set(x, y, col)
