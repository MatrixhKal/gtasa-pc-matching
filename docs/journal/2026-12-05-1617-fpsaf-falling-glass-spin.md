# 2026-12-05: falling glass panes spin as fast at every frame rate (GTA_FIXES, fpsAF, #4956)

Part of #4956, from fpsAD's third static audit (D9 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed): headless
i386 with the null renderer and null audio, address randomisation off (`setarch -R`), every frame exactly 1000/R ms of
game time ("uncapped" is the real clock, about 1,500-3,000 fps here). A runtime switch put the fix on and off in one
binary, and the values were logged per frame against the game clock (no pixels needed). The test makes one pane 10 m up
beside CJ, at rest, with a spin of 0.074 radians a frame on each axis (0.128 in all, a typical pane's:
`GeneratePanesForWindow` draws each axis's from -0.128 to 0.126), and logs its turn each frame (the angle of this
frame's axes against the last's) and its axes' lengths when it lands.

| falling pane, 10 m | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| spin, rad/s: PC | 3.26 | 3.93 | 8.02 | 19.5 | 43.8 | 303 |
| fix | 3.26 | 3.25 | 3.23 | 3.22 | 3.21 | 3.20 |
| size on landing: PC | 1.10x | 1.12x | 1.26x | 1.80x | 3.91x | 20255x |
| fix | 1.10x | 1.08x | 1.04x | 1.02x | 1.01x | 1.00x |
| angle between two axes on landing: PC | 95.0 deg | 95.9 | 100.7 | 110.2 | 117.9 | 120.0 |
| fix | 95.0 | 94.2 | 92.1 | 90.9 | 90.4 | 90.1 |

The fall itself (0.63-0.68 s) is per time step and the same in both. At 25 fps the fix's numbers are PC's to the last
digit.

**Cause.** `CFallingGlassPane::Update` turns the pane by adding `Spin x axis` to each of its matrix's three axes once a
frame. That's a fixed turn a frame, so it spins with the frame rate. It's also a first-order step that never
re-orthonormalises: each step lengthens the axes by about sqrt(1 + |Spin|^2) and skews them a little, so the more frames
a fall takes, the more the pane grows and shears. Uncapped, a pane 10 m up landed some 20,000 times its size.

**Fix.** `Spin` stays PC's turn a 25 fps frame; the turn used each frame is `Spin * GLASS_PANE_SPIN_PER_TIME_STEP
(0.5) * CTimer::GetTimeStep()` (glass.h), as #5137's rule for an amount a frame. At 25 fps nothing changes. The growth
is a by-product of the step: at higher rates the steps are smaller, so panes grow less than at 25 fps (never more),
and at 25 fps they grow as on PC.
