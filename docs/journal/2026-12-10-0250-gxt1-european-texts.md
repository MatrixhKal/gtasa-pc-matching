# 2026-12-10: the European texts (french, german, italian) as sources, and GOODBOY in all five (gxt1, #5562)

**Done.**

- **The files:** the user's European PC 1.0 release (its installer's `data3.cab`; the same installer's american and
  spanish are the US files byte for byte). `tools/gxt.py` decompiles them and compiles them back byte for byte with no
  change to the tool:
  - french `fc9df5d4…`
  - german `1de67ca9…`
  - italian `a109b0cb…`

  Every letter goes through the font table (é à è ü ä ß ö ç ù ê ì ò ô È â î û Ü Ä Ö ï Ì Ù À ó ñ á Ô Ò É Ç), with no
  `\xNN` escape anywhere.
- **sa_data_files:**
  - #6 is the base addition, tagged `pc-1.0-text-eu`, with `text/originals.sha256` listing all five.
  - #7 moves each `additions.txt` into its MAIN in the game's own style. French writes the space before `:` and `!`
    as `_` and puts `$` after the number with no space (`50$`). German writes `$50`. Italian writes `50 $`.
- **sa_modern (#5563):**
  - `datafiles/text-base-commit` holds one line per base: `<commit> <tag> <languages>`.
  - `--check` builds each base's languages at that base's commit. The European base came after GOODBOY, so its
    american and spanish aren't 1.0's.
  - `--stage` ships all five files.
  - The release readmes now say the text folder has all five languages.
  - `test_gxt.py` also round-trips the European files when `$GTASA_EU_TEXT` names their folder.
- **Checked in game:** headless x86-64 port, as before, with `LANG` set to fr, de and it. Each language loads
  (`m_PrefsLanguage` 1, 2 and 3), and the message changes from the English fallback to the language's own text.
  Images are in #5562.

**Decided.** A text base is a commit and a tag per set of languages. The European texts are in sa_data_files with the
rest, by the coordinator's request.
