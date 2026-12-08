# 2026-12-05: two frame-rate fixes' fade steps stop at 0 when the game clock goes back (GTA_FIXES, sanB, #4427)

Found by sanB's sanitizer run of the port (x86-64 and i386 alike; #4421's comment has the run). The matching builds
don't define `GTA_FIXES`, so their bytes are unchanged.

**Done.** Two #4956 fixes count their steps from the game clock: `CEntity::PreRender`'s model fade-in (#5321) takes
one `MI_ALPHA_FADE_IN_STEP` per 40 ms the frame starts, and `CRegisteredCorona::Update`'s fade (#5210) takes the
frame's change in `FadeSpeed` times the clock's time steps. Both assume the clock only moves forward. A replay's start
sets it back to the recording's first frame, and the count went negative there. The model's alpha went below 0 (-737)
and a corona's `FadedIntensity` past 255 (1877, 2132), and the conversions of those to their bytes are undefined. UBSan
reported them in every run with a replay and in none without one. In practice they wrapped on x86, so the model or
corona came out with an arbitrary alpha or brightness for a frame. Each count is now at least 0, so a frame whose clock
went back fades nothing, as a frame with no 40 ms boundary does. Every other frame is as before.

**Checked.** See the PR: the replay scenario re-run on the x86-64 and i386 sanitizer builds.
