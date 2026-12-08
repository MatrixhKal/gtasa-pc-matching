# 2026-12-06: the Doppler clock keeps its precision on the Windows build (GTA_FIXES, winA, #4427)

After clkA's #5419 found #5210's corona fade step written in `double` and lumpy on the Windows fixes build, every
`GTA_FIXES` block (911 branches in 203 files) and the `GTA_PORT` blocks a Win32 x87 build compiles (177) were swept for
maths that needs more than a float's 24 bits. One more site breaks: #4923's Doppler clock in `CAESound::SetPosition`.

**Done.**
- **Why doubles are floats there.** The Windows `--nonmatching --fixes` exe is cl 13's x87 code. RenderWare sets the x87
  precision control to 24 bits (`_rwProcessorForceSinglePrecision` at a camera's BeginUpdate), and D3D9's CreateDevice
  does too without `D3DCREATE_FPU_PRESERVE`, so in play every `double` add, multiply and divide rounds to a float's
  mantissa. Loads, integer loads, stores to a double and comparisons stay exact. The VS2005 and VS2010 Win32 Normal
  builds are x87 as well. The ports (SSE) and VS2025's x86 (SSE2) are not affected.
- **Measured in the real exe under wine** (wined3d's D3D9 on llvmpipe, a private Xvfb): the control word in play is
  0x007F (precision 24 bits), and `16777216.0 + 1.0` in double gives 16777216.0. A scratch probe set the session's
  Doppler clock and logged a sound's `TimeNow` every frame, uncapped and at the 30 fps limiter:

| session clock | frame rate | PC's form (#4923): frames with TimeNow still | the fix |
| --- | --- | --- | --- |
| 0 | 60-800 fps | 6 of 4261 (the load's) | 5 of 3781 |
| 9.3 h (2^25 ms) | 600-800 fps | 98%: 80 ms in 1.66 s of frames | 0%: 1193 ms in 1.22 s |
| 74.6 h (2^28 ms) | about 70 fps | 34%, and the clock ran 1.25 times fast | 0%, 41221 ms in 41313 |
| 74.6 h (2^28 ms) | 600-800 fps | 100%: never moved | 0% |
| 74.6 h (2^28 ms) | 30 (limiter) | 0%, but 32 ms a frame: 40320 ms for 42000 | 42000 ms |

- A script with every operation rounded to 24 bits (`winA/sweep/doppler_sim.py`, `doppler_pitch.py`) gives where it
  starts: the sum moves in steps of 2 ms past 2^24 ms of play in one session (4.7 hours), 4 past 9.3, 8 past 18.6. A
  frame shorter than half a step adds nothing, so `TimeNow` stands still and `GetDopplerRelativeFrequency` gives 1.0:
  no Doppler shift at all from about 9 hours at 1000 fps, 18.6 at 300 and 37 at 144. Before that the worst pitch error
  of a sound closing at 30 m/s grows from 0.04 semitones (the ports, at any length) to 0.34-0.47 at 4.7 hours (300-1000
  fps) and 0.8 at 75 hours (60 fps). Once still it's 1.6 semitones, the whole shift.

**Cause.** #4923 adds the frames' time steps up in a `static double` from the start of the session and rounds it to
whole milliseconds. On the ports that's exact for years; on the x87 at 24 bits it's a float.

**Fix (GTA_FIXES).** The sum is an integer: a `UInt64` of 2^-32 ms, each frame adding `(Int64)(timeStep * 2^32) * 20`.
A float time step times 2^32 is a whole number for any step from 2^-9 up (the least is 0.01), so the conversion is
exact, and the same on every build. `TimeNow` is the sum rounded to whole milliseconds, as before; in a check of 10
hours at 25-144 fps and 4 at 300 and 1000 (`winA/kit/doppler_int_check.py`) it equals #4923's double on the ports on
every frame. It wraps at 2^32 ms with `TimeNow` itself.

**Left, measured harmless** (the site table is on #4427): Timer.cpp's fraction carries (#4937, #4943) and
script.cpp's TIMERA/TIMERB carry are doubles too, but each sum is under one frame's milliseconds plus a fraction: after
an hour at 25-1000 fps the x87's clocks equal the ports' (one 1 ms case at a steady 144 fps, not carried on). #5419's
corona fade step on the clock's low 24 bits is still rounded on the x87, by at most one step of the product (fade-ins
within 2% of exact). The aircraft sound's `0.015 * ts` doubles round once more, as PC's own double constants did.
cl 13's `powf` is the CRT's double `pow` at 24 bits: a few float ulps.

**Runtime notes** (the Windows fixes exe with the scene hook, fpsF's "Los Sepulcros" save, whose clock is itself
27.6 hours): walking, sprinting, a cheat's jetpack, NIGHTPROWLER's midnight, CESAR1 started by the hook and driven,
a save made by the exe and loaded back (2475, -1668, $4464) all ran without a crash or an assert. The limiter holds 30.0
fps (time step 1.6667); uncapped it runs 70-800 fps on llvmpipe.

Kit (zsrv's scratch): `winA/kit` (`run.py`, `run.sh`, the action files, `doppler_int_check.py`),
`winA/measuring-tree.diff`, `measuring-old.diff`, `measuring-fix.diff`, and the sweep in `winA/sweep`.
