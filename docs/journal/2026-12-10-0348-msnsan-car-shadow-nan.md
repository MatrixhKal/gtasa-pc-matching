# 2026-12-10: a light at the player's own car stores no NaN car shadow (msnSan, #4427)

**Done.** UBSan reported four float-to-int conversions of NaN at `Shadows.cpp:901-904` (`RenderStoredShadows`'
sector range) in HEIST2. A scratch probe traced them to `RenderExtraPlayerShadows`. A point light that casts the
player's car shadow sat exactly at the car (HEIST2: the plane wrecked with CJ in it). With `Distance` 0, `Diff *= 1 /
Distance` made the shadow's position NaN. The light is now skipped when its distance is 0.

**Learned.** Converting NaN to an int is undefined, and the platforms disagree. x86's `cvttss2si` gives INT_MIN, so
`nRight` < `nLeft` and nothing is drawn. arm64's `fcvtzs` gives 0, so the shadow walked sector (0, 0) with NaN
polygons. PC drew nothing, and neither does the fix.

**Checked.** The reports are gone in HEIST2.
