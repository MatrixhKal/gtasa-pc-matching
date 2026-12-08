# 2026-12-05: exercise and driving skills count the time spent at every frame rate (GTA_FIXES, fpsAD, #4956)

Part of #4956, from fpsAD's third static audit (D3 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time ("uncapped" is the real clock). A runtime switch put the fix on and off in one binary. For 60 s of game time the
test calls the real stat update once a frame, as `CPlayerPed::ProcessControl` and the others do while CJ runs, sprints,
cycles, swims or drives: `UpdateStatsWhenRunning`, `UpdateStatsWhenSprinting`, `UpdateFatAndMuscleStats` with the
cycling and swimming rates, and `UpdateStatsWhenDriving` with the scene's car held at 0.5 (the standard band) or 1.0
(the fast band) a time step. It logs the counter's gain against the milliseconds that passed. The rates come from the
user's `data/ar_stats.dat`: running 5, cycling 5, sprinting 10, swimming 10.

| counter gain a ms (exact) | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| running, cycling (0.5): PC | 0.500 | 0.490 | 0.480 | 0.440 | 0.400 | 0.0006 |
| fix | 0.500 | 0.500 | 0.500 | 0.500 | 0.500 | 0.500 |
| sprinting, swimming (1.0): PC and fix | 1.000 | 1.000 | 1.000 | 1.000 | 1.000 | 1.000 |
| driving, standard band (0.5): PC | 0.500 | 0.490 | 0.480 | 0.440 | 0.400 | 0.004 |
| fix | 0.500 | 0.500 | 0.500 | 0.500 | 0.500 | 0.500 |
| driving, fast band (1.5): PC | 1.500 | 1.490 | 1.480 | 1.440 | 1.400 | 1.001 |
| fix | 1.500 | 1.500 | 1.500 | 1.500 | 1.500 | 1.500 |

So on PC's code, uncapped, running and cycling never change fat or muscle, and ordinary driving never raises the
driving skill; at 140 fps they take 12% longer and at 300 fps 20% longer. Flying and the bike counters have the same
shape (the flying test's car tumbled, so its numbers aren't in the table; with the fix they were exact at 300 fps and
uncapped).

**Cause.** `m_FatCounter`, `m_DrivingCounter`, `m_FlyingCounter` and `m_BikeCounter` are whole numbers. Once a frame,
`UpdateFatAndMuscleStats` adds `ms * rate / 10` in integers, and the skill updates add `rate * ms` as a float that is cut
back to a whole number. #4943 made the milliseconds themselves exact (whole ms with the fraction carried), but each of
these adds still drops its own fraction: at 140 fps a 7 ms frame gives 3 for 3.5, and uncapped frames of 0 or 1 ms
give 0.

**Fix.** Under `GTA_FIXES` (Stats.cpp), `AddToStatCounter` adds the amount plus the fraction left from the last frame
and keeps the new fraction, one per counter. At 25 fps (40 ms frames) every amount is whole, so nothing changes. The
fractions aren't saved: a save loses less than one count.
