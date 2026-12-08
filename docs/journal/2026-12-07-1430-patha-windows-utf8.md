# 2026-12-07: the Windows exes' ANSI code page is UTF-8 (pathA, #4427)

Part of #4427: paths and the user folder, pathA. The other cases are in pathA's results comment on #4427.

**Done.** Read what the Windows exes (#5484, `tools/windows.py` and `ide/vs2025`) do with paths. The VS project has
`CharacterSet` NotSet (no `UNICODE`), the link has no manifest input, and the game calls only A functions: the
registry's "Shell Folders\Personal" by `RegQueryValueExA` (`InitUserDirectories`), `CreateFileA`/`CreateDirectoryA`,
`FindFirstFileA` (the user tracks' scan), the CRT's `fopen`, `_chdir` and `_getcwd`. Windows reads those in the
process's ANSI code page, the system's on PC (1252 on a Western Windows). Then a probe (scratch, MinGW, x64) that
makes exactly those calls for the user folder was built twice, without and with a manifest of `activeCodePage` UTF-8,
and run under Wine 11.0 (nix's wine-wow64, a private prefix and Xvfb) with LANG=en_US.UTF-8 (ACP 1252) and the
documents folder `C:\users\Дмитрий\Documents`.

**Learned.**

| | without the manifest (PC's) | with it |
|---|---|---|
| `GetACP` | 1252 | 65001 |
| "Personal" through `RegQueryValueExA` | `C:\users\???????\Documents` | `C:\users\Дмитрий\Documents` (UTF-8) |
| `CreateDirectoryA` of the user folder | fails, error 123 (invalid name: '?') | Wine: fails, error 3; its A file calls don't take the UTF-8 code page yet |
| a save's `fopen` by its full path | fails | fails under Wine (as above) |
| `gta_sa.set` after `_chdir` to the user folder | `_chdir` fails, the file is written in the current folder (the game's folder in the game) | the same under Wine |

So on PC a user name, documents folder, install folder or user track named outside the system's code page has its
letters turned into '?': no folder, no saves, the settings and `stats.html` in the game's folder (as the Linux port did
with a backslash, pathA's port pull request), the user tracks missing. Microsoft's documentation has Windows 10 1903
and later read every A function's strings (files, registry, CRT) as UTF-8 under `activeCodePage` UTF-8; Wine 11.0 does
that for `GetACP` and the registry only. The ports already pass UTF-8 through (the Linux runs of pathA's other entries).

**Decided.** `src/Game/win/gta_sa.manifest` with `activeCodePage` UTF-8, merged into the exe's manifest by link: the
VS project's `Manifest` `AdditionalManifestFiles`, which `tools/windows.py` reads and passes as `/MANIFEST:EMBED
/MANIFESTINPUT`. link keeps its own UAC part (asInvoker). verify.yml's Windows job reads the embedded manifest back
with the SDK's mt.exe and fails without the code page. The code that converts from the ANSI code page
(`usertracks_ffmpeg.cpp`'s path for FFmpeg, the shortcut and movie paths' `MultiByteToWideChar(CP_ACP)`) stays right, as
it follows the code page. Older Windows ignore the setting and keep PC's behaviour. The paths' buffers are pathA's
buffers pull request: UTF-8 names are longer in bytes.

**Next.** A run of the Windows exe on a real Windows 10/11 with a non-ASCII user name or documents folder.
