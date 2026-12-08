# 2026-12-07: the audio's timers past 2^31/2^32 ms of game clock (wrapA, #4427)

Part of #4427: the game clock's integer limits, wrapA's inventory (one family per pull request). This one is the
audio's.

**Done.** Read every use of the game clock (`CTimer::GetTimeInMilliseconds`, the pause-mode clock) and of each member
or local that keeps one in `src/Game/Audio`, from wrapA's inventory of the whole `src/` (five readers, one per part of
the files) and a second grep of the audio files. Each test was classed: safe through both limits (an unsigned
`now - last`), broken at 2^31 (signed), broken at 2^32 (an absolute deadline or an overflowing `last + gap`), or a
float site (the float family, already covered).

**Learned.** The game clock is saved and keeps counting across sessions. At 2^31 ms (24.9 days of play) a time held
in an `Int32` turns negative; at 2^32 ms (49.7 days) the clock wraps to 0. A load starts the clock again from 1 when
the save's count is over 4140000000, so a long session or a save over that count reaches the wrap. The audio's tests
broke in three ways:

- **A stamp from before the wrap read as recent after it**, for up to 49.7 days, or until it was stamped again.
  Among the worst:
  - the ambient gunfire's state 1 (`AEGlobalWeaponAudioEntity`) doesn't set `LastTime`, so LA's gunfire, SF's fog
    horns and the Vegas waterfall, which share the state, could all stop;
  - a weapon's gunshot sounds (`PlayGunSounds` returns before restamping);
  - the player's speech contexts (Reset sets each one's next time);
  - the radio's retune (held on the static by the last station's start);
  - the police scanner;
  - a boat's splashes, a car alarm's horn, a stalling engine's toggle, the entry doors' sound and the garage door's
    clank.
- **A `last + gap` overflowing past the wrap ended at once.** Loops (garage door, flame, spray, minigun, chainsaw,
  mini-games, scrapes) were cut every frame, and delayed sounds (blows, splashes, speech) started without their delay.
- **An `Int32` turned negative at 2^31.** The radio's stop time (`< 0` meant "never") made every station start over
  at a random place, and its start time on the pause-mode clock stopped the favourite-station stat counting. The stealth
  knife's `stab + 820 < now` is signed too.

**The change.** Each test now gives PC's answer below the limit and stays right across it:

- `now - last` (unsigned) for a stamp;
- the signed difference `(Int32)(now - end)` for an end time a few seconds ahead, with PC's 0 ("none") kept where it is
  one;
- for an end set a constant ahead (the station name, the scanner's gap), the time since it was set;
- -1 itself for the radio's "never";
- for the car alarm, a cycle that restarts when its end isn't within the next 750 ms;
- for CJ's mood override, the signed difference, with an ended override cleared to PC's 0;
- for the mission-passed mood, one unsigned difference, which also covers the saved pass time against a clock that
  was started again.

Nothing saved changes type, size or meaning.

**Left.** The real-time fades (`AESmoothFadeThread`) run on the OS's millisecond clock, not the game's. Float client
variables that hold the clock lose precision past 2^24 ms (the float family); only their comparison is made
wrap-safe here.

**Checked.** The Linux port builds, i386 and x86-64, with no new warnings. wrapA reports the scratch-port measurement
on #4427.
