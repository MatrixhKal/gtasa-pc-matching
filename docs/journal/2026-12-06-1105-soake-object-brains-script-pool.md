# 2026-12-06: object brains past the 96 scripts crash the game (GTA_FIXES, soakE, #4427)

A crash in PC's own code, found by a soak run of the Linux port (#4427, soakE). The matching builds don't define
`GTA_FIXES`, so their bytes are unchanged.

**Found.** soakE's minigame run puts the player by each placement of the object-brain minigames in turn (the casinos'
wheels, roulette and blackjack tables, slot and video poker machines, the bars' pool tables, the basketball hoops),
from the "End Of The Line" save. It crashed the same way three times, in the frame the player was put among Caligula's
slot machines: `CTheScripts::StartNewScript` read through a NULL `pIdleScripts`, from
`CScriptsForBrains::StartNewStreamedScriptBrain`, `CDummyObject::CreateObject` and `CPopulation::ConvertToRealObject`.
The script list then held 96 scripts: main.scm's own 32, two bar staff brains, 18 machine and table brains and 44
more object brains started in that frame.

**Cause.** `StartOrRequestNewStreamedScriptBrain` starts an object's brain as soon as the object is made if its
script is already loaded; the activation range is only checked for objects that wait for their script to load. So
when a casino's objects are made while the machines' and tables' scripts are still loaded (from a casino just left,
or from the first machines made after the script came in), every one of them starts a brain in that frame. The game
has 96 scripts (`ScriptsArray`), and `StartNewScript` takes the first idle one with no test, as Android's does: PC
reads `[esi+4]` with `esi` NULL. Through the casinos' own doors the count reached 95 of 96.

**Fix.** Under `GTA_FIXES`, `StartNewStreamedScriptBrain` starts no brain when no script is idle. An object stays in
the waiting list (`EntitiesWaitingForScriptBrain`), which starts it as it starts the others once a script is
free; a ped goes without one, as when its chance roll fails.

**Checked.** See the PR.
