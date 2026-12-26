# Hero selection backgrounds (borrowed heroes)

Each borrowed hero stands in a place from their story, drawn as pixel art on a 240x135 canvas and saved at 4x
(960x540). `ForkUi.fitSplash` shows each pixel with a whole number of screen points, so none looks stretched; on some
screens that cuts a little off the edges. The scenes use the coordinates of a 160x90 stage in the middle of the canvas
(x from -40 to 199, y from -30 to 104). The hero is their own 24x32 victory portrait
(`custom/avatars_fork.png`), so only the backgrounds are new art.

Regenerate (Python 3 + Pillow), from the repository root:

    python3 tools/art/hero-places/scenes.py core/src/main/assets/splashes            # all ten
    python3 tools/art/hero-places/scenes.py core/src/main/assets/splashes elf gnoll  # some

Rules the scenes follow, so phones held upright still show the hero:
- A portrait phone shows only the middle of the picture (about x 50-111) and the buttons cover
  the bottom third. The hero stands at x ~82 with feet on y 59-62; what matters sits between x 50 and 111.
- Landscape shows the whole picture, so the sides carry the rest of the place.
- One light colour per hero, flat pixel colours, no outline, light from one side (see docs/fork/SPRITES.md).
