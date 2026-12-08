# 2026-12-05: (numE) Radar.cpp's numbers named, second pass (#4452)

num3's #4990 named the blips' colours, DisplayThisBlip's force, the legend's layout, the sprites' sizes, the runway
lights and the 3D markers, and commented the drawing shapes at their functions. The file had no #4452 note yet. This
pass names what still had a meaning and adds the note.

## Done

- Radar.h, invented (Android has the literals): `BLIP_MARKER_SCALE_MAX`/`BLIP_MARKER_SCALE_STEP` (the debug marker's
  shrinking scale, twice), `BLIP_HIGHER_MARGIN`/`BLIP_LOWER_MARGIN` (an arrow blip's height test against the player,
  three times), `RADAR_ZONE_FLASH_PERIOD` (a flashing zone's sine, `& (PERIOD - 1)` and `TWOPI / PERIOD`, twice),
  `RADAR_PLANE_HEIGHT_FOR_ZOOM` (the plane's height over 200, which the range comment already described) and
  `MAP_CURSOR_MOUSE_MARGIN` (DrawBlips' 60, the options map's mouse margin; Android has no mouse).
- Existing names: `RADAR_MAP_HALF_WIDTH` for DrawRadarMap's 3000 (the map's corner, as RADAR_TILE_SIZE's comment says)
  and `DEFAULT_HUD_WIDTH / 2.0f`, `DEFAULT_HUD_HEIGHT / 2.0f` for the frontend map's centre (320, 224).
- A note after the includes for what stays bare.

## Decided

- Left bare, in the note: CRGBA colours and full alphas, the shapes num3 commented, CalculateBlipAlpha's fade,
  ShowRadarMarker's arms, the marker cones' sizes and heights, the plane's horizon box, the north sprite's square root
  of 2, the searchlight's 0.6f, the runway's quarter turn, FLASH_EVERY_N_FRAME's argument; airstrip_table is data.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: Radar.cpp 215 → 195 counted literals.
