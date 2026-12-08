# 2026-12-06: a script started with all 96 running waits for a free one (GTA_FIXES, fixH, #4427)

A crash in PC's own code that soakE left (#4427, comment 7457638898): #5384 stopped a casino's object brains from
filling the script list, but anything else that starts a script with the list full still crashed. The matching builds
don't define `GTA_FIXES`, so their bytes are unchanged.

**PC.** `CTheScripts::StartNewScript(UInt8 *)` (0x464c20) takes the first idle script with no test:
`mov esi, [0xa8b428]` (`pIdleScripts`) then `mov eax, [esi+4]`, an access violation when all `NUM_SCRIPTS` (96) are
running. Android's is the same. Its callers use the result with no test either: `START_NEW_SCRIPT` and
`START_NEW_STREAMED_SCRIPT` give it to `ReadParametersForNewlyStartedScript`, `LOAD_AND_LAUNCH_MISSION_INTERNAL` writes
its mission flags, `CStreamedScripts::StartNewStreamedScript` its base address and brain fields.

**Reproduced** (the x86-64 headless null-renderer port, clang-23 -O3, `setarch -R`, fpsF's "Los Sepulcros" save, a
scratch director): every idle script but one taken by a filler that never runs, the last by a caller whose code is one
command, then `TERMINATE_THIS_SCRIPT`. Without the fix each case is a SIGSEGV in the frame the command runs:
`START_NEW_SCRIPT`, `LAUNCH_MISSION`, `LOAD_AND_LAUNCH_MISSION_INTERNAL` (COPCAR) and `StartNewStreamedScript`
(`arcade`).

**Fix.** Under `GTA_FIXES`, `CTheScripts::AllScriptsRunning()` says whether none is idle (on stderr the first time).
`StartNewScript` then starts none and gives NULL. The four commands that start a script ask first and wait on the
command, reading it again next frame, so the script starts once one is free. The mission's file isn't read over the
mission space until then. `StartNewStreamedScript` counts no user and leaves the script loaded for a script it didn't
start. Object brains already waited (#5384), and a ped goes without, as before.

**Checked.** With the fix, the caller waited on its command for the 150 frames (5 s) the list stayed full, then started
its script in the frame the fillers ended. COPCAR started then and ended itself, as it does without a cop car. The lists
held 96 scripts (active plus idle) on every frame. `StartNewStreamedScript` gave NULL with `arcade`'s users still 0.
Not changed: the save's `StartNewScript(NULL, ScriptIndex)`, which already gives NULL for a script that isn't idle,
and whose caller only gets one from a damaged save.
