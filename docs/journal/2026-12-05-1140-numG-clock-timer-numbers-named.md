# 2026-12-05: (numG) the clock's, timer's, time cycle's and controls' numbers named (#4452)

Clock.cpp/.h, Timer.cpp/.h, TimeCycle.h and ControllerConfig.cpp had no #4452 note yet (TimeCycle.cpp has num1's float
note). This names what has a meaning and puts the note on the rest.

## Done

- Clock.h, invented and marked `real name unknown` (Android has the literals): the calendar's
  `CLOCK_SECONDS_PER_MINUTE`, `CLOCK_MINUTES_PER_HOUR`, `CLOCK_HOURS_PER_DAY`, `CLOCK_DAYS_PER_WEEK`,
  `CLOCK_MONTHS_PER_YEAR` and `CLOCK_MAX_DAYS_PER_MONTH`, and a new game's `CLOCK_START_HOUR`/`CLOCK_START_DAY_OF_WEEK`;
  used through Clock.cpp (NormaliseGameClock, GetGameClockMinutesUntil, Update, OffsetClockByADay, Initialise) and in
  GetMinutesSinceMidnight's hours.
- Timer.h, invented: `TIMER_MS_PER_STEP` (a time step's 20 ms, and GetCyclesPerFrame's frame), `TIMER_MAX_FRAME_MS`
  (the clipped clock's 300 ms clamp, in the #4937 GTA_FIXES branch and PC's alike: same value and meaning, behaviour
  unchanged), `TIMER_MIN_TIME_STEP`, `TIMER_MAX_TIME_STEP` and SetTimeStep's `TIMER_LEAST_TIME_STEP`.
- TimeCycle.h, invented: `TIMECYCLE_MAX_BOXES` (AddOne's boxes) and `TIMECYCLE_NUM_STORED_VALUES` (the ring of sun
  directions and ped shadow values, with TimeCycle.cpp's definitions and `& (TIMECYCLE_NUM_STORED_VALUES - 1)` for
  its `& 15`).
- controllerconfig.h, invented: `CONTROLLER_KEY_TEXT_SIZE` (GetControllerSettingTextKeyBoard's text and its clearing
  loop) and `CONTROLLER_NUMBER_TEXT_SIZE` (the numbered keys' and buttons' text).

## Decided

- Notes for what stays bare: Clock.cpp's daysInMonth table; GetMinutesSinceMidnight's `60.0f` (the seconds a minute
  as a float: an int name would change the division); Timer's milliseconds a second; TimeCycle.h's 255/256 directional
  multiplier and timecyc.dat's tenths; ControllerConfig.cpp's 29-byte first line and settings version 6 (as
  Frontend_PC.cpp keeps them; its SETTINGS_FILE_VERSION is that unit's variable), the French keys' Latin-1 codes, the
  keys below 255, the numpad digits, the 5-byte character and the 8-byte record.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: Clock.cpp 23 → 0, Clock.h 3 → 1, Timer.cpp 13 → 4, Timer.h 7 → 5,
TimeCycle.h 18 → 10, ControllerConfig.cpp 21 → 17.
