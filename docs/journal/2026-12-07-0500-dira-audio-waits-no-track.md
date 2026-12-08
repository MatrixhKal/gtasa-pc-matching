# 2026-12-07: the audio's blocking waits end when a track can't be opened (GTA_FIXES, dirA, #4427)

Part of #4427, the other half of #5463's "Not changed". #5463 removed the race that made the stream thread fail to
open a pack it had. These waits could still never end if a track never opens at all: a pack missing or unreadable.

**The waits.** The game's thread waits, without drawing a frame, on the one stream that the radio, ambience and
cutscene managers share:
- `CAudioEngine::StopAmbienceTrack(true)` waits while the ambience is active. `PreloadCutsceneTrack`,
  `PreloadBeatTrack` and `Reset` call it.
- `StopCutsceneTrack(true)` waits while the cutscene track is active, as do `PreloadCutsceneTrack`'s,
  `PreloadBeatTrack`'s and `Reset`'s own loops.
- `CAECutsceneTrackManager::PreloadCutsceneTrack(TrackID, true)` (`LOAD_CUTSCENE`'s) waits for `CUTSCENE_READY_TO_PLAY`.
- `while (IsRadioOn())` waits in the same places and for the user track skip button.

When the stream thread can't open the track asked for, it marks the track invalid. `GetTrackPlayTime` then gives
`STREAM_STATUS_NO_TRACK` until another track opens. The ambience and cutscene managers' `..._WAITING_TO_STOP` only end
on `STREAM_STATUS_STOPPED`, and the preload only on `STREAM_STATUS_READY`, so all three spun for good. The radio's
`RADIO_WAITING_TO_STOP` already takes `NO_TRACK` as stopped (PC's and Android's alike; neither's ambience or cutscene
manager does), so the radio waits end.

**Measured.** A headless x86-64 port with a scratch harness in the front end's menu. The data folder was a symlink
copy of the install without `audio/streams/AMBIENCE` and `cutscene`. One tree gave two binaries, PC's code and the fix:

| wait (packs missing) | PC's code | fix |
| --- | --- | --- |
| `PreloadCutsceneTrack(629, true)` | never returned (the port's hang watchdog after 15 s) | returned after 49 ms, the track waiting to play, play time `NO_TRACK` |
| `StopCutsceneTrack(true)` after a preload that wasn't waited for | never returned | returned at once, cutscene stopped |
| an ambience track started, then `StopAmbienceTrack(true)` | never returned | returned at once, ambience stopped |
| a second `PreloadCutsceneTrack(631, true)` after those | not reached | returned after 22 ms |

With every pack there, the same sequence gave the same states and times on both binaries (preloads ready after
55-60 ms, stops after 30-46 ms). A preload stress ran 434 preloads per binary with all packs there: random CUTSCENE
tracks, the ambience started or not before each, then a play and a stop, waited for or not. Every preload came back
ready on both binaries, so the new exit never fires on a track that opens.

**Fix** (`GTA_FIXES`, PC's code in `#else`):
- `CAEAmbienceTrackManager::Service` and `CAECutsceneTrackManager::Service` take `STREAM_STATUS_NO_TRACK` as stopped
  in `..._WAITING_TO_STOP`, as the radio's already does: with no track there's nothing left to stop.
- `PreloadCutsceneTrack`'s wait ends when the cutscene track is still waiting to play, the play time is `NO_TRACK`,
  and the stream's playing track is the one asked for. The stream thread sets that when that track failed to open, so
  an earlier failure of another track (stale until the request is served) doesn't end it. The track is left waiting
  to play, as a preload that isn't waited for is. The cutscene runs without it, and `StopCutsceneTrack` (which also
  drops the request to start it) ends at once.

**Not a timeout.** A wait bounded by time would give up on a track that's only slow (a disc spinning up). It would
also leave the stuck manager active while the next one takes the shared stream. The stream thread's own answer says
which track failed, so no time limit is needed.

**Left alone.** The radio's waits already end. The mission audio has no blocking wait on the stream: the scripts poll
it each frame, through the bank loader and the CD stream. `CAudioEngine::Initialise`'s wait for the general sound banks
at start-up can't end without them, but a game missing those can't run anyway.
