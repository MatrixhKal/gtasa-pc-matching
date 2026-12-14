# 2026-12-10: the keyboard layout is read on Wayland too (rev3, #4427, after #5497)

rev3 reviewed zsrv's pull requests merged since 2026-12-07 for changes to other callers, readers and existing players'
files (the results are on #4427). This is the one regression it proved.

**Done.** #5497 made the ports' default bindings follow the keyboard layout (`PortWindowKeyboardLayout` in
`window_sdl2.cpp`, read by `InitialiseLanguage`), where they had followed the locale. It was checked on X11. On SDL's
Wayland driver (sdl2-compat 2.32.72 over SDL 3.4.16, the nix shell's; SDL 3 prefers Wayland), the seat's keymap comes
as a `wl_keyboard` event that SDL reads only when the events are pumped, and `InitialiseLanguage` runs after
`SDL_Init` but before the first pump. There every key reads as SDL's default US layout.

**Measured.** A nested headless sway 1.12 in a private runtime directory, with a virtual keyboard client giving each
layout's XKB keymap, and the x86-64 port (SDL window, null renderer and audio) on SDL's Wayland driver, `LANG=fr_FR`,
a fresh user folder, `GTASA_PORT_TRACE`'s line for the four keys (Q, Y, minus, semicolon):

| keyboard | main | with the pump |
|---|---|---|
| fr (AZERTY) | `0x71 0x79 0x2d 0x3b`: English's defaults | `0x61 0x79 0x29 0x6d`: French's |
| de (QWERTZ) | `0x71 0x79 0x2d 0x3b`: English's | `0x71 0x7a 0xdf 0xf6`: German's |
| us | `0x71 0x79 0x2d 0x3b` | the same; `gta_sa.set` identical |

The new `gta_sa.set` differs from main's in 9 bytes for fr (Q and A, W and Z, the sub-missions key 2 and é) and 2 for
de (Y and Z). A probe of SDL alone gave the same: US right after `SDL_Init`, the layout's own after one
`SDL_PumpEvents` (one `SDL_KEYMAPCHANGED` queued), in 3 of 3 runs for each layout. So on Wayland, since #5497, every
keyboard got English's defaults: a French desktop on AZERTY, which had French's from its locale before, walked on
the keys labelled W and A.

**The change.** `PortWindowKeyboardLayout` pumps the events once before it reads the keys. The events it queues stay
for `PortWindowPollEvent`. X11 and macOS read their keymaps at `SDL_Init`, so a pump there only takes in events that
were already due.

**Next.** None from this. #5498's AZERTY number row is PC's by design (an existing port `gta_sa.set` with a digit bound
on that row no longer matches the key); #5511's UTF-8 code page wants a check on real Windows (`MapVirtualKeyA`'s
characters past 127). Both are on #4427.
