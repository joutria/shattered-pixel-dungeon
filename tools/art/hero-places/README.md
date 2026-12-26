# Hero selection backgrounds (borrowed heroes)

Each borrowed hero stands in a place from their story, drawn as pixel art on a 160x90 canvas and saved at 5x
(800x450, the size `HeroSelectScene` expects). The hero is their own 24x32 victory portrait
(`custom/avatars_fork.png`), so only the backgrounds are new art.

Regenerate (Python 3 + Pillow), from the repository root:

    python3 tools/art/hero-places/scenes.py core/src/main/assets/splashes            # all ten
    python3 tools/art/hero-places/scenes.py core/src/main/assets/splashes elf gnoll  # some

Rules the scenes follow, so phones held upright still show the hero:
- A portrait phone shows only the middle of the picture (about x 55-105 of the canvas) and the buttons cover
  the bottom third. The hero stands at x ~82 with feet on y 59-62; what matters sits between x 56 and 106.
- Landscape shows the whole picture, so the sides carry the rest of the place.
- One light colour per hero, flat pixel colours, no outline, light from one side (see docs/fork/SPRITES.md).
