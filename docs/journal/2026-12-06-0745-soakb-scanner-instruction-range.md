# 2026-12-06: the police scanner's opening line is picked from the three it has (GTA_FIXES, soakB, #4427)

A read past an array in PC's own code, found by soakA's long soak runs of the Linux port (#4427; UBSan reported
`AEPoliceScannerAudioEntity.cpp: index 3 out of bounds for type 'short[3]'`). The matching builds don't define
`GTA_FIXES`, so their bytes are unchanged.

**PC's code.** `CAEPoliceScannerAudioEntity::AddAudioEvent` (4e71e0) pushes 3 and 0 to
`CAEAudioUtility::GetRandomNumberInRange` (4d9c10), which passes `Max + 1` to `CGeneral`'s range, so it returns 0 to 3
with 3 included, and reads `gnCrimeInstructions[3]` (`mov ax, [eax*2+0x8c8160]`). The array is three shorts at
0x8c8160 (0, 5, 8); index 3 is 0x8c8166, two padding bytes before `gnCrimeNumberLookup` (0x8c8168), and they're 0 in
the exe. So on PC one report in four opens with sound 0, `SND_SCRIPT_SCANNER_INSTRUCTIONS_HEAD_TO_A_10`: "head to a
10" half the time, the other two lines a quarter each, and never a garbage id. Elsewhere it's whatever the compiler puts
after the array (the x86-64 clang port also reads a 0 there). Android's code asks for 0 to 2.

**Fix.** Under `GTA_FIXES`, the range is 0 to `AE_PS_NUM_CRIME_INSTRUCTIONS - 1`. It's still one random call, so the
rest of the game's random sequence is unchanged.

**Checked.** See the PR.
