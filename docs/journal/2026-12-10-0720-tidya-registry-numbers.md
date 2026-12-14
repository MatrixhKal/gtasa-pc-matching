# 2026-12-10: Windows settings read as REG_DWORD too (tidyA, #4427)

**Done.** rev4's review of #5535 (#4427 comment 7578351895) found that on Windows a `MouseSmoothing` stored as a
`REG_DWORD` read as 0: `MouseSmoothingSetting` passed the value's bytes to `atoi`, while #5567's `SkipIntro` reader took
a `REG_DWORD` as its number. Checking every reader of our own number settings found a second with the same gap:

| setting | reader | before | now |
|---|---|---|---|
| `MouseSmoothing` (#5535) | `Pad.cpp`'s `MouseSmoothingSetting` | `atoi` only: a DWORD read as 0 (or as the digit its byte happens to be) | both |
| `FrameLimit` (#4932) | `Frontend_PC.cpp`'s `GetFrameLimit` | `atoi` only: a DWORD 60 read as 0 (uncapped) | both |
| `SkipIntro` (#5567) | `loadingscreen.cpp`'s `SkipIntroSetting` | both | both |
| `AllowTearing` (#5524, #5590) | `Frontend_PC.cpp`'s `GetVerticalSync` | both | both |
| `FXAA` (#4941) | `Frontend_PC.cpp`'s `GetFxaaSetting`, `render_null.cpp`'s `ReadFxaaSetting` | both | both |

All five now go through one helper, `ReadRegistryNumber(name, &value)` (osw.cpp; osw_linux.cpp's reads settings.ini's
text with `atoi` as before): a `REG_DWORD` (or a `REG_QWORD`'s low half) is the number, anything else is `atoi` of its
text, and false (value 0) means there's none, where the callers write their default as before. The five copies of the
parse are gone.

Left as they are: `Renderer` (a name, `REG_SZ` only) and `Adapter` (PC's own value, written by PC as a `REG_DWORD` and
read only as one).

**Checked.**
- Wine 11, a private prefix: `reg add` of `MouseSmoothing` DWORD 1, `FrameLimit` DWORD 60, `SkipIntro` DWORD 1,
  `AllowTearing` SZ "1", `FXAA` QWORD 1, plus SZ "20" and DWORD 20; a scratch exe (mingw, x86-64) with osw.cpp's
  `OpenSettingsRegistryKey`/`ReadRegistryValue` and the new helper verbatim. The old `atoi` parse gave 0 for every
  DWORD and the QWORD (DWORD 20 too), the helper the number (1, 60, 1, 1, 1, 20, 20); the strings read the same both
  ways; a missing value is none and 0 both ways.
- The Linux port (i386, nix shell, GL ES and Vulkan) builds; its behaviour is unchanged (settings.ini is text).
- CI `gates`: Windows x86 and x64 compile osw.cpp's helper.
