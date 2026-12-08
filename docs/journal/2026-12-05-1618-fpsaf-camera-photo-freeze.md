# 2026-12-05: the camera's photo freezes the game as long at every frame rate (GTA_FIXES, fpsAF, #4956)

Part of #4956, from fpsAD's third static audit (D11 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed): headless
i386 with the null renderer and null audio, address randomisation off (`setarch -R`), every frame exactly 1000/R ms of
game time ("uncapped" is the real clock, about 1,500-3,000 fps here). A runtime switch put the fix on and off in one
binary, and the values were logged per frame against the game clock (no pixels needed). The camera's flash can't be
timed on the game clock, which it stops, so here the hook also held the real frame rate at R (`GTASA_SCENE_FPS`). The
test calls `CSpecialFX::TriggerCameraFlash` (what a photo taken with the camera weapon does, through `CPostEffects`) and
times the freeze on the real clock (`RsTimer`) until `bSnapShotActive` clears.

| camera photo freeze (real time) | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| PC | 840 ms (21 frames) | 700 | 350 | 150 | 70 | 10 |
| fix | 840 (21 frames) | 834 (25) | 800 (48) | 793 (111) | 784 (235) | 781 (1781) |

The fix's freeze ends on the first frame at or past 780 ms (20 of 25 fps's 40 ms frames, less half a frame for the
rounding), so at higher rates it's up to half a 25 fps frame shorter than 25 fps's; the flash fades over the same 360
ms.

**Cause.** `CSpecialFX::Render2DFXs` holds the game frozen (`CTimer::SetTimeScale(0)`) while `++SnapShotFrames` is 20 or
less, and draws the white flash while it's under 10, fading by a tenth a frame. Counted in frames, the photo's freeze
and flash got shorter with the frame rate: at 300 fps the flash is gone in 30 ms and the freeze barely shows.

**Fix.** The game's clocks stand still during the freeze, so the fix counts on the real clock: `SnapShotFrames` is set
each frame to the number of PC's 25 fps frames (`SNAPSHOT_FRAME_MS`, 40, specialfx.h) since the freeze's first frame by
`RsTimer`, rounded to the nearest so a 25 fps frame's jitter doesn't skip one, plus 1. The flash and the end tests are
PC's, on that count. At 25 fps nothing changes. (`CTimer::Update`'s #4956 least-step wait already leaves the snapshot
alone.)
