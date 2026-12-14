# 2026-12-11: the camera's timers survive the game clock's wrap (camA, #4427)

**Done.** The camera's millisecond tests in `Camera.cpp`, which the wrap fixes (#5373, #5431, #5487, #5490-#5495) left
alone while the file was off limits (wrapA's list, #4427 comment 7479194919; sentA's, 7572718666), now go through
CTimer's helpers (docs/timers.md), as #5550 did for the rest of the game. The game clock is saved, so a game reaches
2^31 ms (24.8 days of play) and 2^32 ms (49.7 days, where it wraps to 0).

- **`IsItTimeForNewcam`** (the car, train, heli, plane and boat cinematic cameras): PC converted the shot's start, a
  signed `Int32`, to a float and took it from the clock as a float. From 2^31 a shot's start was negative, its time
  since over 4 billion ms, and the cameras changed shot every frame until the clock wrapped. Its `now > start + N` tests
  ended a shot started in the last seconds before 2^32 at once. Both are `GetTimeSince(start)` now.
- **`DoCamBump`** (`DO_CAMERA_BUMP`, in the sniper, camera, helicannon and M16 views): `m_nCamBumpedTime` is an `Int32`
  tested `> 0`, so from 2^31 no bump played and the stamp was never cleared. Now `!= 0` (0 is still "none") and its end
  is `HasPassed`.
- **The DW cinematic shots:** their end is `HasPassed` (PC's unsigned `now > end` ended a shot started just before 2^32
  at once), the start/end sums are unsigned, and the fractions are `GetTimeDifference`s. The plane cameras' wave was
  given the clock, the start and the end as floats: a shot spanning 2^31 got an end that overflowed the `int32`, and no
  wave for the whole shot (and past 2^24 ms the float's step rounded the times). It gets the time into the shot and the
  shot's length now. The heli chase camera's zoom back took float differences of the same kind.
- **`CCamera::Process`'s transition:** `now > start + duration` ended a transition started within its length before
  2^32 at once (a cut), and one whose end fell in the last frame before the wrap never ended (`m_uiTransitionState` and
  `m_bWaitForInterpolToFinish` stayed set). Now `HasPassed`.
- **The two-player camera:** its collision waits are unsigned times since (the stamp is a time or 0, never ahead), and
  the focus help's `nPrintFocusHelpTimer` is `HasPassedOrUnset`, here and in gamelogic.cpp's two tests, whose wrapA form
  (`now > t || HasPassed(t)`) still passed a time set (now + 15 to 60 s) in the last minute before the wrap at once.

Left as they are: the unsigned times since a start (shakes, fades, the idle camera, the busted and dead cameras), right
for 49.7 days as written; the wheelie camera's float time, which PC resets when the clock goes back; and the
heat-seeker's `m_LastHSMissileLOSTime = now > 1` (~3159), PC's and Android's own slip, left for a ruling.

**Checked.** A scratch tree (the scene hook, detA's measuring tree, a camA test block) moved fpsF's save's clock to
just below 2^31 or 2^32 at its load (the scripts', pickups' and car generators' saved times moved with it, as wrapA's
`WRAP_AT`), on the x86-64 headless port at exact 30 fps with `GTASA_SCENE_REPEATABLE`, before and after:
- the car cinematic camera across 2^31: 442 shot changes in 50 s (every frame from the first shot started past 2^31)
  before, 5 after; across 2^32, 779 before (every frame until the wrap), 5 after;
- script camera transitions at 2^32: one started 0.7 s before the wrap played 33 ms before, 1400 ms after; one whose
  end was the last frame before the wrap was still running 15 s later before, and ended on time (12 s) after;
- `DO_CAMERA_BUMP -2.2 1.7` with the sniper scope 5 s past 2^31: no swing before, a 37 degree swing after, the same
  trace as at the save's own clock (27.6 hours), where before and after match;
- the Dodo's PlaneCam1 across 2^31: no wave before, a smooth wave after; at the save's own clock, the same wave;
- 119 missions, 75 s each, at the save's own clock, before against after: 119/119 identical (fm.log and the per-frame
  world, camera and streaming hash, 256,597 frames).
- The Linux port (i386, nix shell) builds.
