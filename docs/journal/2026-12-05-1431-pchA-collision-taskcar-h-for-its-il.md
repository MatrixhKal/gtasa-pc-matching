# 2026-12-05: Collision reads TaskCar.h ahead of ColModel.h instead of the IL-only 2DEffect.h (#4958, pchA)

**Done:** Collision.cpp reads TaskCar.h, a header it uses (`CTaskComplexEnterCar` in the camera collision code), between
ColBox.h and ColModel.h, and no longer reads 2DEffect.h, which it doesn't use. Same bytes and `.bss`. ColLine.h stays
right after Camera.h (pch2's refit for #4980), an include order of a header the unit uses, so the FAKEMATCH of #4958
goes.

**Why there:** the original's run has `CColLine()` (4119c0) between the precompiled `CVector()` and
`operator/(const CVector &, float)`, then the precompiled CVector and CMatrix copies (411a00-411a80), then ColModel.h's
CCollisionData accessors (411af0 on). On origin/main ec965ef8b `CColLine()`'s record is at 0x36c4 in the unit, ahead of
`operator/` (`.pch` 0x39dd), and ColModel.h has to start after `CMatrix::operator*=` (`.pch` 0x4bcb). TaskCar.h's
bodies (with Task.h's, AnimBlendAssociation.h's and autopilot.h's) take the unit from about 0x3b00 to past that.

**Measured** (one-unit compiles with the build's flags, scratch `fm/pchA/kit/one.py` and `sweep1.py`; "kept" = the
copies LINK keeps from Collision.obj): each of the unit's 27 other include lines moved into the pad's place.
- No pad: 1 kept copy out.
- TaskCar.h: 0 out, `.bss` the same. Every other line: 1 to 13 out.
- ColBox.h ahead of ColLine.h (Android's order) with TaskCar.h in place: `CColLine()` out again (1).

Which header gave the original that IL isn't known; TaskCar.h is one of the unit's own list (Android's Collision.cpp
includes it too), so the form is an include order.

**Gates** (on origin/main ec965ef8b, together with the TaskAttack change of #4957): build `matches`; try-func --all 0
failed; `--nonmatching --link-only` and `--nonmatching --fixes --link-only` link; check-relocation passes; securom
--check-tool byte for byte; count-windows --shifts -2:2 --check passes.
