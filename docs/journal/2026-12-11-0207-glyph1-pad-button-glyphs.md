# 2026-12-11: the prompts draw the pad's own button glyphs (glyph1, #5634, #4427)

The owner made glyphs a requirement for #5634: Xbox, PlayStation, Switch and generic pads get their own buttons in
the prompts. All platforms read pads through SDL's game controllers since #5639.

**Done.**

- **`pads.h`: `PortPadFamily`.** SDL_GameControllerGetType gives one of:
  - Xbox 360, Xbox One/Series;
  - PS3, PS4, PS5;
  - Switch (Pro and a Joy-Con pair), a single Joy-Con;
  - generic, for anything else (Luna, Stadia and Shield count as generic).
  The headless build stubs it.
- **`pads.h`: `PortPadButtonOf`.** A DirectInput-numbered button goes back through the PlayStation 2 adapter layout
  to SDL's button. On a Nintendo pad that's the button labelled A/B/X/Y, by SDL_HINT_GAMECONTROLLER_USE_BUTTON_LABELS.
- **`src/Game/Renderer/PadGlyphs.cpp`.**
  - The device last used, from CPad::UpdatePads: a pad button, a stick or trigger past half, or the POV, against a
    key, a mouse button or the mouse moved.
  - Glyph tokens, `~` + `0x80`+glyph + `~`, three characters like PC's PS2 tokens.
  - Stick-direction glyphs for the moves PC has no joypad binding for (GO_LEFT, VEHICLE_STEER_UP, the turret, the
    first-person look).
  - The drawing.
- **The prompts.** `GetGxtStringOfCommandKeys` returns the glyph while the pad was used last, and PC's chain
  otherwise.
- **Controller Setup.** `GetControllerSettingTextWithOrderNumber` shows the joypad column as glyphs while the first
  pad is a game controller.
- **`CFont`.**
  - `ParseToken` sets `PS2Symbol` past `FO_MAX_PS2_SYMBOLS` for a glyph.
  - `PrintChar` draws it in PC's PS2-symbol box, square: its width is divided by Widescreen's 2D x scale (#5554).
    The text so far is flushed first, so it doesn't land on the glyph.
  - `RenderFontBuffer` steps past it.
  - `GetStringWidth` counts it, so lines wrap and help boxes fit.
- **The art.** `tools/pad-glyphs.py` (Pillow) draws every glyph from shapes and a stroke font of its own. It writes
  `assets/models/padbtns.txd`: PC's TXD format, D3D9 A8R8G8B8, a full mip chain, 8 textures of 512 x 256 (one per
  family, 64-pixel cells). `release.yml` puts `assets/` in every archive (`models/padbtns.txd`) and checks it's there.
  Without the file, PC's names stay, and the log says so.

**Learned.**

- PC's own default joypad bindings put enter/exit on JOY4 (SDL's Y, the top button) and fire on JOY1 (SDL's B).
  The first mock-up had B for enter/exit; it's Y.
- Pillow's ImageDraw writes a translucent fill's alpha into the pixels instead of blending it. The Xbox 360 buttons'
  gloss cut a hole in them in the first sheets (the owner saw it); it's blended on its own layer now.
- sdl2-compat 2.32 (SDL 3) reports every virtual joystick as SDL_CONTROLLER_TYPE_VIRTUAL, whatever vendor and product
  it's given. So the families can't be faked through SDL on this machine. The captures forced the family with a
  test-only hook (not committed) and set the IDs as well.

**Decided.**

- The TXD lives in sa_modern (assets/), not sa_data_files. That repository is PC's text files and fixes to them (its
  README: "Only text files are here"). The TXD is new art, made by a tool here, so it sits next to its generator and
  changes in the same pull request.
- Help messages are expanded when they're set, as PC does. A help box already showing keeps its form until the next
  one; mission texts are expanded every frame and switch at once.

**Next.** The owner tests the draft (#5645): the look of the sets, and a real pad of each kind on Windows, Linux and
macOS. Words for the buttons in the GXT texts (the issue's "Cross", "Circle"...) aren't done: PC's names stay the
fallback.
