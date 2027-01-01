#!/usr/bin/env python3
"""从 jieba 频率词典、THUOCL、新华词表、补充常用词和 pypinyin 生成离线词库。输出 gzip 压缩 TSV。"""
import gzip, os, re, sys, math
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
        pos = parts[2] if len(parts) >= 3 else ''
        if CJK.match(w):
            entries.append((w, freq, pos))

# ---- 单字：全部 CJK 单字，含全部异读音 ----
chars_sorted = sorted([(w, f) for w, f, pos in entries if len(w) == 1], key=lambda x: -x[1])
chars = chars_sorted  # all single CJK characters in the jieba dictionary
char_by_pinyin = defaultdict(list)


def flatten_readings(items):
    out = []
    for item in items:
        for r in (item if isinstance(item, list) else [item]):
            if r:
                out.append(r)
    return out


def explicit_tone(word):
    """Space-separated tone readings for explicit-pinyin mixed terms."""
    out = []
    i = 0
    n = len(word)
    while i < n:
        ch = word[i]
        if '\u4e00' <= ch <= '\u9fff':
            j = i
            while j < n and '\u4e00' <= word[j] <= '\u9fff':
                j += 1
            for item in pinyin(word[i:j], style=Style.TONE,
                               heteronym=False, errors='ignore'):
                if item and item[0]:
                    out.append(item[0])
            i = j
        elif ch.isascii() and ch.isalpha():
            j = i
            while j < n and word[j].isascii() and word[j].isalpha():
                j += 1
            out.append(word[i:j].lower())
            i = j
        elif ch.isdigit():
            j = i
            while j < n and word[j].isdigit():
                j += 1
            out.append(word[i:j])
            i = j
        else:
            i += 1
    return ' '.join(out)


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

# ---- 词：2~8 字中文词 ----
# 先保留原来的主词表（jieba 频率 >=15 的前 80000 条）。后面的 THUOCL/新华
# 只补缺词，不会覆盖这些频率；因此已有词条的频率不变。
LOW_FREQ_KEEP_POS = {'n', 'v', 'a', 'i', 'l', 'nz', 'vn', 'an', 'ad', 'vd', 'z'}
base_words = [(w, f) for w, f, pos in entries
              if 2 <= len(w) <= 8 and f >= 15]
