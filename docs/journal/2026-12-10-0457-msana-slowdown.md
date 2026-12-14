# 2026-12-10: a node route's will-slow-down flag starts unset (msanA, #4427)

**Done.** msanA's MemorySanitizer sweep found `CTaskComplexFollowNodeRoute::m_bWillSlowDown` read before its first
write in 80 of 119 mission starts (82 with the cutscenes played) (`ControlSubTask`). The constructor sets the other blending flags but not this one,
which only `CalcGoToTaskType` sets, for a go-to-point subtask; with another first subtask (leaving a car, standing
still) the task read the task pool slot's old bit. It starts unset now, as its siblings.

**Learned.** Set, the flag made the ped work out a slow-down blend and could switch it to a slowed go-to-point-fine
before its route started.

**Checked.** The report is gone in the 119 missions.
