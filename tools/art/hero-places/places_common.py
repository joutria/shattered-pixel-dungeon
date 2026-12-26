"""The gnoll's cave camp and the sorceress's tower, plus helpers the other places share."""
import sys, random, math
from px import *

FIRE = '#ffb25a'


def noise(seed, scale):
    rnd = random.Random(seed)
    g = {}

    def v(ix, iy):
        if (ix, iy) not in g:
            g[(ix, iy)] = rnd.random()
        return g[(ix, iy)]

    def f(x, y):
        x, y = x / scale, y / scale
        ix, iy = int(math.floor(x)), int(math.floor(y))
        fx, fy = x - ix, y - iy
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        a = v(ix, iy) * (1 - fx) + v(ix + 1, iy) * fx
        b = v(ix, iy + 1) * (1 - fx) + v(ix + 1, iy + 1) * fx
        return a * (1 - fy) + b * fy
    return f


def place_hero(cv, hero, cx, feet, rim, side, t=0.45, shade=None):
    av = avatar(hero)
    bb = av.split()[3].point(lambda v: 255 if v >= 128 else 0).getbbox()
    hx0, hy0 = cx - (bb[0] + bb[2]) // 2, feet - bb[3] + 1
    for x in range(hx0 + bb[0] + 1, hx0 + bb[2] + 5):
        cv.set(x, feet, mix(cv.get(x, feet), (0, 0, 0), 0.5))
        if x > hx0 + bb[0] + 4:
            cv.set(x, feet + 1, mix(cv.get(x, feet + 1), (0, 0, 0), 0.4))
    cv.sprite(av, hx0, hy0, rim=rim, rim_side=side, rim_t=t, shade=shade)


def fire(cv, fx, fy, r=34):
    cv.light(fx, fy - 4, r, FIRE, strength=0.6, squash=0.75, steps=3)
    for dx, c in ((-4, '#3b3530'), (-3, '#5a524a'), (3, '#5a524a'), (4, '#3b3530'), (-2, '#4a433c'), (2, '#4a433c')):
        cv.set(fx + dx, fy, c)
    cv.line(fx - 3, fy - 1, fx + 3, fy - 2, '#5a3b25'); cv.line(fx - 3, fy - 2, fx + 3, fy - 1, '#6e4a2e')
    flame = ['..r..', '..o..', '.rory', 'roYor', 'oYWYo', '.oYo.']
    cols = {'r': '#c2352a', 'o': '#ff7a2a', 'y': '#ffb25a', 'Y': '#ffd86b', 'W': '#fff4c9'}
    for j, row in enumerate(flame):
        for i, ch in enumerate(row):
            if ch in cols:
                cv.set(fx - 2 + i, fy - 8 + j, cols[ch])
    for (x, y) in ((fx + 1, fy - 11), (fx - 2, fy - 14), (fx + 2, fy - 18)):
        cv.set(x, y, '#ffcf7a')