words = sorted(base_words, key=lambda x: -x[1])[:80000]
# jieba 把不少口语短语切成多个词；补充一批高频日用短语，让整句连打更可靠。
EXTRA_PHRASES = {
    '你好吗': 5000, '我很好': 3000, '我没事': 2000, '谢谢你': 5000,
    '不客气': 3000, '早上好': 4000, '晚上好': 4000, '明天见': 3000,
    '生日快乐': 3000, '多少钱': 5000, '什么时候': 8000, '今天天气': 3000,
    '我爱你': 6000, '不知道': 20000, '吃饭了吗': 2000, '好久不见': 2000,
    '辛苦了': 3000, '你好厉害': 1000, '深度求索': 300,
}
# 口语常用词/短语：jieba 词表里很多口语短语缺失或频率过低。
EXTRA_PHRASES.update({
    '好的': 60000, '好的好的': 8000, '好的呢': 3000, '好的呀': 3000,
    '好的吧': 2000, '好呀好呀': 1000, '好吧': 30000, '好呀': 8000,
    '好嘞': 5000, '好哒': 3000, '行吧': 15000, '行呀': 5000,
    '可以呀': 6000, '可以的': 8000, '没问题': 25000, '没事': 20000,
    '没关系': 20000, '不用了': 12000, '不用谢': 6000, '不客气': 8000,
    '谢谢你': 8000, '谢谢啦': 4000, '辛苦了': 8000, '对不起': 15000,
    '不好意思': 12000, '请问': 10000, '请稍等': 4000, '知道了': 15000,
    '明白了': 10000, '懂了': 6000, '了解了': 5000, '收到': 15000,
    '收到啦': 2000, '怎么回事': 10000, '怎么办': 20000, '为什么': 30000,
    '怎么了': 15000, '干什么': 12000, '干嘛': 8000, '是不是': 20000,
    '有没有': 15000, '能不能': 20000, '可不可以': 5000, '好不好': 5000,
    '行不行': 6000, '要不要': 8000, '会不会': 10000, '对不对': 8000,
    '不知道': 30000, '我觉得': 10000, '我认为': 6000, '然后': 30000,
    '所以': 30000, '但是': 30000, '因为': 30000, '不过': 20000,
    '而且': 15000, '或者': 15000, '其实': 15000, '已经': 30000,
    '正在': 20000, '准备': 20000, '开始': 20000, '结束': 15000,
    '继续': 15000, '加油': 10000, '希望': 15000, '觉得': 15000,
    '感觉': 15000, '看看': 10000, '试试': 8000, '想想': 8000,
    '说说': 8000, '问问': 6000, '等等': 8000, '给我': 12000,
    '帮我': 10000, '告诉我': 10000, '让我': 15000, '回家': 10000,
    '吃饭': 10000, '睡觉': 8000, '起床': 6000, '上班': 8000,
    '下班': 8000, '上学': 6000, '放学': 4000, '开会': 6000,
    '加班': 5000, '买菜': 4000, '做饭': 6000, '洗碗': 3000,
    '打扫': 3000, '休息': 8000, '放松': 4000, '开心': 8000,
    '难受': 5000, '舒服': 6000, '好累': 4000, '好困': 3000,
    '饿了': 4000, '渴了': 3000, '冷了': 3000, '热了': 3000,
    '下雨': 5000, '天气': 8000, '太阳': 5000, '月亮': 4000,
    '星星': 4000, '手机': 15000, '电脑': 15000, '键盘': 8000,
    '鼠标': 5000, '耳机': 5000, '充电': 5000, '截图': 5000,
    '复制': 8000, '粘贴': 8000, '撤回': 4000, '删除': 8000,
    '输入法': 5000, '表情包': 5000, '表情': 8000, '符号': 6000,
    '数字': 8000, '语音': 8000, '视频': 15000, '图片': 12000,
    '照片': 10000, '音乐': 10000, '电影': 10000, '游戏': 12000,
    '微信': 15000, '支付宝': 8000, '淘宝': 8000, '京东': 6000,
    '抖音': 8000, '快手': 6000, '微博': 6000, '知乎': 4000,
    '百度': 8000, '小红书': 4000, '哔哩哔哩': 3000, '文件': 12000,
    '文件夹': 6000, '屏幕': 8000, '横屏': 2000, '竖屏': 2000,
    '悬浮': 3000, '候选': 3000, '预览': 3000, '设置': 15000,
    '计算': 6000, '等于': 3000, '乘除': 1000, '括号': 2000,
    '账号': 6000, '重启': 6000, '重置': 4000, '重装': 3000,
    '重新': 12000, '重连': 4000, '重试': 4000, '重命名': 3000,
    '重定向': 2000, '重写': 3000, '重播': 3000, '重演': 2000,
    '重建': 3000, '重聚': 2000, '重读': 2000, '重选': 2000,
    '重开': 3000, '重来': 5000, '重做': 3000, '文曲星': 3000,
    '好好好': 3000, '是的是的': 4000, '嗯嗯': 12000,
    '哈哈': 20000, '谢谢谢谢': 2000,
})

