# 2026-12-07: the beat minigames re-centred and widened, at the user's request (GTA_FIXES and sa_scm_sources, low1, #4956)

Part of #4956 (row 26) and #5055. The precision of "Cesar Vialpando"'s lowrider minigame was measured earlier
(2026-12-07-0002-low1-lowrider-minigame-arrows) and left for the user. Their ruling: **"re-centre and widen slightly"**.
This is a deliberate change to how the game feels, not a bug fix.

**Done.**
- **Re-centre (game, `GTA_FIXES`, this PR).** `CAEAudioHardware::GetBeatInfo` took a fixed 50 ms off the play time
  for every beat time it gives the scripts. A press is seen at the pad update after it, half a frame late on average
  (17-20 ms at the 30 and 25 fps the beat minigames are held to). So an on-beat press was judged 8-46 ms early (the
  logged `beat_time`), against the Perfect window's 35 ms. It now takes off half the last frame
  (`ms_fTimeStepNonClipped`). The arrows come from the same times, so they reach the ring half a frame after the beat,
  where they used to reach it 50 ms after. The dance minigames read the same times and get the same change.
- **Widen (scripts, sa_scm_sources#6).**
  - Lowrider (`lowrider_game.sc`): Perfect ±35 → ±45 ms, Good ±50 → ±65, Alright ±100 → ±125.
  - Dance (`initial2.sc`'s bounds, `Dance.sc`): Perfect ±35 → ±45, Good ±60 → ±77, Alright ±110 → ±127.
  - Every value stays a one-byte number, so `main.scm` (6 bytes) and `script.img` (7 bytes) change in place. Their
    sizes and the main part's size are the same, so saves are unaffected.
  - Why 10 ms: the audio device's and display's latency the headless runs can't see. The whole Perfect window stays
    under three 30 fps frames.

**Measured** with the earlier kit: headless x86-64 port, OpenAL null output, LOWGAME and BDISPLY started as SWEET6
does, 70 ms stick pushes at each beat plus an offset against the audio cursor. "After" is this PR plus
sa_scm_sources#6's main.scm, from a data folder of links with the two compiled files in it.

| | 25 fps before | 25 fps after | 30 fps before | 30 fps after |
| --- | --- | --- | --- | --- |
| always Perfect | -10..+40 ms | -40..0 | 0..+40 | -40..+20 |
| Perfect at times | -20..+70 | -80..+60 | -40..+60 | -60..+40 |
| scored at all | -50..+120 | -110..+80 | -70..+100 | -110..+90 |
| on-beat `beat_time` | +8..+46 | -42..+18 | -10..+46 | -39..+12 |
| on-beat presses Perfect | 201/225 | 225/225 | 55-75 of 75 a run | 225/225 |
| score, identical on-beat input | 26,100 (3 runs) | 33,900 (3) | 8,010-33,900 (4) | 33,900 (3) |
| score, the offset sweep (2 runs) | 3,140 / 6,380 | 3,630 / 9,310 | 1,830 / 4,880 | 6,030 / 8,320 |

- The re-centring alone, with the old ±35, left only -20..-10 ms always Perfect at 30 fps (an on-beat press Perfect 4
  of 5 times). Both halves are needed.
- After the change an on-beat press lands about 13 ms late on average against the audio cursor. About 8 ms of that is
  the null device's mixing step (its cursor runs ahead of what plays), and about 5 ms is the time from the pad update
  to the script. A real device's output latency adds to it in the same direction, which is where the wider Perfect
  window helps.

**Not done.** The dance minigame wasn't played: it needs a club's dance set up. Its change is the same constant
change on the same beat times.
