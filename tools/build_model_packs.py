#!/usr/bin/env python3
"""Build the downloadable model packs for the lite 4.0.0 APK.

The ZIPs are intentionally wrapped in a single top-level directory because
ModelStore.extractVoiceZip() strips that prefix before installation.
"""
from __future__ import annotations

import hashlib
import json
import os
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets")
DIST = os.path.join(ROOT, "dist")
VERSION = "4.0.0"

PACKS = {
    f"qingyu-ime-{VERSION}-voice-base.zip": {
        "top": "voice-base",
        "files": [
            "xasr/bpe.model",
            "xasr/decoder.onnx",
            "xasr/encoder.int8.onnx",
            "xasr/joiner.int8.onnx",
            "xasr/tokens.txt",
            "firered/punc.int8.onnx",
            "firered/vocab.txt",
            "punc/model.int8.onnx",
        ],
    },
    f"qingyu-ime-{VERSION}-sensevoice.zip": {
        "top": "sensevoice",
        "source_prefix": "sensevoice",
        "files": [
            "model.int8.onnx",
            "tokens.txt",
            "LICENSE",
        ],
    },
}


def add_dir(zf: zipfile.ZipFile, name: str, date_time):
    zi = zipfile.ZipInfo(name.rstrip("/") + "/", date_time=date_time)
    zi.compress_type = zipfile.ZIP_STORED
    zf.writestr(zi, b"")


def add_file(zf: zipfile.ZipFile, source: str, arcname: str, date_time):
    zi = zipfile.ZipInfo(arcname, date_time=date_time)
    zi.compress_type = zipfile.ZIP_DEFLATED
    zi.external_attr = 0o100644 << 16
    with open(source, "rb") as f:
        zf.writestr(zi, f.read(), compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)


def build_one(filename: str, spec: dict):
    out = os.path.join(DIST, filename)
    tmp = out + ".part"
    top = spec["top"]
    with zipfile.ZipFile(tmp, "w", allowZip64=True) as zf:
        add_dir(zf, top, (2026, 12, 27, 0, 0, 0))
        for rel in spec["files"]:
            source = os.path.join(ASSETS, spec.get("source_prefix", ""), rel)
            if not os.path.isfile(source):
                raise SystemExit(f"missing source model file: {source}")
            add_file(zf, source, f"{top}/{rel}", (2026, 12, 27, 0, 0, 0))
        # Keep the license notices with each redistributable pack.
        licenses = os.path.join(ASSETS, "licenses")
        for name in sorted(os.listdir(licenses)):
            source = os.path.join(licenses, name)
            if os.path.isfile(source):
                add_file(zf, source, f"{top}/licenses/{name}",
                         (2026, 12, 27, 0, 0, 0))
    os.replace(tmp, out)
    h = hashlib.sha256()
    with open(out, "rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return {"file": filename, "bytes": os.path.getsize(out), "sha256": h.hexdigest()}


def main():
    os.makedirs(DIST, exist_ok=True)
    result = []
    for filename, spec in PACKS.items():
        result.append(build_one(filename, spec))
    with open(os.path.join(DIST, f"model-packs-{VERSION}.json"), "w",
              encoding="utf-8") as f:
        json.dump(result, f, ensure_ascii=False, indent=2)
        f.write("\n")
    for row in result:
        print(f"{row['file']}: {row['bytes']} bytes, sha256={row['sha256']}")


if __name__ == "__main__":
    main()
