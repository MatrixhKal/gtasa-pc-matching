# 2026-12-06: SIMPLE_VARIABLES' load bounds the clock, the weathers, the extra colour and the ped camera's zoom (GTA_FIXES)

A memory-safety fix of PC's own code for #4427: a value from the save used as a count or an index with no test. The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**PC.** `CSimpleVariablesSaveStructure::Extract` copies the clock, the weathers, the time cycle's extra colour and the cameras' zooms into the game with no test, and each is later an index: the hour into the population cycle's tables (`CPopCycle::Update`), the weathers and extra colour into the time cycle's `[8][23]` colour tables (`CColourSet`), the ped zoom into the camera's collision settings (`SetColVarsPed`, `gCamColVars`). A broken or edited save read past them and crashed in `CalcColoursForPoint` and `CameraColDetAndReact`.

**Fix.** An hour or minute out of the clock's range, a weather past `WEATHER_LAST` (the forced one may be -1), an extra colour past `NUM_TIMECYCLE_HOURS` or its weather past `WEATHER_LAST`, or a ped zoom outside `ZOOM_ONE`-`ZOOM_THREE` (the range the camera cycles) fails the load, as a read error does, before anything is applied.

**Measured** with a scratch fuzzer (the x86-64 headless null-renderer port, clang-23, ASan+UBSan, `setarch -R`): every read of fpsF's `GTASAsf3.b` was traced (32,553 reads from 409 call sites); each count or index field was set to 0, 1, its value +-1, its array's size and one more, -1, 0x7fffffff, 0x80000000 and random values, other records' words to 0x7fffffff/0x80000000 and bytes to 0xff, plus random bytes in every block; the checksum fixed and the save loaded for 150 frames. The pull request has the table.

**Real saves load as before.** The 19 saves of fpsF's playthrough, loaded by the port built without and with the fix (both `-ftrivial-auto-var-init=zero`, so padding compares): the re-save on the first frame is the same byte for byte but for its time stamp and checksum, and initA's fixed-frame log (the random number, peds, vehicles, objects and scripts) is the same for 300 frames.
