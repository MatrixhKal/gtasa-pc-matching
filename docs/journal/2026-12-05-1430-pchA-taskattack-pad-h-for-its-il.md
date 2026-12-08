# 2026-12-05: TaskAttack reads Pad.h first instead of the IL-only AEUserRadioTrackManager.h (#4957, pchA)

**Done:** TaskAttack.cpp reads Pad.h, a header it uses (`CPad::GetPad`, `GetPadFromPlayer`), on its first line, ahead
of WeaponInfo.h and PedGroup.h, and no longer reads AEUserRadioTrackManager.h, which it doesn't use. Same bytes and
`.bss`, so the FAKEMATCH of #4957 goes.

**Why there:** the original's run has the precompiled `CVector::Magnitude2DSqr` (61c0f0), then WeaponInfo.h's copies
(61c110-61c180), then ColModel.h's `CBoundingBox::SetBoundOffset` (61c1a0). On origin/main ec965ef8b
`Magnitude2DSqr` is at `.pch` 0x2e9a, so WeaponInfo.h has to come after that much of the unit's own IL and ahead of
anything that reaches ColModel.h (docs/symptoms/2026-11-25-1428-*).

**Measured** (one-unit compiles with the build's flags, scratch `fm/pchA/kit/one.py` and `sweep1.py`; "kept" = the
copies LINK keeps from TaskAttack.obj, the original's evidence): each of the unit's 58 include lines moved into the
pad's place.
- No pad: 1 kept copy out (`Magnitude2DSqr` after WeaponInfo.h's).
- Pad.h: 0 out, `.bss` the same.
- AudioEngine.h (it includes WeaponInfo.h): 0 out, but `.bss` differs: its AEVehicleAudioEntity.h reads handlingMgr.h's
  header constants ahead of Camera.h's `MIN_HORIZONTAL_ACCEL`. Camera.h ahead of it fixes `.bss` but holds 34 functions.
- Every other line: 1 to 41 out (those reaching Entity.h, and so ColModel.h, ahead of WeaponInfo.h, or holding
  functions). pch2 had measured Pad.h before Timer.h moved after tag.h (#4980), when it fell short.

Which header gave the original that IL isn't known; Pad.h is a header of the unit's own list, so the form is an include
order, not an included-only-for-IL header.

**Gates** (on origin/main ec965ef8b, together with the Collision change of #4958): build `matches`; try-func --all 0
failed; `--nonmatching --link-only` and `--nonmatching --fixes --link-only` link; check-relocation passes; securom
--check-tool byte for byte; count-windows --shifts -2:2 --check passes.
