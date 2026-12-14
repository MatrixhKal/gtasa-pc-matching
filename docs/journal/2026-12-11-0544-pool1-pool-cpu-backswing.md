# 2026-12-11: the pool CPU player's back-swing at high frame rates (pool1, #5647)

**Done.** The user, on main at a high frame rate: "the cpu player's animation when moving the pool [cue] back to hit
plays too fast on high framerate but does play properly on 25 fps". POOL2's CPU branch runs
`pool_update_animation_buffer` (the drawn cue follows its target by a third of the gap) once a frame, so its raise
(0 to 0.2) and back-swing (0.2 to 0) take four or five frames at any rate: 200 ms at 25 fps, 167 at 30, 7 ms uncapped.
Almamu/sa_scm_sources#9 had put only the player's branch in 40 ms steps. Almamu/sa_scm_sources#22 (merged) gives the
CPU's the same steps; measured with frames of exactly 1000/R ms on the x86-64 port after a foul: 200 ms at 25 and 30
fps, 161 ms uncapped (before: 200, 167, 7). This PR moves the scripts' pin to it.

Checked with wager1's Almamu/sa_scm_sources#20/#21 in the same scripts: pool's wager screen with LSHIFT held 2 s
reaches $88 at 30 fps and uncapped alike.
