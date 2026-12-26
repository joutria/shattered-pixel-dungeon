"""Hero selection backgrounds, 'a place from each story': one hand-built pixel scene per borrowed hero (a 160x90 stage in the middle of a 240x135 canvas,
saved at 4x).

Hero stands at x~82 with feet on y=59 so phones held upright show them above the buttons; the props that matter
sit between x 50 and 111 (the part of the picture a portrait phone shows)."""
import sys, random, math
from px import *
from places_common import noise, place_hero, fire, gnoll_cave, sorceress_tower


def bricks(cv, y0, y1, bw, bh, shades, mortar, seed, lip=0.05):
    rnd = random.Random(seed)
    cv.rect(X0, y0, X1 - 1, y1, mortar)
    for by in range(y0, y1 + 1, bh):
        off = (bw // 2) if ((by - y0) // bh) % 2 else 0
        for bx in range(X0 - bw, X1, bw):
            c = rnd.choice(shades)
            cv.rect(bx + off + 1, by + 1, bx + off + bw - 1, min(y1, by + bh - 1), c)
            cv.rect(bx + off + 1, by + 1, bx + off + bw - 2, by + 1, mix(hx(c), (255, 255, 255), lip))
    return rnd


def candle(cv, x, y, h=4, wax='#e8dccc', flame='#ffd86b'):
    cv.rect(x, y - h + 1, x, y, wax)
    cv.set(x, y - h, flame); cv.set(x, y - h - 1, '#ff9a3a')


def exile_pass(out, hero='exile'):
    """A frozen mountain pass at dusk: the road he was sent down, a lantern on a broken boundary post."""
    cv = Canvas()
    cv.vgrad(Y0, 46, ['#1a2238', '#26314f', '#3a4466', '#5a5f80', '#8a7f95'])
    stars(cv, 18, 21, n=60)
    ridge(cv, 22, 9, '#4a5677', 31, rough=0.6)   # far peaks
    # snow caps on the far peaks
    for x in range(X0, X1):
        for y in range(10, 40):
            if cv.get(x, y) == hx('#4a5677'):
                if cv.get(x, y - 1) != hx('#4a5677') or cv.get(x, y - 2) != hx('#4a5677'):
                    cv.set(x, y, '#9aa6c6')
                break
    ridge(cv, 34, 6, '#33405e', 17, rough=0.5)
    ridge(cv, 44, 4, '#26304a', 2)
    # snow field
    for y in range(48, Y1):
        for x in range(X0, X1):
            if y >= 50 or cv.get(x, y) == hx('#26304a'):
                t = (y - 48) / (Y1 - 48)
                cv.set(x, y, cv.dither2(x, y, hx('#b9c3dd'), hx('#d6deef'), t))
    ridge_pts = {x: 50 + int(2 * math.sin(x / 11)) for x in range(X0, X1)}
    for x in range(X0, X1):
        for y in range(ridge_pts[x], 52):
            cv.set(x, y, '#a3aecb')
    # the road: trodden, bluish ruts winding down to the hero
    for y in range(52, Y1):
        c = 80 + int((y - 52) * 0.9) + int(4 * math.sin(y / 5))
        w = 2 + (y - 52) // 3
        cv.rect(c - w, y, c - w + 1, y, '#8f9abb'); cv.rect(c + w - 1, y, c + w, y, '#8f9abb')
    # dead pine trees, left and right
    for (tx, ty, s) in ((22, 58, 1.0), (40, 54, 0.7), (128, 57, 0.9), (142, 60, 1.1), (-6, 56, 0.8), (-27, 61, 1.2), (164, 55, 0.8),
                        (185, 62, 1.3)):
        h = int(30 * s)
        cv.rect(tx, ty - h, tx, ty, '#1e2232')
        for k in range(4, h, 4):
            w = int((h - k) * 0.35)
            cv.line(tx - w, ty - h + k + 2, tx, ty - h + k, '#262b3e'); cv.line(tx + w, ty - h + k + 2, tx, ty - h + k, '#1e2232')
            cv.set(tx - w, ty - h + k + 1, '#d6deef')
    # broken boundary post with a hanging lantern, beside him on the right
    cv.rect(98, 34, 99, 59, '#3b3040'); cv.rect(99, 34, 99, 59, '#4b3f52')
    cv.line(99, 35, 106, 31, '#3b3040')  # snapped arm
    cv.set(100, 34, '#d6deef'); cv.set(98, 33, '#d6deef')
    cv.rect(103, 32, 103, 35, '#2a2430')
    cv.light(104, 38, 20, '#ffb25a', strength=0.5, squash=1.0, steps=3)
    cv.rect(102, 36, 105, 40, '#2a2430'); cv.rect(103, 37, 104, 39, '#ffd86b'); cv.set(103, 37, '#fff4c9')
    # torn banner on a pole on the left, the colour of a land that no longer wants him
    cv.rect(62, 30, 62, 59, '#3b3040')
    cv.poly([(63, 31), (72, 32), (70, 36), (73, 41), (63, 40)], '#6a2a3a')
    cv.poly([(63, 31), (72, 32), (71, 33), (63, 33)], '#8a3a4a')
    # snowfall, wind from the left
    rnd = random.Random(5)
    for _ in range(380):
        x, y = rnd.randrange(X0, X1), rnd.randrange(Y0, Y1)
        c = '#e8eeff' if rnd.random() < 0.6 else '#b9c3dd'
        cv.set(x, y, c)
        if rnd.random() < 0.3:
            cv.set(x - 1, y - 1, '#8f9abb')
    place_hero(cv, hero, 82, 59, '#ffcf8a', 1, t=0.4, shade=('#26314f', 0.15))
    # a few flakes in front of him
    for (x, y) in ((76, 36), (90, 44), (84, 52), (79, 47)):
        cv.set(x, y, '#e8eeff')
    cv.save(out)


def necromancer_tombs(out, hero='necromancer'):
    """The royal tombs: a sarcophagus behind him, burial niches with skulls, green grave-light and fog."""
    cv = Canvas()
    GREEN = '#7dff9a'
    bricks(cv, Y0, 62, 10, 5, ['#1a1f1c', '#1e2420', '#222824', '#191d1a'], '#0f1211', 41)
    # burial niches in rows, each with a skull or bones
    rnd = random.Random(7)
    for ny in (-24, -8, 8, 24):
        for nx in range(X0 + 6, X1, 20):
            if 56 <= nx <= 100 and ny == 24:
                continue
            cv.rect(nx, ny, nx + 11, ny + 7, '#0a0c0b'); cv.rect(nx, ny + 7, nx + 11, ny + 7, '#2c332e')
            if rnd.random() < 0.7:
                sx = nx + rnd.randrange(2, 6)
                for j, row in enumerate(['.www.', 'wwwww', 'wDwDw', '.www.', '.w.w.']):
                    for i, ch in enumerate(row):
                        if ch == 'w':
                            cv.set(sx + i, ny + 2 + j, '#c9c2a6' if i < 3 else '#a8a18a')
                        elif ch == 'D':
                            cv.set(sx + i, ny + 2 + j, '#0a0c0b')
            else:
                cv.line(nx + 2, ny + 6, nx + 9, ny + 5, '#b0a98e')
    # floor
    for y in range(63, Y1):
        for x in range(X0, X1):
            cv.set(x, y, cv.dither2(x, y, hx('#141816'), hx('#1a1f1c'), (y - 63) / 27))
    # the Old King's tomb door behind him: a tall arched stone door, ajar, grave-light leaking out
    dx0, dx1, dtop, dbot = 66, 98, 14, 62
    dcx = (dx0 + dx1) / 2

    def door(x, y):
        r = (dx1 - dx0) / 2
        if y < dtop + r:
            return (x - dcx) ** 2 + (y - (dtop + r)) ** 2 <= r * r
        return dx0 <= x <= dx1 and y <= dbot
    for y in range(dtop - 4, dbot + 1):
        for x in range(dx0 - 4, dx1 + 5):
            if door(x, y):
                cv.set(x, y, '#2c322e' if x < dcx else '#262b28')
            elif any(door(x + ox, y + oy) for ox in (-3, 0, 3) for oy in (-3, 0, 3)):
                cv.set(x, y, '#3e463f')
    cv.rect(int(dcx), dtop, int(dcx), dbot, '#0a0c0b')
    for y in range(dtop + 2, dbot):  # the gap where the door stands ajar
        cv.set(int(dcx) + 1, y, '#9affb0' if y % 3 else '#6ad08a')
    for (x0, y0) in ((70, 30), (86, 30), (70, 46), (86, 46)):  # carved panels
        cv.rect(x0, y0, x0 + 8, y0 + 11, '#222724'); cv.rect(x0, y0, x0 + 8, y0, '#3a423b')
    crown = ['c.c.c', 'ccccc', 'cgcgc']
    for j, row in enumerate(crown):
        for i, ch in enumerate(row):
            if ch != '.':
                cv.set(80 + i, dtop + 4 + j, '#c9a84a' if ch == 'c' else '#7dff9a')
    cv.light(dcx + 1, 40, 30, GREEN, strength=0.45, squash=1.3, steps=4)
    for x in (60, 104):  # candles on stone stands
        cv.rect(x - 1, 50, x + 1, 61, '#3a403b'); cv.rect(x - 2, 49, x + 2, 49, '#4d544e')
        candle(cv, x, 48, 4, '#cfd0c0', '#b8ffb0')
    # low fog in soft horizontal bands over the floor
    for y in range(56, Y1):
        for x in range(X0, X1):
            n = math.sin(x / 19 + y * 0.9) * 0.5 + math.sin(x / 31 - y * 0.4) * 0.5
            t = max(0, n) * min(1, (y - 56) / 10) * 0.55
            if t * 16 > BAYER[y % 4][x % 4] + 0.5:
                cv.set(x, y, mix(cv.get(x, y), hx('#6f8f7a'), 0.3))
    place_hero(cv, hero, 82, 60, GREEN, 0, t=0.35, shade=('#0f1211', 0.15))
    cv.save(out)


def elf_forest(out, hero='elf'):
    """An old forest at dusk: huge trunks, a shaft of gold light, tall grass, fireflies."""
    cv = Canvas()
    cv.vgrad(Y0, 60, ['#1c2a22', '#24382a', '#2e4a30', '#3d5a34'])
    # far trunks, pale with distance
    for (x, w, c) in ((8, 5, '#2f4430'), (30, 4, '#2f4430'), (118, 4, '#2f4430'), (146, 6, '#2f4430'), (50, 3, '#334a33'),
                      (110, 3, '#334a33'), (-24, 5, '#2f4430'), (166, 4, '#2f4430')):
        cv.rect(x, Y0, x + w, 62, c)
    # shaft of light from the canopy onto the hero
    for y in range(Y0, 62):
        for x in range(X0, X1):
            cx = 70 + y * 0.25
            if abs(x - cx) < 9 + y * 0.12:
                cv.set(x, y, mix(cv.get(x, y), hx('#f0e2a0'), 0.18 if abs(x - cx) < 5 + y * 0.08 else 0.09))
    # near trunks with bark, framing him
    for (x, w) in ((-2, 16), (126, 22), (-38, 13), (180, 18)):
        for y in range(Y0, 64):
            for dx in range(w):
                c = '#3a2c20' if (dx + y // 3) % 5 else '#2c2118'
                if dx < 2:
                    c = '#4a3a2a'
                cv.set(x + dx, y, c)
        for k in range(6):  # roots
            rx = x + w // 2 + (k - 3) * 4
            cv.line(x + w // 2, 60, rx, 64, '#3a2c20')
    # canopy leaves along the top
    rnd = random.Random(14)
    for _ in range(1100):
        x, y = rnd.randrange(X0, X1), Y0 + int(abs(rnd.gauss(0, 9)))
        cv.set(x, y, rnd.choice(['#1a2a1c', '#22361f', '#2c4626', '#3a5a2c']))
    # ground and tall grass
    for y in range(60, Y1):
        for x in range(X0, X1):
            cv.set(x, y, cv.dither2(x, y, hx('#2a3a22'), hx('#22301c'), (y - 60) / 30))
    for _ in range(560):
        x, base = rnd.randrange(X0, X1), rnd.randrange(58, Y1)
        h = rnd.randrange(3, 8)
        c = rnd.choice(['#4a6a34', '#5a7a3a', '#3a5a2a', '#6a8a44'])
        lean = rnd.choice((-1, 0, 1))
        for j in range(h):
            cv.set(x + (lean if j > h // 2 else 0), base - j, c)
    # a moss-covered stone with an elven mark, by his feet
    cv.poly([(94, 60), (97, 52), (104, 51), (107, 60)], '#4a4f4a')
    cv.poly([(97, 52), (104, 51), (105, 54), (97, 55)], '#5a7a3a')
    cv.line(100, 55, 100, 58, '#9fe0c0'); cv.set(99, 56, '#9fe0c0'); cv.set(101, 56, '#9fe0c0')
    cv.light(82, 44, 28, '#f0e2a0', strength=0.35, squash=1.2, steps=3)
    # fireflies
    for (x, y) in ((60, 30), (66, 44), (100, 26), (108, 40), (72, 22), (96, 46), (40, 40), (120, 30), (76, 2), (94, -10), (24, 12), (150, 8)):
        cv.set(x, y, '#e8ff8a'); cv.light(x, y, 3, '#e8ff8a', strength=0.4, steps=1)
    place_hero(cv, hero, 82, 60, '#f0e2a0', -1, t=0.35)
    # grass in front of his feet
    for x in range(72, 94, 2):
        cv.set(x, 60, '#5a7a3a'); cv.set(x + 1, 59, '#4a6a34')
    cv.save(out)


def doctor_infirmary(out, hero='doctor'):
    """A plague-ward apothecary: shelves of jars, drying herbs, a lantern, an operating table with a sheet."""
    cv = Canvas()
    TEAL = '#7fe0d0'
    # plank wall
    for x in range(X0, X1):
        for y in range(Y0, 62):
            c = '#2a221e' if (x // 6) % 2 else '#262019'
            if x % 6 == 0:
                c = '#1a1512'
            cv.set(x, y, c)
    for (y, x0, x1) in ((-10, X0, 50), (20, X0, 50), (36, X0, 50), (-10, 112, X1 - 1), (20, 112, X1 - 1), (36, 112, X1 - 1)):
        cv.rect(x0, y, x1, y + 1, '#4a3a2a')
    # jars on the shelves
    rnd = random.Random(31)
    for (y, x0, x1) in ((-10, X0 + 2, 48), (20, X0 + 2, 48), (36, X0 + 2, 48), (-10, 114, X1 - 2), (20, 114, X1 - 2),
                        (36, 114, X1 - 2)):
        x = x0
        while x < x1 - 3:
            w, h = rnd.choice([(3, 5), (4, 6), (3, 4), (2, 6)])
            liq = rnd.choice(['#5ac0a0', '#c05a5a', '#a0c05a', '#7a5ac0', '#c0a05a'])
            cv.rect(x, y - h, x + w - 1, y - 1, '#9ab8b4')
            cv.rect(x, y - h + 2, x + w - 1, y - 1, liq)
            cv.rect(x, y - h - 1, x + w - 1, y - h - 1, '#6a4a2a')
            cv.set(x, y - h + 1, '#e0f0ee')
            x += w + rnd.randrange(1, 3)
    # drying herbs hanging from a beam
    cv.rect(X0, 4, X1 - 1, 6, '#3a2c20'); cv.rect(X0, 6, X1 - 1, 6, '#2a2018')
    for hx_ in range(56, 108, 9):
        cv.line(hx_, 7, hx_, 10, '#6a5a3a')
        for j in range(5):
            cv.set(hx_ - 1 + (j % 3), 11 + j, rnd.choice(['#5a7a3a', '#6a8a44', '#7a6a3a']))
    # floor
    for y in range(62, Y1):
        for x in range(X0, X1):
            cv.set(x, y, '#2c2620' if (x + y * 3) % 17 else '#221d18')
    cv.rect(X0, 61, X1 - 1, 61, '#1a1512')
    # operating table behind him, a sheet over it
    cv.rect(56, 46, 108, 49, '#5a4a3a'); cv.rect(58, 50, 59, 60, '#3a2c20'); cv.rect(105, 50, 106, 60, '#3a2c20')
    cv.poly([(57, 44), (107, 44), (108, 52), (100, 53), (92, 51), (80, 53), (66, 52), (56, 51)], '#b8c4c0')
    cv.line(57, 44, 107, 44, '#d8e4e0')
    # tray of tools on the table
    cv.rect(94, 42, 104, 43, '#8a9a9a')
    cv.line(95, 41, 98, 41, '#c8d8d8'); cv.line(100, 40, 103, 41, '#c8d8d8')
    # mortar and pestle
    cv.rect(60, 41, 64, 43, '#6a6a6a'); cv.line(63, 41, 66, 37, '#8a7a5a')
    # hanging lantern with a cold, clean light
    cv.line(82, 7, 82, 14, '#3a3a3a')
    cv.rect(80, 15, 84, 19, '#2a2a2a'); cv.rect(81, 16, 83, 18, '#c8fff0')
    cv.light(82, 22, 40, TEAL, strength=0.45, squash=1.1, steps=4)
    place_hero(cv, hero, 82, 61, TEAL, 0, t=0.3)
    cv.save(out)


def priest_chapel(out, hero='high_priest'):
    """A roofless chapel in the dungeon: tall plain windows, moonbeams, an altar where the reliquary glows."""
    cv = Canvas()
    GOLD = '#ffd98a'
    bricks(cv, Y0, 62, 12, 6, ['#2a2630', '#2e2a35', '#26222c'], '#18151c', 55, lip=0.06)
    # tall arched windows, night beyond
    for wx in (-8, 36, 80, 124, 168):
        for y in range(6, 44):
            for x in range(wx - 6, wx + 7):
                if y > 12 or (x - wx) ** 2 + (y - 12) ** 2 <= 36:
                    t = (y - 6) / 38
                    cv.set(x, y, cv.dither2(x, y, hx('#101530'), hx('#1c2448'), t))
        cv.rect(wx, 6, wx, 43, '#3a3542')  # mullion
        cv.rect(wx - 6, 26, wx + 6, 26, '#3a3542')
        for (x, y) in ((wx - 3, 10), (wx + 4, 16), (wx - 4, 30), (wx + 3, 36)):
            cv.set(x, y, '#cfd6ff')
    # broken roof: a ragged gap at the top with a moonbeam falling on the altar
    for x in range(X0, X1):
        top = Y0 + 9 + int(3 * math.sin(x / 4) + 3 * math.sin(x / 11)) if 46 < x < 116 else Y0 - 1
        for y in range(Y0, top + 1):
            cv.set(x, y, '#0c0f22')
    for y in range(Y0, 62):
        for x in range(X0, X1):
            if abs(x - (88 - y * 0.12)) < 6 + y * 0.08:
                cv.set(x, y, mix(cv.get(x, y), hx('#c8d0ff'), 0.12))
    # floor and steps
    for y in range(62, Y1):
        for x in range(X0, X1):
            cv.set(x, y, '#221e28' if (x // 10 + y // 5) % 2 else '#1e1a24')
    cv.rect(52, 58, 112, 61, '#3a3542'); cv.rect(52, 58, 112, 58, '#4a4552')
    # altar behind him with the reliquary on it
    cv.rect(66, 44, 98, 57, '#4a4552'); cv.rect(66, 44, 98, 45, '#5c5664'); cv.rect(68, 47, 96, 56, '#3e3946')
    cv.rect(70, 46, 94, 47, '#e8e0d0')  # altar cloth
    cv.rect(79, 24, 85, 43, '#4a4552'); cv.rect(79, 24, 79, 43, '#5c5664')  # a pillar rising from the altar
    cv.rect(77, 22, 87, 23, '#5c5664')
    cv.rect(76, 15, 88, 21, '#c9a84a'); cv.rect(77, 13, 87, 14, '#e0c060'); cv.rect(81, 10, 83, 12, '#e0c060')
    cv.rect(78, 16, 86, 20, '#fff0b0')
    for x in (70, 94):
        candle(cv, x, 43, 5)
    cv.light(82, 20, 30, GOLD, strength=0.5, squash=1.2, steps=4)
    place_hero(cv, hero, 82, 61, GOLD, 0, t=0.35)
    cv.save(out)


def conjurer_circle(out, hero='conjurer'):
    """A summoning room: a glowing circle of runes on the floor, lecterns with open pacts, small eyes in the dark."""
    cv = Canvas()
    VIOLET = '#c58bff'
    bricks(cv, Y0, 58, 9, 5, ['#1e1a28', '#221d2e', '#1a1724'], '#110f17', 63)
    for y in range(59, Y1):
        for x in range(X0, X1):
            cv.set(x, y, cv.dither2(x, y, hx('#1a1622'), hx('#14111b'), (y - 59) / 31))
    # the circle, drawn in perspective on the floor around his feet
    cx, cy, rx, ry = 82, 66, 36, 10
    for a in range(0, 360, 1):
        r = math.radians(a)
        for k, c in ((0, '#c58bff'), (-4, '#8a5ac0')):
            x, y = cx + (rx + k) * math.cos(r), cy + (ry + k * 0.3) * math.sin(r)
            cv.set(int(round(x)), int(round(y)), c)
    rnd = random.Random(3)
    for a in range(0, 360, 20):  # runes between the rings
        r = math.radians(a + 10)
        x, y = int(cx + (rx - 2) * math.cos(r)), int(cy + (ry - 0.6) * math.sin(r))
        g = rnd.choice(['x', 'l', 't', 'v'])
        pts = {'x': ((0, 0), (1, 1), (-1, 1), (1, -1)), 'l': ((0, 0), (0, -1), (1, 0)), 't': ((0, 0), (-1, -1), (0, -1), (1, -1)),
               'v': ((0, 0), (-1, -1), (1, -1))}[g]
        for dx, dy in pts:
            cv.set(x + dx, y + dy, '#e8c8ff')
    # an inner ring and three small circles where the creatures are called
    for a in range(0, 360, 2):
        r = math.radians(a)
        cv.set(int(round(cx + rx * 0.55 * math.cos(r))), int(round(cy + ry * 0.55 * math.sin(r))), '#a070e0')
    for a in (210, 330, 90):
        r = math.radians(a)
        ox, oy = cx + rx * 0.78 * math.cos(r), cy + ry * 0.78 * math.sin(r)
        for b in range(0, 360, 30):
            rb = math.radians(b)
            cv.set(int(round(ox + 3 * math.cos(rb))), int(round(oy + 1.2 * math.sin(rb))), '#e8c8ff')
    cv.light(cx, cy - 6, 46, VIOLET, strength=0.5, squash=0.6, steps=4)
    # lecterns with open books, either side within the phone view
    for lx in (58, 106):
        cv.rect(lx, 46, lx + 1, 60, '#3a2c24'); cv.poly([(lx - 5, 44), (lx + 6, 44), (lx + 4, 47), (lx - 3, 47)], '#4a3a2c')
        cv.rect(lx - 4, 42, lx - 1, 44, '#e8dcc0'); cv.rect(lx + 1, 42, lx + 4, 44, '#d8ccb0'); cv.set(lx, 43, '#6a3a8a')
        cv.light(lx, 40, 6, VIOLET, strength=0.4, steps=2)
    # the creatures he can call, as eyes in the dark
    for (x, y, c) in ((20, 30, '#ff5a5a'), (28, 44, '#ffd84a'), (134, 26, '#5affc0'), (146, 42, '#ff8a3a'), (12, 52, '#c58bff'), (-18, 38, '#ffd84a'),
                      (174, 34, '#ff5a5a'), (40, 2, '#5affc0'), (118, -8, '#c58bff')):
        cv.set(x, y, c); cv.set(x + 2, y, c)
    # floating motes
    for _ in range(18):
        x, y = rnd.randrange(50, 114), rnd.randrange(20, 58)
        cv.set(x, y, rnd.choice(['#e8c8ff', '#c58bff']))
    place_hero(cv, hero, 82, 62, VIOLET, 0, t=0.4)
    cv.save(out)


def ratking_sewer(out, hero='rat_king'):
    """His court in the sewers: a throne of crates and cheese under a drain grate, green water, rats watching."""
    cv = Canvas()
    MOSS = '#a6ff5a'
    # vaulted tunnel: curved brick ceiling and walls
    bricks(cv, Y0, 66, 8, 4, ['#26302a', '#2a352d', '#222b25'], '#151b17', 71)
    for y in range(Y0, 40):
        for x in range(X0, X1):
            d = ((x - 80) / 135) ** 2 + ((y - 44) / 74) ** 2
            if d > 1:
                cv.set(x, y, '#0d110e')
    # drain grate in the ceiling with light falling through
    cv.rect(70, Y0 + 2, 94, Y0 + 8, '#151b17')
    for x in range(71, 94, 3):
        cv.rect(x, Y0 + 3, x + 1, Y0 + 7, '#c8d8a0')
    for y in range(Y0 + 8, 62):
        for x in range(X0, X1):
            if abs(x - 82) < 10 + y * 0.12:
                cv.set(x, y, mix(cv.get(x, y), hx('#d8e8b0'), 0.1))
    # walkway and water channel
    cv.rect(X0, 60, X1 - 1, 66, '#2e3a32'); cv.rect(X0, 60, X1 - 1, 60, '#3c4a40')
    for y in range(67, Y1):
        for x in range(X0, X1):
            t = math.sin(x / 3 + y) * 0.5 + 0.5
            cv.set(x, y, cv.dither2(x, y, hx('#1e3a2a'), hx('#2a4a34'), t * 0.5))
    for x in range(X0 + 5, X1, 7):
        cv.rect(x, 70 + (x // 7) % 3 * 6, x + 3, 70 + (x // 7) % 3 * 6, '#4a7a52')
    # the throne: stacked crates, a draped red cloth, a wheel of cheese
    cv.rect(66, 34, 98, 59, '#5a4028'); cv.rect(66, 34, 98, 35, '#6e5032')
    for x in range(66, 99, 8):
        cv.rect(x, 34, x, 59, '#3e2c1c')
    cv.rect(66, 46, 98, 46, '#3e2c1c')
    cv.rect(70, 24, 94, 33, '#5a4028'); cv.rect(70, 24, 94, 25, '#6e5032'); cv.rect(82, 24, 82, 33, '#3e2c1c')
    cv.poly([(72, 26), (92, 26), (96, 50), (68, 50)], '#7a2030')
    cv.poly([(72, 26), (92, 26), (91, 29), (73, 29)], '#9a3040')
    cv.poly([(100, 59), (112, 59), (112, 53)], '#e8c84a')
    cv.poly([(100, 59), (112, 53), (110, 52)], '#f4dc6a')
    cv.rect(100, 59, 112, 59, '#c8a83a')
    for (x, y) in ((106, 57), (109, 56), (110, 58)):
        cv.set(x, y, '#b89a2a')
    # torches on the wall, sickly light
    for tx in (40, 124):
        cv.rect(tx, 30, tx, 36, '#3b2a1e'); cv.set(tx, 29, '#c8ff6a'); cv.set(tx, 28, '#ffd86b')
        cv.light(tx, 30, 18, MOSS, strength=0.35, steps=3)
    cv.light(82, 30, 34, MOSS, strength=0.3, squash=1.1, steps=3)
    # loyal rats on the walkway, eyes catching the light
    for (x, y, d) in ((50, 59, 1), (58, 59, 1), (118, 59, -1), (128, 59, -1)):
        rat = ['..bb...', '.bbbbbh', 'bbbbbbe', '.bbbbn.', '.f..f..']
        for j, row in enumerate(rat):
            for i, ch in enumerate(row):
                c = {'b': '#5a4a48', 'h': '#6a5a58', 'e': '#ff5a5a', 'n': '#d89a9a', 'f': '#3a2e2c'}.get(ch)
                if c:
                    cv.set(x + (i if d > 0 else 6 - i), y - 4 + j, c)
        tx = x - 1 if d > 0 else x + 7
        cv.line(tx, y - 1, tx - 3 * d, y, '#c88a8a')
    place_hero(cv, hero, 82, 59, MOSS, 0, t=0.35)
    cv.save(out)


def time_tower(out, hero='time_shifter'):
    """Inside his clock tower: the great clock face lit from behind, gears, falling sand, cold blue hour-light."""
    cv = Canvas()
    BLUE = '#6fc4ff'
    bricks(cv, Y0, 62, 12, 6, ['#1c2230', '#202838', '#1a1f2c'], '#10141c', 88)
    # big gears in the dark, left and right
    def gear(gx, gy, r, teeth, col, dark):
        for y in range(gy - r - 3, gy + r + 4):
            for x in range(gx - r - 3, gx + r + 4):
                d = math.hypot(x - gx, y - gy)
                a = math.atan2(y - gy, x - gx)
                tooth = (math.cos(a * teeth) > 0.3) and d <= r + 2
                if d <= r or tooth:
                    cv.set(x, y, col if d > r * 0.45 else dark)
                    if r * 0.3 < d < r * 0.45:
                        cv.set(x, y, '#10141c')
                if d <= 1.5:
                    cv.set(x, y, '#8a7a4a')
    gear(26, 22, 14, 10, '#3a3a40', '#2a2a30')
    gear(46, 44, 8, 7, '#45403a', '#302c28')
    gear(136, 46, 16, 12, '#3a3a40', '#2a2a30')
    gear(-12, 40, 18, 13, '#3a3a40', '#2a2a30')
    gear(120, 8, 11, 9, '#45403a', '#302c28')
    gear(176, 14, 17, 12, '#3a3a40', '#2a2a30')
    # the great clock face behind him, glass lit from outside
    fx, fy, fr = 82, 28, 22
    for y in range(fy - fr - 3, fy + fr + 4):
        for x in range(fx - fr - 3, fx + fr + 4):
            d = math.hypot(x - fx, y - fy)
            if d <= fr:
                cv.set(x, y, cv.dither2(x, y, hx('#9fc8e8'), hx('#c8e4f4'), 1 - d / fr))
            elif d <= fr + 3:
                cv.set(x, y, '#5a4a2a' if d < fr + 1.5 else '#3e3220')
    for i in range(12):  # hour marks
        a = math.radians(i * 30)
        for k in (fr - 2, fr - 3) if i % 3 == 0 else (fr - 2,):
            cv.set(int(round(fx + k * math.sin(a))), int(round(fy - k * math.cos(a))), '#2a3a4a')
    # the hands, seen from behind: hour hand only - his minute hand is in his grip
    cv.line(fx, fy, fx - 8, fy - 8, '#2a3a4a'); cv.line(fx + 1, fy, fx - 7, fy - 8, '#2a3a4a')
    cv.disc(fx, fy, 1.5, '#5a4a2a')
    cv.light(fx, fy + 16, 44, BLUE, strength=0.45, squash=0.9, steps=4, mask=lambda x, y: math.hypot(x - fx, y - fy) > fr)
    # floor
    for y in range(62, Y1):
        for x in range(X0, X1):
            cv.set(x, y, '#242a36' if (x // 8 + y // 4) % 2 else '#1e2430')
    cv.rect(X0, 61, X1 - 1, 61, '#10141c')
    # an hourglass on a pedestal, sand running
    hx0, hy0 = 106, 44
    cv.rect(hx0 - 3, hy0 + 14, hx0 + 3, 60, '#3a3542'); cv.rect(hx0 - 4, hy0 + 13, hx0 + 4, hy0 + 13, '#4a4552')
    cv.rect(hx0 - 4, hy0, hx0 + 4, hy0, '#8a6a2a'); cv.rect(hx0 - 4, hy0 + 12, hx0 + 4, hy0 + 12, '#8a6a2a')
    for j in range(1, 12):
        w = abs(6 - j) * 3 // 5 + 1
        cv.rect(hx0 - w, hy0 + j, hx0 + w, hy0 + j, '#9fc8e8')
        if j < 5 and j > 2:
            cv.rect(hx0 - w + 1, hy0 + j, hx0 + w - 1, hy0 + j, '#e8c87a')
        if j > 8:
            cv.rect(hx0 - w + 1, hy0 + j, hx0 + w - 1, hy0 + j, '#e8c87a')
    cv.set(hx0, hy0 + 6, '#e8c87a'); cv.set(hx0, hy0 + 7, '#e8c87a')
    # loose sand drifting down in the light
    rnd = random.Random(12)
    for _ in range(22):
        cv.set(rnd.randrange(60, 104), rnd.randrange(8, 58), rnd.choice(['#e8c87a', '#c8a85a']))
    place_hero(cv, hero, 80, 61, BLUE, 0, t=0.35)
    cv.save(out)


SCENES = {'sorceress': sorceress_tower, 'exile': exile_pass, 'necromancer': necromancer_tombs, 'elf': elf_forest,
          'gnoll': gnoll_cave, 'doctor': doctor_infirmary, 'high_priest': priest_chapel, 'conjurer': conjurer_circle,
          'rat_king': ratking_sewer, 'time_shifter': time_tower}

if __name__ == '__main__':
    outdir = sys.argv[1]
    for k, f in SCENES.items():
        if len(sys.argv) > 2 and k not in sys.argv[2:]:
            continue
        f(f'{outdir}/fork_{k}.png')
