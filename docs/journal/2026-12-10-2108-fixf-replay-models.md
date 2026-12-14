# 2026-12-10: a replay's bikes, helis and planes are loaded before it plays (fixF, #4427)

**Done.** bugInv's row 12 (#4427), from repA's note (4427 comment 7484453423). Before a replay plays,
`CReplay::StreamAllNecessaryCarsAndPeds` walks every buffer and requests the models it will need. On PC it requested
only the vehicle, bike and new-ped packets' models. The BMX, heli, plane and train packets also carry a model index
(`CPacketVehicleUpdate::field_1a`), but nothing requested theirs. `PlayBackThisFrameInterpolation` skips a vehicle
packet whose model isn't loaded and requests the model then. So in a replay loaded from `replay.rep` (or an instant
replay whose models had streamed out), those vehicles were missing for the first second or two and then popped in. The
function now requests those four packets' models too, in its existing form. Android has no replay (its replay.cpp
compiles to nothing), so there was no Android form to follow.

**Checked.** A scratch tree had the scene hook, a test block and `$FIXF_FIX` to choose between the two forms in one
binary. It ran as the i386 GL port on llvmpipe, on a private 1280x720 Xvfb, with fpsF's save and exact 30 fps steps.
- **Recordings:** 240 frames each, made with `SaveReplayToHD`.
  - Grove Street, with a BMX, a Maverick and a Dodo spawned in front of the camera.
  - Unity Station, with a mission train (Streak with two carriages) parked across the tracks.
- **Playback:** `PlayReplayFromHD` in a new process. The tracked models were removed first if they were loaded and
  unused. Each playback frame logged whether each model was loaded, whether its vehicle existed, and whether the vehicle
  was in the render list.

  | replay, where it was loaded | before: first frame each vehicle exists | after |
  |---|---|---|
  | Grove, at Grove (the world already loaded) | BMX 30, Dodo 31, Maverick 32 | all 0 |
  | Grove, from the save's interior | BMX 66, Dodo 67, Maverick 68 | all 0 |
  | Unity Station, at the station | Streak 32, carriages 33 | 0 |
  | Unity Station, from the save's interior | Streak 14, carriages 11 | 0 |

  After the fix, each vehicle is in frame 0's render list (1 frame later from the interior).
- **Ordinary replays:** helis, planes and BMXs are common in recordings. The police Maverick over Grove Street, a plane
  over Palomino Creek and ambient BMX riders were in four of five plain recordings, so the bug reached most loaded
  replays. A car/ped-only recording was made by deleting the ambient helis, planes and BMXs as they appeared. It was
  loaded before and after the fix with `GTASA_SCENE_REPEATABLE`, both at Grove and from the interior:
  - the same 26 model requests, in the same order;
  - every vehicle and ped at the same position in all 238 playback frames;
  - the frames equal, apart from particle noise (at frame 120, 142 pixels differ before against after; 746 between two
    runs before the fix).
- **Build:** the Linux port (i386, nix shell) builds.
