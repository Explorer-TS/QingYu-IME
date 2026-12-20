#!/usr/bin/env python3
"""从 jieba 频率词典 + pypinyin 生成离线输入法词库。输出 gzip 压缩 TSV。"""
import gzip, os, re, sys
from collections import defaultdict
import jieba
from pypinyin import pinyin, Style
from pypinyin.contrib.tone_convert import to_normal

JIEBA_DICT = os.path.join(os.path.dirname(jieba.__file__), 'dict.txt')
OUT_DIR = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'assets', 'dict')
os.makedirs(OUT_DIR, exist_ok=True)
CJK = re.compile(r'^[\u4e00-\u9fff]+$')
ASCII = re.compile(r'^[a-z]+$')

def norm(readings):
    out = set()
    for item in readings:
        for r in (item if isinstance(item, list) else [item]):
            r = r.replace('ü', 'v').replace('u:', 'v').lower()
            if ASCII.match(r):
                out.add(r)
    return out

entries = []
with open(JIEBA_DICT, encoding='utf-8') as f:
    for line in f:
        parts = line.rstrip('\n').split()
        if len(parts) < 2:
            continue
        w, freq = parts[0], int(parts[1])
        if CJK.match(w):
            entries.append((w, freq))

# ---- 单字：全部 CJK 单字，含全部异读音 ----
chars_sorted = sorted([(w, f) for w, f in entries if len(w) == 1], key=lambda x: -x[1])
chars = chars_sorted  # all single CJK characters in the jieba dictionary
char_by_pinyin = defaultdict(list)


def flatten_readings(items):
    out = []
    for item in items:
        for r in (item if isinstance(item, list) else [item]):
            if r:
                out.append(r)
    return out


for ch, freq in chars:
    try:
        all_tone = flatten_readings(pinyin(ch, style=Style.TONE, heteronym=True, errors='ignore'))
        primary_tone = flatten_readings(pinyin(ch, style=Style.TONE, heteronym=False, errors='ignore'))
    except Exception:
        all_tone, primary_tone = [], []
    tone_by_base = {}
    primary_bases = set()
    for tone in primary_tone:
        base = to_normal(tone).replace('u:', 'v').lower()
        if base and ASCII.match(base):
            tone_by_base[base] = tone
            primary_bases.add(base)
    for tone in all_tone:
        base = to_normal(tone).replace('u:', 'v').lower()
        if base and ASCII.match(base) and base not in tone_by_base:
            tone_by_base[base] = tone
    for base, tone in tone_by_base.items():
        char_by_pinyin[base].append((ch, freq, base in primary_bases, tone))
for r, lst in char_by_pinyin.items():
    # 主读音优先，其次全局频率；同字去重，每音最多 80 字
    best = {}
    for ch, freq, primary, tone in lst:
        cur = best.get(ch)
        if cur is None or (primary, freq) > (cur[2], cur[1]):
            best[ch] = (ch, freq, primary, tone)
    out = sorted(best.values(), key=lambda x: (-int(x[2]), -x[1]))[:140]
    char_by_pinyin[r] = out

# ---- 词：2~8 字中文词，频率 >= 15，最多 80000 条，再补充少量日用短语 ----
words = sorted([(w, f) for w, f in entries if 2 <= len(w) <= 8], key=lambda x: -x[1])
words = [(w, f) for w, f in words if f >= 15][:80000]
# jieba 把不少口语短语切成多个词；补充一批高频日用短语，让整句连打更可靠。
EXTRA_PHRASES = {
    '你好吗': 5000, '我很好': 3000, '我没事': 2000, '谢谢你': 5000,
    '不客气': 3000, '早上好': 4000, '晚上好': 4000, '明天见': 3000,
    '生日快乐': 3000, '多少钱': 5000, '什么时候': 8000, '今天天气': 3000,
    '我爱你': 6000, '不知道': 20000, '吃饭了吗': 2000, '好久不见': 2000,
    '辛苦了': 3000, '你好厉害': 1000, '深度求索': 300,
}
word_dict = {w: f for w, f in words}
for w, f in EXTRA_PHRASES.items():
    if w not in word_dict:
        word_dict[w] = f
words = sorted(word_dict.items(), key=lambda x: -x[1])
word_rows = []
for w, freq in words:
    try:
        py = pinyin(w, style=Style.NORMAL, heteronym=False, errors='ignore')
        r = ''.join(x[0] for x in py).replace('ü', 'v').lower()
        tone_parts = flatten_readings(pinyin(w, style=Style.TONE, heteronym=False, errors='ignore'))
        tone = ' '.join(tone_parts)
    except Exception:
        continue
    if not ASCII.match(r):
        continue
    word_rows.append((w, r, freq, tone))

with gzip.open(os.path.join(OUT_DIR, 'chars.tsv.gz'), 'wt', encoding='utf-8', compresslevel=9) as f:
    for r in sorted(char_by_pinyin):
        f.write(r + '\t' + ' '.join(f'{ch}:{freq}:{int(primary)}:{tone}' for ch, freq, primary, tone in char_by_pinyin[r]) + '\n')
with gzip.open(os.path.join(OUT_DIR, 'words.tsv.gz'), 'wt', encoding='utf-8', compresslevel=9) as f:
    for w, r, freq, tone in word_rows:
        f.write(f'{w}\t{r}\t{freq}\t{tone}\n')

# 简单统计
print('chars', len(chars), 'pinyin_keys', len(char_by_pinyin), 'word_rows', len(word_rows))
for p in ['ni','hao','wo','shi','xian','nihao','nihaoma','lv','nv']:
    print(p, [x[0] for x in char_by_pinyin.get(p, [])[:8]])
print('assets:')
for n in ['chars.tsv.gz','words.tsv.gz']:
    p = os.path.join(OUT_DIR, n); print(n, os.path.getsize(p))
