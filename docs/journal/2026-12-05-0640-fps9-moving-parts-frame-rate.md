# 2026-12-05: forklift forks, ramps, the ladder and the Hydra's nozzles move at every frame rate (GTA_FIXES, fps9, #4956)

Part of #4956. The user, at high frame rates: "forklift movement up and down is really slow". The reference for these
fixes is 25 fps.

**Measured.** A scratch test block on the scene hook (fps8's harness, not committed): each vehicle made on LS
airport's south runway with CJ in it at player status, the right stick (Num8/Num2's `RightStickY`) held at -128 for
12 s, +128 for 12 s and -128 for 12 s. Every frame is exactly 1000/R ms of game time; uncapped is the headless i386
port's own rate (about 2,500-3,400 fps). Logged every frame: `m_nSuspensionHydraulics`. The time from the stick's
change until the part stops at its limit (0, 2500; 20000 for the hoist, 5000 for the nozzles). "PC" is main's code,
which is PC's here; the firela is main's (#5128 lets the player raise its ladder).

| part | 25 fps | 60 | 120 | 300 | 1000 | uncapped | fix, every rate |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Forklift (530), forks up | 4.98 s | 5.20 | 5.20 | 8.33 | never | never | 4.98-5.00 |
| Forklift, forks down | 2.50 s | 2.60 | 2.60 | 2.78 | never | never | 2.48-2.50 |
| Dumper (406) bed, Packer (443) ramp, Dozer (486) blade, up | 4.98 s | 5.20 | 5.20 | 8.33 | never | never | 4.98-5.00 |
| the same, down | 4.98 s | 5.20 | 5.20 | 8.33 | never | never | 4.98-5.00 |
| Firela (544) ladder, cement truck (524) chute, up | 2.50 s | 2.60 | 2.60 | 2.78 | 2.50 | never | 2.48-2.50 |
| the same, down (the stick held down) | 2.86 s | 2.97 | 2.98 | 4.16 | never | never | 2.85-2.86 |
| Hydra (520) nozzles, either way | 3.98 s | 4.15 | 4.16 | 4.16 | 5.00 | never | 3.98-4.00 |
| Tow truck (525) hoist, down / up | 0.54 / 1.58 s | 0.52 / 1.55 | 0.52 / 1.57 | 0.52 / 1.59 | 0.53 / 1.67 | 0.54 / 1.85 | 0.52-0.54 / 1.55-1.58 |

"Never": the part didn't move at all in 12 s (or moved a count or two). The Andromada's ramp goes through the same
line as the Dumper's (not measured: it's a plane on the runway).

**Cause.** The moving parts keep their position in `m_nSuspensionHydraulics`, a 16-bit whole number, and each frame
add their speed times the time step cast to `int16`, truncating it: `UpdateMovingCollision` (the forklift's forks, the
Dozer's blade, the Dumper's bed, the Packer's and the Andromada's ramps at 10 a time step, the forklift's down at 20;
the cement truck's chute and the firela's ladder at 20 up and 17.8 down), `TowTruckControl` (the hoist, 768 / 256 a time
step) and `CPlane::ProcessControlInputs` (the Hydra's nozzles, 25). The higher the frame rate, the more of each frame's
move is cut off, and once a frame's move is under 1 the part doesn't move: the forks from about 500 fps up. The
truncation is the rest: 8.33 instead of 1.67 at 300 fps, 4 instead of 4.17 at 120.

**The change.** Under `#if defined(GTA_FIXES)`: a new `CAutomobile::MovingPartStep` gives the frame's move from PC's
whole move in a 25 fps frame (the speed times 2.0, truncated as PC truncates it), shared out over the time step, with
the fraction of a count carried to the next frame in `m_nMovingPartFraction` (65536ths of a count, a `uint16` in the
padding after `m_nTransformState`, 0x932, so the layout is unchanged; set to 0 by the constructor). At 25 fps the move
is PC's to the count and the fraction stays 0. The six sites call it once into a local, outside `MAX`/`MIN` (which read
their arguments twice: a first try inside `MAX` carried the fraction twice a frame and wrapped the forks to the top
when lowered at 0). The angle itself isn't saved (`CAutomobile::Save` keeps the damage and the vehicle's save
structure), so saves are unaffected; a vehicle loaded from a save is constructed afresh.

Nothing here is main.scm's, so there's nothing for #5055.
