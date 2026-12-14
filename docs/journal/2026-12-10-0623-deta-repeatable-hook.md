# 2026-12-10: the scene hook can make runs repeatable (detA, #4427)

**Done.** msanA's sweep listed seven missions that play differently run to run with one binary: DES3, DESERT5,
DESERT9, MAF4, MANSIO2, VCR2, CATCUT. detA logged every `rand()`/`srand()` with its caller and state, plus a hash of
the world every frame, and walked each first difference back:
- **DES3 and the Verdant Meadows starts**, from the save's load on: `StreamZoneModels` picked its zone peds on one
  frame in one run and later in another. It runs only when `!CStreaming::IsVeryBusy()`, and whether the CD stream's
  reader thread had finished decides that.
- **MANSIO2:** `CPostEffects::Grain` reseeds the game's `rand()` from `time(NULL)` (fixed in the game, #5594).
- **SWEET4 and others under load:** `CGame::Process` adds peds only after a streaming update under 4 ms of real time,
  and cars only after a population update under 4 ms (`GAME_STREAMING_BUSY_TIME`). With 30+ runs at once,
  `GenerateOneRandomCar` ran on some runs' frames and not others'.
- **Also under load:** the load monitor picks its level from the frames' real cost, and AI and bullet code read it.
  The null audio device's track clock was the wall clock.

`$GTASA_SCENE_REPEATABLE` in `scene-hook.patch` switches all four. Reads end before `CdStreamRead` returns, the two
budgets read 0 ms, the load monitor is held at Ok, and the null device's tracks run on the pause-mode clock.
docs/linux-port.md's "Repeatable runs" lists them.

**DES3's last difference**, traced afterwards: with the four switched, one mission variable still differed (1 to 12
across runs). It isn't a car. The write logger put on every script command shows `GET_RADIO_CHANNEL` storing it 41.7 s
in. The earlier gdb watch blamed `GET_RANDOM_CAR_OF_TYPE_IN_AREA_NO_SAVE`, because the optimised build shares one
`StoreParameters` tail between the cases. The station comes from start-up. `CLoadingScreen::LoadSplashes` seeds
`rand()` with `QueryPerformanceCounter`, and `CAERadioTrackManager::Initialise` draws the first station right after.
`CMenuManager::Initialise` copies it to `m_PrefsRadioStation`, and `InitialiseWhenRestarting` tunes the loaded game to
it. A random first station is PC's design, so the switch seeds with 0 there too.

**Learned.**
- These are PC's own real-time designs (async streaming, frame budgets, a load monitor), so the game keeps them and
  only the hook switches them. The address and clock uses in game logic were bugs, fixed in the game: the particle
  steps' owner address (#5593) and the grain's `srand` (#5594).
- The run-to-run set depends on the load: 5 to 8 of 119 missions differ on a quiet machine. With 36 runs at once on
  32 cores and only the stream made synchronous, 10 of 12 differed: the budgets and the load monitor.
- The build-to-build five came from layout, not timing. The probe function only moved code, and PC's budgets and the
  stream behave alike in both builds.

**Checked.** All 119 missions (msnSan's kit, fpsF's save, 75 s at exact 30 fps) with the switch and both fixes. Two
runs of one build and two of the same source padded by 64 KB, two at once on a loaded machine, matched frame for frame
in 118; DES3 was the one left. With the start-up seed, five runs of one build (two at once, then three at once) match
in all 119. DES3's variable took 11 values in 26 runs before the seed and one value in 6 runs after it.
