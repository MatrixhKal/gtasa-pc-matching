# 2026-12-05: the scene hook starts a mission as the game does (hookA, #4427, #4956)

**Done.** fpsDiff's mission-level frame-rate comparisons (#4956) crashed in `CTheScripts`' `ProcessCommands0To99` at
every rate. Reproduced on a `-O0 -g` headless port with gdb, the cause found in the hook's use, and the scene hook
(`port/linux/tools/scene-hook.patch`) given a documented way to start a mission: `$GTASA_START_MISSION`, with
`$GTASA_START_MISSION_AT` and `$GTASA_SKIP_CUTSCENES` (docs/linux-port.md, "Side by side with the Windows build").

**Learned.**
- fpsDiff's runs set `GTASA_PORT_PLAY` with `GTASA_LOAD_SLOT`. With #5153's hook the load is asked a frame after the
  menu opens, but `GTASA_PORT_PLAY` leaves the menu at the end of its first frame: the slot was never loaded and a new
  game ran (the hook's report: Grove Street, day 1, money 0), its `intro` mission script still running.
- The launch (LOAD_AND_LAUNCH_MISSION_INTERNAL's work, copied) read CRASH1 over the one mission script space. `intro`'s
  next command, at 200,469, was then CRASH1's bytes: opcode 17,742, past the 27 handlers, and `ProcessOneCommand` called
  through `processCommandFuncs[177]`. gdb: `CRunningScript::ProcessOneCommand` (`this->ScriptName` "intro") <-
  `CRunningScript::Process` <- `CTheScripts::Process` <- `CGame::Process`. No port bug: the game never starts a mission
  over another (every trigger tests `$ONMISSION` 0 first).
- What a trigger does (main.scm's SWEET thread at 0xf28a): `IS_PLAYER_PLAYING`, `$ONMISSION` 0, the marker
  (`LOCATE_CHAR_ON_FOOT_3D` on globals), `CAN_PLAYER_START_MISSION`, then `SET_VAR_INT $ONMISSION 1`, `PRINT_BIG`, a
  walk-in, `LOAD_AND_LAUNCH_MISSION_INTERNAL n`. Some test more: CESAR's wants the player in a low rider, and CESAR1
  started on foot crashes in `STORE_CAR_CHAR_IS_IN` (a NULL car, PC's code).
- Saves are made in safehouses: a mission started from inside keeps the interior's area (SWEET1 left CJ in area 3 on
  Grove Street). Putting the player on a marker without claiming `$ONMISSION` first lets main.scm's own trigger start
  the save's next mission there (DRUGS4 on Sweet's door). A new game's start-up launches INITIAL, INITIL2 and INTRO
  whatever runs, so a mission started early in one is read over too.

**Decided.**
- The hook starts the mission as the trigger: it waits for the save's load report and the trigger's tests, sets
  `$ONMISSION` 1, puts the player on the marker (`$GTASA_START_MISSION_AT`, optionally in a new car), waits 50 frames,
  and runs `LOAD_AND_LAUNCH_MISSION_INTERNAL` through its own handler from a script of the hook's (as fpsAD and fpsAE ran
  script commands). It refuses a new game, `$GTASA_SCENE`, and an interior without `_AT`.
- `GTASA_LOAD_SLOT` with `GTASA_PORT_PLAY` (or `$GTASA_SCENE`) asks the load on the menu's first frame again: those
  leave the menu themselves, so #5153's stuck menu flag can't happen there.

**Checked.** Headless i386, null renderer and audio, every frame exactly 1000/R ms of game time (a scratch timer, not
committed), the user's day-22 save: SWEET1, GUNS1 (RYDER_1), RYDER2, SMOKE2, CRASH1 and CESAR1 (in a Savanna) each ran
60 s of game time from their start at 30 and 140 fps without a crash, the mission script still running at the end;
fpsDiff's combination (`GTASA_PORT_PLAY` and `GTASA_LOAD_SLOT`, CRASH1 by index 22) loads the save and runs 60 s at
both rates. TRUTH1 and SYN1 run too, in areas the save hasn't opened (four stars; TRUTH1's CJ is killed and the hook
reports the mission's end).

**Next.** Mission-level frame-rate comparisons for #4956: a test block's input and logger on top of
`$GTASA_START_MISSION`.
