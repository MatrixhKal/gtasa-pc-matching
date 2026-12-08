# 2026-12-05: moving cars' headlight pools and shadows keep up with them at every frame rate (GTA_FIXES, fpsAG, #4956)

Part of #4956, from fpsAD's third static audit (D25 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time ("uncapped" is the real clock, about 1,800-1,900 fps here). A runtime switch put the fix on and off in one binary.
At 23:00 in Grove Street the scene's Infernus (not the player's) has its engine and lights forced on and is driven at
15 m/s, set each frame, and put back at its start every 1.5 s. A counter in `CShadows::StoreCarLightShadow` counts the
headlight pools drawn fresh and those drawn from the static cache, and for a cached one how far its cached place is
from where the light is this frame. Over 5 s:

| headlight pools of a car at 15 m/s | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| PC: drawn from the cache | 0% | 0% | 100% | 100% | 100% | 100% |
| PC: the cached pool behind the light, mean / most (m) | - | - | 0.11 / 0.25 | 0.15 / 0.32 | 0.19 / 0.40 | 0.19 / 0.40 |
| fix: drawn from the cache | 0% | 0% | 0% | 0% | 0% | 0% |

At 5 m/s, below 25 fps' 10 m/s, the pools are cached at 25 and at 300 fps, with and without the fix (0.18 and 0.19 m
behind on average), as PC has always done for slow and parked cars.

**Cause.** `StoreCarLightShadow` stores a light's pool as a static shadow when the car moves less than 0.4 m in the
frame (`speed x time step > 0.4`), and `StoreStaticShadow` keeps a static shadow where it is until the car has gone 0.4 m
from it (its margin), which saves cutting the pool out of the ground again each frame for a parked car. At 25 fps that
is cars below 10 m/s; at 140 fps below 56 m/s and at 300 below 120 m/s, so at high rates every moving car's pools are
cached: they stay put, trail the car by up to 0.4 m, and jump after it in steps. `StoreShadowForVehicle` does the same
for the car's own shadow with 0.1 m (cached below 2.5 m/s at 25 fps, 30 m/s at 300); that one wasn't measured
separately. Cached shadows also take slots of the 48 static ones.

**The change.** Under `GTA_FIXES` (Shadows.cpp) both tests are on a frame of PC's 25 fps, `speed x
SHADOW_MOVING_FRAME_TIME_STEP` (2.0, defined in Shadows.h; #5137's rule for a threshold worth a frame), so a car is
cached below the same speed at every rate. At 25 fps the time step is 2.0, so nothing changes.
