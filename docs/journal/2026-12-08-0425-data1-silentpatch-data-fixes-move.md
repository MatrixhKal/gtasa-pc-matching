# 2026-12-08: timecyc.dat's and peds.ide's SilentPatch fixes move from code to the data files (data1, #5544)

#5544 asked whether SilentPatch's fixes that are really data bugs should move to sa_data_files. The user answered:
"Move them to data files".

**Done.**
- Almamu/sa_data_files#2, timecyc.dat:
  - RAINY_COUNTRYSIDE's 8PM line (weather 16, hour 6) had a lone `255` where three ambient values go. It gets `21 21
    21`, the line before's ambient.
  - Every data line (184) gets the missing directional light multiplier, `1.00`.
- Almamu/sa_data_files#3, peds.ide's voice names:
  - WMYSGRD: `VOICE_GEN_WMYSGRAD` becomes `VOICE_GEN_WMYSGRD`.
  - BMYPIMP: `VOICE_GEN_BMYPI` becomes `VOICE_GEN_BYMPI`.
  - SBFYSTR and SWFYSTR get their own voices (`VOICE_GEN_SBFYSTR`, `VOICE_GEN_SWFYSTR`).
- This PR removes the code that worked around them: `CTimeCycle::Initialise`'s default multiplier and short-line
  fallback (#5094), `CAEPedSpeechAudioEntity::GetVoice`'s two spellings, and `CFileLoader::LoadPedObject`'s
  SBFYSTR/SWFYSTR correction. Comments at each say where the fix went. The multiplier's percentage fix stays: that one
  is a code bug.
- It also moves `datafiles/sources` to sa_data_files' main once the user has merged #1-#3. Until then it's a draft, so
  no release ships with neither fix.

**Learned.**
- I checked by dump, headlessly. The x86-64 headless-window port was built twice: main, and this branch. Both had a
  scratch fprintf, not committed, of each timecyc line's 51 parsed values plus the stored multiplier, and of each ped
  model's voice names and resolved voice numbers. Three runs: main with the 1.0 files, this branch with an overlay of
  deps/game holding the two fixed files, and this branch with the 1.0 files.
  - The first two give the same 184 timecyc lines and the same 276 voice pairs. Only the written names differ:
    WMYSGRAD/WMYSGRD and BMYPI/BYMPI.
  - The third shows what the files fix: weather 16 hour 6 read two values off (ambient 255, the sun size from the
    sprite size...), multiplier 0 on every line, WMYSGRD and BMYPIMP with voice -1, SBFYSTR/SWFYSTR with 93/125.
- The multiplier comes out as 0 without the value (in this build): the stack's leftovers, as SilentPatch says. A player's
  own 1.0 timecyc.dat now gets PC's behaviour again. That is the user's choice, since the release ships the fixed file.

**Next.** Once sa_data_files #1-#3 are merged: bump `datafiles/sources` here, mark this ready, and tick #5544.
