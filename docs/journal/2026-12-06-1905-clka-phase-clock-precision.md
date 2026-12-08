# 2026-12-06: sine wobbles and the coronas' fades keep their precision late in the game (GTA_FIXES, clkA, #4956)

Part of #4956, after fpsTr's #5414 and with the camera's share in #5418: the game clock (saved, so it grows with play)
put whole into a float. These are the sines of it and #5210's corona fade step.

**How it was measured.** The same measuring tree as #5418 (headless x86-64 Release, null renderer and audio, every
frame exactly 1000/R ms; fpsF's save with the clock at 10 minutes, 27.6 hours or 40 days). The logger worked out each
site's expression every frame, PC's and the fix's, and set it against the same sine in double: the underwater
ripple's (`UnderWaterRipple`, row 24 at its 0.0015 rad/ms and 0.04 rad/row), the hovering jetpack's nozzles (`Sin(Now /
(500 / 2pi))`) and the shots' circle round the aim (`Sin(Now * 0.0062831854)`). The coronas' fade step was worked out
by a script with every operation rounded to a float's 24 bits, as the x87's precision control does on Windows.

**Measured**, the worst error of the sine (out of -1..1) and the frames on which it didn't move though the clock did
(PC / fix):

| clock | fps | ripple | nozzles | aim |
| --- | --- | --- | --- | --- |
| 10 min | 30 / 144 / 1000 | 0.000 / 0.000, 0% | 0.001 / 0.001, 0% | 0.000 / 0.000, 0% |
| 27.6 h | 30 | 0.018 / 0.002, 0% / 0% | 0.148 / 0.014, 0% / 0% | 0.059 / 0.005, 0% / 0% |
| 27.6 h | 144 | 0.019 / 0.002, 33% / 0% | 0.152 / 0.014, 30% / 0% | 0.060 / 0.005, 30% / 0% |
| 27.6 h | 1000 | 0.019 / 0.002, 90% / 23% | 0.154 / 0.014, 90% / 20% | 0.060 / 0.005, 90% / 20% |
| 40 days | 30 | 0.49 / 0.002, 90% / 0% | 1.99 / 0.015, 90% / 0% | 1.62 / 0.005, 90% / 0% |
| 40 days | 144 | 0.50 / 0.002, 98% / 0% | 2.00 / 0.015, 98% / 0% | 1.61 / 0.005, 98% / 0% |
| 40 days | 1000 | 0.51 / 0.002, 99.7% / 23% | 2.00 / 0.015, 99.7% / 20% | 1.63 / 0.005, 99.7% / 20% |

At 10 minutes PC's and the fix's values are the same to the bit at every rate. The fix's still frames at 1000 fps are
a step under the float's hold at the top of the 24 bits (0.0015 rad a frame for the ripple), not visible.

The coronas' fade in (0 to 255, FadeSpeed 15), its time and its biggest step, double (the ports) / the x87 at 24 bits
(the Windows fixes build) / the fix on the x87:

| clock | 30 fps | 144 fps | 1000 fps |
| --- | --- | --- | --- |
| 10 min | 366 / 366 / 366 ms, steps 26 / 26 / 26 | 340 ms all, steps 6 | 340 ms all, steps 1 |
| 27.6 h | 366 / 366 / 366 ms, steps 26 / 32 / 26 | 340 ms all, steps 6 / 8 / 6 | 340 / 335 / 339 ms, steps 1 / 8 / 1 |
| 40 days | 366 / 166 / 366 ms, steps 26 / 255 / 26 | 340 / 138 / 340 ms, steps 6 / 255 / 6 | 340 / 137 / 340 ms, steps 1 / 255 / 1 |

**Cause.** These put the whole clock into a float: `Sin(Now * rate)`. The clock is saved, and past 2^24 ms (4.7 hours
of play) a float holds it only to 2 ms, 8 ms at 27.6 hours and 256 ms past 2^31; the product (the phase, thousands to
millions of radians) loses more. So the wobbles went in steps, frames apart at high rates, and at 40 days their phase
was anything, four times a second: the underwater ripple stuttered and its rows' offsets (a few hundredths of a radian
each) were lost in the phase's step, the hovering jetpack's nozzles jumped about, and the shots' circle round the aim
held still for 256 ms at a time. PC's other phases mask the clock first (`& 2047` for the pick-ups, the water's, the
plants'), and these don't. #5210's corona fade step works `floor(Now * FadeSpeed / 20)` out in double, exact on the
ports; but the Windows build's x87 runs in RenderWare's single precision, where those doubles are floats, so on the
Windows fixes build the step came in lumps of 8 at 27.6 hours and at 40 days in one lump of 255: coronas popped on and
off.

**Fix (GTA_FIXES).** `CTimer::GetTimeInMillisecondsForPhase`: the clock's low 24 bits, exact in a float. Below 2^24 ms
it's PC's value to the bit; past it the phase jumps once every 4.7 hours. The ripple, the nozzles, a dead jetpack's
heading wobble, the aim's circle and the coronas' fade step (both of its clocks) take it. The fade step is then none
for the one frame the low bits wrap.

**Left.** Expiry times kept in floats (`CExplosion::m_TimeExpires`, `CBulletInfo`/`CShotInfo::m_fTimeExpires`, the
Skimmer's nose-over time, the audio's delayed starts in `CAESound`'s client variable, a knocked-down ped's unconscious
time) are only rounded to half a float's step once, with no frame-rate effect: 4 ms at 27.6 hours, 128 ms at 40 days
(the spray can's and extinguisher's 1000 ms shots then reach 13% shorter or longer). The site table is on #4956.

Kit (zsrv's scratch): `clkA/kit` (`run.sh`, `matrix.sh`, `analyze.py`, `corona_sim.py`, `ck.inc`) and
`clkA/measuring-tree.diff`.
