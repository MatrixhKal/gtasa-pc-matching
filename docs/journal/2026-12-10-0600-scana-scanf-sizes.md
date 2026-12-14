# 2026-12-10: the data loaders' two scanf writes past a byte (scanA, #4427)

**Done.** scanA built the Linux port's game units (i386, x86-64 and arm64) with `-Wformat -Wformat=2
-Wformat-signedness -Wformat-pedantic` and collected every format warning in `src/`. Two scanf conversions wrote more
than their destination holds, both in `FileLoader_overlay.cpp`: object.dat's last `%d` straight into
`CObjectInfo::m_produceSparks` (a byte; objA found it), and a text 2dfx interior's type `%d` straight into
`CInteriorAttr::m_type` (a byte; the comment said so). Each `%d` wrote 4 bytes: the object's tail padding on x86 and
x64, the interior's next three members (all set again below). They're read into an `int32` now and the low byte
assigned, PC's value.

**Learned.**
- Nothing else in `src/` reads or writes the wrong size through a format: every other warning is signedness only (a
  `%d` with a `UInt32`, a `%x` into an `int32`: the same bits) or a `%s` into `PathName`, an array of pointers big
  enough. The three architectures give the same 51 warnings (the game's types are fixed-width).
- nixpkgs' clang wrapper builds with `_FORTIFY_SOURCE=3`, and glibc's fortified `printf`/`sprintf` inlines carry no
  format attribute under clang, so the nix shell's build never checks a printf-family call's arguments: the scan
  needs `NIX_HARDENING_ENABLE` without `fortify`/`fortify3`.

**Checked.** A scratch build of the i386 headless port before and after, into a new game on PC 1.0's data (the
user's install, whose 269 text files match sa_data_files' `pc-1.0` sha256s): the 160 loaded `CObjectInfo`s and the
97 text 2dfx interiors are identical field for field, and every sscanf of the load (77,736 calls) gives the same values.
