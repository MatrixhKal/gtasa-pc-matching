# 2026-12-07: the menu's resolution kept by its size across mode lists (setA, #4427)

**Done.** setA checked `gta_sa.set` across the builds, as saveA/saveB checked the saves (#4427). The file is PC's
2,900 bytes on every build: each field is written on its own with a fixed-width type (`int32`, `RwInt32`, `uint32`,
`float`, `bool`, `int8`), and `CControllerConfig` is 8 bytes (static_assert since #4468). The offsets, read from the
i386, x86-64 and arm64 builds, are the ones PC 1.0's `CMenuManager::SaveSettings` (57c660) and
`CControllerConfigManager::SaveSettings` (52d200) write. The 32-bit and 64-bit Windows exes write the same bytes
(w64A's runs). PC's own file, the Windows exes' files and each Linux build's files load into the same state on every
Linux build, field for field, and save back byte for byte. The one exception is the menu's resolution.

That resolution is a number in the mode list (`m_PrefsResolution`), and the list is the display's. A PC file's 51
(D3D9's list, with 16-bit modes) is past the end of the port's list, so the port starts in 800x600. The Windows exe's
17 is 1600x1200 in a 4K desktop's list. A port list with two sizes more (another display, an SDL that reports another
mode) moved the port's own 1280x1024 (7) to 1280x800.

**Fixed** (`osw_linux.cpp`, the ports' only): settings.ini's `[GTA:San Andreas]` `VideoMode` keeps the mode's size,
written whenever a mode is set. The selection window (with or without its window) takes the menu's number while it is
still that size, else that size's number in the list, else 800x600x32. With no saved size it takes the number as before.
Checked on the headless i386 build with the window layer's list replaced for the test:

| case | before | after |
| --- | --- | --- |
| the port at 1280x1024 (7 in list A), then list B (two sizes more) | 1280x800 (7) | 1280x1024 (9) |
| the port at 1920x1080 on a 4K desktop's list, then PC's file (17) copied over | 1600x1200 (17) | 1920x1080 (19) |
| the port at 1280x1024, then a 4-size list holding it | 800x600 | 1280x1024 (3) |
| the port at 1920x1080, then a 4-size list without it | 800x600 | 800x600 |
| PC's file with no size saved yet | 1600x1200 (17) | 1600x1200 (17), as before |

**Decided.** gta_sa.set keeps PC's layout and its number: PC reads the file, and PC's psSelectDevice takes the number as
it is, so the size goes in the port's own settings file, as the frame limit and FXAA do. The Windows exes are left
alone: their mode list is D3D9's, the same as PC's on the same machine.

**Next.** setA's results comment on #4427 has the full layout table and the round-trip matrix.
