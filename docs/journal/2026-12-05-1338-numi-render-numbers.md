# 2026-12-05: (numI) the render, pipe and other small files' numbers named (#4452)

Eighteen small files with no #4452 note yet: Audio/audiozones.cpp (held for numH's #5280, now in),
Interiors/InteriorInit_overlay.cpp, Clothes/OctTree.cpp, Renderer/2dEffect.cpp and Draw.cpp, the building pipes
(MBR/CustomBuildingDNPipeline.cpp, CustomBuildingPipeline.cpp, CustomBuildingRenderer.cpp) and CarFXRenderer.cpp,
Effects/fxPrim.cpp and fxSystem.cpp, Text/messages.cpp, Animation/AnimManager.cpp, Weapons/BulletInfo.cpp,
skeleton/skeleton.cpp, Objects/ProcObjects.cpp, Maths/matrix.h and Core/Camera.h.

## Done

- audiozones.cpp: CAudioZones' arrays and active limits by numH's audiozones.h names (`NUM_AUDIO_SPHERES`,
  `NUM_AUDIO_BOXES`, `NUM_ACTIVE_AUDIO_ZONES`).
- InteriorManager.h, invented (Android has the literal): `INTERIOR_PICKUPS_INTERVAL` (180000 ms), Interior_c::AddPickups'
  wait and InteriorManager_c::Init's start; Init's two loops by `MAX_INTERIORS` and `MAX_INTERIOR_GROUPS`.
- Draw.h, invented: `WIDESCREEN_ASPECTRATIO` (16.0f / 9.0f) and `WIDESCREEN_BORDERS_ASPECTRATIO` (5.0f / 4.0f), next
  to dma.h's `DEFAULT_ASPECTRATIO`, for CalculateAspectRatio.
- CustomBuildingRenderer.h, invented: `BUILDING_DN_DAWN_START`/`_END` (360/420 minutes), `BUILDING_DN_DUSK_START`/`_END`
  (1200/1260) and `BUILDING_DN_FADE_MINUTES` (60.0f), UpdateDayNightBalanceParam's day.
- Notes in every file; Camera.h and matrix.h get a short comment where their literals are.

## Decided

- ProcObjects.cpp's `/ 180.0f * PI` and skeleton.cpp's `* 180.0f / rwPI` stay: Maths.h's DEGTORAD multiplies first,
  a different float result, and skeleton.cpp is RenderWare's skeleton with rwPI.
- AnimManager.cpp's 260 is Windows' MAX_PATH, which the file doesn't include; the note says so.
- CarFXRenderer.cpp's GTA_FIXES block keeps its 32; left as it is.
- Left bare: buffers, the octree's bit picks and palette layout, the road sign flags' decodes, the D3D vertex
  declaration's 5 elements and env matrices, the DN thresholds, fxPrim's matrix values by index, random fractions and
  rolls, the message tokens' lengths, the bullet's particles, damage multiplier and push, matrix rows of four, Camera.h's
  paddings, target history and three CCams.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: audiozones.cpp 9 → 3, InteriorInit_overlay.cpp 12 → 9, Interior.cpp 85 → 84,
Draw.cpp 7 → 1, CustomBuildingRenderer.cpp 8 → 0; the other fourteen keep their counts (notes).
