# 2026-12-07: the keyboard's language comes from the layout, as PC's does (inpA, #4427)

**Done.** PC sets `m_PrefsKeyboardLanguage` from the keyboard layout's language (`InitialiseLanguage` in osw.cpp,
`GetKeyboardLayout`). `CControllerConfigManager::InitDefaultControlConfiguration` reads it for the default bindings:
- on a French layout, walking is Z, Q, S, D (the AZERTY keys at WASD's places), weapon left is A, the car accelerates
  on Z and steers left on Q, and the sub-missions toggle is `é` (AZERTY's 2 key);
- on a German one, the conversation's yes and the sniper's zoom-in swap Y and Z (QWERTZ).

The key names read it too (German's `^`, French's `²`).

The port took it from the locale (`LC_ALL`, `LC_MESSAGES`, `LANG`), which is the user's language, not the keyboard's.
So an English desktop on an AZERTY keyboard got WASD's defaults: Z, at W's place, didn't walk, and A, at Q's place,
walked left. A French desktop on a QWERTY keyboard got ZQSD's: W didn't walk, and Q walked left.

**Fixed** (port code): `PortWindowKeyboardLayout` (window_sdl2.cpp) tells the layout from the characters at four of a
US keyboard's places (Q, Y, the minus beside 0, the semicolon). `InitialiseLanguage` (osw_linux.cpp) sets the
keyboard's language from it, and from the locale only when there's no keyboard (the headless build). The text's and
the movies' language stay the locale's.

**Checked** on the i386 port with an SDL2 window on a private Xvfb (`setxkbmap` on it), a fresh user folder (no
`gta_sa.set`, so the defaults), fpsF's save, keys held 1 s at the places of US W, A and Q:

| locale, layout | before | after |
| --- | --- | --- |
| en_US, fr | English's: the W place's Z doesn't walk, A at Q's place walks left | French's: Z walks forward, Q walks left |
| fr_FR, us | French's: W doesn't walk, Q walks left | English's: W walks forward, A walks left |
| en_US, de | English's (yes on Y) | German's (yes on Z) |
| fr_FR, fr | French's | French's |

A probe of 13 X layouts gave the four places' characters: fr and be are AZERTY, de and at have ß, ch has ' and ö
(Swiss French é), cz and hu are QWERTZ with other characters, es and latam have ñ, it has ò, pt has ç, ca and gb look
like us.

**Learned.** Windows' layout language and the keys don't always agree: Canadian French is QWERTY but French to
Windows (English's defaults here), and a Belgian Dutch AZERTY layout is Dutch to Windows (French's here). Both were
PC's odd cases: its French defaults on a QWERTY keyboard don't walk.
