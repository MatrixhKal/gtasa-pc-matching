# 2026-12-07: no scripted task record written before the array when the 128 records are full (fullA, #4427)

Part of #4427: one of the full-pool cases eeA listed in #5473 (a finder that answers 0, -1 or NULL when full, with
callers that don't check).

**Done.** Read the finder and every caller, with Android's forms; read main.scm's and script.img's sources (Almamu's
sa_scm_sources) for the commands that fill the table; measured. A scratch tree of origin/main 814d6fea8 with fixDiff's mission kit (#5342's hook) and a logger of my own (not committed): the x86-64 headless null-renderer Linux port (clang 23 -O3), from fpsF's "Los Sepulcros" save. fixDiff's 68 missions each started from its trigger with cutscenes skipped, at a fixed 30 fps, for 300 s and again (another seed) for 900 s of game time. The logger kept each table's peak and counted every refusal. Then a switch made the finder answer "full" from the mission's start, and the 68 missions ran 300 s with PC's code and with the fix. (MTBIKER crashes at its start under the hook with or without any of this, so it's left out.) The layouts are PC's from the matching exe's symbols (`build/gta_sa.symbols.txt` of the old matching build) and the ports' from `nm` of an i386 build (the nix shell) and of the x86-64 scratch build.

**Learned.**

`CPedScriptedTaskRecord::GetVacantSlot` returns -1 when all 128 records are taken. None of its six callers test it (`GivePedScriptedTask`'s three, `CREATE_SWAT_ROPE`, `CREATE_CHAR_AT_ATTRACTOR`, `ScriptTaskPickUpObject`); they `Set` `ms_scriptedTasks[-1]`. Android's code is the same. `Set` first `Flush`es the record, whose `TIDYREF` calls `CleanUpOldReference` through the ped pointer it finds there, then stores the command, event or task and ped, and `REGREF`s the ped pointer's address, so that ped writes NULL there when it goes.

Where the bad write lands:

- **PC 1.0:** `ms_scriptedTasks` is at 0xc0b1e8 with 20-byte records, so [-1] is 0xc0b1d4-0xc0b1e7: PedTaskRecord.obj's own start-up constants (its .bss block starts at 0xc0b1d0, Camera.h's and handlingMgr.h's floats). The ped pointer is 0xc0b1e0, one of those floats: `Flush` calls through its bits unless it's 0.0.
- **i386 Linux port:** `CDecisionMakerTypes::m_types[8-19]` (the command type, event and task) and `CCollisionEventScanner`'s `nLastBumpSoundEvent` (the ped) and `nLastDoorSoundEvent` (the stage).
- **x86-64 Linux port:** 8 bytes of padding, `m_types[0-19]` and the same two statics.

Measured:

- Peak: 22 of 128 records in use (MUSIC1), over 136 runs. A record goes when its task or event ends (`Process`), so the scripts never come near 128. Never full in our runs.
- Forced full: the record before the array was written in 51 of the 52 missions that gave a task after the force (the x86-64 port's decision makers' types overwritten with pointers); with the fix, in none. No crash either way on x86-64, where the ped field there was 0.

**The change.** `GetVacantSlot` keeps -1 and says what PC did; the six callers skip the record on -1. The task is still given, as before: only `GET_SCRIPT_TASK_STATUS` doesn't see it, as when a record is flushed.

**Decided.** Pool sizes are unchanged. eeA's other cases are in their own pull requests (one per family); the list and
`LinkEntryExit`'s `uint8` flags (PC's own: its `GetEntryExitIndex` reads both as bytes and `LinkEntryExit` pushes 0) are in
fullA's results comment on #4427.

**Next.** None from this.
