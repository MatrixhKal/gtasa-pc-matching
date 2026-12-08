# 2026-12-07: a set piece is ready at once after a New Game (GTA_FIXES, sessA, #4427)

A fix of PC's own bug, found by sessA's two-session differential of the Linux port (#4427), on uninC's lead. The
matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** A set piece is one of the 209 police ambushes main.scm adds at a game's start: cop cars that block or ram
the player's car, cops on foot who run at him, cop cars in an alley. Each waits 40 s (`SETPIECE_REACTIVATE_TIME`)
after going off, measured from `LastActivationTime`. uninC noted that `CSetPieces::Init` resets only the count. sessA's
harness loaded fpsF's "Los Sepulcros" save (game time 99,426,691 ms, 27.6 hours of play) and then chose New Game from
the pause menu in the same process (`DoSettingsBeforeStartingAGame`, as the menu does). In the new game, 67 of the 209
set pieces had a `LastActivationTime` ahead of the clock, which starts at 0, and the furthest was 98,569,347. The
earlier save, `GTASAsf1.b` (92,111,370 ms), left 65. A fresh process's New Game has all 209 at 0.

**Effect.** The player was put, on foot with three stars, in set piece 200's area (type 5, two cops on foot, at
-2719, 376 in San Fierro). In a fresh process's New Game it went off 7 frames later. After the menu's New Game it never
did over the 30 s measured: it waits for game time 33,390,601, 9.3 hours into the new game. The other 66 wait up to 27.4
hours.

**Cause.** Only `CSetPiece`'s constructor sets `LastActivationTime` to 0. `Init` (from `ShutDownForRestart`) resets
only `NumSetPieces`, and `AddOne` (`ADD_SET_PIECE`) fills in a slot without setting it; Android's are the same. A load
is fine: the save holds the whole array, times included, and the clock with them.

**Fix.** Under `GTA_FIXES`, `AddOne` sets the new set piece's `LastActivationTime` to 0, as at the first start.

**Checked.** See the PR.
