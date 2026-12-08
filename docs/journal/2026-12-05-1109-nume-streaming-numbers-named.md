# 2026-12-05: (numE) streaming.cpp's numbers named, third pass (#4452)

num3's #4991 named streaming.cpp's model ids, population groups, levels and array sizes, and num5's #5026 Init's
sizes and defaults. The file had no #4452 note yet. This pass names the sector arithmetic and the streaming's limits.

## Done

- World.h's existing macros: `SECTOR_FROM_COORD` for the eight `CMaths::Floor(x / 50.0f + 60.0f)` in
  AddModelsToRequestList and InstanceLoadedModels, `WORLD_TO_LOD_SECTOR` for AddLodsToRequestList's four
  `(Int32)(x / 200.0f + 15.0f)`. DeleteAllRwObjects keeps its `floor(x / 50.0f + 60.0f)`, commented:
  `floor(WORLD_TO_SECTOR(x))` changes 5 bytes of it (the macro's brackets, World.h's scheduler-node comment).
- CdStream.h's `CDSTREAM_STATUS_READING` and `CDSTREAM_STATUS_QUEUED` for ProcessLoadingChannel's 255 and 250.
- streaming.cpp, invented (Android has the literals): `STREAMING_HIGH_CAMERA_HEIGHT` (Update's and
  RemoveLeastUsedModel's 50 over the ground), `STREAMING_RADIUS`/`STREAMING_INTERIOR_RADIUS` (80, 40),
  `STREAMING_MIN_ZONE_PEDS`, `STREAMING_MIN_VEHICLES` and `STREAMING_MIN_VEHICLES_HIGH` (RemoveLeastUsedModel's and
  StreamZoneModels' floors), `STREAMING_LARGE_FILE_SECTORS` (RequestModelStream's 200).
- A note after the includes for what stays bare.

## Decided

- Left bare, in the note: model ids, one-off timings, frame staggers and random chances, the boats' height and reach,
  IsVeryBusy's 5, LoadAllRequestedModels' 10, AddModelsToRequestList's `radius / 50.0f`, the death's 3 sectors, the
  loops' model ranges, the gangs' 5 members, LoadScene's 5 vehicles, the boot defaults (other values than Init's
  `STREAMING_DEFAULT_*`).
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: streaming.cpp 86 → 41 counted literals.
