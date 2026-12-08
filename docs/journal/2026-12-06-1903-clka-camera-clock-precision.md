# 2026-12-06: the scripted, idle and arrest cameras keep their precision late in the game (GTA_FIXES, clkA, #4956)

Part of #4956, after fpsTr's #5414: its traffic bug was an absolute time of the game clock put through a float, which
needs both a long-played save and a high frame rate to show. This is the camera's share of the sweep for others.

**How it was measured.** A measuring tree of main with the scene hook and a scratch logger (not committed): headless
x86-64 Release (clang 21 from the nix shell), null renderer, null audio, `setarch -R`, every frame exactly 1000/R ms of
game time. fpsF's "Los Sepulcros" save, with the loaded clock left at 27.6 hours (99,432,724 ms) or set to 10 minutes or
40 days (3,456,000,000 ms, short of the 2^32 ms wrap). Scripted camera: every 4 s the logger started
`VectorMoveLinear`, `VectorTrackLinear` and `LerpFOV` from 0 to 3000 over 3000 ms, unsmoothed, so each frame's value is
its milliseconds into the move, and logged them every frame against the clock. Idle camera: CJ standing on Grove
Street, the kick-in time cut to 3 s, its slerp's `t` (a 2 s turn) and its FOV logged every frame. Two binaries, main
(PC's code) and main with this fix.

**Measured** (PC / fix): the worst error of the scripted move against the clock's milliseconds into it, the idle
turn's worst step error, and the frames on which each didn't move though the clock did:

| clock | fps | scripted move: error | frozen frames | idle turn: step error | frozen frames |
| --- | --- | --- | --- | --- | --- |
| 10 min | 30 / 144 / 1000 | 0 / 0 ms | 0% / 0% | 0 / 0 ms | 0% / 0% |
| 27.6 h | 30 | 8 / 0 ms | 0% / 0% | 7 / 0 ms | 0% / 0% |
| 27.6 h | 144 | 5 / 0 ms | 13% / 0% | 7 / 0 ms | 13% / 0% |
| 27.6 h | 1000 | 8 / 0 ms | 88% / 0% | 7 / 0 ms | 88% / 0% |
| 40 days | 30 | 284 / 0 ms | 87% / 0% | 223 / 0 ms | 89% / 0% |
| 40 days | 144 | 285 / 0 ms | 97% / 0% | 250 / 0 ms | 98% / 0% |
| 40 days | 1000 | 298 / 0 ms | 99.6% / 0% | 255 / 0 ms | 99.7% / 0% |

At 10 minutes the scripted camera's logged values are the same to the bit with and without the fix at 30, 144 and 1000
fps.

**Cause.** `CCamera` keeps the scripted moves (the script commands `CAMERA_SET_VECTOR_TRACK`, `CAMERA_SET_VECTOR_MOVE`,
`CAMERA_SET_LERP_FOV` and `CAMERA_SET_SHAKE_SIMULATION_SIMPLE`) as start and end times in floats, and works their
progress out as `(Now - start) / (end - start)` with `Now` a float too. `CIdleCam` keeps its target, zoom and start times
as floats the same way (its 2 s turns, 1 s zooms and the 3 s build-up of its shake), and `ProcessDWBustedCam1` its
start (the 1 s swing in to an arrest). The clock is saved, and past 2^24 ms (4.7 hours of play) a float holds it to 2
ms, then 4, 8 (27.6 hours, this save), 16 ... and 256 ms past 2^31 (24.9 days). So these cameras moved in steps of that
much: at 144 fps one frame in eight stood still at 27.6 hours, at 1000 fps seven in eight, and at 40 days at every
frame rate the camera moved four times a second. PC's x87 runs in RenderWare's single precision, so PC has it too.

**Fix (GTA_FIXES).** The start times are the clock's whole milliseconds (`UInt32`, the members' places unchanged), the
scripted moves keep their length in place of their end, and every time since a start is an integer difference before
it's a float. The idle camera's -1 starts become `(UInt32)-1`, which as an unsigned difference is PC's one more than the
clock; the scripted moves' -1 end becomes a -1 length, over at once. Below 2^24 ms all of it gives PC's floats to the
bit (for the scripted moves, with a whole number of milliseconds, which the commands give).

**Left (rounded, not stepping).** `CCamera::IsItTimeForNewcam` and the wheelie camera's float times only test 3, 15 and 20
s against their difference, so they're out by half a float's step at most (4 ms at 27.6 hours), with no frame-rate
effect.

Kit (zsrv's scratch): `clkA/kit` (`build.sh`, `run.sh`, `matrix.sh`, `analyze.py`), the measuring tree's diff in
`clkA/measuring-tree.diff`.
