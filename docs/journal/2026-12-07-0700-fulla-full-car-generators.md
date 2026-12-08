# 2026-12-07: script car generator commands skip a -1 handle when the 500 car generators are full (fullA, #4427)

Part of #4427: one of the full-pool cases eeA listed in #5473 (a finder that answers 0, -1 or NULL when full, with
callers that don't check).

**Done.** Read the finder and every caller, with Android's forms; read main.scm's and script.img's sources (Almamu's
sa_scm_sources) for the commands that fill the table; measured. A scratch tree of origin/main 814d6fea8 with fixDiff's mission kit (#5342's hook) and a logger of my own (not committed): the x86-64 headless null-renderer Linux port (clang 23 -O3), from fpsF's "Los Sepulcros" save. fixDiff's 68 missions each started from its trigger with cutscenes skipped, at a fixed 30 fps, for 300 s and again (another seed) for 900 s of game time. The logger kept each table's peak and counted every refusal. Then a switch made the finder answer "full" from the mission's start, and the 68 missions ran 300 s with PC's code and with the fix. (MTBIKER crashes at its start under the hook with or without any of this, so it's left out.) The layouts are PC's from the matching exe's symbols (`build/gta_sa.symbols.txt` of the old matching build) and the ports' from `nm` of an i386 build (the nix shell) and of the x86-64 scratch build.

**Learned.**

`CTheCarGenerators::CreateCarGenerator` returns -1 when all 500 are taken or the model isn't a car generator's. `CFileLoader::LoadCarGenerator` tests it; `CREATE_CAR_GENERATOR` and `CREATE_CAR_GENERATOR_WITH_PLATE` hand it to the script, and `SWITCH_CAR_GENERATOR` and `SET_HAS_BEEN_OWNED_FOR_CAR_GENERATOR` then take it as an index: `GetCarGenerator(UInt16)` makes it 65535. `_WITH_PLATE` also keeps one of the 15 special plates for index -1. Android's code is the same.

Where the bad write lands:

Generator 65535 is 0x1fffe0 bytes past the array, past the end of .bss in all three: PC 1.0's array is at 0xc27ad0 and its image ends at 0xcb1000; the ports' .bss ends 1.1 MB (i386) and 1.6 MB (x86-64) before it. So a crash, or a write into whatever is mapped there.

Measured:

- Peak: 372 of 500 in use (DRIV2), the IPLs' and the scripts' together, over 136 runs. The only refusals (7) were stream IPL lines with models below 400, which `LoadCarGenerator` already skips; the scripts' 221 `CREATE_CAR_GENERATOR*` lines use vehicle models, apart from two with model 0 in a block of GFINIT's that never runs.
- None of the missions made one after the forcing point, so there's no forced comparison here.

**The change.** `SWITCH_CAR_GENERATOR` and `SET_HAS_BEEN_OWNED_FOR_CAR_GENERATOR` skip a -1 handle, and `_WITH_PLATE` adds no plate for one. `CreateCarGenerator` keeps -1 and says what PC did.

**Decided.** Pool sizes are unchanged. eeA's other cases are in their own pull requests (one per family); the list and
`LinkEntryExit`'s `uint8` flags (PC's own: its `GetEntryExitIndex` reads both as bytes and `LinkEntryExit` pushes 0) are in
fullA's results comment on #4427.

**Next.** None from this.
