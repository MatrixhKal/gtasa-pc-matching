# 2026-12-05: a wound bleeds as long, and drops as many blood pools, at every frame rate (GTA_FIXES, fpsAE, #4956)

Part of #4956, from fpsAD's third static audit (D7 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time ("uncapped" is the real clock, about 2,000 fps here). A runtime switch put the fix on and off in one binary. The
test sets CJ's `BleedingFrames` to `DAMAGE_BLEEDING_FRAMES` (200), as `CEventDamage`'s handling does for a wound
(Events.cpp), with the camera 16 m away, and logs how long he bleeds, the blood pools added (permanent shadows with
`gpBloodPoolTex`) and the most alive at once, of `CShadows`' 48 permanent shadows.

| a wound | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| bleeds for: PC | 8.0 s | 6.7 | 3.3 | 1.43 | 0.67 | 0.09 |
| fix | 8.0 | 8.0 | 8.0 | 8.0 | 7.97 | 7.97 |
| pools a second: PC | 6.25 | 7.5 | 15 | 35 | 75 | 580 |
| fix | 6.25 | 6.25 | 6.25 | 6.25 | 6.27 | 6.27 |
| most pools at once (of 48 slots): PC | 29 | 29 | 46 | 48, full | 48, full | 48, full |
| fix | 28 | 27 | 30 | 29 | 27 | 27 |

Both builds add 50 pools a wound. Pools last 2-6 s, so from about 60 fps on PC's came faster than they went and the 48
slots filled; `AddPermanentShadow` then puts each new one in place of the oldest small permanent shadow (the wound's own
earlier pools, bloody footprints, other peds' blood).

**Cause.** `CPed::ProcessControl` counts `BleedingFrames` (a byte) down once a frame and drops a pool when
`EVERY_N_FRAMES(4)`. A ped scripted to bleed (SET_CHAR_BLEEDING, `bPedIsBleeding`) drops pools the same way, without
the countdown.

**Fix.** Under `GTA_FIXES` the countdown steps once every 40 ms of the game clock (`PED_BLEED_FRAME_MS`) and a pool
comes once every 160 ms (`PED_BLEED_POOL_MS`, Ped.h), PC's 25 fps frame and four of them. At 25 fps nothing changes.
