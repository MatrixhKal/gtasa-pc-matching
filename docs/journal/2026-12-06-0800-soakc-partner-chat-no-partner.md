# 2026-12-06: a chat task whose partner is gone crashes as it starts (GTA_FIXES, soakC, #4427)

A crash in PC's own code, found by a soak run of the Linux port (#4427, soakC). The matching builds don't define
`GTA_FIXES`, so their bytes are unchanged.

**Found.** soakC's side-mission run (taxi, paramedic, firefighter, vigilante and pimping in turn, each kept going by a
blip chaser) crashed in the ASan build 27 s into a pimping mission (`PIMP`). UBSan's report: a member access through a
NULL `CPed` in `CAEPedSpeechAudioEntity::RequestPedConversation`, from `CTaskComplexPartner::CreateFirstSubTask`, when
`CLEAR_CHAR_TASKS` made a ped handle its waiting events and the script's `TASK_CHAT_WITH_CHAR` task was started.

**Cause.** `CTaskComplexPartner::m_pPartner` is a registered reference, so it's NULL once the partner ped is deleted. A
scripted task waits in the ped's event group until the ped handles it, so the partner can go in between (a
`DELETE_CHAR`, or the population removing a random ped). `ControlSubTask` checks for a missing partner
(`IsPartnerStillValid`), but `CreateFirstSubTask` asks for the conversation before that, and
`RequestPedConversation` reads the partner's speech entity through NULL. Android's is the same.

**Fix.** Under `GTA_FIXES`, no partner counts as a refused conversation: the task goes on without audio (as the script's
command asks when audio is refused), and `ControlSubTask` ends it.

**Checked.** See the PR.
