# 2026-12-05: (numD) the weather's numbers named, second pass (#4452)

weather.h already names the region frame mask, the rain heights and rates, the lightning's times, the wind variations
and the rain streaks (the earlier passes), and num6's #5104 put an int note under num1's float note. This pass names
two numbers that note listed.

## Done

- weather.h, invented (Android has the literals): `LIGHTNING_MAX_FRAMES` (a burst's length is counted to 20 frames at
  most, and the thunder's delay grows for each frame it falls short; used alike in the GTA_FIXES branch, where the
  frames are #4956's 40 ms steps, the same value and meaning, behaviour unchanged) and `NUM_TWISTERS` (TwisterPos).
- A comment on UpdateWeatherRegion's boxes, and num6's int note without the two items now named.

## Decided

- `LIGHTNING_MAX_FRAMES` is `20u`, as the `MIN(20u, ...)` had it; `20u - LightningDuration` is the same unsigned
  arithmetic as `20 - LightningDuration` with LightningDuration a UInt32.
- The region boxes, the sun glare's and wind's hours and the random chances stay literals (in the note or commented).
- `#define`s only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: weather.cpp 149 → 144 counted literals.
