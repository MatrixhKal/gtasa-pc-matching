# 2026-12-06: a BMX's scrape and bullet hits don't read their sound past the surface table (GTA_FIXES, fixH, #4427)

An out-of-bounds read in PC's own code that soakE left (#4427, comment 7457638898): ASan's global-buffer-overflow in
`SurfaceInfos_c::IsAudio*`, from `CAECollisionAudioEntity::PlayLoopingCollisionSound`. The matching builds don't define
`GTA_FIXES`, so their bytes are unchanged.

**The index.** soakE's reports were 110-117 and 158-165 bytes past `g_surfaceInfos` (2292 bytes: 0x90 of adhesion
limits, then 179 entries of 12 bytes). Those are surfaces 188 and 192, `AE_SURFACE_TYPE_BMX` and
`AE_SURFACE_TYPE_POOL_BALL`, the 8-byte bit-field load at +2 of the entry. These aren't a stale `CColPoint`. They are
the audio engine's own surfaces (Audio/AudioCollisionTypes.h, 188-194: BMX, molotov, satchel charge, grenade, pool
ball, basketball, punchbag), which `ReportCollision` puts in place of the colliding entity's surface, and
`ReportBulletHit` in place of a BMX's. `PlayLoopingCollisionSound` then asks `IsAudioGrass`, `IsAudioWater` and
`IsAudioMetal` of them, and `PlayBulletHitCollisionSound` asks `IsAudioWater`, `IsAudioWood`, `IsAudioMetal`, then
`IsAudioConcrete`, `IsAudioGravel` and `IsAudioTile`. Its `HitSurface >= AE_SURFACE_TYPE_LAST` test lets 179-194
through. `gCollisionLookup`, which they also index, has 195 rows and is fine.

**What PC reads.** `IsAudioGrass` (0x55ea50) is `mov eax, [ecx + eax*12 + 0x98]; shr eax, 11; and eax, 1`, with no
bound. Water is bit 15, metal bit 16 (a byte read at +0x9a), wood 14, concrete 10, gravel 13 and tile 18.
`g_surfaceInfos` is at 0xb79538, so surface 188's word is 0xb79ea0, `CTimeCycle::m_fShadowDisplacementX[4]`, and
192's is 0xb79ed0, `m_fShadowSideY[0]`. These are the ped shadow values `CTimeCycle` stores each frame, one of 16
slots, from the sun's direction. So PC took the sound from three low mantissa bits of a float that follows the time of
day. Android's table has 209 entries, and the ones past the data's 179 are zero there, so none of the bits is set: a
scrape takes the other surface's loop or gravel's, and a bullet hit is dirt's.

**Measured** (the x86-64 headless port, clang-23 -O3 and ASan+UBSan, `setarch -R`, fpsF's save; a scratch director
makes a driverless BMX every 3 s in front of the player on four Los Santos streets, tips it over and sends it sliding at
15 m/s, and reports a bullet hit on it as `CWeapon::DoBulletImpact` does). A probe took PC's choice from the same
floats' bits in the port, at each call. Release, 10 minutes (3.9 hours of game time):

| | calls | grass skid | gravel skid | metal scrape | water loop |
|---|---:|---:|---:|---:|---:|
| BMX scrape, PC | 37,089 | 18,790 (51%) | 4,493 (12%) | 4,849 (13%) | 8,957 (24%) |
| BMX scrape, fixed | 37,089 | 0 | 33,946 | 3,143 (against a car) | 0 |

| | hits | water | wood | metal | wall | dirt |
|---|---:|---:|---:|---:|---:|---:|
| bullet on a BMX, PC | 4,689 | 2,332 | 1,229 | 517 | 484 | 127 |
| bullet on a BMX, fixed | 4,689 | 0 | 0 | 0 | 0 | 4,689 |

The other surfaces under the BMX were the road's (default, tarmac, pavement), wood, peds, cars and another BMX. ASan,
the same director for 10 minutes (1.4 hours of game time) each way: 14 global-buffer-overflow sites without the fix (2 from `PlayLoopingCollisionSound`, 12
from `PlayBulletHitCollisionSound`), none with it. Gang members' own shots at the BMX reached `PlayBulletHitCollisionSound` without the director's hits too.

**Fix.** Under `GTA_FIXES`, the two functions treat a surface past `NUM_SURFACE_TYPES` as none of the table's kinds,
as Android's zero entries do.
