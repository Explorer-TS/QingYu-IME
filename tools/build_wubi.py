#!/usr/bin/env python3
"""Build assets/dict/wubi.tsv.gz from the MIT-licensed rime-wubi86-jidian table.

Source: https://github.com/KyleBing/rime-wubi86-jidian
The input file is the upstream wubi86_jidian.dict.yaml (main table only).
"""
from pathlib import Path
import gzip

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / 'tools' / 'wubi86_jidian.dict.yaml'
OUT = ROOT / 'app' / 'src' / 'main' / 'assets' / 'dict' / 'wubi.tsv.gz'


def main():
    started = False
    rows = {}
    for line in SOURCE.read_text(encoding='utf-8').splitlines():
        if line.strip() == '...':
            started = True
            continue
        if not started or not line or line.startswith('#'):
            continue
        parts = line.split('\t')
        if len(parts) < 2:
            continue
        text, code = parts[0].strip(), parts[1].strip().lower()
        if not text or not code or len(code) > 5:
            continue
        if any(c < 'a' or c > 'z' for c in code):
            continue
        weight = 0
        if len(parts) >= 3:
            try:
                weight = int(float(parts[2]))
            except ValueError:
                weight = 0
        key = (text, code)
        if weight > rows.get(key, -1):
            rows[key] = weight
    # Group by code so candidates for one code stay contiguous.
    ordered = sorted(rows.items(), key=lambda item: (item[0][1], -item[1], item[0][0]))
    with gzip.open(OUT, 'wt', encoding='utf-8', compresslevel=9) as f:
        for (text, code), weight in ordered:
            f.write(f'{text}\t{code}\t{weight}\n')
    print(f'{len(ordered)} entries -> {OUT} ({OUT.stat().st_size} bytes)')


if __name__ == '__main__':
    main()
