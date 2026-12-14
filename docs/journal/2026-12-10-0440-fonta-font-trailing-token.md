# 2026-12-10: a string that ends on a token no longer prints its terminator (fontA, #4427)

**Done.** msnSan's sanitizer sweep left one site open: `font.cpp:159`, index 224 of `CFontSize::x[209]`, from ZERO2's
HUD counter label "FUEL ~1~" (`ZER2_28`, drawn by `CHud::DrawMissionTimers` with no number put in). The label ends on a
token. `CFont::RenderFontBuffer` parses the token, which leaves it on the string's terminator, and then goes on as if
that were a character: `0 - ' '` is 224. The counters' style is `FO_FONT_STYLE_SPACEAGE` (font2 with the letters-only
sub-font), and `FindSubFontCharacter` leaves 224 as it is, so `PrintChar` reads `Size[0].x[224]` (past the 209 widths:
it's `Size[1].x[14]`, 12) and draws cell 224 after the label. With the bank and standard fonts' 12.8 tall rows that
cell's V is 1.096 to 1.156, past the texture; `CHud::Draw` sets `rwRENDERSTATETEXTUREADDRESS` to clamp, so it samples
font2's last texel row, which is transparent there. So ZERO2's label looks the same with or without it. Its width
isn't touched: `GetStringWidth` and `ProcessCurrentString` skip tokens, and the x the stray character advances is
thrown away at the string's end. With the heading style (font1 with the standard sub-font) the same thing reads
`Size[1].x[224]`, 14 bytes past `CFont::Size`, and font1's last row has white texels in the cell's first quarter
(texels 0 to 7), which draws a white bar. RenderFontBuffer now stops at the terminator when no button token is pending, as Android's does
(`*pBufferPosn != '\0'`). A string that ends on a button token still draws its button.

**Checked.** GL port (i386, llvmpipe) on a private Xvfb, ZERO2 from fpsF's save through the hook, exact 30 fps steps,
with and without the fix, at 1920x1080 and 800x600: the counter label's pixels are identical in each pair. A scratch
string "TOKEN~w~" drawn in the four styles shows the heading style's white bar before the fix and nothing after.

**Learned.** Of the 16,588 American texts, 167 end on a token: 126 on `~1~` (filled in before drawing, except this
counter label), 20 on button tokens (drawn as the button, unchanged), 17 on `~k~` control names (replaced by
the key's name before drawing), and 4 on colour tokens (`~s~`, `~w~`).
