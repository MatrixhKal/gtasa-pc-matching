# 2026-12-06: a partner task's follower doesn't send the leader a meeting point it never had (GTA_FIXES, initD, #4427)

An uninitialised read in PC's own code, found by a narrowed fill-byte differential of the Linux port (#4427, initD).
The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** initC's heap differential parted its COPCAR run at a ped's task (`TASK_COMPLEX_PARTNER_DEAL` against a
sequence). With fill 255 the deal's leader walked to NaN and its position became NaN. initD's narrowed fill found the
task pool, then (by allocation) the `CTaskComplexPartnerDeal` that `CEventHandler::ComputeCreatePartnerTaskResponse`
makes, and (by byte) offsets 76-87: `m_targetPosOther`.

**Cause.** In a partner task (deal, greet, chat, shove) the leader works out both meeting points
(`CalcTargetPositions`): its own in `m_targetPos` and its partner's in `m_targetPosOther`, which it passes on. The
follower never sets `m_targetPosOther`, and the constructor (TaskPartner.cpp) leaves it as the task pool's slot held
it (Android's too). When a ped gets to its point and its partner hasn't, it passes its `m_targetPosOther` to the
partner as the partner's point. From the leader that's right; from a follower that got there first it overwrote the
leader's point with the slot's old bytes, and a leader still waiting for its point then walked to that place. In the
fill-255 run that was NaN, and four peds' positions became NaN; with PC-like slot reuse one follower passed on
(0.819, -0.009, NaN).

**Fix.** Under `GTA_FIXES` only the leader passes `m_targetPosOther` on; a follower leaves the leader's own point.

**Checked.** See the PR: the COPCAR run with fill 0, fill 255 and PC-like slot reuse, with and without the fix.
