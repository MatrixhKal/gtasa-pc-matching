# 2026-12-06: sprint stamina drains the same at every frame rate (measured, no fix; fps10, #4956)

The user's report (2026-12-05, high frame rates): "take a look at running stamina, i have the sensation that i can run
infinitely". Item 46 of #4956's list. The reference rate for these checks is PC's 25 fps (time step 2.0).

**How it works.** CJ's breath for sprinting is `CPlayerData::m_fSprintEnergy`:
- **Its maximum** is `CStats::GetFatAndMuscleModifier(STAT_MODIFIER_SPRINT_ENERGY)`: 150 + stamina / 1000 x 3000. That's
  150 at a stamina of 0 and 3150 at 1000. Saves, cutscenes and pick-ups refill it (`ResetSprintEnergy`).
- **The drain.** `CPlayerPed::ControlButtonSprint` calls `HandleSprintEnergy(true, rate)` every frame it gives sprint.
  It takes `time step x rate` off: rate 1.0 with the button held (counter at or under the threshold of 5), and on foot
  the bashing rate 0.5 when taps hold the counter over 5. When the energy hits -150, the counter is zeroed and CJ drops
  to a run. He can't sprint again until the energy is back above 0.
- **The refill.** `CPlayerPed::ProcessControl` adds `time step x rate x 0.5`: rate 1.0 when CJ stands or walks, 0.3 when
  he runs, nothing while he sprints. The BMX and swimming use the same function at their own rates.
- **There is no infinite sprint from the stat.** Only `SET_PLAYER_NEVER_GETS_TIRED` (`DoesNotGetTired`) or adrenaline
  skip the drain. The stamina stat only raises the maximum.
- **The stat's growth.** `CStats::UpdateStatsWhenSprinting` counts `GetTimeElapsedInMilliseconds`, which carries its
  fraction under `GTA_FIXES` (#4943), so the growth goes by game time too.

So the drain and the refill are both per time step, with no per-frame term, no truncation, and no one-frame floor.

**How it was measured.** A measuring tree of main with the scene hook and a scratch block (neither committed):
- headless i386 port with the null renderer and null audio, `GTASA_FIXES` on, bwrap;
- every frame exactly 1000/R ms of game time; uncapped runs on the real clock at 3,700-4,600 fps;
- CJ on the LS airport runway (1400, -2593.5), running east with the stick held, no traffic;
- sprint either held from 1 s, or tapped 5 times a second of game time (pressed for the first 100 ms of each 200 ms);
- the stamina stat held at 0, 500 or 1000 with the energy reset to its maximum, or taken from a copy of the user's
  latest save (stamina 405, energy 1365);
- every frame logged the time, the time step, CJ's position, his move state, the energy, the sprint counter and the stat.

**Seconds of sprint before CJ drops to a run**, at 25 / 60 / 140 / 300 fps / uncapped:

| stamina | held | tapped 5/s |
| --- | --- | --- |
| 0 | 6.00 / 6.00 / 6.01 / 6.01 / 6.00 | 10.28 / 11.32 / 11.33 / 11.34 / 11.35 |
| 500 | 36.00 / 36.00 / 36.01 / 36.01 / 36.00 | 70.28 / 71.32 / 71.33 / 71.33 / 71.34 |
| 1000 | 66.00 / 66.02 / 66.01 / 66.00 / 65.99 | over 79 s at every rate (about 130 s by the drain) |
| the user's save (405) | 30.32 / 30.30 / 30.31 / 30.31 / 30.30 | 58.88 / 59.92 / 59.93 / 59.94 / 59.94 |

**Energy a second:**
- drain while held: 50.00 at every rate and stamina (one per time step);
- drain while tapped: 25.1-25.6 at every rate (the bashing rate, 0.5), and 25.4-28.0 at 25 fps;
- refill while running: 7.50 at every rate;
- refill while standing: 25.00 / 25.00 / 24.99 / 24.98 / 25.03.

After exhaustion, CJ starts sprinting again 20.0 s later at every rate (from -150 back above 0 at the running refill).

**25 fps's tapped runs are about 1 s shorter.** That comes from the press, not the drain. At 25 fps a 100 ms press is
held for three 40 ms frames and released for two, so each tap nets the counter +0.4. At 60 fps and above it nets about
+0.65. The counter therefore spends its first ~1.5 s under the bashing threshold at 25 fps (full drain), against
~0.6 s at the higher rates. Once it's over 5, the drain is 0.5 per time step at every rate. #4992's tap fix is what
gives the higher rates 25 fps's counter. Without it, five taps a second at 140 fps and above held the counter at 1, so
the drain stayed at 1.0 (shorter sprints, not longer). There's no interaction left that lengthens the sprint.

**Verdict: PC's design, not the frame rate.** The user's save, at a stamina of 405, gives 30 s of held sprint and
60 s of tapped sprint at 25 fps, exactly as at every higher rate. Then a run never tires CJ at all. At full stamina
it's 66 s held and about 130 s tapped. That's what feels "infinite". Nothing was changed: there's no code fix, so
there's no wiki Fixes entry either.
