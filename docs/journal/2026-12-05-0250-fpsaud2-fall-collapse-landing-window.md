# 2026-12-05: a fall's collapse anim counts only for the landing itself (GTA_FIXES, fpsAud2, #4956)

Part of #4956: fpsAud2's second audit of the landed frame-rate fixes (#5165 onward). Each of them says that at PC's 25
fps (a time step of 2.0) nothing changes. #5189's didn't hold on steep ground.

**What #5189 does.** In `CPed::ProcessEntityCollision`, a ped who touches down with the fall anim on takes 15 (5
health for CJ). The landing's collapse anim blends the fall anim out in half a time step, so from about 140 fps the
ped touches down after it's gone and a 4 to 8.5 m drop costs nothing. #5189 lets the collapse anim count as well.

**What was wrong.** The collapse anim plays for over a second. On steep ground CJ slides off after landing and
touches down again while it plays, 0.6 to 1.3 s in. PC never counted that second touchdown, because the fall anim
was gone by then. With #5189 it counted, so the drop cost 10 health instead of 5.

**How it was measured.** A measuring tree of main with the scene hook (scratch, not committed), every frame exactly
1000/R ms of game time, the null renderer and null audio, address randomisation off (with those two the runs repeat
to the bit). CJ is let go 8 m above the slopes near the Vinewood sign, 10 points 1 m apart along the steepest ground
in 40 m of a given gradient, then 4 s; and 3.5 to 8 m above LS airport's flat south runway. A test block logs every
health drop and the collapse anim's time at it.

At 25 fps on a 1.2 gradient (50 degrees), #5189 took 10 health in 3 drops of 10 from 8 m, 2 of 10 from 6 m and 1 of 10
from 4 m. PC took 5 in every drop. On a 1.5 gradient one drop of 10 took 10, and in one more the first touchdown came
a frame after the collapse anim started, which PC didn't count either. At 30 and 140 fps the same double hits
happened.

**Fix.** The collapse anim counts only while its time is under `FALL_COLLAPSE_LANDING_TIME`, 35 ms. That covers the
first touchdown, which on flat ground came 7 to 21 ms after the anim started (measured at 140 and 300 fps).
It's under one of PC's 25 fps frames even when the frame limiter runs one a little short (39.5 ms). At 25 fps the fall
anim is still on in the frame the collapse anim starts and gone the next, when the collapse anim's time is already 40
ms, so 25 fps is PC's.

Afterwards: 25 fps matched PC drop for drop on gradients 0.8, 1.2 and 1.5 and on flat ground from 3.5, 4, 6 and 8 m.
There were no double hits at 25, 30, 60, 140 or 300 fps. #5189's own result stands: flat drops of 4 to 8 m cost 5 at
every rate (PC: nothing at 300 fps, and nothing at 140 fps from 4 and 6 m).

Left as it was: on the 1.2 gradient from 60 fps, half the drops cost nothing in both builds. That is another frame-rate
dependence of a slope landing, in PC too. This doesn't touch it.

Gates: build.py `matches`; try-func --all 0 failed; `--nonmatching --fixes` and `--nonmatching --link-only` link;
check-relocation; count-windows --check; securom --check-tool.
