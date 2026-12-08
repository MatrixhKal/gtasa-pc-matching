# 2026-12-06: GARAG1's crash in the GTA_FIXES=OFF port is #5354's brief overflow; CPlaceName::Display's no-zone name (GTA_FIXES, placeA)

fixDiff's ON-against-OFF mission differential (#4427) left two leads in `CPlaceName::Display`:
- GARAG1's opening cutscene crashed the `-DGTASA_FIXES=OFF` port in 2 of 15 runs, with a SIGSEGV in
  `CKeyArray::BinarySearch` reached through `CText::Get` <- `CZone::GetTranslatedName` <- `CPlaceName::Display`;
- `Display` passes an uninitialised `DisplayName` on when there's no zone.

**Done.**
- Builds: fixDiff's kit at its base (0a4d06887), x86-64 clang 23 -O3 headless null-renderer ports, fpsF's save, the
  #5342 hook starting GARAG1 at Grove Street with a fixed 1000/30 ms step. Three builds:
  - `off`;
  - `off` with only `CMessages::AddToPreviousBriefArray`'s bound tested first (#5354's line, forced in the `#else`);
  - `on`.
- GARAG1 to 10 s of game time, 12-16 runs at once:

  | build | crashed |
  |---|---|
  | off | 42 of 196 |
  | off with #5354's brief line | 0 of 148 |
  | on | 0 of 248 |

  All 42 crashes are at the same two addresses, `CText::Get` (text.cpp:135) called from `CPlaceName::Display`.
- A gdb watchpoint on `TheText`'s first key array: after the save's `CText::Load`, its only writer is
  `AddToPreviousBriefArray`, called from the cutscene's subtitles (`CCutsceneMgr::Update` -> `AddMessageJumpQ`). Each
  subtitle shifts the brief history up one entry, on past the 20 into `TheText`.
- At the crash, `pNavZone` is valid (`NavigationZoneArray[0]`, "SAN_AND"). `TheText`'s main key array is
  {a brief's text, 0xffffffff}, and its search finds nothing. Its mission key array is {NULL, 0x56f57140}: half of a
  pointer as the count. `BinarySearch` then reads `NULL[MiddleIndex]`.
- Nothing reloads the text in between. `CText::Load` runs only at start-up and at the save's load, and
  `LoadMissionText` only at the mission's start (the script's `LOAD_MISSION_TEXT`, a count of 175). A watchpoint on
  the mission key array shows a subtitle's shift setting it to {NULL, 1443116528} after that.

**Learned.**
- The cause is #5354's, not a new one. clang 23 drops the bound of PC's brief-history scan. Its `GTA_FIXES` fix
  only reaches the ON build, so the OFF port still writes the history over `TheText`.
- How the shifted fields line up depends on how many subtitles were added by the time of the place name's lookup, and
  that varies with load. The same seed crashed in one batch and not in another (s8). The seed has no effect, and the
  hook and kit play no part.
- With a 0xffffffff count, the search's `Int16` end index is -2. The loop never runs and the text is just "not
  found", which is why most of the OFF runs past the 21st brief don't crash.
- clang 23 compiles PC's `CPlaceName::Display` with no null test. Out of line it is
  `mov (%rdi),%rdi; call CZone::GetTranslatedName; jmp CHud::SetZoneName`. Using the uninitialised name is undefined
  behaviour, and clang takes it as proof that there always is a zone. A scratch call with no zone, in a clang 23 ON
  build, crashes in `CText::Get` from `Display`. With the fix, `Display` gives `CHud::m_pZoneName` NULL.
  `CTheZones::FindSmallestZoneForPosition` always returns a zone (the map's at worst), so `CPlaceName::Process` never
  reaches `Display` with none today.

**Decided.**
- `CPlaceName::Display`: Android's `else DisplayName = NULL;`, under `GTA_FIXES`, with PC's text in the `#else`.
- No new fix for the crash. #5354 already fixes it under `GTA_FIXES`. Whether the OFF port should take bound-first
  fixes like #5349's and #5354's unconditionally is the maintainer's call. They don't change PC's behaviour, only what
  clang 22 and 23 make of it. ubD found that no compiler flag turns this off.
