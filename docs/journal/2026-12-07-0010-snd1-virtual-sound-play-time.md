# 2026-12-07: a virtual sound keeps its play time's fraction, so it ends at every frame rate (GTA_FIXES, snd1, #4956)

Part of #4427 and #4956, the second cause found for the user's report (2026-12-05, Linux port, uncapped) that CJ's
footsteps went silent once while running in the rain. The first, the raindrops on cars counted in frames, is its own
PR. The reference for these fixes is 25 fps.

**How it was measured.** As the raindrop PR: headless x86-64 port, null renderer, PC's DirectSound classes on OpenAL
Soft's null output (47 physical channels, the sound manager's 300 virtual sounds), all fixes on, frames of exactly
1000/R ms paced in real time, uncapped on the real clock (about 1,000 fps here with traffic). Grove Street in the rain
with traffic, with the raindrop fix on; each raindrop on a car followed from its request to its end; runtime switches
for both fixes in one binary.

**Cause.** `CAESound::UpdatePlayTime` moves a virtual sound (one with no physical channel) on by its pitch times the
frame's milliseconds (`CAESoundManager::Service`'s `TimeElapsed`, whole milliseconds of the game clock) and stores the
result in the `Int16` play time, so each frame drops the fraction. At 1,000 fps and over the frames are 0 or 1 ms, and
a sound pitched below 1 (the raindrops' pitch varies by 10% each way) never moves: it never ends, and keeps its virtual
sound for good. Physical sounds take their time from the channel, so only a busy scene (over 47 sounds) shows it.

| raindrops on cars (Grove Street, rain, traffic) | 25 fps | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- |
| virtual, pitch below 1: PC | 509 ms | 486 | 587 | never ended (0 of the tracked ones) |
| fix | 506 | 446 | 432 | 431 |
| virtual, pitch 1 or more: PC | 474 | 425 | 421 | 406 |
| fix | 470 | 404 | 394 | 390 |
| virtual sounds in use, 4-14 s: PC | 32-81 | 43-66 | 48-73 | 85 rising to 253 |
| fix | 39-82 | 57-69 | 51-67 | 57-68 |

(At 25 fps a sound's end is seen a frame or two later, 40 ms each, in PC's code and the fix alike.) With the raindrop
fix alone, the run at Grove Street uncapped climbed to 299 of the 300 in 14 s; with both, CJ's steps were heard 26 of
27 at 25 fps (the last step still playing at the end) and 27 of 27 at 300 fps and uncapped.

**Fix.** Under `GTA_FIXES` the fraction is kept in `m_nPlayTimeFraction` (1/65536 ms, in `CAESound`'s tail padding, so
the structure's size doesn't change on 32-bit) and added the next frame; `NewVPSLentry` clears it. The whole
milliseconds wrap as PC's do. At 25 fps the play time is ahead of PC's by the fraction PC dropped, under 1 ms.

**Gates.** See the PR.
