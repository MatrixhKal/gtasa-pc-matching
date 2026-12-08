# 2026-12-05: the odd-job message slides in and out as fast at every frame rate (GTA_FIXES, fpsZ, #4956)

Part of #4427 and #4956, item X32 of fpsX's audit of the HUD code (the list is on #4956). The reference for these fixes
is 25 fps.

**The slide.** `CHud::DrawOddJobMessage`'s row `BIG_MESSAGE_6`, one of the odd-job messages, slides in
from 380 to the right by a sixth of the way left (at most 40) a frame, stays 1.5 s by the clock, then slides out by 30
a frame (a fifth of the way when that's more, which it never is). With no time step, so the slides are a number of
frames.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed), frames
of exactly 1000/R ms of game time; uncapped on the real clock. A `BIG_MESSAGE_6` added with `CMessages::AddBigMessage`,
the HUD drawn; each frame's `OddJob2On` and `OddJob2XOffset` logged. Time from the start of the slide in to the stay,
and from the start of the slide out to the rest:

| rate | PC: in / out | fix |
| --- | --- | --- |
| 25 fps | 1.240 / 0.520 s | 1.240 / 0.520 s |
| 30 fps | 1.033 / 0.433 s | 1.233 / 0.533 s |
| 60 fps | 0.517 / 0.216 s | 1.216 / 0.517 s |
| 140 fps | 0.222 / 0.093 s | 1.200 / 0.514 s |
| 300 fps | 0.103 / 0.043 s | 1.196 / 0.510 s |
| uncapped | 0.009 / 0.004 s | 1.192 / 0.510 s |

**The change.** Under `#if defined(GTA_FIXES)`, by #5137's rules: the share kept a frame (5/6 in, 4/5 out) is a factor
a time step of its square root (`CMaths::Pow(..., CTimer::GetTimeStep())`), and the 40 and 30 steps are 20 and 15 a time
step (a 25 fps frame being 2.0 of time step). At 25 fps the arithmetic is PC's up to the float's last bit.
