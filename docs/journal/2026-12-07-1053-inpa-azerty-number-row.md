# 2026-12-07: AZERTY's number row gives its own characters, as PC's virtual keys do (inpA, #4427)

**Done.** PC's `gtaTranslateKey` gives a key the unshifted character `MapVirtualKeyA` has for it in the layout. On
AZERTY the number row's unshifted characters are `& é " ' ( - è _ ç à`. PC's own French defaults bind `é` (233, the 2
key) to the sub-missions toggle (`InitDefaultControlConfiguration`, `TOGGLE_SUBMISSIONS`), where English's bind `2`.

SDL 3, and so sdl2-compat, gives that row as digits by default (`SDL_KEYCODE_OPTIONS`' `french_numbers`). So the port
read AZERTY's row as `1`-`0`: with French defaults the sub-missions key did nothing, and a `gta_sa.set` from PC that
binds that row's keys didn't match them.

**Fixed** (port code, window_sdl2.cpp): `PortWindowInitialise` asks SDL for `latin_letters` only, the default's other
half, which keeps a non-Latin layout's letter keys as their Latin letters. `TranslateKey` gives a number-row key whose
character is past Latin-1 (`ě`, `š`, `č`... on Czech, `ą`, `č`, `ę`... on Lithuanian) its digit, since the game's codes
stop at 255 and such a key had no code at all: on Lithuanian the whole row was unbindable.

**Checked** on the i386 port with an SDL2 window on a private Xvfb, the keys 1-0 tapped in play, per-frame `CPad` keys:

| layout | before | after |
| --- | --- | --- |
| fr | `1 2 3 4 5 6 7 8 9 0` (French defaults' sub-missions `é` unreachable) | `& é " ' ( - è _ ç à` |
| cz | `1 2 3 4 5 6 7 8 9 0` | `+ 2 3 4 5 6 ý á í é` (PC: `+ ě š č ř ž ý á í é`) |
| lt | no code for any of them (SDL's `ą č ę ė į š ų ū „ “`) | `1 2 3 4 5 6 7 8 9 0` |
| us | `1 2 3 4 5 6 7 8 9 0` | the same |

Lithuanian's "before" is from the SDL probe (the keycodes are past 255, which `TranslateKey` turned into `rsNULL`).
Classic SDL 2 doesn't know the hint and keeps the digits.

**Decided.** A port player on AZERTY with number-row keys bound in an older `gta_sa.set` (as digits) has to bind them
again: those keys now give PC's characters.