# 常见多音字/轻声词的普通话读音修正（pypinyin 默认对部分词判断不对）。
TONE_OVERRIDES = {
    '文曲星': 'wén qǔ xīng',
    '重启': 'chóng qǐ', '重置': 'chóng zhì', '重装': 'chóng zhuāng',
    '重连': 'chóng lián', '重试': 'chóng shì', '重来': 'chóng lái',
    '重做': 'chóng zuò', '重开': 'chóng kāi', '重命名': 'chóng mìng míng',
    '重定向': 'chóng dìng xiàng', '重写': 'chóng xiě',
    '重播': 'chóng bō', '重演': 'chóng yǎn', '重拍': 'chóng pāi',
    '重建': 'chóng jiàn', '重聚': 'chóng jù', '重读': 'chóng dú',
    '重选': 'chóng xuǎn',
    '东西': 'dōng xi', '时候': 'shí hou', '地方': 'dì fang',
    '朋友': 'péng you', '喜欢': 'xǐ huan', '漂亮': 'piào liang',
    '知道': 'zhī dao', '告诉': 'gào su', '清楚': 'qīng chu',
    '明白': 'míng bai', '衣服': 'yī fu', '休息': 'xiū xi',
    '月亮': 'yuè liang', '星星': 'xīng xing', '妈妈': 'mā ma',
    '爸爸': 'bà ba', '哥哥': 'gē ge', '姐姐': 'jiě jie',
    '弟弟': 'dì di', '妹妹': 'mèi mei', '奶奶': 'nǎi nai',
    '爷爷': 'yé ye', '阿姨': 'ā yí', '叔叔': 'shū shu',
    '谢谢': 'xiè xie', '对不起': 'duì bu qǐ', '没关系': 'méi guān xi',
    # new common words with non-default polyphonic readings
    '朋友圈': 'péng you quān', '干衣机': 'gān yī jī',
    '干发帽': 'gān fà mào', '速干衣': 'sù gān yī',
    '发圈': 'fà quān', '发夹': 'fà jiā', '发膜': 'fà mó',
    '植发': 'zhí fà', '直发': 'zhí fà', '直发夹': 'zhí fà jiā',
    '银发经济': 'yín fà jīng jì',
    '还款': 'huán kuǎn', '还车': 'huán chē',
    '提前还款': 'tí qián huán kuǎn', '最低还款': 'zuì dī huán kuǎn',
    '育儿假': 'yù ér jià',
    '调休': 'tiáo xiū', '调休申请': 'tiáo xiū shēn qǐng',
    '弹窗': 'tán chuāng',
    '应援': 'yìng yuán', '应援色': 'yìng yuán sè',
    '差旅': 'chāi lǚ', '乐评': 'yuè píng', '炸鸡': 'zhá jī',
    '长筒袜': 'cháng tǒng wà', '截长图': 'jié cháng tú',
    '长隆': 'cháng lóng',
    # place names with non-default readings added by the THUOCL place list
    '上都': 'shàng dū', '都匀': 'dū yún',
    '公安分局': 'gōng ān fēn jú',
    # conversational phrases added in 4.6.0; 谁 is usually typed as shei here.
    '你找谁': 'nǐ zhǎo shéi',
    '你是谁啊': 'nǐ shì shéi a',
    '谁呀': 'shéi ya',
    '谁啊': 'shéi a',
}

word_dict = {w: f for w, f in words}
for w, f in EXTRA_PHRASES.items():
    if w not in word_dict or f > word_dict[w]:
        word_dict[w] = f
# THUOCL（清华大学开放中文词库，MIT）：按领域系统性补充常用词。
THUOCL_DIR = os.path.join(os.path.dirname(__file__), 'thuocl')
THUOCL_FILES = [
    'THUOCL_IT.txt', 'THUOCL_caijing.txt', 'THUOCL_chengyu.txt',
    'THUOCL_lishimingren.txt', 'THUOCL_medical.txt', 'THUOCL_law.txt',
    'THUOCL_food.txt', 'THUOCL_animal.txt', 'THUOCL_car.txt',
]
thuocl_words = {}
for name in THUOCL_FILES:
    path = os.path.join(THUOCL_DIR, name)
    if not os.path.exists(path):
        continue
    with open(path, encoding='utf-8') as f:
        for line in f:
            parts = line.rstrip('\n').split('\t')
            if len(parts) < 2:
                continue
            w = parts[0].strip()
            if not CJK.match(w) or not (2 <= len(w) <= 8):
                continue
            try:
                df = int(parts[1])
            except ValueError:
                continue
            if df < 20:
                continue
            if df > thuocl_words.get(w, 0):
                thuocl_words[w] = df
for w, df in thuocl_words.items():
    # Do not overwrite jieba/口语词 frequency scales; only fill new entries.
    if w not in word_dict:
        # THUOCL DF and jieba frequencies use different corpora; cap so
        # domain words do not outrank the core common vocabulary.
        word_dict[w] = max(20, min(500, df))

