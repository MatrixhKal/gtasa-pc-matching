# 2026-12-07: the lowrider minigame's first arrows come from the track before's buffer slot (GTA_FIXES, low1, #4956)

Part of #4427 and #4956. The user's report (2026-12-05, high frame rates), "Cesar Vialpando"'s lowrider song
minigame: "there's arrows that don't make sense at the beginning", and "the precision of the hydraulics seems a bit
too unforgiving". The user asked not to change the precision without asking first.

**How it works.** SWEET6 preloads beat track 0 (`PRELOAD_BEAT_TRACK`, `AUDIO_TRACK_BEATS_LOWRIDER_EASY`: 75 beats,
types 9-16, the first at 4,375 ms, at least 500 ms apart), plays it and starts two main.scm scripts: `BDISPLY`
(main.scm 118250, beatdisplay.sc) draws the beats 4.5 s ahead and 0.8 s back from `GET_BEAT_PROXIMITY` ±1..10;
`LOWGAME` (106478, lowrider_game.sc) reads the right stick every frame and, on the first frame it's pushed for a new
beat, judges `GET_BEAT_PROXIMITY 0`'s time to the nearest beat: under 35 ms Perfect, 50 Good, 100 Alright, else too
early or late. `CAEAudioHardware::GetBeatInfo` takes those times from the stream's play time less 50 ms (PC's
`MAX(0, PlayTimeMs - 50)`), and `CAEStreamingChannel::GetPlayTime` gives the DirectSound cursor's track time, read
once a second and moved on by the audio clock in between. While beat info is present PC holds the frame rate to
`RsGlobal.maxFPS` (30) with the limiter off, and the port's #4932 limit keeps that, so the song itself plays at 30 fps
(25 with a 25 limit) whatever the user's limit.

**Measured.** A measuring tree of main (scene hook plus a scratch test block, not committed): headless x86-64 port,
null renderer, PC's DirectSound classes on OpenAL Soft's null output, the user's save. The test puts CJ in a Tornado at
the meet in Unity Station's car park (the radio playing 6 s, as on the drive there), preloads and plays track 0, and
starts BDISPLY and LOWGAME as SWEET6 does. The right stick is pushed for 70 ms in each beat's direction at the beat's
time plus an offset, read at the pads' update (as a key press is seen), against the audio cursor's track time. Every
judgement is read from LOWGAME's locals (`last_scored_beat` 25@, `stored_beat` 28@, `beat_time` 20@). Rates are the
frame limit (25, 60, 140, 300, uncapped); "no cap" runs take PC's 30 fps hold off, as a measuring switch.

**The arrows (game code).** `UpdatePlayTime` works out the track time from the slot the cursor was in at the last
refill (`m_lastWrittenSlot`), and `PrepareStream` keeps the track before's. In the first run it was 1 (the radio's):
the beat track's play time was **3,086-3,102 ms ahead** (a slot, 393,216 bytes, at the track's 32 kHz) for the first
**4.0 s**, until the cursor had reached slot 1 and the next once-a-second read. So beat 0's arrow crossed the ring at
1.3 s with nothing to match, LOWGAME judged it "Too late!" at 1.55 s, at 4.0 s every arrow jumped 3.1 s back, and the
press on the real beat 0 (4,375 ms) wasn't judged. It happens whenever the track before stopped in its second slot:
about half the time, at every frame rate. With 0 (forced or natural) the play time was 6-21 ms from the cursor from
the first frame and beat 0 was Perfect. The fix (`PrepareStream` sets it to 0, the slot it filled from) gives the same
with 1 forced. Perfect presses through the whole song at uncapped: 70 Perfect, 5 Good with the fix; 57 and 17 plus
beat 0 missed with the stale slot.

**The precision (not changed: the user's decision).** Judgements per press offset from the beat (5-6 presses each):

| rate in the song | always Perfect | Perfect at times | scored (P/G/A) | on the beat: Perfect / all |
| --- | --- | --- | --- | --- |
| 25 fps (limit 25) | -10..+40 ms | -20..+70 | -50..+120 | 67/75 |
| 30 fps (limits 60, 140, 300, uncapped) | +0..+40 | -40..+60 | -70..+100 | 55-75/75 |
| no cap, 60 fps | +0..+40 | -10..+70 | -50..+120 | 51/75 |
| no cap, 140 fps | +10..+50 | -10..+80 | -50..+120 | 64/75 |
| no cap, 300 fps | +0..+60 | +0..+70 | -50..+120 | 0/75 (all Good) |
| no cap, uncapped (~860 fps) | +20..+50 | -10..+80 | -50..+120 | 75/75 |

- The Perfect window is about 70 ms of press time at every rate, the script's ±35 ms. It's centred some 20-40 ms after
  the audio cursor's beat: PC's 50 ms subtraction, less the frame's delay before the press is seen (0-40 ms at 25-30
  fps).
- In the user's game the song is held at 30 fps, so the window is the 30 fps row whatever the limit: the precision
  isn't frame-rate dependent in play.
- Without the hold, a press exactly on the beat is judged 31-38 ms early: right on the 35 ms Perfect edge, so one run
  scores every beat Perfect and the next every beat Good. The score multiplies on runs of Perfects, so the same perfect
  presses scored 1,500 to 33,900. At 30 fps the frame's delay keeps most of them inside (scores 8,010-33,900 for the
  same input, as the frame phase falls).
- Not measurable headless: the real audio device's latency behind the cursor (PipeWire/PulseAudio) and the display's
  frame of delay on the arrows (a press when the arrow meets the ring comes a frame or more late at 30 fps).

**Script side (#5055, nothing for play).** `BDISPLY`'s hit flash fades by `iFXDesiredAlpha / time_elapsed` a frame
(main.scm 120363, `DIV_INT_LVAR_BY_INT_LVAR 1@ 17@`): faster above 30 fps, and a division by zero on a 0 ms frame, but
the 30 fps hold keeps both out of play. `LOWGAME`'s "missed" test is an OR (108243, `beat_time > -200 OR < 200`), true
for any time. Neither is frame-rate dependent in play.

**Decided.** The arrows are fixed in `CAEStreamingChannel::PrepareStream` under `GTA_FIXES`. The precision is
reported to the user with these numbers and not changed. Another start case was read but not measured: a track started
within a second of the track before's last cursor read is moved on from the status code by the audio clock until the
next read.
