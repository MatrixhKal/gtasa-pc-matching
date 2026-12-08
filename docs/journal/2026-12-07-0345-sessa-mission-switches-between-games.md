# 2026-12-07: a mission's world switches are reset between games (GTA_FIXES, sessA, #4427)

A fix of PC's own bug, found by sessA's two-session differential of the Linux port (#4427). The matching builds don't
define `GTA_FIXES`, so their bytes are unchanged.

**Found.** Every differential before this one ran one session per process. sessA's scratch harness plays session A,
then loads a save (or starts a New Game) through the pause menu's own path (`DoSettingsBeforeStartingAGame`,
`WantsToLoad`) in the same process. It dumps the game's statics after the restart, and prints a census of every global
that `CMissionCleanup::Process` puts back. Session A was one of 68 missions, started by #5342's hook on fpsF's "Los
Sepulcros" save with FM's autopilot for up to 150 s, and session B was the same save loaded again, or a New Game.
Measured against a fresh process, eight missions left values in the next game:

| mission (A) | left set after the load or New Game |
| --- | --- |
| CRASH4 | `CGangWars::bTrainingMission` (New Game only; the load's `DoGameSpecificStuffAfterSucessLoad` clears it), `CGangWars::bCanTriggerGangWarWhenOnAMission` |
| MAF4 | `CCullZones::bMilitaryZonesDisabled` |
| MUSIC3, MUSIC5, SWEET1B, TWAR7 | `g_LoadMonitor`'s ambient crime off |
| ZERO2, ZERO4 | `CVehicle::bDisableRemoteDetonation` and `bDisableRemoteDetonationOnContact` |

The census, with every one of `CMissionCleanup::Process`'s globals set as a mission sets them just before the switch,
found three more that survive: `CObject::bArea51SamSiteDisabled`, `CObject::bAircraftCarrierSamSiteDisabled` and
`FrontEndMenuManager.bPauseWhenInWidescreen`. The 68 missions measured don't reach their commands. Everything else in
that list is reset by the restart (`CPopulation::Initialise`, `CCarCtrl::ReInit`, `CHud::ReInitialise`,
`CTheScripts::Init`, `CWeather::Init`, the pads' `Clear`, the new player ped and the rest).

**Cause.** Only `CMissionCleanup::Process`, at a mission's end, puts these back. A load or New Game ends the mission's
script without it (`CTheScripts::Init` calls `MissionCleanUp.Init`, which only empties the list). Nothing in
`ShutDownForRestart` or `ReInitGameObjectVariables` sets them, and PC's save has none of them. Android saves the two gang
war flags in its gang war block; PC's block has no room for them. So the next game kept them until one of its own
missions ended. Until then, gang wars could start during missions, the military zones gave no wanted level, no ped
stole a car or mugged anyone, and remote bombs and RC vehicles wouldn't go off.

**Fix.** Under `GTA_FIXES`, `ReInitGameObjectVariables` sets the nine values a new process starts with, which are the
values the cleanup puts back. It runs for a load and for a New Game. A mission in the next game still sets its own.

**Checked.** See the PR.
