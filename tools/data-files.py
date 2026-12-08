#!/usr/bin/env python3
"""Checks and stages the game's text data files with their fixes, for the releases.

usage: data-files.py --check
       data-files.py --stage DIR
       data-files.py --fixes

The files are Almamu/sa_data_files (submodule datafiles/sources): every text file of PC 1.0's install (data/**/*.dat,
*.ide, *.ipl, handling.cfg, the zones, the decision makers, models/effects.fxp, stream.ini...) as the base, tagged
pc-1.0, with one commit per fix on top. datafiles/base-commit names the base. Run
`git submodule update --init datafiles/sources` first.

- --check: the base still is PC 1.0's files: at datafiles/base-commit, the sha256 of every file its originals.sha256
  lists has to be the one listed there, and every file of the base but the repository's own (README.md,
  .gitattributes, originals.sha256) has to be listed; the tag pc-1.0, when there, has to be that commit, and the
  checked-out commit has to have it in its history. Cheap: git's objects only, no game file, no checkout of the base.
- --stage DIR: copies the checked-out commit's files (the fixed ones), each at its own path under DIR as it is in
  the game's folder (DIR/data/maps/..., DIR/models/effects.fxp, DIR/stream.ini), and the readme of the release,
  .github/release/data-files.txt, as DIR/data/README-data-files.txt. Prints what it copied and the commit.
- --fixes: the fixes, the commits after the base in the checked-out history, oldest first ("<sha> <subject>").
"""
import argparse
import hashlib
import os
import shutil
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SOURCES = os.path.join(ROOT, "datafiles", "sources")
BASE_COMMIT = os.path.join(ROOT, "datafiles", "base-commit")
README = os.path.join(ROOT, ".github", "release", "data-files.txt")
BASE_TAG = "pc-1.0"
# the repository's own files, not the game's
OWN = {"README.md", ".gitattributes", "originals.sha256", ".gitmodules", ".github"}


def git(*args, check=True):
    result = subprocess.run(["git", "-C", SOURCES, *args], capture_output=True, check=False)
    if check and result.returncode:
        sys.exit(f"git {' '.join(args)}: {result.stderr.decode(errors='replace').strip()}")
    return result


def base_commit():
    for line in open(BASE_COMMIT, encoding="utf-8"):
        line = line.strip()
        if line and not line.startswith("#"):
            return line
    sys.exit(f"no commit in {BASE_COMMIT}")


def tree_files(rev):
    """The game's files in rev's tree: {path: blob sha}."""
    files = {}
    for line in git("ls-tree", "-r", "-z", rev).stdout.split(b"\0"):
        if not line:
            continue
        meta, path = line.split(b"\t", 1)
        path = path.decode()
        if path.split("/", 1)[0] in OWN:
            continue
        files[path] = meta.split()[2].decode()
    return files


def check_sources():
    if not os.path.exists(os.path.join(SOURCES, ".git")):
        sys.exit("datafiles/sources is empty: git submodule update --init datafiles/sources")


def check():
    check_sources()
    base = base_commit()
    if git("cat-file", "-e", f"{base}^{{commit}}", check=False).returncode:
        sys.exit(f"datafiles/sources has no commit {base} (datafiles/base-commit)")
    tag = git("rev-parse", "-q", "--verify", f"refs/tags/{BASE_TAG}^{{commit}}", check=False).stdout.decode().strip()
    if tag and tag != base:
        sys.exit(f"the tag {BASE_TAG} is {tag}, not datafiles/base-commit's {base}")
    if git("merge-base", "--is-ancestor", base, "HEAD", check=False).returncode:
        sys.exit(f"datafiles/sources' commit hasn't the base {base} in its history")

    listed = {}
    for line in git("show", f"{base}:originals.sha256").stdout.decode().splitlines():
        if line.strip() and not line.startswith("#"):
            digest, path = line.split(None, 1)
            listed[path.strip().lstrip("*")] = digest
    files = tree_files(base)
    errors = []
    for path in sorted(set(files) - set(listed)):
        errors.append(f"{path}: in the base, not in originals.sha256")
    for path in sorted(set(listed) - set(files)):
        errors.append(f"{path}: in originals.sha256, not in the base")
    for path in sorted(set(files) & set(listed)):
        data = git("cat-file", "blob", files[path]).stdout
        if hashlib.sha256(data).hexdigest() != listed[path]:
            errors.append(f"{path}: not PC 1.0's (sha256 {hashlib.sha256(data).hexdigest()})")
    for error in errors:
        print(error)
    if errors:
        print(f"the base {base[:9]} differs from PC 1.0's files: {len(errors)} problems")
        return 1
    print(f"the base {base[:9]} is PC 1.0's {len(files)} text files")
    print("matches")
    return 0


def fixes():
    """[(sha, subject)] of the commits after the base, oldest first."""
    check_sources()
    out = git("log", "--reverse", "--format=%H%x00%s", f"{base_commit()}..HEAD").stdout.decode()
    return [tuple(line.split("\0", 1)) for line in out.splitlines() if line]


def stage(out):
    check_sources()
    files = tree_files("HEAD")
    for path in sorted(files):
        target = os.path.join(out, *path.split("/"))
        os.makedirs(os.path.dirname(target), exist_ok=True)
        with open(target, "wb") as f:
            f.write(git("cat-file", "blob", files[path]).stdout)
    shutil.copyfile(README, os.path.join(out, "data", "README-data-files.txt"))
    head = git("rev-parse", "HEAD").stdout.decode().strip()
    print(f"{len(files)} files of sa_data_files {head} ({len(fixes())} fixes) in {out}")
    return 0


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    group = parser.add_mutually_exclusive_group(required=True)
    group.add_argument("--check", action="store_true", help="the base still is PC 1.0's files")
    group.add_argument("--stage", metavar="DIR", help="copy the fixed files under DIR, at their game paths")
    group.add_argument("--fixes", action="store_true", help="list the fixes (commits after the base)")
    args = parser.parse_args()
    if args.check:
        return check()
    if args.stage:
        return stage(args.stage)
    for sha, subject in fixes():
        print(sha, subject)
    return 0


if __name__ == "__main__":
    sys.exit(main())
