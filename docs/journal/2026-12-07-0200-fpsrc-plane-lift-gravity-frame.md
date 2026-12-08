# 2026-12-07: planes' lift and the frame's gravity at high frame rates (GTA_FIXES, fpsRC, #4956)

Part of #4956: fpsMis2's lead that ZERO1's ("Air Raid") RC Barons fly about 8% slower from 240 fps. #5443 fixed the AI
planes' roll steering but left their speed as it was, so the slowdown had another cause.

**Measured.** A measuring tree of main with the scene hook and a scratch test block (not committed): headless
**x86-64** Release (`-O3`), null renderer and audio, `setarch -R`, every frame exactly 1000/R ms of game time, fpsF's
save. A runtime switch put the fix on and off in one binary.

First, an RC Baron **held at one state every frame** (level flight path at 10 m/s, nose level, no turn, ZERO1's
throttle of -0.8), with what one frame did to its speed logged per time step. Its forward deceleration was the same
at every rate (-0.27 m/s²), but its upward acceleration was 2.37 m/s² at 25 fps, 1.98 at 30, 1.00 at 60, 0.12 at 500
and 0.03 at 2000: proportional to the frame's length. The pitch's acceleration went with the length's square.

Then the RC Baron flying level at ZERO1's throttle (`SET_PLANE_THROTTLE -0.8`, `PLANE_GOTO_COORDS` straight ahead,
started at 14 m/s and 94 m). Its speed and height 30 s later, PC / fix:

| rate | speed (m/s) | height (m) |
| --- | --- | --- |
| 25 | 11.53 / 11.53 | 96.4 / 96.4 |
| 30 | 11.20 / 11.20 | 95.8 / 95.8 |
| 60 | 10.23 / 11.17 | 94.8 / 95.6 |
| 144 | 8.14 / 11.15 | 79.8 (sinking) / 95.4 |
| 500 | 8.13 / 11.15 | 73.3 (sinking) / 95.3 |
| 1000 | 8.19 / 11.14 | 72.3 (sinking) / 95.3 |
| 2000 | 8.20 / 11.15 | 72.1 (sinking) / 95.3 |

ZERO1 itself (fpsMis2's mission matrix, autopilot, from the mission's start): the path of the first four RC Barons in
their first 10 s, in m:

| rate | PC | fix |
| --- | --- | --- |
| 25 | 106.2-110.7 | 106.0-110.7 |
| 30 | 104.8-109.4 | 104.9-109.7 |
| 60 | 102.5-105.5 | 106.2-110.2 |
| 144 | 99.5-102.5 | 105.5-110.2 |
| 500 | 97.6-102.2 | 105.6-111.2 |
| 1000 | 97.4-101.8 | 105.2-110.8 |
| 2000 | 97.4-102.0 | 105.5-111.4 |

Every plane has it. CJ in a Dodo from 60 m at 40 m/s, full throttle and no stick (#5205's test): 14 s later he's at
155.4 m at 30 fps, 148.4 at 2000 (fix: 154.2), the nose 11.4 / 11.8 / 11.5 degrees up. An AI Rustler at full throttle
cruises at 65.4 m/s at 30 fps, 64.8 at 2000 (fix: 65.3).

At 25 and 30 fps the logs of the RC Baron's and the Dodo's runs are the same to the bit with and without the fix.

**Cause.** `CAutomobile::ProcessControl` calls `CPhysical::ProcessControl`, which applies this frame's gravity
(`m_vecMoveSpeed.z -= ts * 0.008`), before `ProcessFlyingCarStuff` and `CVehicle::FlyingControl`. FlyingControl works
out the wings' angle of attack (`vecAirSpeed` against the plane's up) and the tail's (`GetSpeed(vecTailOffset)`) from
that speed, so they see the plane sinking by a whole frame of gravity it hasn't fallen: 0.67 m/s at 30 fps, 0.8 at 25.
At an RC Baron's 10 m/s that's 4 degrees of angle of attack, and the lift that comes with it. The shorter the frame, the
less of it there is, so at high frame rates a plane needs more nose-up to hold its height, and flies slower and lower.
A slow, lightly loaded plane like the RC Baron at low throttle can't hold its height at all. #5205 saw this as the rest
of the Skimmer's slower climb at 140 fps; its test then took 25 fps's frame of gravity off the wing alone and overshot.

**Fix (GTA_FIXES).** In FlyingControl's plane case (`FLIGHTMODEL_PLANE`, `_LOWPOWER`, `_GLIDER` and `_RCPLANE`), a
frame shorter than 30 fps's adds the rest of 30 fps's frame of gravity, `-0.008 * (5/3 - ts)` on z, to the airspeed and
to the tail's speed that the forces are worked out from, so every rate sees what 30 fps sees. Frames of 30 fps's length
or longer (PC's 25 and 30 fps) are unchanged. The reference is 30 fps's frame, not 25's (#5137's usual one): with 25's,
30 fps would change (the RC Baron above would fly 11.5 m/s there instead of PC's 11.2). Tried and dropped: the wing
alone (the speed comes back, but the nose and the height settle higher than at 25 or 30 fps). Helis and the Dodo flight
model (flying cars) are not changed.

Kit (zsrv's scratch): `fpsRC/kit` (`mxtest.sh`, `matrix.sh`, `ents.py`, the measuring tree's diff with `mx.inc`'s
`plane`, `planefrz` and `pplane` tests).
