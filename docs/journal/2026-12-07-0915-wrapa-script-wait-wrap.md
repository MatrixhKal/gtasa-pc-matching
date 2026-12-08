# 2026-12-07: scripts wake past the clock's wrap and after a high-clock save's load (wrapA, #4427)

Part of #4427: the game clock's integer limits (wrapA). The float side of the clock (past 2^24 ms) was covered by
#5414, #5419 and #5446, and soakC's `CTaskTimer` hang at 2^32 by #5373. This entry is the script half; the other
families (world timers, peds and traffic AI, audio, effects and weapons) are in their own pull requests, and the
inventory of every clock use is in wrapA's results comment on #4427.

**Done.** Read every use of `CTimer::m_snTimeInMilliseconds` and its accessors (five readers, one chunk each),
classed each as safe through 2^31 and 2^32, signed (breaks at 2^31), absolute (breaks at 2^32) or float. Measured on
a scratch tree of origin/main 9731f5a6a with fixDiff's mission kit (#5342's hook, frzA's tree diff), the x86-64
headless null-renderer port (clang 23 -O3), fpsF's "Los Sepulcros" save (clock 99426658 ms, 27.6 h), at a fixed
30 fps. A scratch hook in `CSimpleVariablesSaveStructure::Extract` puts the loaded clock where asked and moves the
save's script wake times with it, as a save with that clock would have them; with `WRAP_RESET` it then applies PC's
own start-again-at-1 rule. A logger counts, once a game second, the scripts asleep for more than 10 minutes.

**Learned.**

`CRunningScript::Process` runs a script when `GetTimeInMilliseconds() >= ActivateTime`, and `COMMAND_WAIT` sets
`ActivateTime = now + wait`. Every script WAITs every loop (`WAIT 0` included), so at any moment nearly all of them
have an `ActivateTime` a little ahead of the clock. Two ways to get the clock below them:

- **The wrap.** After 2^32 ms (49.7 days) the clock is small again and every waiting script's `ActivateTime` is just
  under 2^32: main.scm stops for 49.7 days. A wait whose sum overflows ends at once instead.
- **PC's load.** `CSimpleVariablesSaveStructure::Extract` starts the clock again from 1 when the save's count is over
  4140000000 (43 hours short of the wrap), but each saved script keeps its `ActivateTime` (CRunningScript is saved
  whole). So a save with that much clock loads with all of main.scm asleep. This one needs no long session: any save
  past about 1150 hours of clock.

Android's `CRunningScript::Process` is the same.

Measured (68 missions started from their triggers, plus free-roam drive and foot runs):

- Loaded at 2^32 - 60 s, three seeds: with PC's test 165 of 206 runs ended with scripts asleep, with the fix none.
  The mission outcomes: PC's 158 still "running" (neither passed nor failed: the mission script stopped at the wrap),
  11 failed; with the fix 113 running and 40 failed, as at 2^32 - 30 min (no wrap).
- Loaded from a save at 4150000000 with PC's reset: PC's test 28 of 28 scripts asleep from the first frame, no
  mission starts; with the fix none asleep and the missions run.
- 2^31 changes nothing here (`ActivateTime` and the clock are both unsigned).

**The change.** The test takes the clock's signed difference from `ActivateTime`, PC's answer for any wait shorter
than 24.8 days, and keeps `ActivateTime == 0` (a new script, a skipped cutscene, a death or arrest) running at once
whatever the clock. Below 2^31 it's PC's answer for every wait a script gives.

**Decided.** PC's reset at 4140000000 stays: with the scripts' test wrap-safe it does no harm, and the other saved
times are handled by their own families. `GET_GAME_TIMER` hands main.scm the clock as a signed number; the scripts'
own compares of it are data, for #5055 if any is absolute.

**Next.** The other families' pull requests; the inventory on #4427.
