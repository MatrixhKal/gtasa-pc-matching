# 2026-12-07: sa_modern keeps only what the Windows, Linux and macOS builds need

**Done** (slim1, the user's decision after the split: "on the sa_modern we should get rid of anything not needed for
the windows, linux and macos port, so asm/ link/ can go, we should also remove all the ifdef gta_fixes and gta_port as
those should all be included by default now"; NONMATCHING too, "all the code matches now"):

- `unifdef -DGTA_FIXES -DGTA_PORT -DNONMATCHING` over every file of `src/` and `port/` that names them (276 files).
  unifdef left the conditions that `&&` a switch with something else; those were reduced by hand to the other part:
  `defined(GTA_PORT) && defined(__GNUC__)` (AESmoothFadeThread.cpp, 7 sites), `defined(GTA_PORT) && defined(_WIN64)`
  (CustomCarEnvMapPipeline.cpp 6, osw.cpp 3, d3d9vertexshader.c 1), `defined(GTA_FIXES) && defined(PLATFORM_LINUX)`
  (World.cpp 1), and StencilShadows.cpp's `(defined(GTA_PORT) && defined(__GNUC__)) || defined(__clang__)` /
  `#elif defined(GTA_PORT) && defined(_MSC_VER)` to `defined(__GNUC__) || defined(__clang__)` / `#elif
  defined(_MSC_VER)`. The build files no longer define any of the three (CMake's GTASA_FIXES option, modern.py's
  `--fixes`/`--port` and `-DNONMATCHING`, ide/vs2025's defines, port/linux/tools' dslevels and eaxtail).
- RenderWare's three x87 `.asm` files (baprocfp, x86matml, x86matvc) and their headers went: with GTA_PORT always on,
  d3d9device.c hands RenderWare its C multiplies, and nothing else names them.
- Removed: `asm/`, `link/`, the matching tools (build.py, link7.py, try-func, securom, postlink, count-windows,
  check-relocation, dual, vc10, vc6-inline, report and its workflow, gen-ide, find-rewritten...), capstone, ide/vs2002,
  vs2005, vs2010, ide/pch and matching.targets, ide/vs2025's Matching configuration, docs/decompiling.md,
  docs/symptoms/, docs/workflow.md, docs/contributing-with-agents.md, docs/steam.md, ROADMAP.md and the match-chunk
  skill. The journal stays, history included.
- `modern.py --link` stands alone: every clang object in any order, libjpeg/libpng/zlib as archives
  (libsource.py, slimmed), the resources from VC7's rc.exe itself, no HASP4. Outputs: `build/modern(-opt)`,
  `build/modern-x64-(link|opt)`.
- CI: verify.yml's `gates` is now every platform's build (Windows x86 on Linux, Windows x64 on a Windows runner,
  linux-port.yml and macos-port.yml called as reusable workflows, the scripts' check). release.yml no longer runs the
  matching build or the progress report.

**Learned:** every sa_modern build already defined NONMATCHING (CMake, modern.py, ide/vs2025's Normal), and the
32-bit release already built with GTA_PORT and GTA_FIXES, so the code every shipped build compiled is unchanged.

**Next:** upstream merges (`git fetch upstream && git merge upstream/main`) conflict where upstream changes code
whose `#else` arm (the original's text) is gone here: resolve by carrying the change into sa_modern's form. Changes to
upstream's matching-only files are modify/delete conflicts, resolved by `git rm`.
