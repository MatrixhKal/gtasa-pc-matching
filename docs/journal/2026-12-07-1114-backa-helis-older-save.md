# 2026-12-07: police and news helis after loading an older save (backA, #4427)

Part of #4427: times left ahead of the clock when a save with an earlier clock is loaded in the same session (backA).
wrapA's results comment left this gap. The other stale times backA found are in its results comment on #4427.

**Done.** A scratch harness, not committed, plays one save in a process, then loads an older one from the pause menu.
It compares that with the older save loaded in a fresh process. It dumps the game's statics and every pool's used
slots 1, 30, 300, 900 and 3000 frames after the load, and flags each 32-bit word that is ahead of the clock (as an
integer or a whole float) where the fresh process has nothing ahead. fixDiff's 68 missions ran from fpsF's "End of
the Line" (44.16 h) to the "Los Sepulcros" save (27.62 h). Four more pairs of the user's saves ran with a wanted level
held in the first session. Both used the x86-64 headless null-renderer port at a fixed 30 fps, on main and on PC's
code (main with wrapA's seven pull requests reverted).

**Learned.** `CHeli::TestForNewRandomHelisTimer`, the time of the next random heli test, was ahead of the clock in
every pair, through the last dump. `DoHeliGenerationAndRemoval` sets it to the clock plus 15 s and tests the clock
against it (PC: `now > timer`; main since #5494: the signed difference, the same answer). The clock comes from the
save, and nothing on the load path sets the timer (`InitHelis` clears the helis and the search lights only). So after
an older save, or a new game from the pause menu, the test waited for the clock to catch up with the old session.

With the wanted level held at 4 in both sessions, the police helis around the player after the load were as follows.
The first session played SWEET2 with FM's autopilot for 120 s at wanted level 4, then loaded the save. B+n is n frames
(30 a second) after the load.

| first session -> loaded save (gap) | build | helis at B+300 / 900 / 1200 / 1500 / 2400 | timer ahead of the clock at B+30 |
|---|---|---|---|
| End of the Line 44.16 h -> Los Sepulcros 27.62 h (16.6 h) | PC's code | 0 / 0 / 0 / 0 / 0 | 59662 s |
| | main | 0 / 0 / 0 / 0 / 0 | 59662 s |
| | main + fix | 0 / 0 / 1 / 2 / 2 | 14 s |
| | fresh process (PC's code and main) | 0 / 1 / 2 / 2 / 2 | 0 (not yet tested) |
| Los Sepulcros 27.62 h -> NRG-500 23.41 h (4.2 h) | PC's code | 0 / 0 / 0 / 0 / 0 | 15298 s |
| | main | 0 / 0 / 0 / 0 / 0 | 15298 s |
| | main + fix | 0 / 0 / 1 / 2 / 2 | 14 s |
| | fresh process (PC's code and main) | 0 / 1 / 2 / 2 / 2 | 0 (not yet tested) |

Without the fix no heli came in either pair for the whole run. The gap was 16.6 h and 4.2 h of play.

**The change.** `CHeli::InitHelis`, which the start, a new game and a load all run, sets the timer to 0, as a new
process starts with it. 0 is due at once. A comment says what PC did. Nothing saved changes.

**Next.** The other stale times are listed in backA's results comment. Most are cleared before they are read, or
#5494's time-since forms already count them as long past, as a fresh process does.
