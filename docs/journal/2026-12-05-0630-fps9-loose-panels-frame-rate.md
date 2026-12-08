# 2026-12-05: loose bumpers and bonnets swing as much at every frame rate (GTA_FIXES, fps9, #4956)

Part of #4956. The user, at high frame rates: "having a car with hydraulics and using them while a bumper is broken makes
the bumper sway waaaaay too much". The reference for these fixes is 25 fps.

**Measured.** A scratch test block on the scene hook (fps8's harness, not committed): a Savanna on LS airport's south
runway with hydraulics fitted (`HF_HYDRAULICS_INSTALLED`), CJ in it at player status, its front bumper loose
(`DT_PANEL_BASHED2`, `SetBumperDamage`, the random bounce multiplier fixed at -0.35) and its bonnet swinging free. Every
frame is exactly 1000/R ms of game time; uncapped is the headless i386 port's own rate (about 2,500-3,400 fps). Logged
every frame: the panel's angle (`m_vecBounceAngle`) and the bonnet's. Three scenes:

- **stick**: the right stick (the hydraulics' tilt) pushed for 0.5 s each second from 0.5 s to 8.5 s;
- **horn**: the horn (the hydraulics' jump) pressed for 0.5 s each second;
- **drop**: the car let fall from 11 m above the runway (no hydraulics).

"PC" is main's code, which is PC's here.

| rate | stick: peak / rms, PC | fix | horn: peak / rms, PC | fix | drop: peak, PC | fix |
| --- | --- | --- | --- | --- | --- | --- |
| 25 fps | 3.7° / 1.1° | 4.1 / 1.1 | 8.5 / 4.6 | 8.5 / 4.6 | 13.8 | 13.3 |
| 60 fps | 5.8 / 2.0 | 3.8 / 1.2 | 9.2 / 4.9 | 8.8 / 4.8 | 15.1 | 11.5 |
| 120 fps | 9.0 / 4.0 | 4.6 / 1.4 | 9.8 / 5.1 | 8.7 / 4.7 | 15.7 | 15.1 |
| 300 fps | 23.3 / 10.9 | 4.4 / 1.4 | 16.3 / 7.2 | 9.0 / 4.6 | 17.9 | 12.8 |
| 1000 fps | 85.2 / 38.1 | 4.5 / 1.4 | 51.8 / 18.4 | 9.0 / 4.6 | 40.0 | 17.6 |
| uncapped | 291 / 131 (all the way round) | 4.9 / 1.4 | 173 / 57 | 9.1 / 4.6 | 216 | 22.8 |

The 25 fps runs differ by a few tenths of a degree between builds and between runs of the same build (the panel's
swing is sensitive to the last bit of the car's motion); the fix's arithmetic is PC's at 25 fps. The bonnet, in the
stick scene: open 7% / shut 5% of the time at 25 fps with both builds, 19-21% / 20-22% uncapped in PC's, 1-3% / 7-14%
with the fix.

**Cause.** `CBouncingPanel::ProcessPanel` pushes the panel by the change in its velocity since the last frame: the
car's velocity at the panel now (`GetSpeed(vecOffset)`) minus the one PreRender kept (`m_vecOldMoveSpeed`,
`m_vecOldTurnSpeed`, worked out at the same offset). The two aren't worked out alike: `CPhysical::GetSpeed` turns about
the centre of mass (`vecOffset - COM`) and adds the frictions, the old one turns about the car's position. So every
frame's push carries the turn speed crossed with the centre of mass, which is a velocity, not a change in one, and it's
added once a frame: a car swaying on its hydraulics gives the panel a steady extra push the size of a frame's whole
change at every rate, so the summed push grew with the frame count (|push| summed over 8.5 s: 1.5 at 25 fps, 2.6 at 60,
5.1 at 120, 13 at 300, 157 uncapped, the cap never reached). `CDoor::Process` works its push out the same way, so a
loose bonnet flapped open and shut more uncapped.

The cap (`BOUNCE_VEL_CHANGE_LIMIT`, 0.1 a frame) was the first suspect, but it never clipped in the hydraulics scenes.
Making it a cap a time step (half of it a time step) flattened nothing there and cut a landing's push at high rates (the
drop: 13.3° at 25 fps, 9.9 at 120, 8.2 at 300 and uncapped), as part of a landing's push comes in one frame. Kept as a
frame's, the landing lets a little more through at high rates (15.1° at 120, 17.6 at 1000, 22.8 uncapped), from the
part spread over several frames. A cap a 40 ms window would match both but needs state the panel has no room for.

**The change.** Under `#if defined(GTA_FIXES)`, in `ProcessPanel` and `CDoor::Process`: the push is split into the
change of the velocity about the car's position (old against new, alike) and the centre of mass's term (`GetSpeed`
minus that velocity), and the term is added half a time step's worth a time step (`SWING_COM_TERM_PER_TIME_STEP`, all
of it in a 25 fps frame). At 25 fps the push is PC's.

Nothing here is main.scm's, so there's nothing for #5055.
