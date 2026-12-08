# 2026-12-07: a new ped group's separation range starts at 60 m, not its slot's last group's (GTA_FIXES, uninC, #4427)

An uninitialised read in PC's own code, found by uninC's fill differential of the Linux port over the game's reused
static arrays (#4427). The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** `CPedGroups::ms_groups` is a static array of eight groups that `AddGroup` hands out again after
`RemoveGroup`. uninC filled the members `CPedGroup::Flush` leaves alone whenever a group was removed. With the
separation range filled, 0xFF (a NaN range) parted from 0x00 and 0xA5 in 32 runs: 25 missions (SWEET1 13 frames after
its start, CAT2, DRIV2, GUNS1, SYN2 ...), the new game at frame 59, the four free-roam runs and two of fpsF's saves. Keeping
`m_fMaxSeparation` through the fill made them identical again.

**Cause.** `CPedGroupMembership::m_fMaxSeparation` (how far a follower may be from the leader before
`CPedGroupMembership::Process` drops him from the group) is set by the membership's constructor, to
`ms_fMaxSeparation` (60), by a script's `SET_GROUP_SEPARATION_RANGE`, and for the player's group by recruiting and by
mission cleanup (`ms_fPlayerGroupMaxSeparation`, 120). `AddGroup` only calls `Flush`, which doesn't set it, and
Android's doesn't either. So a group took the range its slot's last group had: MUSIC5 gives its two groups 300 m, its
mission cleanup removes them, and a later mission's `CREATE_GROUP` in one of those slots kept followers up to 300 m from
their leader rather than 60.

**Fix.** Under `GTA_FIXES`, `AddGroup` sets the new group's range to `ms_fMaxSeparation`, as the constructor does.

**Checked.** With the fix, the full matrix (68 missions, the six from the hook's new starts, free roam, the new game
and the 19 saves, at 0x00, 0xFF and 0xA5) is identical across the fills but for one run that a separate cause parts.

`m_followLeader` is left alone by `Flush` the same way, and its fill parted the same runs, but on PC it is turned off
only for the player's group (GUNS1, CAT4, HEIST4, the player's hold command), whose slot is set back on before a load
re-adds it, so no PC path leaves it off for a new group. It isn't changed.
