# 2026-12-10: a line of sight lying in a triangle's plane is no hit (fixB, #4427)

**Done.** `CCollision::TestLineTriangle`, the line of sight copy of `ProcessLineTriangle`, now has #5379's guard. A line
lying in the triangle's plane passes its "ends on opposite sides" test, since both distances are 0. Its `t` was then a
0 over 0 (or a rounding remainder over 0): a NaN or infinite point. A NaN fails no comparison, so it passed all three
edge tests and the line read as blocked by that triangle, even where it passed nowhere near it. A zero denominator is
no hit now, as in #5379's three siblings. Android's is the same as PC's.

**Learned.**
- #5379 left this one because it returns only a bool, and a false "blocked" looked harmless. It's met in play: a
  scratch log in msnSan's 119 missions caught 1,409 such lines in 6 of them (GROVE1 726, DRUGS4 571, COPCAR 56,
  CASIN10 41, CATALIN 12, HEIST5 3).
  - All came through `CWorld::GetIsLineOfSightClear` from the peds' tests: `CPedGeometryAnalyser::IsWanderPathClear`
    (route following), `CTaskComplexKillPedOnFootArmed`, `CanPedTargetPoint`, the acquaintance and chat partner
    scanners, `CPedAttractorManager::IsApproachable`.
  - 1,406 of them were horizontal lines exactly at a floor's height (model space z = 61/128, normal (0, 0, 1)), and 3
    met a wall (normal (1, 0, 0)).
- With the fix, 4 of the 119 missions play differently from the first such line, as peds pick other routes or
  targets: CASIN10, COPCAR, DRUGS4 and CATALIN. None fails or crashes, and CATALIN ends at the same moment.
- The division by 0 is PC's code. Whether PC's x87 arithmetic puts these lines exactly in the plane, and how its
  compares then read the NaN, is untested, as #5379 says of its own.

**Checked.** See the PR: a harness of the function's text before and after, and the A/B run.
