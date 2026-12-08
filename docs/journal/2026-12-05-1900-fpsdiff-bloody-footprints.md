# 2026-12-05: a ped leaves as many bloody footprints at every frame rate (GTA_FIXES, fpsDiff, #4956)

Part of #4956, found by fpsDiff's differential sweep (the same scenarios run at 30 and 140 fps, game quantities logged
against the game clock and compared). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch logger (not committed): headless
i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game time
("uncapped" is the real clock). A runtime switch put the fix on and off in one binary. A male01 is killed 1.2 m in front
of CJ at Grove Street; its pool starts 2 s later and reaches CJ, and 9 s in CJ runs (stick full) or walks (stick at 50)
out of it. The bloody footprints are the permanent shadows with `gpBloodPoolTex` and a 3000 ms life.

| CJ leaving a blood pool | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| running: prints / trail: PC | 8 / 14.1 m | 8 / 14.1 | 6 / 10.0 | 4 / 5.8 | 3 / 3.7 | 1 / 0.2 |
| fix | 8 / 14.1 | 8 / 14.1 | 8 / 14.1 | 8 / 14.2 | 8 / 14.2 | 8 / 14.2 |
| walking: prints / trail: PC | 8 / 6.4 m | 7 / 5.4 | 6 / 4.5 | 4 / 2.7 | 3 / 1.8 | 2 / 0.8 |
| fix | 8 / 6.4 | 8 / 6.4 | 8 / 6.4 | 8 / 6.4 | 8 / 6.4 | 8 / 6.5 |

**Cause.** Standing in a pool (`CTaskSimpleDead`'s blood in TaskBasic.cpp) sets a living ped's `m_nTimeOfDeath` to
`BLOODY_FOOTPRINTS_COUNT` (200). Each footprint (`CPed::DoFootLanded`, and `CTaskSimpleJump`'s at a jump) takes
`PED_BLOODY_FOOTPRINT_STEP` (20) off it, and `CPed::PlayFootSteps` takes one more off every frame. At 25 fps a running
CJ spends the count on 8 prints and 66 frames; at 140 fps the frames take it in about a second.

**Fix.** Under `GTA_FIXES` the extra step comes once every 40 ms of the game clock (`PED_BLOODY_FOOTPRINT_FRAME_MS`,
Ped.h), PC's frame at its 25 fps, as #5324 does for the bleeding countdown. At 25 fps nothing changes (four runs, PC
and fix, give the same log).
