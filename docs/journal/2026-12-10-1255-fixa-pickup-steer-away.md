# 2026-12-10: steering away cancels the walk to a pick-up on both sides (fixA, #4427)

**Done.** `CTaskComplexGoPickUpEntity::ControlSubTask` (TaskSecondary.cpp) lets the player cancel the walk to an object
he is about to pick up (a burglary box: `CPlayerPed`'s steal in player.cpp, or `TASK_COMPLEX_PICKUP_OBJECT`) by
pushing the stick more than 45 degrees away from it. PC wrote `CMaths::Abs(fInputDirn - fTargetHeading > PI / 4.0f)`:
the absolute value of the comparison, so only a difference above +45 degrees counted. It's now Android's
`CMaths::Abs(fInputDirn - fTargetHeading) > PI / 4.0f`.

**Learned.**
- The positive side is the left (headings grow anticlockwise). Before the fix the stick held fully left cancelled the
  walk on its first frame; held fully right, the player was walked on to the box (3.2 s, all 6 m) as if he hadn't
  touched it. Jump and sprint cancelled it on both sides all along.
- Android normalises the difference the same way PC does (one step of 2 pi into the target heading's +-pi), so only
  the bracket changes. Peds that aren't the player never take this test.
- main.scm never uses `TASK_COMPLEX_PICKUP_OBJECT` (sa_scm_sources): the burglary pick-up is the way a player meets it.

**Checked.** A scratch test block on the x86-64 headless null port (detA's measuring tree, `$GTASA_SCENE_REPEATABLE`,
fpsF's save, exact 30 fps): CJ put on Grove Street facing north, a box 6 m north, `TASK_COMPLEX_PICKUP_OBJECT` given
through its handler, the left stick held from 0.5 s. Before: left cancelled at 0.53 s, right and up walked to the box
(3.17 s). After: left and right cancelled at 0.53 s, up walked to the box (3.17 s). With the stock data the 119
missions of msnSan's kit and 180 s of free roam at three places play frame for frame the same before and after
(together with the SET_SEQUENCE_TO_REPEAT fix).
