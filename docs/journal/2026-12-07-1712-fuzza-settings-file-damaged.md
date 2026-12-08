# 2026-12-07: a damaged gta_sa.set no longer overruns the radio's tables or leaves menu settings stuck (fuzzA, #4427)

Part of #4427: fuzzing the files the ports read back from the user folder, fuzzA. The other files and their results are
in fuzzA's results comment on #4427.

**Done.** `CMenuManager::LoadSettings` was fuzzed with libFuzzer inside the running i386 and x86-64 ports (clang, ASan
and UBSan, the null renderer). Each input went through `LoadSettings`, the pad bindings' reload, two menu frames on each
settings screen (Audio, Display, Advanced display, Language, User tracks, Controls, Mouse, Joypad, the main menu) and the
user tracks' next track in each play mode. The seeds were setA's real files from PC and the ports, plus 259 files with
one field each set to an edge value (out of its range, NaN, infinities, the type's limits). Before the change: about 87
thousand inputs on x86-64 and 48 thousand on i386, then 20 minutes per build that went on past UBSan reports. With this
change: 70 minutes per build, 408 thousand inputs on x86-64 and 222 thousand on i386, with no finding; coverage had
nearly stopped growing (4176 and 4240 edges).

**Learned.** Once the version and the three check bytes are right, `LoadSettings` applies every value as the file has
it.

| a field PC's menu can't set (i386 and x86-64 alike) | main | this change |
|---|---|---|
| radio station 101-127 | the Audio screen's draw writes `"FEA_R%d"` past `GetRadioStationNameKey`'s 8-byte key (ASan stack-buffer-overflow) | PC's defaults |
| radio station 14-100 or negative | entering Audio Setup starts that station: `StartRadio`, `TrackRadioStation` and `ChooseTracksForStation` index past their tables (ASan global-buffer-overflow, 34 UBSan reports) | PC's defaults |
| FX quality past 0-3 | an invalid `FxQuality_e` (UBSan); the menu shows no text and can't change it | PC's defaults |
| a bool (mouse and joypad inverts, steering, flying, mip maps, media scan, photos) that isn't 0 or 1 | an invalid `bool` load (UBSan, 12 sites in the menu); gcc and clang flip a bool with an exclusive or, so a 2 alternates 2, 3, 2 and the option can't be turned off | PC's defaults |
| a NaN or infinite mouse sensitivity or draw distance | passed to the camera and `CRenderer::SetLodDistanceScale` as it is | PC's defaults |
| the 259 edge files, per build | x86-64: 9 ASan reports and 44 UBSan sites; i386: 2 ASan reports and 16 UBSan sites | no reports from the file |

Two UBSan reports come with every run, the file's or not (`baworld.c:578`, `PedIntelligence.cpp:1694`): they're the
start-up's, not `gta_sa.set`'s.

Of the 149 distinct `gta_sa.set` files with right check bytes that earlier agents' runs left on this machine (PC's
own file, the Windows exes' and the ports'), 133 pass the new check. The 16 others are setA's own out-of-range edge
files.

**Decided.** A file holding a value PC's menu can't have written is taken as damaged, as one with a wrong check byte
is: PC's own defaults path (`SetDefaultPreferences` for the audio, display and controller screens). Only values that
reach a table, an enum, a `bool` or a float that must be a number are checked. Values that only look odd (a volume
or brightness past the slider, the antialiasing level that the ports write as 8 or 16, the resolution) still load as
PC loads them. A file PC wrote loads exactly as before.

**Next.** sa-utrax.dat's causes are in their own pull request.
