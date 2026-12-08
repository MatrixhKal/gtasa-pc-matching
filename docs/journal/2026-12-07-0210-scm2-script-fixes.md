# 2026-12-07: the first script fixes, one PR each on sa_scm_sources (scm2, #5055)

**Done.** Thirteen fixes are open as PRs on Almamu/sa_scm_sources, one fix per PR. The user squash-merges them.

| PR | Fix | Files | main part | Checked |
| --- | --- | --- | --- | --- |
| #2 | "Sweet's Girl": the phone-call scene's `play_audio = 3` / `= 7` become `>= 3` / `>= 7`, the same bytes as SilentPatch's patch | `sweet5.sc` | same | in game, 25/140/300/uncapped |
| #3 | Gym level menus: the RETURN quit waits 800 ms of `TIMERB`, not 20 frames | the four gym scripts | same | in game (gym1's kit) |
| #4 | Gym weights: the drawn lift catches up in 40 ms steps | `gymbench`, `gymdumb` | same | in game: 300 fps 12% → 5% sooner |
| #5 | "Mountain Cloud Boys": the arrival also waits for `journey_audio_flag = 11` (SilentPatch) | `wuzi1.sc` | same | disassembly vs SilentPatch |
| #7 | Quadruple Stunt Bonus: the height test moves before the variable becomes its decimals | `hj.sc` | same size, nothing after moves | in game: Triple → Quadruple |
| #8 | Driving and bike schools delete only the cones they made (SilentPatch, Wesser) | `farlie1.sc`, `bikesch.sc` | same | disassembly |
| #9 | Pool: the cue's follow and the shot's test in 40 ms steps | `pool.sc` | same | in game: 140 fps 0.11 → 1.45 m/s |
| #10 | Gym's daily limit by `DAYS_PASSED` (SilentPatch's gym glitch) | the four gym scripts | same | disassembly, `CClock::Update` |
| #11 | Madd Dogg's mansion save point off the court (SilentPatch) | `initial.sc` | same | byte-identical to SilentPatch's patch |
| #12 | `strip` clears the bouncer's sequence | `Strip_ambience.sc` | same | disassembly |
| #13 | Gym menus deleted when CJ dies on a machine | the four gym scripts | same | disassembly |
| #14 | Six `GIVE_WEAPON_TO_CHAR ... 0` give 1 round (SilentPatch) | five files | same | byte comparison |
| #15 | "Air Raid" gives the heavy weapon back (SilentPatch) | `zero1.sc` | same | in game: rocket launcher kept |

No PR changes the size of main.scm's main part or its globals. Mission and streamed-script code isn't saved, so
all of them keep old saves loading. #11 applies to new games only: a started game has the old coordinates in its
saved globals.

**Not done, and why.**
- LA1FIN2's per-frame `ADD_TO_CAR_ROTATION_VELOCITY`: skipped. #5147 scales the handler by the time step, and LA1FIN2
  is its only caller, so a script fix too would correct it twice in the port.
- Supply Lines/Beefy Baron's van height (700.48 → 10.0, SilentPatch): not done. Its streaming side is in game code
  since #5088.
- POOL2's other per-frame amounts, RYDER3, GUNS1, the gym rumble, gymbench's halving of the wrong variable, the
  BOAT fade, CASINO1: not started.
- The club beams (#4948/#5161): an IDE flag in `gen_int5.ide`, not a script. They'd need a data-file step beside
  `build-scm.py` and `release.yml` (a patched `data/maps/...` in the archive). That's the user's call.

**Learned.**
- **Frame-rate fixes in a script.** There's no `POW` or `EXP` command. A count of time steps (`x +=@ 1.0`) that makes
  a step at 1.9 and takes 2.0 off runs a per-frame block once per 25 fps frame:
  - every 25 fps frame still makes a step despite the time step's jitter (1.997-2.004);
  - so 25 fps is unchanged frame for frame;
  - the cost is 25 Hz drawing of whatever the block moves.
- **Declaring locals.** A local declared last in the file takes the next free index, and the compiler allows its use
  above the declaration. That keeps every other local's index, and a disassembly diff shows only the new code.
- **Streamed scripts aren't saved** (`CTheScripts::Save` skips `bIsThisAStreamedScript`). A script.img change only
  moves main.scm's streamed-script table (header segment 4), not its main part.
- **Order matters for "Air Raid".** `DETACH_CHAR_FROM_CAR` empties the attached weapon's slot, rounds included.
  Giving the weapon before the cleanup's detach, as SilentPatch does, got it back with 0 rounds when that detach was
  the first one.
- **The headless kits work with another binary's data.** gym1's and pool1's hook binaries take `--data` pointing at
  a scratch game folder of symlinks with `data/script` replaced. The scene hook's frame limit comes from
  `settings.ini`'s `FrameLimit` with `GTASA_PORT_FRAMELIMITER=0`. SWEET5 needs the OpenAL audio backend (with the
  null ALSOFT driver), not the null one: its dialogue waits for mission audio to load and finish.

**Next.** Once the user merges them, bump `scm/sources` here (after #5447) to the merged head. The readme rows of
the PRs all land at the same place, so each later merge conflicts on that table; merging master into a branch
resolves it without a force-push.