def gnoll_cave(out, hero='gnoll'):
    cv = Canvas()
    n1, n2 = noise(5, 9), noise(9, 3)
    rock = [hx('#140f0d'), hx('#1e1612'), hx('#2a1f18'), hx('#352819')]
    for y in range(Y0, Y1):
        for x in range(X0, X1):
            v = n1(x, y) * 0.7 + n2(x, y) * 0.3
            # a lighter, deeper chamber in the middle, darker walls at the sides
            depth = 1 - min(1, abs(x - 80) / 80) ** 1.6
            k = v * 0.6 + depth * 0.45 - 0.05
            i = max(0, min(3, int(k * 4)))
            f = k * 4 - int(k * 4)
            if f > 0.6 and i < 3 and (x + y) % 2 == 0:
                i += 1
            cv.set(x, y, rock[i])
    # far tunnel mouth behind, deep blue-black
    for y in range(18, 58):
        for x in range(100, 132):
            if ((x - 116) / 16) ** 2 + ((y - 44) / 26) ** 2 <= 1:
                cv.set(x, y, cv.dither2(x, y, hx('#0b0d14'), hx('#121624'), (58 - y) / 40))
    # stalactites
    rnd = random.Random(3)
    for sx in list(range(X0 + 4, X1, 11)):
        sx += rnd.randrange(-3, 4)
        ln = rnd.randrange(8, 24)
        for j in range(ln):
            w = max(0, int((1 - j / ln) * 2.5))
            for dx in range(-w, w + 1):
                cv.set(sx + dx, Y0 + j, '#2a1f18' if dx < 0 else '#1e1612')
            cv.set(sx - w, Y0 + j, '#3d2e20')
    # floor
    for y in range(60, Y1):
        for x in range(X0, X1):
            cv.set(x, y, cv.dither2(x, y, hx('#22190f'), hx('#1a130d'), (y - 60) / 30))
    for _ in range(110):
        x, y = rnd.randrange(X0, X1), rnd.randrange(61, Y1)
        cv.set(x, y, '#2e2316')
    # hide tent on the right
    cv.poly([(96, 59), (118, 26), (140, 59)], '#6b4a2c')
    cv.poly([(118, 26), (140, 59), (128, 59)], '#58391f')
    cv.poly([(112, 59), (118, 40), (124, 59)], '#1a110a')  # opening
    for k in range(4):
        cv.line(118, 26, 100 + k * 3, 58, '#7b5634') if k % 2 else None
    cv.line(115, 24, 121, 28, '#4a3424'); cv.line(121, 24, 115, 28, '#4a3424')  # crossed poles
    for y in range(32, 58, 5):  # stitches
        cv.set(118 - (y - 26) * 22 // 33 + 3, y, '#a07a50')
    # bone totem on the left
    cv.rect(38, 30, 39, 59, '#5e432d'); cv.rect(39, 30, 39, 59, '#4a3424')
    skull = ['.wwww.', 'wwwwww', 'wDwwDw', 'wwwwww', '.wDDw.', '.w..w.']
    for j, row in enumerate(skull):
        for i, ch in enumerate(row):
            if ch == 'w':
                cv.set(36 + i, 24 + j, '#d8ccb0' if i < 3 else '#b8ab8f')
            elif ch == 'D':
                cv.set(36 + i, 24 + j, '#1a110a')
    for (y, c) in ((36, '#c2352a'), (38, '#d8ccb0'), (40, '#6aa06a')):  # beads and a feather
        cv.set(40, y, c); cv.set(41, y + 1, c)
    cv.line(36, 24, 34, 21, '#d8ccb0'); cv.set(34, 20, '#d8ccb0'); cv.line(41, 24, 43, 21, '#b8ab8f'); cv.set(43, 20, '#b8ab8f')  # horns
    # a hanging hide drying on a line
    cv.line(48, 14, 70, 17, '#4a3424')
    cv.poly([(52, 15), (62, 16), (61, 27), (55, 29), (51, 25)], '#7b5634')
    cv.poly([(57, 16), (62, 16), (61, 27), (58, 28)], '#6b4a2c')
    # campfire to the left of the hero, the cave lit around it
    fire(cv, 62, 59, r=40)
    place_hero(cv, hero, 84, 59, FIRE, -1, t=0.5, shade=('#140f0d', 0.1))
    cv.save(out)


def sorceress_tower(out, hero='sorceress'):
    cv = Canvas()
    MOON = '#9fb2ff'
    # stone wall of the tower room, cool and dark
    rnd = random.Random(8)
    for by in range(Y0, 62, 5):
        off = (by // 5 % 2) * 6
        for bx in range(X0 - 12, X1, 12):
            c = rnd.choice(['#1d1b2b', '#211f31', '#25223a', '#1b1a28'])
            cv.rect(bx + off + 1, by + 1, bx + off + 11, by + 4, c)
            cv.rect(bx + off + 1, by + 1, bx + off + 10, by + 1, mix(hx(c), (255, 255, 255), 0.05))
    # big round window behind the hero, open to the night
    wx, wy, wr = 80, 30, 24

    def win(x, y):
        return (x - wx) ** 2 + (y - wy) ** 2 <= wr * wr
    for y in range(wy - wr, wy + wr + 1):
        for x in range(wx - wr, wx + wr + 1):
            if win(x, y):
                t = (y - (wy - wr)) / (2 * wr)
                cols = [hx('#0b0c22'), hx('#141a40'), hx('#2a2a5e'), hx('#4a3466')]
                i = min(2, int(t * 3)); f = t * 3 - i
                cv.set(x, y, cv.dither2(x, y, cols[i], cols[i + 1], f))
    sr = random.Random(2)
    for _ in range(40):
        x, y = sr.randrange(wx - wr, wx + wr), sr.randrange(wy - wr, wy + wr)
        if win(x, y):
            cv.set(x, y, sr.choice(['#cfd6ff', '#8f98c9', '#ff9fd6']))
    # full moon low in the window
    cv.disc(94, 22, 6, '#e8e6ff'); cv.disc(95, 23, 5, '#d0cff0')
    for (x, y) in ((92, 20), (96, 25), (93, 25)):
        cv.set(x, y, '#b8b6dc')
    # window frame: thick ring and a cross of mullions
    for y in range(wy - wr - 3, wy + wr + 4):
        for x in range(wx - wr - 3, wx + wr + 4):
            d = math.hypot(x - wx, y - wy)
            if wr < d <= wr + 3:
                cv.set(x, y, '#3f3a52' if d < wr + 1.5 else '#2e2a3e')
    cv.rect(wx - wr, wy - 1, wx + wr, wy, '#2e2a3e'); cv.rect(wx - 1, wy - wr, wx, wy + wr, '#2e2a3e')
    cv.rect(wx - wr, wy - 1, wx + wr, wy - 1, '#3f3a52'); cv.rect(wx - 1, wy - wr, wx - 1, wy + wr, '#3f3a52')
    # moonlight falls through onto the floor
    # floor: dark planks
    for y in range(60, Y1):
        for x in range(X0, X1):
            c = '#2b2030' if (x + (y // 6) * 7) % 22 else '#1d1522'
            cv.set(x, y, c)
    for y in range(60, Y1, 6):
        cv.rect(X0, y, X1 - 1, y, '#1d1522')
    cv.light(80, 62, 18, MOON, strength=0.3, squash=0.3, steps=2, mask=lambda x, y: y >= 60)
    # bookshelf on the left
    cv.rect(22, 12, 48, 59, '#3b2a24'); cv.rect(24, 14, 46, 57, '#1a1218')
    br = random.Random(6)
    for sy in (14, 25, 36, 47):
        x = 24
        while x < 46:
            w = br.choice([2, 2, 3])
            h = br.randrange(6, 10)
            c = br.choice(['#7a2c4a', '#3c4e8a', '#6a5a2a', '#4a2a6a', '#2a6a5a', '#8a4a2a'])
            cv.rect(x, sy + 10 - h, min(45, x + w - 1), sy + 9, c)
            cv.set(x, sy + 10 - h, mix(hx(c), (255, 255, 255), 0.3))
            x += w + (1 if br.random() < 0.3 else 0)
        cv.rect(22, sy + 10, 48, sy + 10, '#5a4034')
    # telescope on a tripod, right, aimed out of the window
    cv.line(118, 58, 124, 42, '#6a5a4a'); cv.line(130, 58, 124, 42, '#5a4a3a'); cv.line(124, 58, 124, 42, '#4a3a2a')
    cv.line(108, 34, 132, 46, '#b8913a'); cv.line(108, 35, 132, 47, '#8a6a2a'); cv.line(109, 36, 131, 48, '#6a4f1f')
    cv.rect(106, 32, 108, 36, '#d0a84a'); cv.rect(131, 46, 133, 48, '#6a4f1f')
    # candles with a pink glow, on a small table
    cv.rect(52, 50, 62, 51, '#4a3424'); cv.rect(53, 52, 53, 59, '#3b2a1e'); cv.rect(61, 52, 61, 59, '#3b2a1e')
    for cx_ in (55, 59):
        cv.rect(cx_, 46, cx_, 49, '#e8dccc')
        cv.set(cx_, 45, '#ffd86b'); cv.set(cx_, 44, '#ff7ac0')
    cv.light(57, 46, 20, '#ff6fb8', strength=0.45, squash=1, steps=3, mask=lambda x, y: not win(x, y))
    # the hero, a silhouette against the window, rimmed by moon on one side and candle on the other
    place_hero(cv, hero, 82, 59, MOON, 1, t=0.45, shade=('#141228', 0.25))
    cv.save(out)

