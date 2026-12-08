# 2026-12-05: the stoned driving's steering lag is the same at every frame rate (GTA_FIXES, fpsAE, #4956)

Part of #4956, from fpsAD's third static audit (D4 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time ("uncapped" is the real clock, about 2,000 fps here). A runtime switch put the fix on and off in one binary. The
test runs the real SET_DRUNK_INPUT_DELAY handler (`0 4`, TRUTH2's largest delay, and `0 9`) through a
`CRunningScript` whose PC points at the command, then presses pad 0's steering full left for 1 s and lets go for 1 s,
five times, calling `GetSteeringLeftRight` once a frame as the player's car does. It logs the time from the press to the
first non-zero steering and from the release to the first zero (the two agree).

| steering lag | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| delay 4 (TRUTH2's most): PC | 160 ms | 133 | 67 | 29 | 13 | 2 |
| fix | 160 | 147 | 140 | 153 | 132 | 134 |
| delay 9: PC | 360 | 300 | 150 | 64 | 30 | 4 |
| fix | 360 | 347 | 340 | 353 | 332 | 322 |

The fix's lag is the delay's 40 ms slots less the part of a slot already gone at the press, so it's up to one slot
under 25 fps's.

**Cause.** `CPad::Update` shifts the 10-entry steering history (`SteeringLeftRightBuffer`) once a frame, and
`GetSteeringLeftRight` writes the stick into entry 0 and returns entry `DrunkDrivingBufferUsed`, the delay
SET_DRUNK_INPUT_DELAY sets. So the delay is a count of frames.

**Users (main.scm disassembled; script.img not checked).** TRUTH2 only (four calls): the delay goes up by one at each
of four stages of the stoned drive and down again, so 0 to 4.

**Fix.** Under `GTA_FIXES` the history moves on once every 40 ms of the game clock (`PAD_DRUNK_BUFFER_SLOT_MS`,
Pad.h), PC's 25 fps frame, as the horn history above it does since #5151. At 25 fps nothing changes.
