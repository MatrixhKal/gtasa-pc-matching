# 2026-12-10: a property's price over its pickup drawn as on 1.0 again (cost1, #5624)

**Done.** The user, on v0.2.3's x86-64 Linux port: "the house cost number doesn't look right, please compare it against
pc 1.0", on a house near the Los Santos beach. A test main.scm (the v1.0 sources, `intro.sc` replaced by a test mission
on a scratch branch of `scm/sources`, compiled with `tools/build-scm.py --rev`, never pushed) puts CJ 5 m south of three
Los Santos properties for sale, facing them, then on the pickup, 12 s each: the Santa Maria Beach house ($30000), the
Verona Beach apartment ($10000) and the house by the airport ($10000). Run on the US 1.0 `gta_sa.exe` under wine (a
scratch prefix and game copy, private Xvfb, bwrap without input devices) and on the x86-64 port (Vulkan on RADV,
1024x768, scratch `HOME`/`XDG_*`/`GTASA_USER_DIR`, the same sandbox), main and the fix.

**Learned.**
- The number is right everywhere: the scripts' prices (`save_houseprice`), `ObjectMessageAmount` (price / 5) and the
  "$%d" text are PC's, and the help text (`PROP_3`) is the same. What differs is how the price is drawn.
- On 1.0 the price over the pickup is a translucent pink that fades with distance, with no outline. On main it's drawn
  from time to time (the Santa Maria house's first seconds, most of the Verona Beach apartment's) dark, opaque and with
  a black outline. `CPickups::RenderPickUpText` sets its colour, scale, style and alignment but not the outline (edge),
  drop shadow, slant and the rest of `CFont::Details`: it prints with whatever the last text left. PC called it at the
  top of `Render2dStuff`, ahead of the HUD; #5573 (ws2) moved it after the HUD, to draw it outside the 4:3 box, so it
  took the settings of the HUD's last text that frame, outline included. v0.2.2 and v0.2.3 have it; v0.2.1 doesn't.

**Decided.** `Render2dStuff` keeps the pickups' text after the HUD (outside the transform, as #5573 needs) but takes a
copy of `CFont::Details` where PC printed it and prints it with that copy, then puts back what the HUD left for the text
after it (`CFont::GetDetails`, declared and now defined, and a new `CFont::SetDetails`). Every font setting it reads is
then PC's. Flushing the font buffer early at PC's place would do it too, but would put the price under the HUD's sprites.
