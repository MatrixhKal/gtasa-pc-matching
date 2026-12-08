# 2026-12-07: RpWorldUnlock takes no material window from a world without materials (ubsA, #4427)

Part of #4427: the two UBSan reports that every sanitizer start of the headless port prints (fuzzA saw them on every
start, unrelated to the files it fuzzed). This is the first; `CDecision`'s task types are the second, in their own pull
request.

**Done.** Reproduced on the i386 and x86-64 Linux ports, built with clang 21, ASan+UBSan and the null renderer, loading
fpsF's save headless. UBSan's report, with its stack:

    src/RenderWare/world/baworld.c:578:37: runtime error: applying non-zero offset 195320 to null pointer   (i386)
    ... applying non-zero offset 390640 to null pointer                                                   (x86-64)
      RpWorldUnlock <- RpWorldCreate <- CGame::InitialiseRenderWare <- Initialise3D <- AppEventHandler

**Learned.** `CGame::InitialiseRenderWare` makes the game's world with `RpWorldCreate`: one empty sector, no materials
(`_rpMaterialListInitialize` leaves `matList.materials` NULL), and the sector's `matListWindowBase` is never set. Its
`RpWorldUnlock` takes `&world->matList.materials[worldSector->matListWindowBase]` anyway. The offsets are 0xbebe
pointers' sizes, from ASan's fill of the uninitialised field: an offset from a null pointer, undefined in C. Nothing reads it:
`WorldBuildMeshAtomicSector` reads the window only when the world has materials. Android's RpWorldUnlock is the same.
So it's harmless as built on every compiler we use (class (b): undefined behaviour PC's MSVC tolerated), but it is the
first report of every sanitizer run.

**Decided.** Take the window only when the world has materials, and NULL otherwise. Worlds read from a stream have
their materials and window base, and are unchanged. A comment at the change says what PC did.

**Checked.** Release builds (clang 21, RelWithDebInfo) before and after: only `RpWorldUnlock`'s code changes (the null
test). The sanitizer builds no longer print the report on either architecture, and the other reports are as before.
A headless run of each build loads the save and plays as before.
