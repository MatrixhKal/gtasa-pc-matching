# 2026-12-07: a new mission timer beeps over its last 12 seconds, not the last script's count (GTA_FIXES, uninC, #4427)

An uninitialised read in PC's own code, found by uninC's fill differential of the Linux port over the game's reused
static arrays (#4427). The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** `COnscreenTimer::TimerEntry` is the one onscreen mission timer, handed out by `AddClock` and freed by
`ClearClock`. uninC filled what `ClearClock` leaves (`SecsToStartBeeping`) when a timer was cleared. In AMBULAN
(the paramedic side mission) 0x00 parted from 0xFF and 0xA5 in the audio hash 214 frames after its start: the script
clears the timer and displays it again, and the countdown's beep (`AUDIO_EVENT_FRONTEND_TIMER_COUNT`, sent while
the seconds left are under `SecsToStartBeeping`) went at every frame with 0xFF and 0xA5 and never with 0x00.

**Cause.** `SecsToStartBeeping` is set by `Init` (at a new game or load, to `ONSCREEN_TIMER_BEEP_SECS`, 12) and by a
script's `SET_TIMER_BEEP_COUNTDOWN_TIME`. Neither `AddClock` nor `ClearClock` sets it, and Android's don't either. In
main.scm two scripts set it: DSKOOL (the driving school's tests, 3 s) and FINALEB (32 s), each right after its
`DISPLAY_ONSCREEN_TIMER`. So after one of them, every later mission's countdown beeped over its last 3 or 32 seconds
rather than 12, until the game was loaded again.

**Fix.** Under `GTA_FIXES`, `AddClock` sets the new timer's count to `ONSCREEN_TIMER_BEEP_SECS`. Both scripts set
theirs after displaying the timer, so they still get 3 and 32.

**Checked.** See the PR.
