#!/usr/bin/env python3
"""Fetch the bundled SenseVoice model that is intentionally not in Git.

GitHub rejects files larger than 100 MB without Git LFS, so the 239 MB
model is fetched on demand and verified against the upstream archive and
model hashes. Tokens and the Model license are already in the repository.

Usage:
    python3 tools/fetch_sensevoice.py

Set QINGYU_SENSEVOICE_URL to use a mirror if GitHub is unreachable.
"""
import hashlib
import os
import shutil
import sys
import tarfile
import urllib.request

URL = ("https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/"
       "sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2024-07-17.tar.bz2")
TARBALL_SHA256 = "7d1efa2138a65b0b488df37f8b89e3d91a60676e416f515b952358d83dfd347e"
MODEL_SHA256 = "c71f0ce00bec95b07744e116345e33d8cbbe08cef896382cf907bf4b51a2cd51"
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
ASSET_DIR = os.path.join(ROOT, "app", "src", "main", "assets", "sensevoice")
MODEL = os.path.join(ASSET_DIR, "model.int8.onnx")


def sha256(path):
    digest = hashlib.sha256()
    with open(path, "rb") as handle:
        while True:
            chunk = handle.read(1024 * 1024)
            if not chunk:
                break
            digest.update(chunk)
    return digest.hexdigest()


def download(url, target):
    print("Downloading", url)
    request = urllib.request.Request(url, headers={"User-Agent": "QingYuIME-assets/1"})
    with urllib.request.urlopen(request, timeout=60) as response, open(target, "wb") as out:
        total = int(response.headers.get("Content-Length") or 0)
        received = 0
        next_report = 20 * 1024 * 1024
        while True:
            chunk = response.read(1024 * 256)
            if not chunk:
                break
            out.write(chunk)
            received += len(chunk)
            if received >= next_report:
                if total:
                    print("  ... %d%% (%s)" % (received * 100 // total,
                                               format_size(received)))
                else:
                    print("  ...", format_size(received))
                next_report += 20 * 1024 * 1024
        print("  done:", format_size(received))


def format_size(n):
    return "%.1f MB" % (n / (1024.0 * 1024.0))


def main():
    os.makedirs(ASSET_DIR, exist_ok=True)
    if os.path.isfile(MODEL) and sha256(MODEL) == MODEL_SHA256:
        print("Already present and verified:", MODEL)
        return 0
    url = os.environ.get("QINGYU_SENSEVOICE_URL", URL)
    download_dir = os.path.join(ROOT, "build", "downloads")
    os.makedirs(download_dir, exist_ok=True)
    tarball = os.path.join(download_dir, "sensevoice.tar.bz2")
    tmp_model = MODEL + ".tmp"
    try:
        download(url, tarball)
        actual = sha256(tarball)
        if actual != TARBALL_SHA256:
            print("ERROR: archive checksum mismatch", file=sys.stderr)
            print("  expected", TARBALL_SHA256, file=sys.stderr)
            print("  actual  ", actual, file=sys.stderr)
            return 1
        print("Archive checksum OK")
        with tarfile.open(tarball, "r:bz2") as archive:
            member = None
            for candidate in archive.getmembers():
                if candidate.name.endswith("/model.int8.onnx"):
                    member = candidate
                    break
            if member is None:
                print("ERROR: model.int8.onnx not found in archive", file=sys.stderr)
                return 1
            source = archive.extractfile(member)
            if source is None:
                print("ERROR: cannot read model from archive", file=sys.stderr)
                return 1
            with source, open(tmp_model, "wb") as out:
                shutil.copyfileobj(source, out, 1024 * 1024)
        actual = sha256(tmp_model)
        if actual != MODEL_SHA256:
            print("ERROR: model checksum mismatch", file=sys.stderr)
            print("  expected", MODEL_SHA256, file=sys.stderr)
            print("  actual  ", actual, file=sys.stderr)
            return 1
        os.replace(tmp_model, MODEL)
        print("Model checksum OK:", MODEL)
        print("Now run ./build.sh or the host test commands.")
        return 0
    finally:
        try:
            os.remove(tmp_model)
        except OSError:
            pass


if __name__ == "__main__":
    sys.exit(main())