# 新华字典词语/成语（MIT）：补齐 jieba 和 THUOCL 未收录的常见词语、成语。
XINHUA_IDIOMS = os.path.join(os.path.dirname(__file__), 'chinese-xinhua-idioms.txt')
XINHUA_WORDS = os.path.join(os.path.dirname(__file__), 'chinese-xinhua-words.txt')
for path, freq in ((XINHUA_IDIOMS, 30), (XINHUA_WORDS, 20)):
    if not os.path.exists(path):
        continue
    with open(path, encoding='utf-8') as f:
        for line in f:
            w = line.strip()
            if not CJK.match(w) or not (2 <= len(w) <= 8):
                continue
            if w not in word_dict:
                word_dict[w] = freq

# 在保留旧词表频率的前提下，再扩大 jieba 覆盖：
# 1) 频率 >=15 但被旧 80000 条上限截掉的词；
# 2) 频率 5-14、2-4 字、常见实词词性的中频词（过滤人名/地名/机构/数字等）。
jieba_extra_added = 0
for w, f, pos in entries:
    if w in word_dict:
        continue
    if not (2 <= len(w) <= 8):
        continue
    if f >= 15 or (5 <= f < 15 and len(w) <= 4 and pos in LOW_FREQ_KEEP_POS):
        word_dict[w] = f
        jieba_extra_added += 1

