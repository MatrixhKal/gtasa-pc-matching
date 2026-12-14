# 2026-12-10: the extinguisher's times against the 1.0 exe, and the player's shots at high frame rates (ext2, #5603)

**Done.** The user found the extinguisher "way too slow" on the Linux port at a high frame rate after #5604 and asked
for its times against the 1.0 exe with the frame limiter on. A test main.scm (the v1.0 sources, `intro.sc` replaced by a
test mission, compiled with `tools/build-scm.py --rev` on a scratch branch of `scm/sources`, never pushed) puts CJ at
Grove Street with an extinguisher and, while the fire key (Left Ctrl, through XTEST) is held, starts script fires of
strength 3, 2 and 1 (`START_SCRIPT_FIRE x y z 0 <strength>`, as Burning Desire's) on the spray's line at 2.5, 3.5
and 4.5 m, one at a time. It shows on screen, per fire, the game time from `START_SCRIPT_FIRE` to
`IS_SCRIPT_FIRE_EXTINGUISHED`, the frames and the rounds used. The same data on both: the US 1.0 `gta_sa.exe` under
wine (a scratch prefix, private Xvfb, bwrap without input devices, llvmpipe), and the x86-64 port (Vulkan on RADV,
RX 5700 XT, `MESA_VK_WSI_DEBUG=sw` on a private Xvfb, the same sandbox, a scratch user folder). PC's limiter is "30 fps"
but makes 25 (frames of 33 and 47 ms, linux-port.md's frame limiter notes); measured 40.0 ms a frame on the 1.0 exe.

Game time to put the fire out, in ms (strength 3 / 2 / 1):

| build | 2.5 m | 3.5 m | 4.5 m |
| --- | --- | --- | --- |
| 1.0 exe, frame limiter (25 fps) | 1645¹ / 943 / 426 | 1305 / 1717² / 400 | 1357 / 960 / 480 |
| main 30 fps | 1467 / 967 / 434 | 1433 / 933 / 367 | 1534 / 1000 / 500 |
| main 140 fps | 3457 / 2703 / 1278 | 2821 / 2353 / 864 | 2700 / 2015 / 1399 |
| main uncapped (~265 fps) | 11500 / 5986 / 1761 | 9327 / 6154 / 3346 | over 9041 (still burning) |
| fix 25 fps | 1440 / 920 / 360 | 1520 / 1000 / 480 | 1560 / 1000 / 480 |
| fix 30 fps | 1467 / 933 / 366 | 1466 / 934 / 433 | 1533 / 1000 / 500 |
| fix 140 fps | 1436 / 893 / 357 | 1436 / 921 / 378 | 1486 / 986 / 714 |
| fix uncapped (~280 fps) | 1426 / 905 / 315 | 1443 / 945 / 362 | 1505 / 980 / 699 |

¹ the run's first fire, over slow frames (28 in 1645 ms). ² a reload (500-round clip) during the fire.

**Learned.**
- At 25-30 fps main matches 1.0: about 1.3-1.6 s for strength 3, 0.9-1.0 s for 2, 0.4-0.5 s for 1. 1.0 is up to 15%
  faster on some fires: its 33/47 ms frames put the hits on the long frames at some distances, and a hit's water is
  its frame's time step (`ExtinguishPointWithWater`). With the fire at the root's height 3 m ahead, 1.0 took 1280-1654
  / 836-880 / 400 ms against main's 1560 / 1040 / 520 at 25 fps; on the spray's line the two are within a frame or two.
  PC's own variance, not a difference to fix.
- Above 30 fps main was 2-8 times slower, and that's what the user saw. #5000 made the area weapons' shot only on a
  frame that starts a new 40 ms (`CTimer::IsNewStep`), but the player's `CTaskSimpleUseGun` doesn't fire them on
  every frame: it fires on its anim's loop (11-12 of 30, 33 ms), so at 25-30 fps every frame and at 300 fps about 63
  frames a second (a trace: 63 firing frames, 25 new-40-ms frames, 4 both, a second). The rounds on screen: 25 a
  second at 25-30 fps, 10-13 at 140, 4-5 uncapped. ext1's test (#5604) called `CWeapon::Fire` itself every frame, which
  hid it: its 2 s uncapped was right for a `Fire` a frame, not for a player.
- At the spray's edge (my first placement, the fire at the root's height 3.5 m ahead) high frame rates still took up
  to 1.6 times as long: the shots pass the fire at its radius and fewer of them reach it. On the spray's line, as a
  player aims, every rate is the same, but a strength-1 fire at 4.5 m (near the spray's 5 m reach) took 0.7 s
  against 0.48.
- Burning Desire's fires: four big ones of strength 3 (`fireInHouseBig`, the doorways Denise has to pass) and 21 small
  ones of strength 1-2 (`GENERATE_RANDOM_INT_IN_RANGE 1 3`, a few 1-3) with one generation of spreading. On 1.0 each big
  one is about 1.5 s of spray on target, each small one 0.4-1 s, so the house is about 20 s of spraying (less where
  fires sit within the spray's 0.5 m together); main took 2-3 times that at 140 fps and 5-8 times uncapped.

**Decided.** `CWeapon::IsAreaEffectShotDue`: a shot (and its round) is due when the clock is in another 40 ms than the
last shot's, which `Fire` keeps in `m_nTimer` for these three weapons (it set it to every call's time, which nothing
reads for them). The first firing frame in each new 40 ms makes the shot: 25 a second at every rate, and at 25-30 fps
the same shots as before (a shot every frame there). The spray can and the flamethrower go through the same
`FireAreaEffect` and get the same rule (not measured here). The extinguisher's water per shot (#5604) stays.
