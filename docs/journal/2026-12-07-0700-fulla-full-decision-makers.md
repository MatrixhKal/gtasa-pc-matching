# 2026-12-07: no decision maker reference written before the array when the decision makers are full (fullA, #4427)

Part of #4427: one of the full-pool cases eeA listed in #5473 (a finder that answers 0, -1 or NULL when full, with
callers that don't check).

**Done.** Read the finder and every caller, with Android's forms; read main.scm's and script.img's sources (Almamu's
sa_scm_sources) for the commands that fill the table; measured. A scratch tree of origin/main 814d6fea8 with fixDiff's mission kit (#5342's hook) and a logger of my own (not committed): the x86-64 headless null-renderer Linux port (clang 23 -O3), from fpsF's "Los Sepulcros" save. fixDiff's 68 missions each started from its trigger with cutscenes skipped, at a fixed 30 fps, for 300 s and again (another seed) for 900 s of game time. The logger kept each table's peak and counted every refusal. Then a switch made the finder answer "full" from the mission's start, and the 68 missions ran 300 s with PC's code and with the fix. (MTBIKER crashes at its start under the hook with or without any of this, so it's left out.) The layouts are PC's from the matching exe's symbols (`build/gta_sa.symbols.txt` of the old matching build) and the ports' from `nm` of an i386 build (the nix shell) and of the x86-64 scratch build.

**Learned.**

`CDecisionMakerTypes::AddDecisionMaker` returns -1 when its slots are taken: five for the missions (`DECISION_MAKER_MISSION5-9`) and five for the other scripts (`MISSION0-4`, after the ten the game loads at start-up). The five script commands that load or copy one (`LOAD_CHAR_`, `LOAD_GROUP_`, `COPY_CHAR_`, `COPY_GROUP_`, `COPY_SHARED_CHAR_DECISION_MAKER`) pass the -1 on to `CTheScripts::GetNewUniqueScriptThingIndex`, which adds 1 to `ScriptReferenceIndex[-1]`. Android's code is the same. The script gets -1 either way.

Where the bad write lands:

- **PC 1.0:** 0xc0aff2, **`m_types[18]` and `[19]`**: decision maker 18's ped/group type goes from 0 to 1 (or 1 to 2), and `RemoveDecisionMaker` then resets the wrong kind of user (a ped one's peds keep the freed slot).
- **i386 Linux port:** **`m_bIsActive[18]` and `[19]`**: a free slot 18 is marked in use for good, one fewer for the missions.
- **x86-64 Linux port:** padding after `m_bIsActive`.

Measured:

- Peaks: the missions' 4 of 5 (CAT1), the others' 12 of 15 (SHRANGE), over 136 runs. Never full.
- By reading the scripts: mansio1 holds 5 missions' at once (lines 238-274), exactly the five. Of the others, BURGLAR (3) and INTMAN (2) can hold five between them, so a sixth (GFINIT's, for instance) would then be refused. Not seen in our runs.
- Forced full: 54 missions loaded or copied one after the force; PC's code added to `ScriptReferenceIndex[-1]` in all 54, the fix in none. No crash either way (on x86-64 it's padding).

**The change.** The five commands give the script -1 without the add when the load or copy gets -1. `AddDecisionMaker` keeps -1 and says what PC did.

**Decided.** Pool sizes are unchanged. eeA's other cases are in their own pull requests (one per family); the list and
`LinkEntryExit`'s `uint8` flags (PC's own: its `GetEntryExitIndex` reads both as bytes and `LinkEntryExit` pushes 0) are in
fullA's results comment on #4427.

**Next.** None from this.
