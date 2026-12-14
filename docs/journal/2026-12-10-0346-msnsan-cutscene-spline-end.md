# 2026-12-10: a cutscene camera path's cut step stays on the path's last point (msnSan, #4427)

**Done.** msnSan's AddressSanitizer sweep over every mission start with cutscenes played found heap-buffer-overflow
reads in `FindSplinePathPositionVector` and `FindSplinePathPositionFloat` (`cutscenecamera.cpp`) in six missions'
cutscenes: SWEET3, RIOT1, SYN2, CATALIN, MANSIO3 and VCR2.

- The step past a cut (a segment of `MAX_CUTJUMP_TIME`, 32 ms, or less) tests the new marker with
  `(ArrayMarker - 1) / N > PointsInPath`. A cut that ends the path therefore leaves the marker one point past the last
  (point index `PointsInPath`). The reads of the next point and its control point then went past the end of the
  path's array: 4-28 bytes past the vector paths' and 0-8 bytes past the float paths'.
- **What PC showed there.** For a vector path (position, look-at point), the fraction is 0, so the result is the point
  before the marker, the path's last point, whatever followed the array (unless it was a NaN or infinity). For a float
  path (roll, field of view), the time between points was read from past the array too. The value was the last
  point's, pulled toward the bytes that followed: 71.938515 for 71.939285 in SWEET3's first cutscene.
- **Fix.** `>= PointsInPath`. In that case the marker stays on the last point with a fraction of 1, which is the
  step's own target, the last point.

**Checked.** In a probe of the six missions, every past-the-end frame was the same between the builds without and
with the fix: the vector results bit for bit, and the float results to the last point's value (differences of
0.0008-0.002 degrees). The ASan reports are gone. The six missions' trajectories are byte-identical to the build
without the fix.

**Next.** `Process_FlyBy`'s while loops step each marker on with no end test. A path whose last time comes before
the source path's finish time would walk past its array. No cutscene in the sweep has such a path.
