# 2026-12-07: raindrops on cars no longer take every sound slot at high frame rates (GTA_FIXES, snd1, #4956)

Part of #4427 and #4956. The user's report (2026-12-05, Linux port, uncapped): once CJ's footsteps couldn't be heard
while running on pavement, probably in the rain. The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch logger (not committed): headless
x86-64 port, null renderer, PC's DirectSound classes on OpenAL Soft's null output (so the 47 physical channels and the
sound manager's 300 virtual sounds work as in play), all fixes on, on a copy of the user's save. Frames of exactly
1000/R ms of game time, paced in real time so the audio device's channels keep the game clock's time; uncapped is the
real clock (about 1,000-2,500 fps here). CJ runs (stick full) or walks (stick at 50) for 10 s, counted from 4 s to
14 s. Each footstep is followed from `CPed::PlayFootSteps`' foot-down test through
`CAEPedAudioEntity::HandleFootstepEvent` to the sound manager, and counted heard if it ever got a physical channel.
A runtime switch put the fix on and off in one binary.

**Not the cause.** The foot-down test (`time >= foot && time - step < foot`, the anim's own step) caught all 26 crossings
of the run's anim at every rate, dry or wet (walking: 16). CJ is "not standing" on 2-3% of frames at high rates, but
only in mid-stride (anim phase 0.25-0.45 and 0.6-0.77), never at a foot-down (0.07 and 0.57). There is no wet-footstep
branch in PC's audio (rain only adds splash particles in `DoFootLanded`), no minimum interval on footsteps, and #5197
only touched the frontend's sounds. The rain loop is -12 dB; a running step comes in at about -23 dB at the listener,
dry or wet, at every rate.

**Cause.** `CAEVehicleAudioEntity::ProcessRainOnVehicle` counts frames: every vehicle in the rain starts a raindrop sound
(`SND_GENRL_RAIN_RAINCAR01-04`, about 0.45 s) every third frame, so 8 a second a car at 25 fps, 100 at 300, hundreds
uncapped. Most stay virtual, but they hold virtual sounds, and once all 300 are in use `CAESoundManager::RequestNewSound`
returns NULL for every other sound: footsteps, and everything else.

**Results**: footsteps heard / steps, (the most virtual sounds in use, of 300). Airstrip at Verdant Meadows (four
parked vehicles), Grove Street with traffic. The one step short at some rates is the last one, still playing when the
log ends.

| | 25 fps | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- |
| run, dry: PC | 26/27 (13) | 27/27 (12) | 26/27 (13) | 27/27 (16) | 27/27 (14) |
| run, rain: PC | 26/27 (34) | 27/27 (56) | 27/27 (130) | 27/27 (300) | 2/27 (300) |
| run, rain: fix | 26/27 (40) | 27/27 (33) | 27/27 (38) | 27/27 (40) | 27/27 (39) |
| walk, rain: PC | 16/17 (43) | 16/17 (65) | 17/17 (123) | 16/17 (275) | 1/17 (300) |
| walk, rain: fix | 16/17 (48) | 17/17 (36) | 16/17 (44) | 17/17 (33) | 17/17 (34) |
| run on grass, rain: PC | 26/27 (40) | 26/27 (46) | 26/27 (123) | 26/27 (223) | 0/27 (300) |
| run on grass, rain: fix | 26/27 (42) | 25/27 (45) | 26/27 (37) | 26/27 (40) | 26/27 (33) |
| Grove Street, rain: PC | 26/27 (79) | 27/27 (127) | 27/27 (246) | 13/27 (300) | 2/27 (300) |
| Grove Street, rain: fix | 26/27 (70) | 27/27 (74) | 27/27 (68) | 27/27 (69) | 26/27 (299) |

(Grass: the footstep surface was set to grass, 9, so the grass bank's path ran on the airstrip's run.)

**Fix.** Under `GTA_FIXES` the count goes up once every 40 ms of the game clock (`AE_RAIN_HIT_FRAME_MS`), PC's frame at
its 25 fps. At 25 fps nothing changes.

**Left.** The fixed run at Grove Street uncapped still climbs towards 300 (299 at the end): virtual sounds pitched
below 1 never end at frames of a millisecond or less, as `CAESound::UpdatePlayTime` drops the fraction each frame. That
is a separate cause and a separate PR (the play time's fraction).

**Gates.** See the PR.
