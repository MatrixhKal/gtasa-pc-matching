# 2026-12-05: AI planes jink and break off as often at every frame rate (GTA_FIXES, fpsS, #4956)

Part of #4427 and #4956, item O15 of fpsO's second static audit of src/Game (#5167's shape: a random chance drawn every
frame, here an AI decision). The reference for these fixes is 25 fps.

**Measured.** A scratch test block on `scene-hook.patch` (not committed) in the headless i386 Linux port (null
renderer, game data from a retail install). CJ in a Hydra, held still 200 m above LS airport's south runway, with four
stars; an AI Hydra, made as `CPlane::DoPlaneGenerationAndRemoval` makes the police ones, held 30 m in front of his, at
the same height and facing the same way, every frame (teleported, its turn stopped). On
`MISSION_PLANE_ATTACK_PLAYER_POLICE` (`TriggerDogFightMoves`, 60 s): the evasive moves it started (`TempAction` from
none) and the share of the time it was in one. On `MISSION_PLANE_DOG_FIGHT_PLAYER` (`GetAIPlaneToDoDogFight`, 120 s,
the diversion cleared again every frame): its break-offs. Every frame is exactly 1000/R ms of game time (a scratch line
in `CTimer::Update`); uncapped is the port's own rate on the real clock (about 3,000-3,100 fps). "PC" is main's code,
which is PC's here.

| rate | PC: moves a second | PC: time in a move | PC: break-offs in 120 s | fix: moves a second | fix: time in a move | fix: break-offs in 120 s |
| --- | --- | --- | --- | --- | --- | --- |
| 25 fps | 0.23 | 43% | 0 | 0.22 | 43% | 3 |
| 30 fps | 0.20 | 45% | 4 | 0.15 | 37% | 2 |
| 60 fps | 0.37 | 60% | 8 | 0.17 | 25% | 4 |
| 140 fps | 0.42 | 82% | 10 | 0.23 | 44% | 1 |
| 300 fps | 0.43 | 92% | 50 | 0.18 | 30% | 3 |
| uncapped | 0.47 | 99% | 263 | 0.22 | 51% | 3 |

(10-14 moves a minute at a fixed chance scatter a good deal run to run; 120 s at 25 fps expects 2.9 break-offs.) A move
lasts 0.7-5.0 s, and the next is drawn as soon as it ends, so at high frame rates a police Hydra in front of the player
is jinking almost all the time; a dogfighting plane breaks off every half second uncapped.

**Cause.** `CCarCtrl::TriggerDogFightMoves` (from `GetAIPlaneToAttackPlayer`, every frame while the player flies a
plane) draws `GetRandomNumber() & 255` every frame the plane is within 70 m and 15 m of height of the player's, with no
move running: 12-15 start a move (fly straight, a sharp left or right, a climb). `GetAIPlaneToDoDogFight` draws its
break-off, `(GetRandomNumber() & 1023) == 500`, every frame too. A chance a frame is more chances a second at a higher
frame rate: a move 2.6 s after the last on average at 25 fps, 0.46 s at 140; a break-off every 41 s at 25 fps, 7.3 s at
140, 3.4 s at 300.

**The change.** `DOGFIGHT_ROLL_FRAME_MS` (40, PC's frame at its 25 fps): both chances are drawn only on a frame where
the game clock crosses a 40 ms boundary (#5151's and #5167's form), once every 40 ms at any rate. At 25 fps every frame
crosses one, so nothing changes (the same numbers are drawn in the same order).

cl 13 compiles it (`build.py --nonmatching --fixes`). The matching builds don't define `GTA_FIXES`.
