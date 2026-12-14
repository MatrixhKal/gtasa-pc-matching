# 2026-12-10: the mission timer's beep countdown loops over the one timer (msnSan, #4427)

**Done.** `COnscreenTimer::SetClockBeepCountdownSecs` (`SET_TIMER_BEEP_COUNTDOWN_TIME`) looped 4 times over the 1-entry
`TimerEntry`, as PC does (Android loops once). UBSan's bounds check reported it in FINALEB. The loop now runs
`NUM_ONSCREEN_TIMERS` times.

**Learned.** The layout is a 0x40-byte timer entry followed by 0x44-byte counter entries. "Timer" 1's `ClockIndex` is
counter 0's `CounterIndex`. So when counter 0 shows the timer's own variable, PC wrote the seconds over the last two
characters of counter 0's string and over its `Counter` and flash flags, hiding the counter. Entries 2 and 3 compare
counter 0's colour and the end of counter 1's string. No mission in the sweep does this. Indexing past the array is
also undefined, so a compiler may change the loop.

**Checked.** FINALEB's report is gone in the fix build.
