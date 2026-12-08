# 2026-12-05: the cinematic "cam man" keeps a briefly blocked view as long at every frame rate (GTA_FIXES, fpsU, #4956)

Part of #4427 and #4956: the leftover fpsQ noted on #5209. The reference for these fixes is 25 fps.

**What it does.** `CCam::Process_DW_CamManCam` (Camera.cpp) is the cinematic camera's "cam man", a camera on a lamp
post up to 50 m ahead that the car drives past. A shot ends when the car leaves the distance limits, after 10 s, or
once the view from the post to the car has been blocked on 100 more calls than it has been clear (`timeout--` while
blocked, `timeout++` up to 100 while clear). With the cinematic camera on, it's called twice a frame: in the camera's
own pass (`CCam::Process`, `MODE_DW_CAM_MAN`) and in the cinematic camera's test of its mode
(`CCamera::IsItTimeForNewcam`, `MOVIECAM21`). So a shot was cut after 2 s of blocked view at 25 fps, 1.67 s at 30,
0.83 s at 60, 0.36 s at 140, 0.17 s at 300 and a few milliseconds uncapped.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed). Two
89 s drives through Los Santos at about 20 m/s, recorded once at 25 fps with the car's autopilot (an Infernus from
Ganton to Mulholland, and one from Pershing Square through Downtown). Each was replayed at every rate with the car's
matrix and speed set every frame. The cinematic camera was forced on, with every entry of its car sequence the cam man
(its last resort kept), and a counter in the measuring tree logged how each shot ended. Frames were exactly 1000/R ms
of game time; uncapped used the real clock.

| rate | drive 1, PC: shots cut by the blocked view / shots (their mean length) | drive 1, fix | drive 2, PC | drive 2, fix |
| --- | --- | --- | --- | --- |
| 25 fps | 2 / 13 (5.2 s) | 2 / 13 (5.2 s) | 3 / 10 (5.7 s) | 3 / 10 (5.7 s) |
| 30 fps | 2 / 13 (4.9 s) | 2 / 13 (5.2 s) | 3 / 12 (5.8 s) | 3 / 10 (5.7 s) |
| 60 fps | 3 / 13 (4.0 s) | 2 / 12 (6.0 s) | 3 / 12 (5.0 s) | 3 / 10 (5.7 s) |
| 140 fps | 5 / 14 (4.1 s) | 2 / 12 (6.0 s) | 3 / 12 (4.7 s) | 3 / 10 (5.7 s) |
| 300 fps | 6 / 14 (3.5 s) | 2 / 12 (6.0 s) | 3 / 12 (4.6 s) | 3 / 10 (5.7 s) |
| uncapped | 6 / 14 (3.5 s) | 2 / 12 (6.0 s) | 8 / 12 (3.5 s) | 3 / 10 (5.7 s) |

On PC, shots were cut whenever a pole, a tree or a building's corner came between the post and the car. For example,
drive 2's first shot lasted 5.5 s at 25 fps and was cut after 1.8 s uncapped. With the normal sequence (11 car
cameras, the cam man one of them), the camera changed 20-29 times in 89 s at every rate in both builds. That sequence
diverges from run to run, so it doesn't show this one camera's change on its own.

**The change.** Under `#if defined(GTA_FIXES)`, PC's code in `#else`: `timeout` is a float. Each call takes
`CAM_MAN_BLOCKED_COUNT_PER_TIME_STEP` (0.5, PC's 1 a call at 25 fps) times the time step off it while the view is
blocked and gives up below 0, and adds the same while the view is clear, up to 100. That's #5137's rule: an amount a
frame is half of it a time step. At 25 fps every step is exactly 1, so nothing changes there. With the fix the shots
are the same at every rate from 60 fps, and at 25 fps the same as PC's, each within a frame.

**Gates.** build.py matches; try-func 0 failed; `--nonmatching --fixes` and `--nonmatching --link-only` built;
check-relocation as main; count windows intact; securom --check-tool byte for byte.
