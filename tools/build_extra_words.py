#!/usr/bin/env python3
"""从 wuhgit/CustomPinyinDictionary 的文本 dump 生成扩展词库层。

上游（CC-BY-SA-4.0）：
  https://github.com/wuhgit/CustomPinyinDictionary
  发布附件 CustomPinyinDictionary_Fcitx.dict（20260101，约 1,498,781 条）

拿到二进制 .dict 后先转成文本（需要 Ubuntu 的 libime-bin）：
  libime_pinyindict -d CustomPinyinDictionary_Fcitx.dict wuhgit_dump.txt

再运行：
  python3 tools/build_extra_words.py --input wuhgit_dump.txt

输出 app/src/main/assets/dict/extra-words.tsv.gz，每行「词<TAB>拼音」，
按拼音排序。只保留 3–8 字简体中文、过滤繁体写法和主词库已有词；
这些词只用于 26 键整串全拼精确匹配，不参与排序/简拼/模糊音/整句推测。

原始 dump 不提交到仓库。
"""
import argparse
import gzip
import os
import re
import sys

CJK = re.compile(r'^[\u4e00-\u9fff]+$')
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
ASSETS = os.path.join(ROOT, 'app', 'src', 'main', 'assets')

MIN_LEN = 3
MAX_LEN = 8


def load_ts(path):
    table = {}
    with gzip.open(path, 'rt', encoding='utf-8') as f:
        for line in f:
            parts = line.rstrip('\n').split('\t')
            if len(parts) >= 2:
                table[parts[0]] = parts[1].split(' ')[0]
    return table


def to_simplified(text, chars, phrases, max_phrase):
    out = []
    i = 0
    n = len(text)
    while i < n:
        matched = False
        for length in range(min(max_phrase, n - i), 1, -1):
            sub = text[i:i + length]
            if sub in phrases:
                out.append(phrases[sub])
                i += length
                matched = True
                break
        if matched:
            continue
        ch = text[i]
        out.append(chars.get(ch, ch))
        i += 1
    return ''.join(out)


def normalize_pinyin(raw):
    p = raw.lower().replace('u:', 'v').replace('ü', 'v').replace("'", '')
    if not re.match(r'^[a-z]+$', p) or len(p) > 60:
        return ''
    return p


def main(argv=None):
    ap = argparse.ArgumentParser()
    ap.add_argument('--input', default=os.path.join(HERE, 'wuhgit_dump.txt'),
                    help='libime_pinyindict -d 导出的文本（每行 词 pinyin）')
    ap.add_argument('--output', default=os.path.join(ASSETS, 'dict', 'extra-words.tsv.gz'))
    args = ap.parse_args(argv)

    chars = load_ts(os.path.join(ASSETS, 'zhconverter', 'TSCharacters.txt.gz'))
    phrases = load_ts(os.path.join(ASSETS, 'zhconverter', 'TSPhrases.txt.gz'))
    max_phrase = max((len(k) for k in phrases), default=1)

    existing = set()
    words_path = os.path.join(ASSETS, 'dict', 'words.tsv.gz')
    if os.path.exists(words_path):
        with gzip.open(words_path, 'rt', encoding='utf-8') as f:
            for line in f:
                existing.add(line.split('\t', 1)[0])

    entries = set()
    with open(args.input, encoding='utf-8') as f:
        for line in f:
            parts = line.rstrip('\n').split()
            if len(parts) < 2:
                continue
            word = parts[0]
            if not CJK.match(word) or not (MIN_LEN <= len(word) <= MAX_LEN):
                continue
            if word in existing:
                continue
            if to_simplified(word, chars, phrases, max_phrase) != word:
                continue
            py = normalize_pinyin(parts[1])
            if not py:
                continue
            entries.add((py, word))

    rows = sorted(entries)
    os.makedirs(os.path.dirname(args.output), exist_ok=True)
    with gzip.open(args.output, 'wt', encoding='utf-8', compresslevel=9) as gz:
        for py, word in rows:
            gz.write(word + '\t' + py + '\n')
    print('entries', len(rows), 'output', args.output)


if __name__ == '__main__':
    main()
