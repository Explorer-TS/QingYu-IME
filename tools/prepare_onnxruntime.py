#!/usr/bin/env python3
"""Prepare the ONNX Runtime Java/Android pieces needed by the offline translation engine.

Usage:
    python3 tools/prepare_onnxruntime.py /path/to/onnxruntime-android-1.28.0.aar

Download the AAR from Maven Central first:
    https://repo1.maven.org/maven2/com/microsoft/onnxruntime/onnxruntime-android/1.28.0/onnxruntime-android-1.28.0.aar

What it does (and does NOT do)
-------------------------------
1. Extracts `classes.jar` from the AAR to `app/libs/onnxruntime-android-1.28.0.jar`
   (Java API; ONNX Runtime v1.28.0 compiles its Java sources with `--release 8`,
   so it is Java 8 bytecode / class file major version 52).
2. Extracts ONLY the arm64-v8a Java JNI bridge `jni/arm64-v8a/libonnxruntime4j_jni.so`,
   patches its GNU version need from VERS_1.28.0 to VERS_1.28.2, and writes it to
   `app/src/main/lib/arm64-v8a/libonnxruntime4j_jni.so`.
3. Does NOT extract the AAR's core `libonnxruntime.so` and never touches the app's
   existing `app/src/main/lib/arm64-v8a/libonnxruntime.so`.

Why the patch is required
-------------------------
This app already ships sherpa-onnx, whose own `libonnxruntime.so` is ONNX Runtime
1.28.2 (it exports symbols under version label `VERS_1.28.2`) and whose
`libsherpa-onnx-*.so` libraries require `VERS_1.28.2`. The ORT 1.28.0 Android AAR
ships a bridge (`libonnxruntime4j_jni.so`) that asks for `VERS_1.28.0` from
`libonnxruntime.so`. Android's linker matches version labels exactly, so an
unmodified bridge next to sherpa's 1.28.2 core fails at load time with
`cannot locate symbol "OrtGetApiBase"`. An APK can only contain one file named
`libonnxruntime.so`, and replacing sherpa's core with the 1.28.0 one breaks
sherpa-onnx in the same way.

The bridge only needs `OrtGetApiBase` plus two execution-provider entry points,
which 1.28.2 also exports, and the ORT C API version it requests (23) is served
by 1.28.2. Patching is therefore limited to relabelling the version need (and
recomputing its ELF hash). On Android, `OnnxRuntime.init()` loads only the bridge
via `System.loadLibrary("onnxruntime4j_jni")`; the bridge's DT_NEEDED then loads
the existing sherpa `libonnxruntime.so` automatically.

This relabel approach is adapted from the MIT-licensed VoxScribe helper
`android/tools/make_ort_aar.py` (same sherpa 1.28.2 + ORT 1.28.0 combination).
ONNX Runtime itself is MIT licensed; the Opus-MT models are CC-BY 4.0.
"""

import argparse
import hashlib
import io
import os
import struct
import sys
import zipfile
from pathlib import Path

AAR_SHA1 = "bfda8430dfebfdf01001d123abea7dc3d622343a"
OLD_VERSION = b"VERS_1.28.0"
NEW_VERSION = b"VERS_1.28.2"
ABI = "arm64-v8a"
LIBRARY_NAME = "libonnxruntime4j_jni.so"
REPO_ROOT = Path(__file__).resolve().parent.parent
LIBS_DIR = REPO_ROOT / "app" / "libs"
JNI_DIR = REPO_ROOT / "app" / "src" / "main" / "lib" / ABI
CLASSES_JAR_OUT = LIBS_DIR / "onnxruntime-android-1.28.0.jar"


def elf_hash(name):
    """System V ELF hash (the value stored in vna_hash)."""
    h = 0
    for c in name:
        h = (h << 4) + c
        g = h & 0xF0000000
        if g:
            h ^= g >> 24
        h &= ~g
    return h & 0xFFFFFFFF


