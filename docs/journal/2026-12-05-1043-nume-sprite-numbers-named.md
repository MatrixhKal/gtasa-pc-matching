# 2026-12-05: (numE) Sprite.cpp's numbers named (#4452)

num3's #4997 explained Sprite.cpp's 161 corner subscripts in one comment and left them; Sprite.h already had
`MAX_SPRITES_IN_BUFFER`, whose comment gives a quad's 4 vertices and 6 indices. The file had no #4452 note yet.

## Done

- Sprite.h, invented (Android has the literals): `SPRITE_NUM_VERTICES` and `SPRITE_NUM_INDICES`, for the buffered
  sprites' `nSpriteBufferIndex * 4` and `* 6` (FlushSpriteBuffer, the vertex slots, AddTrilistIndices' calls), the
  corner arrays `x[4], y[4], u[4], v[4]`, the loops over them, the static `verts[4]` and the fans' vertex counts.
- `SPRITE_NEAR_FADE_START` and `SPRITE_NEAR_FADE_END` (2.3 and 1.3), the near fade that RenderOneXLUSprite_Triangle
  and RenderOneXLUSprite_Rotate_Aspect share.
- A note after the includes for what stays bare. Lines the longer names took past 120 columns are wrapped.

## Decided

- The corner subscripts stay as num3 left them (his comment explains them); the triangle's 3 vertices, the UV edges,
  the clipped corner's 0.5f and the fade's 255 stay bare, in the note.
- `#define`s only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: Sprite.cpp 213 → 140 counted literals (137 of them the corner subscripts).
