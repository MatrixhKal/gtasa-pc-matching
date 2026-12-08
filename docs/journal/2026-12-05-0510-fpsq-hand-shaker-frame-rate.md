# 2026-12-05: the idle and cinematic cameras' hand-held shake at every frame rate (GTA_FIXES, fpsQ, #4956)

Part of #4427 and #4956: the second cosmetic follow-up fpsM left unmeasured (`CHandShaker`). The reference for these
fixes is 25 fps.

**What shakes.** `CHandShaker::Process` (Camera.cpp) is the hand-held sway of the idle camera
(`CIdleCam::FinaliseIdleCamera`, gHandShaker[0], degree 1 once the shake has built up) and of the DW cinematic cameras
(`CCam::Finalise_DW_CineyCams`, the same shaker; the heli chase camera at degree 1, the others by the target's speed),
and of a script's `CAMERA_SET_SHAKE_SIMULATION_SIMPLE` (`CCamera::ProcessShake`, gHandShaker[1-5]). Its angle `ang`
moves by `vel` times the frame's share of 33 ms, which is right, but each frame it also:
- kicks `vel` back towards the middle by a random part of `motion`, with no time in it (a stronger pull the higher the
  frame rate);
- draws a twitch (a random velocity of up to `twitchVel`) when `GetRandomNumberInRange(1, twitchFreq * frame / 33 ms)`
  is 2: one in 23 a frame at 25 fps, about one in 8 at 60 fps, one in 3 at 140 fps, and never from about 250 fps, where the
  range is under 2.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed). Idle:
CJ left standing at LS airport's south runway with the game's own camera, from 100 s (the idle camera starts after 90 s
without input) for 30 s. Cinematic: CJ in an Infernus there, the game's cinematic camera forced (`ForceCinemaCam`, as
its script command does); it picks the heli chase camera, measured from 3 s for 15 s (cinematic cameras change after
about 20 s). The shaker's pitch (`ang.x` times the camera's degree) each frame: its RMS and largest size, sways (sign
changes / 2) a second, how far it travels a second, and twitches a second (a counter in the measuring tree). Frames of
exactly 1000/R ms of game time; uncapped on the real clock. The shake is random, so two runs at 25 fps (PC's code and
the fix's, the same arithmetic there) show the scatter.

| rate | idle PC: RMS / sways/s / travel / twitches/s | idle fix | cinematic PC | cinematic fix |
| --- | --- | --- | --- | --- |
| 25 fps | 0.54° / 0.60 / 0.95°/s / 1.3 | 0.61° / 0.42 / 1.1°/s / 0.9 | 0.31° / 1.06 / 1.5°/s / 1.9 | 0.53° / 0.83 / 1.9°/s / 2.2 |
| 30 fps | 0.65° / 0.42 / 1.1°/s / 1.6 | 0.61° / 0.38 / 1.1°/s / 1.4 | 0.51° / 1.00 / 2.1°/s / 3.7 | 0.46° / 1.03 / 1.7°/s / 1.7 |
| 60 fps | 0.63° / 0.67 / 1.9°/s / 6.9 | 0.56° / 0.42 / 1.1°/s / 0.9 | 0.68° / 1.03 / 3.5°/s / 13.6 | 0.56° / 0.77 / 2.0°/s / 2.2 |
| 140 fps | 0.79° / 0.83 / 3.1°/s / 46 | 0.57° / 0.45 / 0.9°/s / 0.8 | 0.73° / 1.73 / 5.8°/s / 96 | 0.51° / 0.87 / 1.8°/s / 2.2 |
| 300 fps | 0.002° / 25 / 0.1°/s / 0 | 0.57° / 0.53 / 1.0°/s / 1.1 | 0.002° / 50 / 0.2°/s / 0 | 0.55° / 1.07 / 2.0°/s / 2.3 |
| uncapped (~3,100-3,200 fps) | 0.001° / 136 / 0.3°/s / 0 | 0.59° / 0.38 / 1.0°/s / 1.0 | 0.001° / 188 / 0.7°/s / 0 | 0.63° / 0.77 / 2.4°/s / 1.5 |

(Both cameras' largest sway is the shaker's limit, 1.15°, from 25 to 140 fps.) Up to 140 fps PC's shake gets busier
with the frame rate: three times the travel and 46-96 twitches a second at 140 fps, a jitter where 25 fps has a slow
wander. From about 250 fps the twitches stop, the frame's kicks pull the sway in, and it dies: 0.002° at 300 fps, a
camera that no longer looks hand-held. (The cinematic camera runs the shaker twice a frame, its check and its
processing, so it twitches twice as often as the idle camera at every rate, fixed too.)

**The change.** Under `#if defined(GTA_FIXES)`, PC's code in `#else`: the kick and the twitch come only on a frame
that starts a new 40 ms of the game clock (`HAND_SHAKER_FRAME_MS`, PC's 25 fps frame; the form of #5151, #5191 and
#5192's camera shake), and the twitch's range is `twitchFreq` times 40 ms's share of 33 ms, 25 fps's one in 23. The
angle still moves by the velocity every frame. At 25 fps every frame starts one new 40 ms and is 40 ms long, so nothing
changes there.

**Gates.** build.py matches; try-func 0 failed; `--nonmatching --fixes` and `--nonmatching --link-only` built;
check-relocation as main; count windows intact; securom --check-tool byte for byte.
