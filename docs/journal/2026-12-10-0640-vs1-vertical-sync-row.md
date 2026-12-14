# 2026-12-10: Display Setup's Vertical Sync row (vs1, #5486)

**Done.** The user asked (2026-12-10) for vertical sync to move into the settings menu, where the Widescreen row was.
Display Setup > Advanced has a **Vertical Sync** row (On/Off, default On) in PC's Widescreen row's old place (#5559
removed that row). It's what #5486 asked for, an in-game setting; #5524 had done it as a settings.ini key only.

- On is #5322's choice (vsync, or MAILBOX above the refresh: never tears). Off is #5524's `AllowTearing=1`: no
  `rwRASTERFLIPWAITVSYNC` in play at any limit and refresh (Vulkan IMMEDIATE, else MAILBOX, FIFO_RELAXED, FIFO; GL swap
  interval 0; Metal `displaySyncEnabled` NO; D3D9 `D3DPRESENT_INTERVAL_IMMEDIATE`).
- `Frontend_PC.cpp`: `GetVerticalSync` reads `AllowTearing` once, `SetVerticalSync` writes it (row toggle,
  `MENUOPT_ONOFF_VSYNC`, appended to the enum). `Frontend.cpp` draws FEM_ON / FEM_OFF. `Menus.cpp`: the row, label
  `FED_VSY`. Display Setup's Restore Defaults sets it On; not in `SetDefaultPreferences`, which `CMenuManager`'s
  constructor calls during static initialisation, before settings.ini's map exists (that crashed the first build).
- `PlayFlipFlags` (`osw_linux.cpp`, `osw.cpp`) asks `GetVerticalSync` at every flip, so a change shows at the next frame.
  The renderers already followed the flags at each present (the loading screens switch them), so nothing there changed.
- `FED_VSY` in all five languages: sa_data_files#8, merged; `datafiles/sources` moved to it.

**Decided.**
- **Saved in settings.ini / the registry**, as `AllowTearing` (1 = Off). Older files work unchanged (an existing
  `AllowTearing=1` is Off), the Frame Limiter's extra limits live there too, and gta_sa.set keeps PC's 2900 bytes.
  Not the ignored Widescreen byte: a PC-saved gta_sa.set has PC's 0 or 1 there, which would turn vsync off for anyone
  who had PC's widescreen off, and the key would still be needed for older settings.
- **`$GTASA_PORT_VSYNC`:** `1` stays as a test override (plain vsync, never MAILBOX, whatever the row says), since the
  menu has no such choice; `0` is gone, as it's the row's Off.

**Checked** (the x86-64 port; private Xvfb 1024x768, 60 Hz; llvmpipe GL ES and lavapipe Vulkan; isolated HOME, XDG
folders and GTASA_USER_DIR, bwrap without /dev/input and udev; keys through `GTASA_PORT_TEST_PAD`):
- Vulkan, fresh user folder: `AllowTearing=0` written; in play `the flip in play, frame limit 30, refresh 60 Hz: vsync`,
  `present mode FIFO_RELAXED`. Pause menu > Display Setup > Advanced, Return on Vertical Sync: at once `no vsync
  (Vertical Sync off)`, `present mode IMMEDIATE`, new swapchain, `AllowTearing=1`; Return again: `vsync`,
  `FIFO_RELAXED`, `AllowTearing=0`.
- GL: the same toggles give `swap interval 0` / `1` at once (Xvfb's GLX refuses either, "not supported", but the
  request follows the row).
- Restart with `AllowTearing=1`: the row shows OFF and the first flip in play is `no vsync`. Display Setup > Restore
  Defaults: `AllowTearing=0`.
- Not run: Metal, and the Windows exes' D3D9, GL and Vulkan. Their present paths are the ones the loading screens
  already switch every load (Metal's `displaySyncEnabled` per frame, D3D9's reset, WGL's interval per swap).