# THUOCL 的地名/机构与诗词表：只取较高 DF 的词，避免大量乡村街道和生僻诗句；
# 只补旧词表没有的词。地点/机构名按 DF 折算并压低上限，避免压过核心常用词。
THUOCL_EXTRA = [
    ('THUOCL_diming.txt', 500, 20),
    ('THUOCL_poem.txt', 200, 5),
]
thuocl_extra_added = 0
for name, min_df, scale in THUOCL_EXTRA:
    path = os.path.join(THUOCL_DIR, name)
    if not os.path.exists(path):
        continue
    with open(path, encoding='utf-8') as f:
        for line in f:
            parts = line.rstrip('\n').split('\t')
            if len(parts) < 2:
                continue
            w = parts[0].strip()
            if not CJK.match(w) or not (2 <= len(w) <= 8):
                continue
            try:
                df = int(parts[1])
            except ValueError:
                continue
            if df < min_df or w in word_dict:
                continue
            word_dict[w] = max(30, min(200, df // scale))
            thuocl_extra_added += 1

# 本项目自行整理的现代常用词（Apache-2.0）：补齐旧词库缺少的现代生活、工作、
# 学习、数码、出行、购物、网络用语等词汇。允许提高已有低频词的频率以改善排序。
COMMON_EXTRA = os.path.join(os.path.dirname(__file__), 'common-extra-words.txt')
# 短语词条（第三列为 p）只用于整词候选和整句分词，不进入相邻字/简拼索引，
# 避免大量短语把“你→好”等常见联想挤出候选栏。
phrase_words = set()
LATIN_PINYIN = {}
EXPLICIT_PINYIN = {}
common_extra_new = 0
common_extra_boosted = 0
if os.path.exists(COMMON_EXTRA):
    with open(COMMON_EXTRA, encoding='utf-8') as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith('#'):
                continue
            parts = line.split('\t')
            if len(parts) < 2:
                continue
            w = parts[0].strip()
            if not CJK.match(w) or not (2 <= len(w) <= 8):
                continue
            try:
                freq = int(parts[1])
            except ValueError:
                continue
            if freq <= 0:
                continue
            phrase_flag = len(parts) >= 3 and parts[2].strip().lower() in ('1', 'p', 'phrase')
            old = word_dict.get(w, 0)
            if freq > old:
                word_dict[w] = freq
                if old == 0:
                    common_extra_new += 1
                    if phrase_flag:
                        phrase_words.add(w)
                else:
                    common_extra_boosted += 1

# 4.12.0 追加的一批现代常用词（本项目筛选整理，Apache-2.0）。
COMMON_EXTRA_412 = os.path.join(os.path.dirname(__file__), 'common-extra-words-4.12.txt')
common_extra_412_new = 0
if os.path.exists(COMMON_EXTRA_412):
    with open(COMMON_EXTRA_412, encoding='utf-8') as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith('#'):
                continue
            parts = line.split('\t')
            if len(parts) < 2:
                continue
            w = parts[0].strip()
            if not CJK.match(w) or not (2 <= len(w) <= 8):
                continue
            try:
                freq = int(parts[1])
            except ValueError:
                continue
            if freq <= 0:
                continue
            if w not in word_dict:
                word_dict[w] = freq
                common_extra_412_new += 1

# 古典名句/名篇片段（公共领域原文；格式：名句<TAB>词频）。只补缺失词条，
# 不覆盖旧词频；全部作为短语词条，避免进入相邻字/简拼索引。
CLASSICAL_QUOTES = os.path.join(OUT_DIR, 'classical-quotes.txt')
classical_quote_new = 0
if os.path.exists(CLASSICAL_QUOTES):
    with open(CLASSICAL_QUOTES, encoding='utf-8') as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith('#'):
                continue
            parts = line.split('\t')
            if len(parts) < 2:
                continue
            w = parts[0].strip()
            if not CJK.match(w) or not (2 <= len(w) <= 20):
                continue
            try:
                freq = int(parts[1])
            except ValueError:
                continue
            if freq <= 0 or w in word_dict:
                continue
            word_dict[w] = freq
            phrase_words.add(w)
            classical_quote_new += 1

# OpenSubtitles 中文口语词频表（MIT）筛出的常用新词：只补现有词库没有的词。
FREQ_EXTRA = os.path.join(os.path.dirname(__file__), 'freq-extra-words.txt')
freq_extra_new = 0
if os.path.exists(FREQ_EXTRA):
    with open(FREQ_EXTRA, encoding='utf-8') as f:
        for line in f:
            line = line.rstrip('\n')
            if not line or line.startswith('#'):
                continue
            parts = line.split('\t')
            if len(parts) < 2:
                continue
            w = parts[0].strip()
            if not CJK.match(w) or not (2 <= len(w) <= 8) or w in word_dict:
                continue
            try:
                freq = int(parts[1])
            except ValueError:
                continue
            if freq <= 0:
                continue
            word_dict[w] = max(20, min(30000, freq))
            freq_extra_new += 1

# 从 wuhgit/CustomPinyinDictionary（CC-BY-SA-4.0）的百万词库中人工挑选的
# 常用短语/现代词条；只补缺失，不覆盖旧词条。
WUHGIT_EXTRA = os.path.join(os.path.dirname(__file__), 'wuhgit-extra-words.txt')
wuhgit_extra_new = 0
if os.path.exists(WUHGIT_EXTRA):
    with open(WUHGIT_EXTRA, encoding='utf-8') as f:
        for line in f:
            line = line.rstrip('\n')
            if not line or line.startswith('#'):
                continue
            parts = line.split('\t')
            if len(parts) < 2:
                continue
            w = parts[0].strip()
            if not CJK.match(w) or not (2 <= len(w) <= 8) or w in word_dict:
                continue
            try:
                freq = int(parts[1])
            except ValueError:
                continue
            if freq <= 0:
                continue
            word_dict[w] = max(20, min(30000, freq))
            wuhgit_extra_new += 1

# 常用短语组合（本项目自行整理，Apache-2.0）：由 tools/gen_phrase_words.py
# 生成的问候、日常对话、时间+动作等 2-8 字短语；只补缺失，不覆盖旧词频。
PHRASE_EXTRA = os.path.join(os.path.dirname(__file__), 'phrase-extra-words.txt')
phrase_extra_new = 0
if os.path.exists(PHRASE_EXTRA):
    with open(PHRASE_EXTRA, encoding='utf-8') as f:
        for line in f:
            line = line.rstrip('\n')
            if not line or line.startswith('#'):
                continue
            parts = line.split('\t')
            if len(parts) < 2:
                continue
            w = parts[0].strip()
            if not CJK.match(w) or not (2 <= len(w) <= 8) or w in word_dict:
                continue
            try:
                freq = int(parts[1])
            except ValueError:
                continue
            if freq <= 0:
                continue
            word_dict[w] = max(20, min(30000, freq))
            phrase_words.add(w)
            phrase_extra_new += 1

# 4.12.2 中文网络流行语（dsh-net-slang 1.2.2，MIT）。只取中文词条/中文别名，
# 全部作为短语词条；超长网络句也可以整串精确匹配，但不进入相邻字/简拼索引。
NET_SLANG = os.path.join(os.path.dirname(__file__), 'net-slang-4.12.2.txt')
net_slang_new = 0
if os.path.exists(NET_SLANG):
    with open(NET_SLANG, encoding='utf-8') as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith('#'):
                continue
            parts = line.split('\t')
            if len(parts) < 2:
                continue
            w = parts[0].strip()
            if not CJK.match(w) or not (2 <= len(w) <= 20):
                continue
            try:
                freq = int(parts[1])
            except ValueError:
                continue
            if freq <= 0 or w in word_dict:
                continue
            word_dict[w] = freq
            phrase_words.add(w)
            net_slang_new += 1

# 4.12.2 中文粗口/生活口语补充（本项目整理，Apache-2.0）。
PROFANITY = os.path.join(os.path.dirname(__file__), 'profanity-4.12.2.txt')
profanity_new = 0
if os.path.exists(PROFANITY):
    with open(PROFANITY, encoding='utf-8') as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith('#'):
                continue
            parts = line.split('\t')
            if len(parts) < 2:
                continue
            w = parts[0].strip()
            if not CJK.match(w) or not (2 <= len(w) <= 20):
                continue
            try:
                freq = int(parts[1])
            except ValueError:
                continue
            if freq <= 0 or w in word_dict:
                continue
            word_dict[w] = freq
            phrase_words.add(w)
            profanity_new += 1

# 4.12.2 纯字母网络缩写（yyds/xswl/awsl 等）：输入同一串小写字母时精确出现。
NET_ABBR = os.path.join(os.path.dirname(__file__), 'net-abbr-4.12.2.txt')
net_abbr_new = 0
if os.path.exists(NET_ABBR):
    with open(NET_ABBR, encoding='utf-8') as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith('#'):
                continue
            parts = line.split('\t')
            if len(parts) < 2:
                continue
            w = parts[0].strip().lower()
            if not ASCII.match(w) or not (2 <= len(w) <= 8):
                continue
            try:
                freq = int(parts[1])
            except ValueError:
                continue
            if freq <= 0 or w in word_dict:
                continue
            word_dict[w] = freq
            phrase_words.add(w)
            LATIN_PINYIN[w] = w
            net_abbr_new += 1

# 4.12.3 按年份补齐的剩余网络词条（含标点/中英混合/数字，来自 dsh-net-slang 1.2.2）。
# 这些词的整串拼音不能只靠 pypinyin 生成（会丢英文/数字或选错多音字），
# 因此源文件直接提供拼音键；候选词仍保留原样的标点/英文/数字。
NET_CHRONO = os.path.join(os.path.dirname(__file__), 'net-slang-chrono-4.12.3.txt')
net_chrono_new = 0
if os.path.exists(NET_CHRONO):
    with open(NET_CHRONO, encoding='utf-8') as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith('#'):
                continue
            parts = line.split('\t')
            if len(parts) < 3:
                continue
            w = parts[0].strip()
            py = parts[1].strip().lower()
            if not w or not ASCII.match(py):
                continue
            try:
                freq = int(parts[2])
            except ValueError:
                continue
            if freq <= 0 or w in word_dict:
                continue
            word_dict[w] = freq
            phrase_words.add(w)
            EXPLICIT_PINYIN[w] = py
            net_chrono_new += 1

# 4.13.0 分类缺口补充（App/品牌、汽车、银行金融、法律、医疗、教育、工作、
# 旅行、餐饮、运动、娱乐等；本项目筛选整理）。只补缺失，全部作为短语。
CATEGORY_GAP = os.path.join(os.path.dirname(__file__), 'category-gap-4.13.0.txt')
category_gap_new = 0
if os.path.exists(CATEGORY_GAP):
    with open(CATEGORY_GAP, encoding='utf-8') as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith('#'):
                continue
            parts = line.split('\t')
            if len(parts) < 2:
                continue
            w = parts[0].strip()
            if not CJK.match(w) or not (2 <= len(w) <= 8):
                continue
            try:
                freq = int(parts[1])
            except ValueError:
                continue
            if freq <= 0 or w in word_dict:
                continue
            word_dict[w] = freq
            phrase_words.add(w)
            category_gap_new += 1

# Down-rank rare/proper-name glyphs (e.g. 銆, 鄂) that jieba gives high
# standalone counts; normal characters keep their familiar jieba ordering.
char_pos = {w: pos for w, f, pos in entries if len(w) == 1}
char_usage = defaultdict(float)
for w, f in word_dict.items():
    if len(w) >= 2 and CJK.match(w):
        for ch in set(w):
            char_usage[ch] += math.log1p(f)
for r, lst in list(char_by_pinyin.items()):
    ranked = []
    for ch, freq, primary, tone in lst:
        pos = char_pos.get(ch, '')
        rare = (pos.startswith(('nr', 'ns', 'nz', 'nt'))
                or pos in ('zg', 'x'))
        usage = char_usage.get(ch, 0.0)
        # Only demote rare/proper-name glyphs with little real word usage;
        # common name/dynasty characters such as 唐/王 keep their normal rank.
        effective = int(round(usage)) if rare and usage < 500 else freq
        ranked.append((ch, max(1, effective), primary, tone))
    ranked.sort(key=lambda x: (-int(x[2]), -x[1]))
    char_by_pinyin[r] = ranked

words = sorted(word_dict.items(), key=lambda x: -x[1])
word_rows = []
for w, freq in words:
    if w in LATIN_PINYIN:
        r = LATIN_PINYIN[w]
        tone = r
    elif w in EXPLICIT_PINYIN:
        r = EXPLICIT_PINYIN[w]
        tone = explicit_tone(w) or r
    else:
        try:
            py = pinyin(w, style=Style.NORMAL, heteronym=False, errors='ignore')
            r = ''.join(x[0] for x in py).replace('ü', 'v').lower()
            tone_parts = flatten_readings(pinyin(w, style=Style.TONE, heteronym=False, errors='ignore'))
            tone = ' '.join(tone_parts)
            if w in TONE_OVERRIDES:
                tone = TONE_OVERRIDES[w]
                # Base pinyin must follow the override too (e.g. 重置 chóng zhì
                # must be indexed under "chongzhi", not "zhongzhi").
                r = ''.join(to_normal(part).replace('u:', 'v').lower()
                            for part in tone.split())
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
        suffix = '\t1' if w in phrase_words else ''
        f.write(f'{w}\t{r}\t{freq}\t{tone}{suffix}\n')

# 简单统计
print('chars', len(chars), 'pinyin_keys', len(char_by_pinyin), 'word_rows', len(word_rows))
print('jieba_extra_added', jieba_extra_added)
print('thuocl_extra_added', thuocl_extra_added)
print('common_extra_new', common_extra_new, 'common_extra_boosted', common_extra_boosted)
print('common_extra_412_new', common_extra_412_new, 'classical_quote_new', classical_quote_new)
print('net_slang_new', net_slang_new, 'profanity_new', profanity_new, 'net_abbr_new', net_abbr_new)
print('net_chrono_new', net_chrono_new)
print('category_gap_new', category_gap_new)
print('freq_extra_new', freq_extra_new, 'wuhgit_extra_new', wuhgit_extra_new)
print('phrase_extra_new', phrase_extra_new)
for p in ['ni','hao','wo','shi','xian','nihao','nihaoma','lv','nv']:
    print(p, [x[0] for x in char_by_pinyin.get(p, [])[:8]])
print('assets:')
for n in ['chars.tsv.gz','words.tsv.gz']:
    p = os.path.join(OUT_DIR, n); print(n, os.path.getsize(p))
