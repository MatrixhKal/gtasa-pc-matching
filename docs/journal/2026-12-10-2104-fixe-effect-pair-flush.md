# 2026-12-10: CScriptedEffectPair::Flush resets both partner tasks (fixE, #4427)

**Done.** `CScriptedEffectPair::Flush` reset `m_iPartnerTask1` twice and never `m_iPartnerTask2`. The second store is
`m_iPartnerTask2` now (bugInv's row 15). This is hardening: zsrv approved it although the stock game can't reach it.

**Learned.** Nothing calls `CScriptedEffectPairs::AddPair`, on PC or on Android. So every effect's `m_iNoOfPairs` stays 0,
and `CTaskComplexUsePairedAttractor::SeekPartnership`'s pair loop never runs (fixC's probe there never fired, and neither
did fixE's in 119 missions). Code that added pairs and flushed them for reuse kept a stale partner task in the second
half.

**Checked.** The i386 Linux port builds; CI's gates.
