# 2026-12-07: friction sparks take the effects' particles at high frame rates (GTA_FIXES, soakF, #4956)

Part of #4956. soakF's long soak at 1000 and 2000 fps (soakC's and soakE's director with their fill-level logger)
found the effects' shared pool of 1,000 particles empty from the first minutes of a drive at those rates, and never
at 30 fps. A probe that listed the particles' owners whenever the pool ran dry found one system every time:
`prt_spark_2`, the sparks `CPhysical::ApplyFriction` makes where a vehicle (or a metal object) scrapes along
something.

**Cause.** `ApplyFriction` makes `TWEAK_FRICTION_NUM_SPARKS` (8) sparks at each scraping contact once a frame. That's
about 200 a second at 25-30 fps, 900 at 144 and 7,000-13,000 at 1,000-2,000 fps. A car rubbing a wall at those rates
keeps the pool full, and every other effect that asks for a particle meanwhile (smoke, blood, dust, an explosion's
fire, gunshots' sparks) gets none.

**Measured.** A measuring tree of main with the soak kit (not committed): headless **x86-64** Release (`-O3`,
clang 23), null renderer and audio, `setarch -R`, every frame exactly 1000/R ms of game time, fpsF's "Los Sepulcros"
save (its clock at 27.6 hours). The director drove and walked round Los Santos for 300 s of game time with a wanted
level each leg (soakA's `roam`). A runtime switch put the fix on and off in one binary. Above 30 fps the runs part
ways after the first sparks, so they scrape different things; the comparable figure is the sparks a second at a
scraping contact (sparks made / contact-frames x the frame rate). PC / fix:

| | 25 fps | 30 | 60 | 144 | 1000 | 2000 |
| --- | --- | --- | --- | --- | --- | --- |
| sparks a second at a scraping contact | 164 / 164 | 201 / 201 | 480 / 170 | 896 / 229 | 6,954 / 219 | 13,088 / 242 |
| most particles alive (of 1,000) | 277 / 277 | 519 / 519 | 197 / 246 | 698 / 488 | 1,000 / 369 | 1,000 / 322 |
| frames with the pool empty | 0 / 0 | 0 / 0 | 0 / 0 | 0 / 0 | 2,176 / 0 | 6,099 / 0 |

At 25 and 30 fps the two runs are identical in all ~170 logged counters, and a per-frame check of the fix's count
against PC's found no frame where they differ at those rates.

**Fix** (`GTA_FIXES`, PC's code in `#else`). A frame shorter than a 30 fps frame (time step under
`FRICTION_SPARKS_FRAME_TIME_STEP`, 1.6) gets its share of 8 sparks a `FRICTION_SPARKS_FRAME_MS` (33 ms) of the game
clock, one each time the clock passes an eighth of it, as fps6's `FxParticlesThisFrame` shares out a 25 fps frame's
count. So the sparks a second stay 30 fps's at every rate. The frame's own time step is the non-clipped one, since
`CPhysical::ProcessCollision`'s steps change `GetTimeStep()`. At 25 and 30 fps nothing changes.
