# 2026-12-11: the pool game's aim, cue tip, ball in hand and decays at high frame rates (pool1, #5647)

**Done.** The user, 2026-12-11, on the x86-64 Linux port (Vulkan, a high frame rate, an Xbox pad and keyboard/mouse):
"the pool game doesn't work yet", after #4956 row 32's fixes (the shot, Almamu/sa_scm_sources#9; the spin's scaling,
#5138). POOL2 (`pool.sc`) was read again for everything it does once a frame, and a real game was played headless.

- **Kit.** The x86-64 port (Vulkan on RADV, a private Xvfb, `bwrap` without input devices, scratch HOME, XDG and user
  folders, a short `XDG_RUNTIME_DIR`). A scratch branch of `scm/sources` (never pushed, `tools/build-scm.py --rev`)
  put CJ by the Lil' Probe Inn's table (interior 18, `countn2_stream1.ipl`'s `k_pooltablesm`) in place of the intro,
  with $5,000, and logged POOL2's locals once a frame through `SAVE_*_TO_DEBUG_FILE` (a scratch game patch printing
  them to stderr). XTest drove it: RETURN to play, SPACE past the wager, D held 1 s while aiming, SPACE, A held 0.3 s on
  the cue tip, the mouse pulled back 150 counts over 1 s and pushed 400 over 0.4 s, then the turn to its result. The
  same by time on the 1.0 exe under wine (`tools/playtest.py`'s prefix, at its 25 fps), with the 1.0 scripts and the
  same start.
- **What still worked.** The mouse shot (row 32's fix): 1.48 m/s at 30 fps, 1.53 uncapped (~880 fps). The ball
  physics, the stopping test, the turns, the fouls and the CPU's shots all ran through at both rates.
- **What didn't** (once a frame in POOL2, PC's 25 fps tuning):

| what | once a frame | 30 fps | uncapped (~880 fps) |
| --- | --- | --- | --- |
| aim with the keys or the left stick | heading += stick/128 degrees | 30 degrees for 1 s held | **925** |
| cue tip on the spin picture | 5 | to the rim in 167 ms | **7 ms** |
| ball in hand | 0.01 m | (not driven; the same form) | |
| english kept for the first contact | x 0.98 | 55% left after 1 s | **0%** after 0.5 s |
| slow balls (under 0.05 m/s) | x 0.9 | | stopped at once |
| the strike's animation speed back to 1.0 | a twentieth of the gap | | snaps back |

The 1.0 exe turns about 25 degrees for the same hold. With the keys or a pad, the aim spins out of control at high
frame rates and the spin can't be set: what the user saw.

- **Fixed in scripts** (one PR each, merged): Almamu/sa_scm_sources#18 moves the aim, the cue tip and the ball in hand by
  the time step (`+=@`, half the old amount, which is the old amount at 25 fps); Almamu/sa_scm_sources#19 runs the three
  decays once a 40 ms step (#9's pattern). After: 25.8 / 25.4 degrees, the cue tip to the rim in 200 / 196 ms, the
  english 60% after 1 s (25 fps's 0.98^25) at 30 fps and uncapped. Only mission 9 grows (52 and 140 bytes); the main
  part and script.img are the same, so saves keep loading. This PR moves the pin.

**Learned.**
- POOL2's shot with a pad needs the Joypad control method (`IS_PC_USING_JOYPAD`, the menu's setting): with Mouse +
  Keys, the default, only the mouse strikes, and the right stick does nothing. That's 1.0's design, not changed.
- The wager screen's held SQUARE/CIRCLE adds a step a frame after 500 ms: left to wager1, who has every bet screen
  (#4956).
- The test runner's key presses must be held inside the runner (a `hold KEY SECONDS` command): `down`/`up` as two
  commands are delayed by whatever the runner does between them (a screenshot), and the game saw 0.2 s of a 1 s hold.

**Next.** The wager's held step (wager1).
