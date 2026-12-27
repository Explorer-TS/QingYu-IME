#!/usr/bin/env python3
"""从 OpenSubtitles 中文词频表生成要补入离线拼音词库的词条。

原始数据（MIT，hermitdave/FrequencyWords）：
  https://raw.githubusercontent.com/hermitdave/FrequencyWords/master/content/2018/zh_cn/zh_cn_full.txt
下载后放到 tools/zh_cn_full.txt（不会提交到仓库），再运行：

  python3 tools/build_freq_words.py

输出 tools/freq-extra-words.txt：只含 2-8 字中文词、已转成简体且原始出现
次数 >= 100 的词条，词频按 count/8 折算并限制在 20-30000 之间，和现有
词库的频率量级保持一致。gen_dict.py 只补现有词库没有的词，不改旧词频。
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

MIN_LEN = 2
MAX_LEN = 8
MIN_COUNT = 100
FREQ_DIVISOR = 8.0
MIN_FREQ = 20
MAX_FREQ = 30000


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


def main(argv=None):
    ap = argparse.ArgumentParser()
    ap.add_argument('--input', default=os.path.join(HERE, 'zh_cn_full.txt'),
                    help='zh_cn_full.txt 路径（默认 tools/zh_cn_full.txt）')
    ap.add_argument('--output', default=os.path.join(HERE, 'freq-extra-words.txt'))
    args = ap.parse_args(argv)

    chars = load_ts(os.path.join(ASSETS, 'zhconverter', 'TSCharacters.txt.gz'))
    phrases = load_ts(os.path.join(ASSETS, 'zhconverter', 'TSPhrases.txt.gz'))
    max_phrase = max((len(k) for k in phrases), default=1)

    counts = {}
    with open(args.input, encoding='utf-8') as f:
        for line in f:
            parts = line.rstrip('\n').split(' ')
            if len(parts) < 2:
                continue
            word = parts[0]
            if not CJK.match(word) or not (MIN_LEN <= len(word) <= MAX_LEN):
                continue
            # 只保留本身就是简体写法的词，避免把繁体词条重复带进来。
            if to_simplified(word, chars, phrases, max_phrase) != word:
                continue
            try:
                count = int(parts[1])
            except ValueError:
                continue
            if count < MIN_COUNT:
                continue
            if count > counts.get(word, 0):
                counts[word] = count

    rows = []
    for word, count in counts.items():
        freq = int(round(count / FREQ_DIVISOR))
        freq = max(MIN_FREQ, min(MAX_FREQ, freq))
        rows.append((word, freq, count))
    rows.sort(key=lambda x: (-x[1], x[0]))

    with open(args.output, 'w', encoding='utf-8') as f:
        f.write('# 词条\t词频（由 OpenSubtitles 出现次数 / 8 折算）\t原始次数\n')
        f.write('# 来源：hermitdave/FrequencyWords (MIT)，content/2018/zh_cn/zh_cn_full.txt\n')
        f.write('# 由 tools/build_freq_words.py 生成；gen_dict.py 只补缺失词条，不改旧词频。\n')
        for word, freq, count in rows:
            f.write('%s\t%d\t%d\n' % (word, freq, count))
    print('words', len(rows), 'output', args.output)


if __name__ == '__main__':
    main()
