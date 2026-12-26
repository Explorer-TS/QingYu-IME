#!/usr/bin/env python3
"""Repair the GNU hash table after the 3.36.7 ORT symbol renames.

The official ONNX Runtime shared library and its Java JNI bridge keep a
`libonnxruntime_official.so` dependency. 3.36.7 renamed three exported symbols
(`OrtGetApiBase`, `OrtSessionOptionsAppendExecutionProvider_CPU`,
`OrtSessionOptionsAppendExecutionProvider_Nnapi`) to avoid symbol interposition
with sherpa's custom `libonnxruntime.so`.

Renaming the strings in `.dynstr`/`.dynsym` is not enough: `.gnu.hash` still
contained the hashes of the old names. Android's linker therefore could not find
`OrtGetApiBasZ` etc., `System.loadLibrary("onnxruntime4j_jni")` failed, and
`ai.onnxruntime.OrtEnvironment` was marked as failed for the whole process
(FireRedPunc, MacBERT and the 4M reranker all use that Java API).

This script recomputes the chain hash and bloom bits for every exported symbol
from the names now present in `.dynsym`. It only handles libraries with a single
GNU hash bucket (the shipped `libonnxruntime_official.so` has nbuckets == 1), so
the bucket index does not need to change.

Usage:
    python3 tools/fix_ort_symbol_hashes.py [--check]

--check only reports what would change and exits non-zero if a fix is needed.
"""
from __future__ import annotations

import struct
import sys
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
LIB_DIR = REPO_ROOT / "app" / "src" / "main" / "lib" / "arm64-v8a"
OFFICIAL = LIB_DIR / "libonnxruntime_official.so"
JNI = LIB_DIR / "libonnxruntime4j_jni.so"
RENAMED = (
    "OrtGetApiBasZ",
    "OrtSessionOptionsAppendExecutionProvider_CPZ",
    "OrtSessionOptionsAppendExecutionProvider_Nnapj",
)


def gnu_hash(name):
    h = 5381
    for c in name.encode("utf-8"):
        h = ((h << 5) + h + c) & 0xFFFFFFFF
    return h


class Elf64:
    def __init__(self, path):
        self.path = Path(path)
        self.data = bytearray(self.path.read_bytes())
        d = self.data
        if d[:4] != b"\x7fELF" or d[4] != 2 or d[5] != 1:
            raise SystemExit("%s: expected a 64-bit little-endian ELF" % self.path)
        shoff = struct.unpack_from("<Q", d, 0x28)[0]
        shentsize, shnum = struct.unpack_from("<HH", d, 0x3A)
        shstrndx = struct.unpack_from("<H", d, 0x3E)[0]
        self.sections = []
        for i in range(shnum):
            off = shoff + i * shentsize
            fields = struct.unpack_from("<IIQQQQIIQQ", d, off)
            self.sections.append({
                "name_off": fields[0], "type": fields[1], "flags": fields[2],
                "addr": fields[3], "offset": fields[4], "size": fields[5],
                "link": fields[6], "info": fields[7], "align": fields[8],
                "entsize": fields[9],
            })
        shstr = self.sections[shstrndx]
        self.section_names = self.table(shstr)
        for sec in self.sections:
            sec["name"] = self.cstring(self.section_names, sec["name_off"])

    def section(self, name):
        for sec in self.sections:
            if sec["name"] == name:
                return sec
        raise KeyError(name)

    def table(self, sec):
        return bytes(self.data[sec["offset"]:sec["offset"] + sec["size"]])

    @staticmethod
    def cstring(table, offset):
        end = table.find(b"\0", offset)
        if end < 0:
            raise ValueError("unterminated string")
        return table[offset:end].decode("utf-8", "replace")

    def dynsym_names(self):
        dynsym = self.section(".dynsym")
        dynstr = self.table(self.section(".dynstr"))
        out = []
        for i in range(dynsym["size"] // 24):
            off = dynsym["offset"] + i * 24
            st_name, _info, _other, shndx = struct.unpack_from("<IBBH", self.data, off)
            out.append((self.cstring(dynstr, st_name) if st_name else "",
                        shndx, off))
        return out


def fix(path, check_only=False):
    elf = Elf64(path)
    gh = elf.section(".gnu.hash")
    base = gh["offset"]
    nbuckets, symoffset, bloom_size, bloom_shift = struct.unpack_from(
        "<IIII", elf.data, base)
    if nbuckets != 1:
        raise SystemExit(
            "%s: .gnu.hash has %d buckets; this script supports nbuckets == 1 only"
            % (path, nbuckets))
    bloom_off = base + 16
    buckets_off = bloom_off + bloom_size * 8
    chain_off = buckets_off + nbuckets * 4
    names = elf.dynsym_names()
    if symoffset >= len(names):
        raise SystemExit("%s: bad gnu hash symoffset" % path)

    changed = []
    missing_bloom = []
    for i in range(symoffset, len(names)):
        name, shndx, _ = names[i]
        if shndx == 0:
            raise SystemExit("%s: undefined symbol in gnu hash chain: %s" % (path, name))
        h = gnu_hash(name)
        pos = chain_off + (i - symoffset) * 4
        old = struct.unpack_from("<I", elf.data, pos)[0]
        new = (h & 0xFFFFFFFE) | (old & 1)
        if old != new:
            changed.append((i, name, old, new))
            if not check_only:
                struct.pack_into("<I", elf.data, pos, new)
        word_pos = bloom_off + ((h // 64) % bloom_size) * 8
        word = struct.unpack_from("<Q", elf.data, word_pos)[0]
        bits = (1 << (h % 64)) | (1 << ((h >> bloom_shift) % 64))
        if (word & bits) != bits:
            missing_bloom.append((name, h))
            if not check_only:
                struct.pack_into("<Q", elf.data, word_pos, word | bits)

    exported = {name for name, shndx, _ in names if shndx != 0}
    for name in RENAMED:
        if name not in exported:
            raise SystemExit("%s: renamed symbol missing: %s" % (path, name))

    if check_only:
        if changed or missing_bloom:
            print("NEEDS FIX: %d stale hash entries, %d bloom-bit updates"
                  % (len(changed), len(missing_bloom)))
            for i, name, old, new in changed:
                print("  symbol %d %s: stored=0x%08x expected=0x%08x" %
                      (i, name, old, new))
            return 1
        print("OK: all %d GNU hash chain entries match current symbol names"
              % (len(names) - symoffset))
        return 0

    if changed or missing_bloom:
        elf.path.write_bytes(bytes(elf.data))
    print("fixed %d stale GNU hash entries and %d bloom-bit updates in %s" %
          (len(changed), len(missing_bloom), path))
    for i, name, old, new in changed:
        print("  symbol %d %s: 0x%08x -> 0x%08x" % (i, name, old, new))
    return 0


def check_jni_dependencies():
    official = Elf64(OFFICIAL)
    jni = Elf64(JNI)
    exported = {name for name, shndx, _ in official.dynsym_names() if shndx != 0}
    missing = []
    for name, shndx, _ in jni.dynsym_names():
        if shndx == 0 and name in RENAMED and name not in exported:
            missing.append(name)
    if missing:
        raise SystemExit("JNI references renamed symbols the official lib lacks: %s"
                         % ", ".join(missing))


def main():
    check_only = "--check" in sys.argv[1:]
    check_jni_dependencies()
    rc = fix(OFFICIAL, check_only=check_only)
    if rc:
        return rc
    if not check_only:
        # verify the written file is now self-consistent
        return fix(OFFICIAL, check_only=True)
    return 0


if __name__ == "__main__":
    sys.exit(main())
