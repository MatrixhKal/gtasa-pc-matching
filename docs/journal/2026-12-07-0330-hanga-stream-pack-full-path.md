# 2026-12-07: the stream thread opens a track's pack by its full path (GTA_FIXES, hangA, #4427)

Part of #4427. fpsRC saw one DRIV3 run at 1000 fps stop for good, one second into the mission. The port's hang
watchdog caught the main thread spinning in `CCutsceneMgr::LoadCutsceneData_preload` →
`CAudioEngine::PreloadCutsceneTrack` → `CAEAudioHardware::Service`, with the stream thread asleep in its loop and the
CD stream reader idle. A rebuild of that measuring tree puts the return address (`PreloadCutsceneTrack+0x11a`) in the
inlined `StopAmbienceTrack(true)`: the loop that waits for the ambience track to stop before a cutscene's track loads.

**Cause (PC's own).** `CAETrackLoader::GetDataStream` runs on the stream thread (`CAEStreamThread::Service`). It calls
`CFileMgr::SetDir("")` and then opens the pack by a path relative to the current folder, `AUDIO\STREAMS\<pack>`.
The current folder belongs to the whole process (Windows' `SetCurrentDirectory`, like `chdir`), and the game's
thread moves it for its own loads: `LOAD_MISSION_TEXT`'s `TEXT`, the decision makers' `data\decision\allowed\`,
`DATA`, the user folder. Each move lasts until its file is read. If one lands between the stream thread's `SetDir`
and its open, the open fails. The stream thread then marks the track invalid, and `GetTrackPlayTime` returns
`STREAM_STATUS_NO_TRACK` until another track opens. The ambience manager stopping that track waits for
`STREAM_STATUS_STOPPED` (`AMBIENCE_WAITING_TO_STOP`) and doesn't act on `NO_TRACK`. In a frame that's harmless,
because the ambience just stays quiet. In `PreloadCutsceneTrack`'s blocking wait, nothing else ever sets a track
playing, so the loop spins for good and the mission's `LOAD_CUTSCENE` freezes the game. It also works the other way
round: the stream thread's `SetDir("")` takes the game's thread back to the game's folder in the middle of one of
its own loads, and that open fails instead. DRIV3 starts with `LOAD_MISSION_TEXT`, decision makers and
`LOAD_CUTSCENE` within a second, while the water ambience starts after the scene hook moves CJ outside. The windows
are microseconds wide, so this is rare, but PC on Windows has the same code and the same per-process folder.

**Reproduced.** A measuring tree of fpsRC's base with its kit (not committed): headless x86-64 Release, null
renderer, OpenAL Soft's null output (and its wave writer), exact 1 ms frames, fpsF's save, DRIV3 started by #5342's
hook. Each spin of the wait loops was logged: the managers' states, the play time, the stream thread's flags, the
channel's status and `CdStreamGetStatus`. 150 plain DRIV3 runs gave no hang and no failed open on this machine
(fpsRC's was 1 in about 20), so a scratch stress was used. It does back-to-back cutscene-track preloads (random
tracks, stops waited for or not, random real-time gaps) during DRIV3. With `HANG_DIRSTRESS`, the game's thread also
reads `TEXT\american.gxt`'s header every frame, as `LOAD_MISSION_TEXT` does. A runtime switch picks PC's path or the
fix in one binary:

| stress (game thread in `TEXT` each frame) | runs | preloads | failed pack opens | runs that hung |
| --- | --- | --- | --- | --- |
| PC, null output | 18 | 1,109 | 25 (ambience 9, radio 16) | 9 |
| fix, null output | 18 | 1,560 | 0 | 0 |
| PC, wave writer | 4 | 202 | 3 | 1 |
| fix, wave writer | 4 | 240 | 0 | 0 |

(A run that hung stopped there, so PC's rows have fewer preloads.) Plain DRIV3 runs with no stress: PC's path 0 hangs
in 150 runs at 1000 fps and 60 at 30, 144, 500 and 2000; the fix 0 in 75 at all five rates. The fix's wave files are
as loud as PC's (RMS 0.051-0.057 on the float mix, 94-96% of samples non-zero).

Every hang was the one fpsRC saw: `AMBIENCE_WAITING_TO_STOP`, play time `STREAM_STATUS_NO_TRACK`, the stream
thread's invalid-track flag set after `AUDIO\STREAMS\AMBIENCE` failed to open with the current folder in `TEXT`.
The other direction was checked with the game thread held 5 ms in `TEXT` before its open, every 20 frames. On PC's
path 24 of about 4,600 reads of `american.gxt` failed because the stream thread had moved the folder; with the fix
none did.

**Fix** (`GTA_FIXES`, PC's code in `#else`). `GetDataStream` puts `CFileMgr`'s root folder (the game's folder,
taken at start-up) in front of `AUDIO\STREAMS\<pack>`. The DVD path was already full. The `SetDir("")` is dropped, so
the stream thread neither depends on the current folder nor moves it. `CFileMgr::GetRootDirectory` is new, also under
`GTA_FIXES`.

**Not changed.** User tracks (`CUserTracksStuff::GetTrackPath` and `CreateDecoder`) also call `SetDirMyDocuments` and
`SetDir("")` on the stream thread, so they have the same race. They're only used when the user-track player is chosen.
The managers' blocking waits also have no way out when a track never opens (a missing pack, say). With the folder
race gone, a correct install doesn't reach that.
