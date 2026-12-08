# 2026-12-05: (nixA) the Xvfb nix shell builds the i386 port; Vulkan on a GPU under Xvfb documented

#4848's investigation (vkA, the i386 port's Vulkan renderer on RADV under Xvfb) hit three problems with how the port is
run. None of them was in the game. This entry fixes the first and documents the other two.

## Done

- **`nix/linux-port-shell.nix --arg withXvfb true` builds the i386 port again.** `pkgs.xorg-server` (x86-64) was one of
  the shell's `nativeBuildInputs`, and it propagates the build machine's libglvnd. In the i686 shell that put the x86-64
  libglvnd's `lib/` into `NIX_LDFLAGS` and its `-dev` into `PKG_CONFIG_PATH`, ahead of the i686 one:
  `pkg-config --variable=libdir glesv2` named the 64-bit copy, and the link failed with "file in wrong format". (lxa
  and rv9 hit this on 2026-12-01 and worked around it by building in the plain shell.) Now Xvfb, xdotool, xwininfo and
  xprop go onto `PATH` through the shellHook only, in the i686, x86-64 and aarch64 shells alike. pkg-config now names
  the i686 libglvnd.
- **docs/linux-port.md, Vulkan:** a GPU driver under the nix exe needs the shell's own Mesa ICD (`VK_DRIVER_FILES=
  ${VK_DRIVER_FILES%/*}/radeon_icd.i686.json`), and Xvfb needs `MESA_VK_WSI_DEBUG=sw`. The build section says the Xvfb
  shell builds too.

## Verified

- Built in `--arg withXvfb true` with the docs' commands (`cmake -S port/linux -B build/linux-xvfb
  -DGTASA_PORT_VULKAN=on && cmake --build ... -- -k`): GL ES 2 and Vulkan found, and `gta_sa` linked as an i386 PIE.
- A smoke test on the shell's own Xvfb, on display :298, started for the test and killed by its PID afterwards:
  - `--diagnose` on RADV ran.
  - The Vulkan render check passed on lavapipe.
  - On the shell's RADV (RX 5700) it failed without `MESA_VK_WSI_DEBUG=sw` ("no Vulkan 1.3 device with push
    descriptors that draws to the window") and passed with it.
  - The system's `/usr/share/vulkan/icd.d/radeon_icd.i686.json` couldn't load: "libLLVM.so.23.1: cannot open shared
    object file". The nix glibc's loader doesn't search `/usr/lib`.
  - The game itself ran 45 s on RADV with the software present. Frames 300 and 900 drew the EAX and Rockstar splash
    screens.
- build.py `matches`; the shell file and docs only, so the matching build is untouched.

## Next

- Nothing here. #4848 itself stays open: vkA couldn't reproduce it (see its comment there).
