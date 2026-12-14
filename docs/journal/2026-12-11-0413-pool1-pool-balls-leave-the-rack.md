# 2026-12-11: pool balls stay stuck in the rack at high frame rates (pool1, #5647)

**Done.** The user watched #5647's first video: "the white ball moves, but the collision to others doesn't work",
where 1.0's does. The scripts' fixes (Almamu/sa_scm_sources#18/#19) weren't it: the same happened on main before them.
That first video's AFTER clips had the aim turned 25 degrees by the test, so the cue ball missed the rack, as 1.0's
does with that aim; the real fault shows on a straight break.

- **Kit.** pool1's (2026-12-11-0316 entry), on a fresh worktree of main with the merged scripts, plus a straight
  break (no aim, no cue tip) and the 15 object balls' speeds logged every frame from POOL2, and a scratch per-ball trace
  in `CObject::ProcessControl` and at `CPhysical::ProcessCollision`'s revert (neither committed). The 1.0 exe under
  wine with the 1.0 scripts and the same stroke as the reference.
- **What happened.** With PC's code, the break at 30 fps sends three balls to the cushions (10 moving at 1 s, 3 at 2 and
  3 s, in three runs out of three; 1.0 at 25 fps the same three). Uncapped (~880 fps) no ball leaves the rack: 5-8 move
  at 1 s, none at 2 s, and the game calls "Foul! No balls hit the rail". The trace showed a knocked ball keeping 0.24
  m/s with its position not changing at all, its speed falling linearly (the table's friction) to 0.
- **Cause (game code, PC's own).** `ProcessCollisionSectorList` returns true for any touch with another physical after
  the frame's move, and `ProcessCollision` then puts the matrix back: the move is undone. Racked balls start out
  overlapping a little, so a ball knocked out of the rack only gets away once one frame's move clears that overlap.
  At 25-30 fps a frame's move (8 mm at 0.2 m/s) mostly does; uncapped it is 0.3 mm, the ball never gets clear, and it
  stands there until it stops. Ball-to-ball friction was ruled out (scaled or switched off, the rack stuck the same).
- **Fix (#5648's follow-up PR).** Between two pool balls above 25 fps, a touch the two are leaving fast enough to be
  clear of it after a 25 fps frame's move (their speed apart along the normal times the time step left to 2.0, at
  least the overlap) doesn't count; closing touches count as on PC; 25 fps and below unchanged.
- **Measured** (three runs each, balls moving at 1 s / 2 s / 3 s): PC code 30 fps 10/3/3 every run; fix 30 fps
  10/3/3 every run; PC code uncapped 8/0/0, 6/0/0, 5/1/1; fix uncapped 8/2/2, 5/2/2, 7/3/2. The video shows 1.0, 30 fps
  and the fix uncapped with the same balls at the cushions.

**Learned.** A test that aims has to aim the same way in every build before its videos are compared side by side: the
first video's 1.0 clip came from a run whose D press was partly lost, so its cue ball went into the rack and the port's
didn't.
