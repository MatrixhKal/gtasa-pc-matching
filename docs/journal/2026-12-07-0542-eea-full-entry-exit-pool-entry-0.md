# 2026-12-07: a full entry/exit pool's refused add no longer works on entry 0 (fix, eeA, #4427)

Part of #4427. capA's soaks (#4427, comment 7472094555) found the entry/exit pool (400) full in normal play: the
burglary houses' doors (LAHS*, SFHS*, VGHS*), added from their models' 2dfx as they stream in, are refused 34 to 186
times in 95 game minutes. capA noted in passing that `CEntryExitManager::AddOne` returns 0, not -1, when the pool is
full. eeA checked what that does.

**Done.** Read `AddOne` and both callers, with Android's forms. Then ran a scratch tree of origin/main a37bb5ffa with
capA's kit and a logger of its own (not committed). The logger watched entry 0's flags, link and link's flags every
frame and around each refused add in `CEntity::CreateEffects`. A probe put the player in entry 0's door. capA's seven
scenarios ran for 95 game minutes each at 30 fps (headless x86-64 null-renderer port, fpsF's save), with PC's code and
with the fix. A forced run switched off only entry 0's link, as an index-only script command could.

**Learned.**
- Both callers trust the index. `CreateEffects` tests for -1, so on a refusal it reads entry 0. If entry 0's link is
  switched off, it switches entry 0 off too. `CFileLoader::LoadEntryExit` doesn't test the result and ORs the IPL
  line's flag bits into the entry. Android's `AddOne` and both callers are the same. No script command calls `AddOne`.
- Entry 0 is the first `enex` line loaded, LAn.ipl's `POLICE1`: LSPD's front door (flags 0x4004). Its link is entry
  311, the station's inside (gen_int4.ipl, area 6). It's the same on a new game and on five of fpsF's saves, because
  the IPL entries are added at start-up and never deleted.
- main.scm and script.img never switch `POLICE1` on or off. They make 233 `SWITCH_ENTRY_EXIT` calls, all by name, and
  a name switches both sides. The one `SET_CLOSEST_ENTRY_EXIT_FLAG` is at GF6's door. So with the game's scripts, entry
  0's link is never off while entry 0 is on, and the clear can't fire.
- Measured, PC's code: 419 refusals across the seven scenarios (roam 68, missions 201, interiors 79, deaths 37, time
  34, gangs and save/load 0). Each one gave `AddOne` 0, and entry 0 never changed. Its only flag changes were the
  in-use and skip-walk-in bits as the soaks walked through the door.
- Forced (the inside switched off 30 s in): the first refusal, 641 s later, cleared entry 0's enabled flag (0x4004 to
  0x0004). Then the probe put the player in the door, and nothing happened: no transition, still area 0. The saves
  store each entry's flags, so it would have stayed that way. Unforced, the same probe entered the station 0.6 s later.

| 95 game min, 30 fps | PC | fixed |
| --- | --- | --- |
| refusals (7 scenarios) | 419, `AddOne` gave 0 | 407, `AddOne` gave -1 |
| entry 0 changed by a refusal | 0 | 0 |
| forced (inside off): entry 0 after the refusals | off (0x0004), door dead | on (0x6004), door enters |

The refusal counts vary from run to run with the same code: a second PC run of missions and deaths gave 186 and 41,
the fixed run's numbers.

**The change.** `AddOne` returns -1 when the pool is full, and `LoadEntryExit` skips the line on -1. `CreateEffects`
already tests for -1. The game's 376 IPL entries fit, so start-up is unchanged.

**Decided.** The pool's size stays the maintainer's call (400 → 455 on #4427). `CStuntJumpManager::AddOne` already
returns -1 and is the only other pool `AddOne` that returns an index.

**Next.** None from this.
