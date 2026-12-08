# 2026-12-07: a save to a full disk no longer crashes the game (lifeA, #4427)

Part of #4427: the game's lifecycle on the ports, lifeA. The other cases are in lifeA's results comment on #4427.

**Done.** lifeA's scratch build (i386 port, SDL2 window, null renderer, `scene-hook.patch` and a test block that saves
to slot 2 every 60 frames) ran with `RLIMIT_FSIZE` at 150,000 bytes and SIGXFSZ ignored, so the save's third 50 KB
buffer fails with EFBIG as it would with ENOSPC on a full disk. Slot 2 held an older, valid save. Three runs each.

**Learned.**

| build | result |
|---|---|
| main (PC's code) | `free(): double free detected in tcache 2`, SIGABRT in the first save; slot 2 a 150,000-byte file with a bad checksum |
| with this change | no crash: `C_PcSave::SaveSlot` returns `SAVE_NOT_SUCCESS_WRITE_ERR` (2), and again for the next save; the game quits normally (exit 0) |
| with this change and the whole-save change | the same, and slot 2 keeps the old, valid save |

`CGenericGameStorage::SaveWorkBuffer` closes the file when a write fails, then `GenericSave` closes it again on its
way out (`CloseFile(); return false;`). `LoadWorkBuffer` and `GenericLoad` do the same on a failed read. The second
`fclose` of the same `FILE` frees it twice: glibc aborts. MSVC's runtime is no safer with a closed `FILE`.

**Decided.** `CGenericGameStorage::CloseFile` clears `ms_FileHandle` once it has closed it, and does nothing for a
handle already closed. Every path's own error code (`LOAD_NOT_SUCCESS_WRITE_ERR` and the rest) stays as PC sets it.

**Next.** The rest of lifeA's cases.
