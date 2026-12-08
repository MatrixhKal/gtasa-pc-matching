# 2026-12-05: (numK) the lights', occluders', texture stores' and other renderer files' numbers named (#4452)

Thirteen renderer, RwStuff and pipe files had no #4452 note yet. This names what has a meaning and notes the rest.

## Done

- lights.h, invented and marked `real name unknown` (Android has the literals): `NUM_EXTRA_DIRECTIONALS_MAIN_MAP` (the
  4 extra directionals AddAnExtraDirectionalLight takes on the main map) and `NUM_ROAD_GROUP_COLOURS` (the 7 debug
  colours of SetAmbientColoursToIndicateRoadGroup). lights.cpp also uses the existing `NUM_EXTRA_DIRECTIONALS` for
  LightStrengths, an interior's count and RemoveExtraDirectionalLights' loop.
- occlusion.h, invented: `OCCLUDER_UNITS_PER_METRE` (4.0f: the centre and sizes are in quarter metres) and
  `OCCLUDER_ROTATION_STEPS` (256.0f: the rotations are 256ths of a turn), in all eighteen accessors.
- TxdStore.h, invented: `NUM_TXD_SPECIAL_SLOTS` (gSpecialSlots and Initialise's loop).
- handy.cpp, invented: `MAX_BONE_TRANSLATIONS` (64) and `BONE_STACK_SIZE` (the hierarchy walks' 32-deep stack, twice).
- PC_GrassRenderer.cpp: the existing `NUM_PPPLANTBUF_MODEL_SETS` for the constructor's loop.

## Decided

- Notes only, for what stays bare: credits_overlay.cpp's CRGBA colours; TexturePool.cpp's mip chain 4/3,
  D3DIndexBufferPool::Find's 0x7FFFFFFF start and the uncalled 5000; handy.cpp's RWRGBALONG colours and alpha
  reference 2; TxdStore.cpp's MAX_PATH 260; Lines.cpp's strip indices and colour bytes; 2DEffect.h's three no-go areas,
  the roadsign flags' unused bits and the 4-byte effect count; sprite2d.h's 8 corners and a quad's two triangles;
  windmodifiers.cpp's random wobble; PC_GrassRenderer.cpp's byte clamp; CustomPipelinesCommon.cpp's 1/255 and white;
  CustomCarEnvMapPipeline.h's 255 shininess byte (not ENVMAP_SHININESS_SCALE's 254) and the 24-byte spec map name.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: lights.cpp 20 → 13, occlusion.h 19 → 1, handy.cpp 6 → 3, TxdStore.cpp 3 → 1,
PC_GrassRenderer.cpp 3 → 2; credits_overlay.cpp 19, TexturePool.cpp 6, Lines.cpp 6, 2DEffect.h 6, sprite2d.h 5,
windmodifiers.cpp 3, CustomPipelinesCommon.cpp 3 and CustomCarEnvMapPipeline.h 3 keep theirs (notes only).
