# 2026-12-07: a cop tells AddCriminalToKill's -1 from slot 0 (fullA, #4427)

Part of #4427: one of the full-pool cases eeA listed in #5473 (a finder that answers 0, -1 or NULL when full, with
callers that don't check).

**Done.** Read the finder and every caller, with Android's forms; read main.scm's and script.img's sources (Almamu's
sa_scm_sources) for the commands that fill the table; measured. A scratch tree of origin/main 814d6fea8 with fixDiff's mission kit (#5342's hook) and a logger of my own (not committed): the x86-64 headless null-renderer Linux port (clang 23 -O3), from fpsF's "Los Sepulcros" save. fixDiff's 68 missions each started from its trigger with cutscenes skipped, at a fixed 30 fps, for 300 s and again (another seed) for 900 s of game time. The logger kept each table's peak and counted every refusal. Then a switch made the finder answer "full" from the mission's start, and the 68 missions ran 300 s with PC's code and with the fix. (MTBIKER crashes at its start under the hook with or without any of this, so it's left out.) The layouts are PC's from the matching exe's symbols (`build/gta_sa.symbols.txt` of the old matching build) and the ports' from `nm` of an i386 build (the nix shell) and of the x86-64 scratch build.

**Learned.**

`CCopPed::AddCriminalToKill` returns the criminal's slot (0-4), or -1 when it won't take him: a mission ped, a cop, medic or firefighter, a dead ped, or all 5 slots taken. `CTaskComplexKillCriminal::MakeAbortable` tests the result as a bool when another ped damages the cop. Android's code is the same.
- A refused ped (-1) counts as taken, so `ChangeTarget` runs: if the cop is attacking on foot, it aborts that attack, then finds the ped isn't one of his criminals and keeps the old one.
- A ped taken into slot 0 counts as refused, so the cop doesn't turn on him.

Where the bad write lands:

No memory is touched: `ChangeTarget` only switches to a ped in the cop's slots.

Measured:

At that call over the 136 runs: 48 slots above 0, **slot 0 never** (the cop's own criminal is normally there), and **2 refusals, both aborting the cop's attack on foot**. Peak: 4 of 5 criminals for one cop.

**The change.** The test is `>= 0`. AddCriminalToKill's other callers ignore its result.

**Decided.** Pool sizes are unchanged. eeA's other cases are in their own pull requests (one per family); the list and
`LinkEntryExit`'s `uint8` flags (PC's own: its `GetEntryExitIndex` reads both as bytes and `LinkEntryExit` pushes 0) are in
fullA's results comment on #4427.

**Next.** None from this.