def relabel(so_bytes):
    """Relabel the VERS_1.28.0 GNU version need in a 64-bit little-endian ELF."""
    data = bytearray(so_bytes)
    if data[:4] != b"\x7fELF" or data[4] != 2 or data[5] != 1:
        raise ValueError("expected a 64-bit little-endian ELF shared object")

    shoff, = struct.unpack_from("<Q", data, 0x28)
    shentsize, shnum = struct.unpack_from("<HH", data, 0x3A)
    sections = [
        struct.unpack_from("<IIQQQQIIQQ", data, shoff + i * shentsize)
        for i in range(shnum)
    ]
    # (sh_name, sh_type, sh_flags, sh_addr, sh_offset, sh_size, sh_link, sh_info,
    #  sh_addralign, sh_entsize)
    verneed = [s for s in sections if s[1] == 0x6FFFFFFE]
    if len(verneed) != 1:
        raise ValueError("expected exactly one SHT_GNU_verneed section, found %d" % len(verneed))

    _, _, _, _, offset, _, link, count, _, _ = verneed[0]
    strtab_offset = sections[link][4]

    changed = 0
    pos = offset
    for _ in range(count):
        # Elf64_Verneed: vn_version(u16), vn_cnt(u16), vn_file(u32), vn_aux(u32), vn_next(u32)
        _, cnt, _, aux, nxt = struct.unpack_from("<HHIII", data, pos)
        apos = pos + aux
        for _ in range(cnt):
            # Elf64_Vernaux: vna_hash(u32), vna_flags(u16), vna_other(u16),
            #                vna_name(u32), vna_next(u32)
            _, _flags, _other, name, anext = struct.unpack_from("<IHHII", data, apos)
            start = strtab_offset + name
            if bytes(data[start:start + len(OLD_VERSION) + 1]) == OLD_VERSION + b"\0":
                data[start:start + len(NEW_VERSION)] = NEW_VERSION
                struct.pack_into("<I", data, apos, elf_hash(NEW_VERSION))
                changed += 1
            apos += anext
        pos += nxt

    if changed != 1:
        raise ValueError(
            "expected exactly one %s version need, found %d" % (OLD_VERSION.decode(), changed)
        )
    if OLD_VERSION in bytes(data):
        raise ValueError("%s is still referenced elsewhere in the file" % OLD_VERSION.decode())
    return bytes(data)


def check_java8(classes_jar_bytes):
    """Report the class file major version of a few key ORT classes."""
    with zipfile.ZipFile(io.BytesIO(classes_jar_bytes)) as jar:
        names = jar.namelist()
        checked = 0
        for entry in ("ai/onnxruntime/OrtEnvironment.class",
                      "ai/onnxruntime/OnnxTensor.class",
                      "ai/onnxruntime/OrtSession.class",
                      "ai/onnxruntime/internal/OnnxRuntime.class",
                      "ai/onnxruntime/OnnxRuntime.class"):
            if entry not in names:
                continue
            head = jar.read(entry)[:8]
            if len(head) < 8 or head[:4] != b"\xca\xfe\xba\xbe":
                continue
            major = struct.unpack_from(">H", head, 6)[0]
            print("  %s: class file major version %d" % (entry, major))
            if major > 52:
                print("  WARNING: major version %d is newer than Java 8 (52)." % major)
            checked += 1
        if checked == 0:
            print("  WARNING: could not find ONNX Runtime classes to check.")


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("aar", help="path to onnxruntime-android-1.28.0.aar")
    parser.add_argument("--skip-sha1", action="store_true",
                        help="do not verify the expected AAR SHA-1")
    args = parser.parse_args()

    aar_path = Path(args.aar)
    if not aar_path.is_file():
        print("AAR not found: %s" % aar_path, file=sys.stderr)
        return 1

    aar_bytes = aar_path.read_bytes()
    if not args.skip_sha1:
        actual = hashlib.sha1(aar_bytes).hexdigest()
        if actual != AAR_SHA1:
            print("AAR SHA-1 mismatch:\n  expected %s\n  actual   %s\n"
                  "Pass --skip-sha1 to override." % (AAR_SHA1, actual), file=sys.stderr)
            return 1

    with zipfile.ZipFile(io.BytesIO(aar_bytes)) as aar:
        names = aar.namelist()
        if "classes.jar" not in names:
            print("AAR has no classes.jar", file=sys.stderr)
            return 1
        classes_jar = aar.read("classes.jar")
        jni_entry = "jni/%s/%s" % (ABI, LIBRARY_NAME)
        if jni_entry not in names:
            print("AAR has no %s" % jni_entry, file=sys.stderr)
            return 1
        jni_raw = aar.read(jni_entry)

    print("[1/3] Checking ONNX Runtime Java API class file versions")
    check_java8(classes_jar)

    print("[2/3] Writing %s" % CLASSES_JAR_OUT)
    os.makedirs(str(LIBS_DIR), exist_ok=True)
    CLASSES_JAR_OUT.write_bytes(classes_jar)

    print("[3/3] Patching %s -> %s" % (jni_entry, JNI_DIR / LIBRARY_NAME))
    patched = relabel(jni_raw)
    os.makedirs(str(JNI_DIR), exist_ok=True)
    (JNI_DIR / LIBRARY_NAME).write_bytes(patched)

    print("")
    print("Done. Added:")
    print("  %s  (javac classpath + d8)" % CLASSES_JAR_OUT.relative_to(REPO_ROOT))
    print("  %s  (package under APK lib/%s/)" % ((JNI_DIR / LIBRARY_NAME).relative_to(REPO_ROOT), ABI))
    print("")
    print("NOT extracted on purpose: the AAR's jni/%s/libonnxruntime.so. Keep the" % ABI)
    print("existing app/src/main/lib/%s/libonnxruntime.so (sherpa-onnx, ONNX" % ABI)
    print("Runtime 1.28.2) and do NOT add a second libonnxruntime.so.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
