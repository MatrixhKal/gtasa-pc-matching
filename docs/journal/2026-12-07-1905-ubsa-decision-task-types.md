# 2026-12-07: CDecision's task types are stored as ints (ubsA, #4427)

Part of #4427: the two UBSan reports that every sanitizer start of the headless port prints (fuzzA saw them on every
start, unrelated to the files it fuzzed). This is the second; `RpWorldUnlock`'s material window is the first, in its own
pull request.

**Done.** Reproduced on the i386 and x86-64 Linux ports, built with clang 21, ASan+UBSan and the null renderer, loading
fpsF's save headless:

    src/Game/Peds/PedIntelligence.cpp:1694:22: runtime error: load of value 4294967295, which is not a valid value
      for type 'const CTaskTypes::eTaskType'
      CDecision::From <- CDecisionMaker::AddDecision <- CDecisionMakerTypesFileLoader::LoadDecisionMaker
      <- LoadDefaultDecisionMaker <- CGame::InitialiseCoreDataAfterRW
    src/Game/Peds/PedIntelligence.cpp:1758:13: the same, in CDecision::HasResponse (the peds' acquaintance scan)

**Learned.** `CDecision::m_tasks` is declared `CTaskTypes::eTaskType[6]`. PC stores -1 in it for an empty choice:
`SetDefault` and the decision files write it, and `Add` and `MakeDecision` test for it. MSVC's enums are ints. But
`eTaskType` has no negative value, so clang and GCC give it an unsigned type, with a range of 0-2047, and -1 is outside
it. Clang already warns that `Add`'s and `MakeDecision`'s `!= -1` tests are "always true"
(-Wtautological-constant-out-of-range-compare). With `-fstrict-enums`, clang folds them that way: in a small copy of
`Add`, `-O3 -fstrict-enums` never finds an empty choice, which would drop the scripts' added responses. Without that
flag, clang and GCC keep the -1 and test it as PC does. Once -1 was in range, a second value showed (UBSan prints a site
once): 7930784, which R_Tough.ped and R_Weak.ped give as event 16's sixth choice. That choice has a chance of 0 from every
event source, so it is never picked. So it's harmless as built (class (b): undefined behaviour PC's MSVC tolerated), but
a flag or compiler that uses the enum's range would break `Add`.

**Decided.** Store the choices as ints, which hold every value PC puts there, and drop the casts to `eTaskType` in
`SetDefault`, `Set` and `Add`. Adding a -1 value to `eTaskType` was tried first, and the report went away. But it
left the files' 7930784 outside the range, and it changed a type that the whole game uses. The member keeps PC's size
and offsets. `CDecisionSimple`'s choices stay `eTaskType`: they only take tasks that `MakeDecision` picked. The
7930784 in the data is left as it is (it changes nothing; data fixes belong to #5055 at the file level).

**Checked.** Release builds (clang 21, RelWithDebInfo), i386 and x86-64, of main and of this change: the 98 units that
include PedIntelligence.h compile to the same code (every .text section and relocation). The two -1 warnings are gone.
The sanitizer builds no longer print either report on either architecture, and the other reports are as before. A
headless run of each loads the save and plays as before.
