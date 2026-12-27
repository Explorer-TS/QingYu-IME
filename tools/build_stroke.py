#!/usr/bin/env python3
"""Build assets/dict/stroke.tsv.gz from the CC0 stroke-order dataset.

Source: tools/stroke_order.tsv (takushun-wu/han-ideographs-stroke-order, CC0).
License: app/src/main/assets/licenses/han-ideographs-stroke-order-CC0.txt

Stroke codes use 1=横 2=竖 3=撇 4=点 5=折.  Character weights come from the
bundled char frequency list; characters absent from that list sort last.
"""
from pathlib import Path
import gzip
import re

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / 'tools' / 'stroke_order.tsv'
CHARS = ROOT / 'app' / 'src' / 'main' / 'assets' / 'dict' / 'chars.tsv.gz'
OUT = ROOT / 'app' / 'src' / 'main' / 'assets' / 'dict' / 'stroke.tsv.gz'
SEQ_RE = re.compile(r'^[1-5]+$')


def in_scope(ch):
    if not ch:
        return False
    cp = ord(ch[0])
    return (0x3400 <= cp <= 0x4DBF) or (0x4E00 <= cp <= 0x9FFF) or cp == 0x3007


def load_frequency():
    freq = {}
    with gzip.open(CHARS, 'rt', encoding='utf-8') as f:
        for line in f:
            parts = line.rstrip('\n').split('\t')
            if len(parts) < 2:
                continue
            for item in parts[1].split():
                p = item.split(':')
                if len(p) >= 2 and len(p[0]) == 1:
                    try:
                        value = int(p[1])
                    except ValueError:
                        continue
                    if value > freq.get(p[0], 0):
                        freq[p[0]] = value
    return freq


def main():
    freq = load_frequency()
    rows = {}
    for line in SOURCE.read_text(encoding='utf-8').splitlines():
        parts = line.rstrip('\r').split('\t')
        if len(parts) < 5:
            continue
        # fields: order, char, codepoint, stroke count, main sequence, ...
        text = parts[1].strip()
        seq = parts[4].strip()
        if not in_scope(text) or not SEQ_RE.match(seq):
            continue
        if text not in rows:
            rows[text] = (seq, freq.get(text, 0))
    ordered = sorted(((t, s, w) for t, (s, w) in rows.items()),
                     key=lambda item: (-item[2], item[0]))
    with gzip.open(OUT, 'wt', encoding='utf-8', compresslevel=9) as f:
        for text, seq, weight in ordered:
            f.write(f'{text}\t{seq}\t{weight}\n')
    print(f'{len(ordered)} characters -> {OUT} ({OUT.stat().st_size} bytes)')


if __name__ == '__main__':
    main()
