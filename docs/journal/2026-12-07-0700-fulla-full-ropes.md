# 2026-12-07: RegisterRope's false is tested and the rope accessors skip a missing rope when the 8 ropes are full (fullA, #4427)

Part of #4427: one of the full-pool cases eeA listed in #5473 (a finder that answers 0, -1 or NULL when full, with
callers that don't check).

**Done.** Read the finder and every caller, with Android's forms; read main.scm's and script.img's sources (Almamu's
sa_scm_sources) for the commands that fill the table; measured. A scratch tree of origin/main 814d6fea8 with fixDiff's mission kit (#5342's hook) and a logger of my own (not committed): the x86-64 headless null-renderer Linux port (clang 23 -O3), from fpsF's "Los Sepulcros" save. fixDiff's 68 missions each started from its trigger with cutscenes skipped, at a fixed 30 fps, for 300 s and again (another seed) for 900 s of game time. The logger kept each table's peak and counted every refusal. Then a switch made the finder answer "full" from the mission's start, and the 68 missions ran 300 s with PC's code and with the fix. (MTBIKER crashes at its start under the hook with or without any of this, so it's left out.) The layouts are PC's from the matching exe's symbols (`build/gta_sa.symbols.txt` of the old matching build) and the ports' from `nm` of an i386 build (the nix shell) and of the x86-64 scratch build.

**Learned.**

`CRopes::RegisterRope` returns true when the rope is there and false when all 8 are taken. Android's code is the same throughout.
- `CreateRopeForSwatPed` and `CHeli`'s swat drop test it with `>= 0`, always true: a swat cop goes down a rope that isn't there (his task ends at once), and the script gets that rope's ID.
- The cranes' and winches' accessors (`CObject`'s rope height, carried object, grab and release; `CVehicle`'s rope height for helis and the winch's pick-up, query and release) index `aRopes` with `FindRope`'s -1 when their rope wasn't made, writing in the element before the array.

Where the bad write lands:

`aRopes[-1]`:
- **PC 1.0:** the 0x328 bytes before 0xb768b8, `CRopes::PlayerControlsCrane` among them.
- **i386 Linux port:** the 0x328 bytes before 0x816b00 (`gpEntityList`, `gStreamingFlags` and the renderer's data before them).
- **x86-64 Linux port:** the 0x340 bytes before 0x784fc0, the same neighbours.

Measured:

Peak: 4 of 8 ropes (the cranes'), over 136 runs. Never full, and no mission made a rope after the forcing point, so there's no forced comparison here. The accessors also read through -1 for a heli whose winch isn't attached, if a script asks.

**The change.** The two callers test the bool. The ten accessors do nothing, or give 0 or NULL, when the rope isn't there.

**Decided.** Pool sizes are unchanged. eeA's other cases are in their own pull requests (one per family); the list and
`LinkEntryExit`'s `uint8` flags (PC's own: its `GetEntryExitIndex` reads both as bytes and `LinkEntryExit` pushes 0) are in
fullA's results comment on #4427.

**Next.** None from this.
