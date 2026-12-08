# 2026-12-08: a cutscene's subtitles show after a focus change (focB, #4427)

The user tested #5541 and #5542 on the x86-64 Linux build (main at 09371b233, Vulkan): "cutscenes fix looks better, but
the subtitles just don't work after coming back".

**Done.**

- **Reproduced headless** with focA's kit: the x86-64 SDL2 port, Vulkan on lavapipe, OpenAL Soft's wave backend, a
  private Xvfb, and the host's pads hidden with bwrap. A new game's intro was played, with 10 s away 8 s into its first
  cutscene. A scratch logger wrote, each frame: the cutscene's text index, `CMessages::BriefMessages[0]`,
  `CHud::m_Message`, the menu's `m_field33` and `m_field5c`, and a count of the frames `CHud::DrawSubtitles` drew a
  line in.
- **Cause.** The subtitles' timing was right throughout. Each line was queued at its cutscene time
  (`ms_iTextStartTime`), and `CHud::m_Message` was set and cleared on time. But the window's return calls
  `CGame::InitAfterLostFocus`, which asks for the pause menu (`m_field33`). `CGame::Process` doesn't run the menu while
  a cutscene is processing, so the request waits until the script is done with its cutscenes. All that time
  `CHud::Draw` returns at once (`|| FrontEndMenuManager.m_field33`), and that is where `DrawSubtitles` is called, as
  `CTheScripts::bDrawSubtitlesBeforeFade` is true by default. In the intro, `m_field33` stayed set to the end of the
  second cutscene, 80 s later.

  | 10 s away at 8 s into INTRO1's first cutscene | `m_field33` after the return | frames with a subtitle drawn: at the return, at the end of the second cutscene |
  |---|---|---|
  | before | 1 until the end of both cutscenes | 149, **149** (none after the return) |
  | after | 0 | 149, 1,337 (every line drawn on time) |

- **Not a regression from #5541.** `InitAfterLostFocus`, `m_field33` and `CHud::Draw` are untouched by #5541 and
  #5542. Before #5541 (2052205f9) the port also didn't skip, so it hid the subtitles in the same way. That was
  checked by reading the code, not by a run. The cutscene was then also 10 s ahead of its audio, which hid this.
- **PC.** It skips the cutscene in the first frame back (`bWindowActive`), so there were no subtitles to lose. The
  menu request still waits for the script's cutscene clear and opens the pause menu then. The closest case, a
  cutscene played on after a return, can't happen on PC.
- **Fix.** `InitAfterLostFocus` doesn't ask for the pause menu while a cutscene is processing
  (`!CCutsceneMgr::IsCutsceneProcessing()`, the same gate `CGame::Process` puts on the menu). The player is back,
  watching the cutscene, and play goes on after it with no menu. A return outside a cutscene still opens the menu.
  Measured in play: 10 s away, then back, gives `m_field33` and the menu on the next frame with the user pause, as
  before. Shared by Windows (`WM_SETFOCUS`) and the ports.

**Learned.** `m_field33` hides the whole HUD (`CHud::Draw`) for as long as it waits, not only the subtitles. Before,
one alt-tab during a mission's cutscene chain hid the HUD until the chain ended.

**Next.** Nothing.
