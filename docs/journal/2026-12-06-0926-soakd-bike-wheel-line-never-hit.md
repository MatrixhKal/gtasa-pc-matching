# 2026-12-06: a bike reads a wheel contact that was never made (GTA_FIXES, soakD, #4427)

A read of memory that was never set, in PC's own code, found by a soak run of the Linux port (#4427, soakD). The
matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** soakD's teleport run (`SET_CHAR_COORDINATES` to a random spot every few seconds, a new car or bike every
eighth time) crashed in the ASan build 9 times in about 20 runs, in `CAEAudioEnvironment::GetDistanceAttenuation` with a
NaN distance (#5376 since makes that read entry 0, as PC does). The NaN was the player's bike: its speed, then its
position, went NaN in `CBike::ProcessControl`, in the front wheel's block, the frame after a dropped bike first touched
the ground and bounced. The wheel's contact normal there was another object's leftover bytes (`4.5e-41, -1.5e33,
4.5e-41`).

**Cause.** Each bike wheel has two lines (0 and 1 the front, 2 and 3 the back). `ProcessControl` (PC 6b9250) keeps a
wheel in contact for a few frames after it leaves the ground (`m_aWheelCounts`), and takes the contact from line 0 if
its ratio is below line 1's, else from line 1 (6ba8ae-6ba8c5; 2 or 3 for the back wheel). With neither line touching
now, both ratios are 1.0, so it's line 1. If only line 0 has touched since the bike was made, line 1's `CColPoint` has
never been written: `CColPoint` has no constructor, `CBike::CBike` (6bf430) doesn't set `m_aWheelColPoints`, and the
collision code only writes a line's point when the line hits. So the normal and surface come from whatever the vehicle
pool slot held before. On PC that's a wrong push for a frame, or a surface index past the 179 of `g_surfaceInfos`; on
x86-64, where the slot holds 64-bit pointers, it's NaN. Android's is the same.

**Fix.** Under `GTA_FIXES`, `CBike::CBike` sets each line's contact to flat ground of the default surface, as it already
sets the lines' ratios. A line that has touched keeps its last contact, as on PC.

**Checked.** See the PR.
