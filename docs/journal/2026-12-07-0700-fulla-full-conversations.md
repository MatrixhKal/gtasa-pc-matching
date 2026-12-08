# 2026-12-07: no conversation set up through NULL or over node 0 when the conversations or nodes are full (fullA, #4427)

Part of #4427: one of the full-pool cases eeA listed in #5473 (a finder that answers 0, -1 or NULL when full, with
callers that don't check).

**Done.** Read the finder and every caller, with Android's forms; read main.scm's and script.img's sources (Almamu's
sa_scm_sources) for the commands that fill the table; measured. A scratch tree of origin/main 814d6fea8 with fixDiff's mission kit (#5342's hook) and a logger of my own (not committed): the x86-64 headless null-renderer Linux port (clang 23 -O3), from fpsF's "Los Sepulcros" save. fixDiff's 68 missions each started from its trigger with cutscenes skipped, at a fixed 30 fps, for 300 s and again (another seed) for 900 s of game time. The logger kept each table's peak and counted every refusal. Then a switch made the finder answer "full" from the mission's start, and the 68 missions ran 300 s with PC's code and with the fix. (MTBIKER crashes at its start under the hook with or without any of this, so it's left out.) The layouts are PC's from the matching exe's symbols (`build/gta_sa.symbols.txt` of the old matching build) and the ports' from `nm` of an i386 build (the nix shell) and of the x86-64 scratch build.

**Learned.**

`CConversations::DoneSettingUpConversation` tests neither finder. Android's code is the same.
- With the 14 conversations taken, `FindFreeConversationSlot` gives NULL and the new conversation is written through it: a crash.
- With the 50 nodes taken, `FindFreeNodeSlot` gives **0**, a node in use, so every node left over goes into node 0, over another conversation's. A link between two of them makes node 0 its own answer, and `ClearRecursively` follows that without end when either conversation is removed.
- `SetUpConversationNode` has room for 12 nodes while a conversation is set up and writes a 13th past `m_aTempNodes`: on PC that's `m_aNodes[0]`, on the Linux ports `m_aConversations[0]`.

Where the bad write lands:

- The NULL write crashes in every build. The node overflow stays in the array (node 0).
- The 13th set-up node: PC 1.0 `m_aTempNodes` (0x969360, 44-byte nodes) is followed by `m_aNodes` (0x969570); the i386 and x86-64 ports put `m_aConversations` after it.

Measured:

- Peaks: 2 of 14 conversations and 6 of 50 nodes (RYDER3), 5 of 12 set-up nodes, over 136 runs; by reading, the scripts set up 7 nodes at most. Never full.
- Forced full conversations: **PC's code crashed (SIGSEGV) in 21 of the 23 missions that set one up after the force**; with the fix, none did.
- Forced full nodes: 19 missions set one up after the force; PC's code wrote them all into node 0 (no crash within 300 s); the fix doesn't set them up.

**The change.** `FindFreeNodeSlot` returns -1 when full. `DoneSettingUpConversation` doesn't set up a conversation that doesn't fit, and gives back the nodes it took. `SetUpConversationNode` leaves out a 13th node. The four queries that look up a ped's conversation (`IsConversationAtNode`, `IsPlayerInPositionForConversation`, `EnableConversation`, `GetConversationStatus`) treat a missing one as none instead of reading through NULL.

**Decided.** Pool sizes are unchanged. eeA's other cases are in their own pull requests (one per family); the list and
`LinkEntryExit`'s `uint8` flags (PC's own: its `GetEntryExitIndex` reads both as bytes and `LinkEntryExit` pushes 0) are in
fullA's results comment on #4427.

**Next.** None from this.
