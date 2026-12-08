# 2026-12-05: (numD) clouds' numbers named, second pass (#4452)

The earlier passes named clouds.h's table sizes and the volumetric clouds' and moving fog's distances, and num1 noted
the file's tuning floats. This pass names what's left with a meaning and adds the int note.

## Done

- clouds.h, invented (Android has the literals): `NUM_VOLUMETRIC_CLOUD_QUADS` (a volumetric cloud's three quads:
  quadNormal, the render's per-quad alphas and colours, and the colour step of
  `NUM_VOLUMETRIC_CLOUD_VERTICES / NUM_VOLUMETRIC_CLOUD_QUADS` vertices), `STARS_RISE_HOUR`/`STARS_SET_HOUR` (the hours
  the stars fade in and out over, and the shooting stars' limit).
- VolumetricCloudsRender's 2034 and MovingFogRender's 2046 are `TEMPBUFFERVERTSIZE / N * N` with N a cloud's or fog
  patch's vertex count: the buffer is drawn when it holds as many whole clouds or patches as fit.
- Comments for the bottom and fluffy clouds' 512 and 256 unit wrap round the camera, and an int note under num1's float
  note.

## Decided

- The moon's 220 (its brightness and its peak minute, 03:40), the stars' 60 minutes, the shooting star's period and
  paths (already commented), colours and the sky polys' quad stay literals, in the note.
- `#define`s only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: clouds.cpp 262 → 251 counted literals.
