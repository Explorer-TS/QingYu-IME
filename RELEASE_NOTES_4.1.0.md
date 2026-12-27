# 轻语输入法 4.1.0

> 历史说明：4.1.0 是更名前的本地未发布构建，仍使用旧名「轻语输入法」；后续 4.1.1 已官方更名为「墨海输入法」，当前本地版本为 4.3.0，说明见 [RELEASE_NOTES_4.3.0.md](RELEASE_NOTES_4.3.0.md)。

本版本相对 4.0.0：词库继续扩充并新增「百万扩展词库层」，同时优化 26 键输入时的三类推测——只输入拼音首字母时的简拼、输入一长串拼音时的整句推测，以及按错相邻按键时的纠错。

> 状态：本地构建已通过，尚未提交、推送或发布 Release；语音模型继续使用 4.0.0 的发布附件。

完整逐版记录见 [CHANGELOG.md](CHANGELOG.md)。

## 词库

- 主词表从 194,203 条增至 **200,528 条**（2–8 字，净增 6,325 条）；**旧词条与旧词频保持不变，单字表内容不变**。
- 新增来自开源中文口语词频表（FrequencyWords / OpenSubtitles，MIT）的 6,246 条常用新词，例如：这是、我要、我能、我来、他会、闭嘴、很棒、跟我来、慢点、别急、真的吗、收银台。
- 从 GitHub 上的 [wuhgit/CustomPinyinDictionary](https://github.com/wuhgit/CustomPinyinDictionary)（CC-BY-SA 4.0，约 150 万词条）中人工挑选 64 条常用口语短语/现代词，补充中国人、美国人、大家好、在哪里、等一下、我知道了、软件更新、无线耳机等。
- 新增 `extra-words.tsv.gz`：**966,632 条 3–8 字扩展词**，同样来自该百万词库。它只在 26 键整串全拼**精确匹配**时出现（最多 12 条），不参与简拼、模糊音、整句推测、联想和主词库排序，用低成本换来了专名、地名、领域词和生僻词的大量覆盖。
- 扩展词库用「排序字节串 + 偏移表」存放；宿主实测主词典约 1 秒加载、扩展层约 0.3 秒，约增加 38MB 堆内存。
- 相关工具：`tools/freq-extra-words.txt`、`tools/wuhgit-extra-words.txt`、`tools/build_freq_words.py` 和 `tools/common-extra-words.txt`；许可证与来源已写入 `app/src/main/assets/licenses/` 和 `README.md`。

## 26 键输入推测

- **简拼**：只输入声母时会按整词/词链给出候选，例如 `zgr→中国人`、`nh→你好`、`wm→我们`、`wsm→为什么`。本来就能按完整拼音读出的输入仍优先走拼音（如 `sh→是`，后面再补 上海/生活）。
- **长串拼音整句**：长度 ≥8 且能切成完整音节时，会给出整句推测，例如 `woxiangqubeijing→我想去北京`、`nihaoshijie→你好世界`、`wobuzhidao→我不知道`、`jinwantianqi→今晚天气`、`zheshishenme→这是什么`。整词仍优先于整句；末尾还是半截音节时不猜整句。
- **误触纠错**：键盘上下左右相邻按键和斜对角按键的误触会优先于任意字母；长串中只有一小段无法解析时会自动定位并尝试一次修正，例如 `nijao→nihao`、`nihap→nihao`、`nihaoshijje→nihaoshijie`（整句显示「你好世界」）；合法拼音、半截音节（如 `woxiangq`）不会被强行改正。
- 以上推测只改变**候选排序/候选内容**，不会自动上屏；4M 候选重排模型（默认开）还会对整句和简拼候选继续排序。

## 性能与兼容性

- T9、14 键和模糊音 T9 索引改为首次使用时构建；默认 26 键加载旧词库时的宿主堆占用从约 185MB 降到约 115MB。加入 6,325 条主词和 96.7 万扩展词后约 157MB。
- 4.1.0 APK 约 **76.6MB**（4.0.0 约 67MB）；语音基础包、SenseVoice 包、Vosk、翻译模型和 4M 重排模型均未改变，继续按需下载/沿用 4.0.0 附件。
- MacBERT4CSC 仍停用；ONNX Runtime 仍为 1.28；语音/标点逻辑未改；模型包结构未改。
- 不改变现有设置、模型包、自定义词、学习词频和剪贴板行为；升级无需迁移。

## 验证

- 全量 `javac` 编译通过；README 完整主机测试列表 14 项全部通过（`PinyinCheck`、`ShiftStateCheck`、`CorrectionCheck`、`ContextCheck`、`TypoCheck`、`VoiceAudioCheck`、`VoiceCommaCheck`、`NextCharCheck`、`ZhConvertCheck`、`VoiceMediumCheck`、`ModelPackCheck`、`EmailSuffixCheck`、`WubiCheck`、`CalculatorCheck`）。
- `PinyinCheck` 已加入简拼、长串整句、扩展词精确匹配/部分串不命中的断言；`TypoCheck` 已加入邻键、长串误触、半截音节和 `woxiangqv` 的断言。
- APK 为 versionName 4.1.0 / versionCode 108，已签名，包含 `assets/dict/extra-words.tsv.gz`。
- **尚未做真机复测**：真机上的加载耗时、内存、候选栏滚动和 4M 重排效果还需要实测；尤其是扩展词层和长串整句的实际体验。

## 下载

- `qingyu-ime-4.1.0.apk`：76,625,355 字节（约 76.6MB）；SHA-256：`e7c1662e8ac62b88aaf5e1b7df89adb4118c13f1114be01ac6b5589b135b8ec0`
- 语音基础包：`qingyu-ime-4.0.0-voice-base.zip`（沿用 4.0.0，约 259MB）
- SenseVoice 包：`qingyu-ime-4.0.0-sensevoice.zip`（沿用 4.0.0，约 160MB）

Android 7.0+，arm64-v8a。
