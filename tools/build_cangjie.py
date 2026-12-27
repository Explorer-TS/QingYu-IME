#!/usr/bin/env python3
"""Build assets/dict/cangjie.tsv.gz from Jackchows/Cangjie5 (MIT).

Source table: tools/cangjie5_sc.txt (Cangjie5_SC.txt)
License: app/src/main/assets/licenses/cangjie5-MIT.txt

The upstream table is ordered by code and, within a code, by its own
simplified-first priority.  That order is preserved as the candidate weight,
so the common character for a code stays first.  Codes containing z are
special-symbol codes and are skipped; the 26-key keyboard only enters a-y.
"""
from pathlib import Path
import gzip

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / 'tools' / 'cangjie5_sc.txt'
OUT = ROOT / 'app' / 'src' / 'main' / 'assets' / 'dict' / 'cangjie.tsv.gz'


def in_scope(ch):
    if not ch:
        return False
    cp = ord(ch[0])
    return (0x3400 <= cp <= 0x4DBF) or (0x4E00 <= cp <= 0x9FFF) or cp == 0x3007


def valid_code(code):
    return 1 <= len(code) <= 5 and all('a' <= c <= 'y' for c in code)


def main():
    started = False
    rows = {}
    order = 0
    for line in SOURCE.read_text(encoding='utf-8').splitlines():
        line = line.rstrip('\r')
        if not started:
            if line.startswith('漢字\t倉頡碼'):
                started = True
            continue
        if not line or line.startswith('---'):
            continue
        parts = line.split('\t')
        if len(parts) < 2:
            continue
        text = parts[0].strip()
        code = parts[1].strip().lower()
        if not in_scope(text) or not valid_code(code):
            continue
        order += 1
        key = (text, code)
        if key not in rows:
            rows[key] = 1_000_000 - order

    ordered = sorted(rows.items(), key=lambda item: (item[0][1], -item[1], item[0][0]))
    with gzip.open(OUT, 'wt', encoding='utf-8', compresslevel=9) as f:
        for (text, code), weight in ordered:
            f.write(f'{text}\t{code}\t{weight}\n')
    print(f'{len(ordered)} characters -> {OUT} ({OUT.stat().st_size} bytes)')


if __name__ == '__main__':
    main()
