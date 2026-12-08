# 2026-12-05: a heli's dust and danger event go by no land when the line finds none (GTA_FIXES, initB, #4427)

An uninitialised stack read in PC's own code, found by a stack-init differential of the Linux port (#4427, initB). The
matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** The port was built with `-ftrivial-auto-var-init=zero` and with `=pattern`, and the same deterministic runs
were made on both. A hash of every Im3D vertex was logged on each frame. In the four-star drive, after the gun-shell
fix, the two builds parted on a fx emitter's particles. A unit bisection (pattern init in one group of files at a time)
led to Automobile.cpp, and a logged probe led to `DoHeliDustEffect`.

**Cause.** `CAutomobile::DoHeliDustEffect` casts a vertical line from the heli or plane down to -1000 and reads the
land's height and surface from `testColPoint` without testing the result (`returnVal` is unused). When the line finds
nothing below, the colpoint keeps whatever the stack held. In 300 s of the four-star drive that happened 230
times, for the police and news helis.
That height then decides:
- whether the dust plays, and how strongly;
- where the dust is put;
- every 20 frames, whether a `CEventDanger` is added (the heli's height above the "land" under 20 m, or 30 m for the
  Hydra), which makes peds flee.

Android's function is the same.

**Fix.** Under `GTA_FIXES`, a miss gives no land: the line's end (-1000, as `waterlevel`'s default) and the default
surface. So only water under the heli can raise dust there.

**Checked.** See the PR.
