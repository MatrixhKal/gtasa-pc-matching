# 2026-12-05: (numG) the paths', road blocks' and car AI's numbers named (#4452)

pathfind.cpp/.h, roadblocks.cpp and carai.cpp had no #4452 note yet. Their tuning was named by #4545/#4596 and #4609;
this takes what's left with a meaning and puts the note on the rest.

## Done

- pathfind.h: Android's `PF_HASH_TABLE_SIZE` for apHashTable's size (Android's header has it there too); the
  existing `PF_COORS_SCALE` for CPathNode's and CCarPathLink's coordinate eighths (`SetCoors`, `GetCoors`,
  `GetCoorsX/Y`); invented and marked `real name unknown`: `PF_LINK_INDEX_BITS`/`PF_LINK_INDEX_MASK` (a link address's
  region in its top 6 bits, its index in the low 10) and `PF_ROUTE_MAX_NODES` (ComputeRoute's search takes as many
  nodes as a CNodeRoute holds; its own `MAX_NUM_ROUTE_ELEMENTS` is private to it).
- pathfind.cpp: `sizeof` for LoadPathFindData's five 4-byte counts; `PF_ROUTE_MAX_NODES` in ComputeRoute.
- roadblocks.cpp: `sizeof` for roadblox.dat's count and nodes; pathfind.h's `PF_HALF_WIDTH_SCALE` for the
  reservation's `Width / 16.0f` (FindNodeCoorsForScript already uses it for the same half width).
- carai.cpp: carctrl.h's `CARCTRL_SPEED_SCALE` for the police's `m_fMaxFlatVelocity * 60.0f` (a per-frame speed times
  it is in CruiseSpeed's units, as carctrl.h says).

## Decided

- A note in each file for what stays bare, all Android's literals too: pathfind.cpp's compass octant (`PI / 4.0f`),
  starting dot product, random link fractions in 256ths, the wander seed's nibbles, AddNodeToNewInterior's six link
  subscripts, the byte-capped distance, the 28-byte node and NodeList's unread 32; pathfind.h's bit-field widths;
  roadblocks.cpp's random turns and nudges, the weapon roll, the stand-still blend delta and the cops' places;
  carai.cpp's chances, the reverse tries' `case`s, the `1000.0f / 60.0f` step (as carctrl.cpp keeps it) and the
  0.001f length floor.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: pathfind.cpp 31 → 24, pathfind.h 18 → 5, roadblocks.cpp 22 → 19,
carai.cpp 14 → 10.
