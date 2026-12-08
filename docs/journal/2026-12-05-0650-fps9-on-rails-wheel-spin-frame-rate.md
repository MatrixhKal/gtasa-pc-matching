# 2026-12-05: traffic's wheels turn at the same speed at every frame rate (GTA_FIXES, fps9, #4956)

Part of #4956. The user, at high frame rates: "wheels also seem to spin way too fast on npc traffic". zsrv's #5195
fixed a wheel's spin in the air; this is the drawn spin of on-rails traffic on the ground. The reference for these
fixes is 25 fps.

**Measured.** A scratch test block on the scene hook (fps8's harness with fps7's road joining, not committed): a Savanna
on Las Venturas' Strip (2052, 1480), joined to the roads and cruising at 20 (`MISSION_CRUISE`), switched to
`STATUS_SIMPLE` once its nodes are loaded as most random traffic is, for 15 s; and the same car left at
`STATUS_PHYSICS` with a driver. Every frame is exactly 1000/R ms of game time; uncapped is the headless i386 port's own
rate (about 2,400 fps). Logged every frame: the front left wheel's drawn angle (`m_aWheelPitchAngles`) and the forward
speed. The spin's turn over all frames above 2 m/s divided by what the speed gives over the same time (speed / 0.35 m,
the radius the on-rails formula uses, the Savanna's own wheel radius too). "PC" is main's code, which is PC's here.

| rate | on rails, PC | on rails, fix | physics AI car, PC |
| --- | --- | --- | --- |
| 25 fps | 1.50 x | 1.50 | 0.74 |
| 60 fps | 2.20 | 1.50 | 0.73 |
| 120 fps | 3.40 | 1.50 | 0.72 |
| 300 fps | 7.00 | 1.50 | 0.81 |
| 1000 fps | 21.0 | - | - |
| uncapped | 50.1 | 1.50 | 0.80 |

The physics AI car's wheels turn with the time step (PreRender's `m_aWheelAngularVelocity * GetTimeStep()`); under 1.0
from wheel slip and the speed changing in its short drive, the same at every rate.

**Cause.** `CAutomobile::ProcessAI`'s `STATUS_SIMPLE` arm adds `ProcessWheelRotation`'s turn, a turn a time step, to the
four wheels' angles once a frame, without the time step. PreRender also turns the wheels on the ground by their own
turn a time step times the time step (the true rolling speed, 1.0 x above). So on rails the wheels turn 1 + fps / 50
times as fast as the car rolls: 1.5 at 25 fps, 7 at 300. `CBmx::ProcessAI`'s arm does the same for an on-rails BMX
(read, not measured: the harness logs cars); `CBike`'s arm already multiplies by the time step.

**The change.** Under `#if defined(GTA_FIXES)`: both arms add half the turn a time step (`ON_RAILS_WHEEL_TURN_PER_TIME_STEP`,
`BMX_ON_RAILS_WHEEL_TURN_PER_TIME_STEP`, all of it in a 25 fps frame). At 25 fps nothing changes, so on-rails traffic
keeps PC's 25 fps look (1.5 times the rolling speed) at every rate.

Nothing here is main.scm's, so there's nothing for #5055.
