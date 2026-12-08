# 2026-12-06: procedural objects deleted on a restart leave the temp object count (GTA_FIXES, soakA, #4427)

A slow leak in PC's own code, found by a long soak run of the Linux port (#4427, soakA). The matching builds don't
define `GTA_FIXES`, so their bytes are unchanged.

**Found.** The headless port logged `CObject::nNoTempObjects` once a game minute. In a run that saves and loads every
200 s of game time, its lowest value rose in steps at some loads, to 74 after 55 loads. With no loads it always went
back to 0. A probe in `ProcSurfaceInfo_c::Exit` caught a load that deleted 16 dynamic procedural objects (`sand_josh1`)
while the count was 16, and the count stayed 16.

**Cause.** `ProcSurfaceInfo_c::AddObject` counts each dynamic procedural object in `CObject::nNoTempObjects`, and
`ProcObjectMan_c::ProcessTriangleRemoved` takes it off. `ProcSurfaceInfo_c::Exit`, run from
`CGame::ShutDownForRestart` on every load and new game, deletes them without that, and they're `GAME_OBJECT`s, so
`~CObject` doesn't either. Nothing resets the count. At `MAX_TEMP_OBJECTS` (150) no more dynamic procedural objects,
flying car parts, beach toys or hand-signal props are made.

Android's `Exit` is the same.

**Fix.** Under `GTA_FIXES`, `Exit` takes each object it deletes off the count, as `ProcessTriangleRemoved` does.

**Checked.** See the PR.
