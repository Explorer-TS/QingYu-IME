# 墨海输入法交接文档（原名：轻语输入法）

- 更新时间：2026-12-28
- 当前工作版本：**4.5.1（versionCode 115，已推送 main，GitHub Release：<https://github.com/Explorer-TS/QingYu-IME/releases/tag/v4.5.1>）**
- 上一个公开版本（本次对比基线）：**4.0.0（versionCode 107）**，GitHub Release：<https://github.com/Explorer-TS/QingYu-IME/releases/tag/v4.0.0>，源码提交 / 标签 `6bde8eb` / `v4.0.0`
- 工程目录：`/root/workspace/ime-app`
- 包名：`com.local.qingyuime`
- ABI：`arm64-v8a`（Android 7.0+）
- 旧版详细开发、语音标点排查和测试命令记录：`HANDOVER_LEGACY.md`（本文件记录 4.0.0 之后的状态）
- **下一步：4.5.1 已发布（GitHub 只发布这个最新版本，4.1.0–4.5.0 中间版本未单独发布）；继续做真机复测（加宽空格键空白/长按语音共用、语音滑动；删除最右；逗号键五种标点滑选；摩斯面板 36dp；中性灰白主题；笔画四行）**

## 4.5.1 本次修正（语音键并入空格）

- 移除 4.5.0 的独立「语音」键和未使用的 `KeyAction.VOICE` 触摸分支；原句号位并入空格键。
- 空格键加宽（weight 3.7），轻点输入空格、长按进入语音；取消/翻译/换行手势沿用。摩斯底行现在是 符号、123、逗号、空格、中/英、换行、删除；删除最右；左右三键组权重各 3.35，以空格为中心。
- 保留逗号键多标点选择（5 项，长按默认句号）、36dp 摩斯面板、中性灰白山水墨主题、笔画四行。
- 版本 4.5.1 / 115；`dist/mohai-ime-4.5.1.apk`，77421139 字节（约 77.4MB），SHA-256 `7fa808a979baa352f3bfa3a036a43d5ca818d7546984e231a1bdac3139c66fb9`；签名沿用原密钥。已推送 main、tag v4.5.1 并发布 GitHub Release；只发布最新版本。尚未真机复测。

## 4.5.0 本次更新（摩斯底行、独立语音键与中性灰白）

### 1. 摩斯面板与底行

- 中英文摩斯面板都压到 36dp：英文 26+10，中文 18+9+9；中文输入点横行隐藏；候选拼音加粗保留。
- 摩斯底行改为：符号、123、逗号、空格、语音、中/英、换行、删除（最右）。原句号键移除，句号并入逗号键。
- 逗号键长按打开 5 项选择器（逗号、句号、省略号、叹号、问号），默认句号；长按后左右滑动按步进选择。实现扩展了 `Key.choices`、5 格弹窗数组和步进选择；其他标点/字母弹窗保持原行为。
- 新增 `KeyAction.VOICE`：按住即开始语音，拖动继续走 onVoiceMove，松手 onVoiceEnd，取消 onVoiceCancel；空格长按语音保留。删除键移到最右；左右主键组配重相等。

### 2. 中性灰白主题

- 去掉偏绿：浅色为中性冷灰白、近白键帽/卡片、灰蓝强调；深色为中性墨灰和浅灰白文字；朱红「墨」印章保留。
- 更新 `UiPalette` 与 `MohaiThemeLight`/`MohaiThemeDark`，撤销上一版灰绿背景；系统栏、对话框/复选框强调色同步改为灰蓝/中性灰。
- 文档和应用内帮助改为「灰白山水墨」「灰蓝点缀」，不再出现青绿/灰绿描述。

### 3. 构建与验证

- 版本 4.5.0 / 114；`dist/mohai-ime-4.5.0.apk`，77421139 字节（约 77.4MB），SHA-256 `ec98bd275fec8bfe63fd5333575f35f0905dd45f04f0466e187785a4deb87b61`；签名沿用原密钥。尚未真机复测；未提交、未推送、未发布。
- README 主机测试列表 16 项全部通过；全量编译通过；更新 README、CHANGELOG、HANDOVER 并新增 `RELEASE_NOTES_4.5.0.md`。
- 真机重点：36dp 摩斯面板的小字号可读性；逗号键长按弹窗 5 项是否好选；语音键按住/滑动/松手与空格长按是否一致；删除最右是否顺手；中性灰白浅/深色是否还有偏色。

## 4.4.1 本次修正（灰白水墨、摩斯三行、笔画四行）

### 1. 摩斯中文面板

- 中文/英文总高统一为 56dp；中文为 28dp 候选行 + 14dp 拼音行 + 14dp 摩斯码行。
- 删除第四行「输入」点横；候选字词、拼音和对应摩斯码保留；首个及相同基础拼音的候选拼音加粗，拼音行的匹配拼音也加粗（参考 26 键）。
- 中文候选字 15sp、候选拼音 9sp、详情行 10sp、空提示 10.5sp；英文布局不变。

### 2. 笔画键盘

- 恢复四行标准高度（188dp）：上排一/丨/丿，下排丶/乙居中，第三行独立「重输/删除」（整行两键），底行保留符号、123、空格、中/英、换行。
- 笔画字根 24sp/小字 9sp，重输/删除 16sp，底行 13sp；五个笔画键大小不变。

### 3. 灰白山水墨主题

- 4.4.0 的暖宣纸配色改为冷灰白山水墨：浅色底色、键帽、键线、候选和卡片全部去掉米黄，使用冷灰白/近白/墨灰、青蓝强调和朱红印章；深色改为中性墨灰。
- 更新 `UiPalette`、`MohaiThemeLight`/`MohaiThemeDark` 样式、窗口/导航栏、状态栏和系统控件强调色；`paperBackground()` 改名 `inkWashBackground()`。
- 设置页外观说明、README、发布说明同步；4.4.0 的暖宣纸说明作为历史保留。

### 4. 构建与验证

- 版本 4.4.1 / 113；`dist/mohai-ime-4.4.1.apk`，77421139 字节（约 77.4MB），SHA-256 `9f55193fd067ec59582c4f5b823dbcada73314e7e2213e203778b5ebabe2f94b`；签名沿用原密钥。尚未真机复测；未提交、未推送、未发布。
- README 主机测试列表 16 项全部通过；全量编译通过；更新 README、CHANGELOG、HANDOVER 并新增 `RELEASE_NOTES_4.4.1.md`。
- 真机重点：摩斯中文三行在系统大字号下是否截字；候选摩斯码是否完整；拼音加粗可读性；笔画第三行和底行操作；灰白山水浅/深色的实际观感。

## 4.4.0 本次更新（墨海风格、输入法细节与剪贴板提示）

### 1. 输入法布局

- 仓颉键帽去掉拉丁字母，只显示字根并缩到 15sp；Z 位改为「重」清空当前编码。
- 摩斯中文面板：候选行 12dp + 三条 8dp 详情行，共 36dp；中文候选行横向显示候选字与拼音；英文面板维持原高度。
- 笔画键盘改为三行：一/丨/丿，丶/乙居中，非笔画功能键合并到底部一行；笔画键大小不变。
- 语音面板打开时，上方功能键栏始终显示；收起后恢复。

### 2. 剪贴板

- 保留旧式上方文本框粘贴建议，单次显示；右侧「返回」复用联想的关闭按钮。
- 在输入法内复制、外部复制后首次打开输入法时显示；摩斯页和手写页也纳入。
- 新增 `Prefs.isClipboardPasteHintEnabled`（默认 true）和设置页「复制粘贴提示」开关；关闭后不再自动出现，手动粘贴仍可用。

### 3. 墨海视觉

- `UiPalette` 改为宣纸水墨浅色和深墨蓝深色；键盘背景带轻微纸张渐变，活动标签使用朱红印章色。
- 设置/新手引导/模型管理/开发者页改用衬线标题和纸张渐变；设置与新手引导标题旁加朱红「墨」印章。
- 新增 `MohaiThemeLight` / `MohaiThemeDark`，设置、新手引导、模型管理、开发者页和键盘预览改用自定义主题；这些页面的系统对话框和复选框跟随墨海强调色。
- 为支持主题资源 ID，`build.sh` 的 aapt2 link 现在生成 `R.java` 并加入 javac 源列表。

### 4. 测试、构建与文档

- 版本 4.4.0 / 112；`dist/mohai-ime-4.4.0.apk`，77421139 字节（约 77.4MB），SHA-256 `7dea2c130e7376a4bbe7fb72c9f5b622ff97114693ba2edddc676028a71445f5`；签名沿用原密钥。尚未真机复测；未提交、未推送、未发布。
- README 主机测试列表 16 项全部通过；全量编译通过。
- 更新 README、CHANGELOG、HANDOVER，并新增 `RELEASE_NOTES_4.4.0.md`；无新增第三方资源或许可证。
- 真机重点：摩斯 36dp 四行在各机型和系统大字号下是否截字；仓颉字根可读性；笔画三行布局；语音时顶部功能栏与输入框高度；粘贴提示在摩斯/手写页及返回按钮；宣纸/深墨蓝对比度。

## 一、4.3.0 做了什么（仓颉、笔画、摩斯、新手指引与用户图标）

### 1. 仓颉与笔画输入

- 新增 `CangjieEngine` 和 `assets/dict/cangjie.tsv.gz`：来源 Jackchows/Cangjie5（MIT），过滤后 33,801 条（CJK 基本区、扩展 A、〇）；A-Y 可用（X=難），Z 保留不用。26 键布局在字母键下标注字根；完整编码查候选，候选条保留编码行。
- 新增 `StrokeEngine` 和 `assets/dict/stroke.tsv.gz`：来源 takushun-wu/han-ideographs-stroke-order（CC0），27,600 条；三列四行笔画键盘（一/丨/丿/丶/乙），前缀匹配按主词频排序，重输清空，候选条保留笔画编码行。
- `Page`/`ChineseLayout`、`Prefs.INPUT_MODES`、输入模式顺序迁移、功能键「仓颉」「笔画」与回调均已接入；设置页、首次引导会自动列出这两种模式。

### 2. 摩斯输入

- 新增 `MorseEngine`（`tools/MorseCheck.java` 主机测试）：英文使用内置英语词表（20,500 词，另支持整串恰好等于单个标准字母时的单字母回退）；中文使用 `chars.tsv.gz` 的全部字音和 `words.tsv.gz` 前 20,000 词，按拼音字母的摩斯前缀预测，共 35,133 条中文候选。
- 完整摩斯匹配优先于更长前缀；英文条目/中文条目都按词频排序。`Candidate` 增加 `morse`、`pinyin` 字段供面板显示。
- `KeyboardView.buildMorse()`：上方三行合并为左点/右横两块大键（点=短、横=长），底行保留 26 键底行并补删除键；`MorsePanelView` 用多行预测面板替代候选条和顶部功能栏。英文候选显示单词及摩斯码；中文显示候选字/词及拼音、当前拼音字母、对应摩斯码和当前输入点横。
- 默认英文输出，点「中/英」切换中文（`morseChinese`），空格长按保留语音；`MorsePanelView` 的选中详情使用首候选。

### 3. 首次安装新手指引

- 新增 `OnboardingActivity`，在首次打开设置页时启动：第一步多选语音/翻译模型（语音基础包、SenseVoice、Vosk 小/中/大、全部翻译插件；显示体积和状态，汇总已选体积）；第二步勾选并排序输入法。完成后保存顺序并排队下载所选模型。
- 旧的一次性语音基础包提示被替换；`Prefs.isOnboardingShown` 防止重复，旧 `voice_pack_prompt_shown` 为 true 的升级用户不弹引导。模型列表不含内置简繁；Vosk 中模型在引导中单列。
- 模型下载仍用 `ModelDownloadManager`（单线程队列），旧包和下载地址不变。

### 4. 应用图标

- 按用户要求改用其提供的图标素材：左上圆角方形作为 `android:icon`，下方圆形作为 `android:roundIcon`（清单的 `roundIcon` 改指 `@mipmap/ic_launcher_round`）。
- 4.2.0 的程序化墨蓝键帽图标、`mipmap-anydpi-v26/ic_launcher.xml` 和 adaptive 图层已移除；提供 48/72/96/144/192px 方形和圆形两个系列。预览：`dist/icon-preview.png`、`dist/icon-preview-round.png`。

### 5. 测试、构建与许可

- README 主机测试列表扩为 16 项，新增 `ShapeInputCheck`（仓颉/笔画）和 `MorseCheck`；全部通过。
- 版本 4.3.0 / 111；`dist/mohai-ime-4.3.0.apk`，77417043 字节（约 77.4MB），SHA-256 `c4ecdc304ac28da9144d4a2a3c7a450e3f7ed46fc3b17b1ec5894943dbb36ffe`；签名沿用原密钥。尚未真机复测；未提交、未推送、未发布。
- 新增 Cangjie MIT、笔顺 CC0 许可证，`THIRD_PARTY_NOTICES` 第 29/30 条；README、CHANGELOG、RELEASE_NOTES_4.3.0 已更新。

### 6. 升级影响

- 包名、签名、词库、SharedPreferences 文件名、模型地址和 4.0.0 模型包不变；旧设置/自定义词/学习记录保留。
- 旧用户输入模式一次性追加仓颉/笔画/摩斯；新手指引只对首次安装显示。图标资源变化，旧桌面快捷方式可能需刷新缓存。

## 二、4.2.0 做了什么（图标、表情、默认剪贴板与标点增强）

### 1. 新应用图标

- 新图标设计 A：深海墨蓝渐变背景 + 白色立体键帽 + 墨滴 + 三道叠浪 + 红色「墨」印章，表达「键盘输入 + 墨 + 海」。
- 生成资源：`res/mipmap-mdpi`（48）、`mipmap-hdpi`（72）、`mipmap-xhdpi`（96）、`mipmap-xxhdpi`（144）、`mipmap-xxxhdpi`（192）的 `ic_launcher.png`；`res/mipmap-anydpi-v26/ic_launcher.xml` 指向 `drawable-nodpi/ic_launcher_background.png` 与 `ic_launcher_foreground.png`（432×432，前景按 108dp adaptive safe zone 设计）。清单改为 `android:icon="@mipmap/ic_launcher"` 并增加 `android:roundIcon="@mipmap/ic_launcher"`；旧 `drawable/ic_launcher.png` 也同步为新图以兼容潜在旧引用。
- 图标全部本地生成，不引入第三方图片；`dist/icon-preview.png` 是交流用预览图。

### 2. 表情面板扩充与分类

- 新增 `app/src/main/java/com/local/qingyuime/ime/EmojiCatalog.java`：832 个常用 emoji（无 ZWJ 组合/肤色变体），按 9 类分组：笑脸 105、手势 68、爱心 32、动物 118、食物 102、运动 50、出行 113、物品 184、符号 60；每组末尾用空字符串补到 6 的倍数，保证分类从新行开始。
- `EmojiPanelView`：顶部 9 个分类标签（笑脸/手势/爱心/动物/食物/运动/出行/物品/符号）可点击跳转，滚动时按顶部行更新高亮；网格仍 6 列、5 可见行、上下滚动；空白占位只用于对齐，不绘制也不插入；emoji 字号调为 19sp，底部返回/删除不变。
- 设置页和 README 的 6 列大间距旧描述改为「832 个 / 9 类 / 顶部标签」。

### 3. 默认底部最右功能键改为剪贴板

- `Prefs.DEFAULT_UTILITY_SLOTS[3]`、`Prefs.getRightUtilityAction` 的兜底、`ImeView.slotActions[3]` 均从 `COPY` 改为 `CLIPBOARD`；`resetUtilitySlots` 随之恢复默认剪贴板。
- 已有用户如果明确保存过第 4 键/`utility_right`，保留其设置；只有未保存过自定义的才会看到新的剪贴板默认。设置页帮助、README 的三处默认说明同步。

### 4. 语音标点类型增强

- 新增 `PunctuationRefiner.java` 与 `TitleLexicon.java`（纯 Java，可主机测试），`VoicePunctuation.analyze` 额外计算问号/感叹号概率；`ImeService.punctuateVoiceText` 在 FireRedPunc/ct-punc 之后调用增强器。
- 中文句末策略：模型未给句末标点时按句义补 `。`/`？`/`！`/`……`（不再一律补逗号）；模型给出 `。` 但疑问词/吗/A 不 A 等判为问句时改问号；感叹词、感叹短语和句末语气词判为感叹时改感叹号；保守识别迟疑尾句和已有省略号。
- 问句/感叹句保护：`我知道你去哪里`、`我什么都吃`、`我不管你去哪里`、`太阳出来了啊` 等不误判；`天哪` 作为感叹而非「哪」问句。
- 逗号升级：独立问句/感叹句分句（`太好了，我们走吧`、`你去哪里，我跟你去`）将逗号升级为 `！`/`？`；`我那个，我想想` 升级为省略号。
- 书名号：471 个常见书名/影视/动画/歌曲词条；`红楼梦`、`你好，李焕英`、`三体` 等；模糊短标题（`活着`/`三体`/`围城` 等）必须邻近 `书/小说/电影/看过/听过` 等提示；引号内已知标题转书名号；`三体问题` 不误包。
- FireRed 句末问号决策：问号概率 ≥0.18，或 ≥0.08 且保守规则判为问句；由此 `你叫什么名字`/`你什么时候来北京`/`这道题怎么做` 等在 FireRed 路径会更稳定地得到问号。ct-punc 兜底与直接规则路径仍可工作。
- 语音自动标点默认仍关；模型包仍 4.0.0。`VoicePunctuation` 只改问号决策，不增加模型权重。
- 自动句末标点替换：`armVoicePeriodReplacement`/`replaceVoicePeriodWithPunctuation` 现在支持末尾 `？`、`！`、`……`（以及句号/逗号）；末尾为 `……` 时 `autoTrailingPunctuation` 为 false，避免下一轮只删一个省略号。`ImeService.isPunctuationChar` 增加 `…`。

### 5. 测试与构建

- 新增 `PunctuationRefiner.java`、`TitleLexicon.java`、`EmojiCatalog.java`；`tools/VoiceCommaCheck.java` 增加中文句末、问句/感叹句/省略号、书名号、英文兜底、纯标点和幂等性断言；README 主机编译列表已补两个新标点类。
- 全量编译与 README 完整 14 项主机测试通过。尚未真机复测。
- 版本 4.2.0 / 110（新增功能，次版本号）；`dist/mohai-ime-4.2.0.apk`，76,867,696 字节（约 76.9MB），SHA-256 `33d9b52e858247965f1b0a14889c0e2d4af81594e85bf2b0b4489d6c55dc7a47`；应用名/输入法名仍为「墨海输入法」，新图标资源已进 APK，签名沿用原密钥。未提交、未推送、未发布。

## 三、4.1.1 做了什么（官方更名）

- 应用显示名由「轻语输入法」（QingYu IME）改为「墨海输入法」（Mohai IME）：更新了 `strings.xml` 的 `app_name` / `ime_name`、设置页标题/按钮/状态提示/说明、剪贴板标签、语音诊断标签和测试用词；包名、签名、SharedPreferences 文件名和内部类名保持不变，避免破坏升级和本地数据。
- 设置页最下方新增「关于改名」卡片，并在页脚写明原名：**墨海输入法（原名：轻语输入法）**。卡片说明官方更名、不是盗版/重打包/第三方改版，并说明 `com.local.qingyuime` 包名、签名、旧设置、自定义词、学习记录和模型下载不变，旧版可直接升级。它是设置页 `buildUi()` 中「致谢」卡片之后、版本页脚之前的最后一个卡片；页脚自身也带原名。
- 版本：**4.1.1 / versionCode 109**（品牌更名是兼容的可见标识/文档变更，按修订号升版；4.1.0 是更名前的本地未发布构建，后被 4.1.1 接替，4.1.1 后由 4.2.0 接替）。
- 构建产物：`dist/mohai-ime-4.1.1.apk`，76,625,355 字节（约 76.6MB），SHA-256 `ab38101a36036fc3e13932617bf6027fa8065d63f60bc8d8652b9ee496d95e7f`；已确认 versionCode 109 / versionName 4.1.1、`application-label` 和 `ime_name` 均为「墨海输入法」、设置页更名文本已进 dex、签名沿用原密钥。
- 全量编译和 README 完整主机测试列表 14 项通过；`PinyinCheck` 的自定义词例改为「墨海输入法」（`mohaishurufa` / `664247487832`）。尚未真机复测。
- 相关文档：README、NOTICE、PUBLISHING、THIRD_PARTY_NOTICES、CHANGELOG、RELEASE_NOTES_4.1.0/4.1.1 已补更名说明；GitHub 仓库地址暂沿用 `Explorer-TS/QingYu-IME`，模型包继续沿用 4.0.0 附件。

## 四、4.1.0 做了什么（已被 4.2.0 接替）

### 1. 词库扩展（主词表 194,203 → 200,528 条）

- 新增 `tools/freq-extra-words.txt`（6,246 条）和 `tools/build_freq_words.py`：从 hermitdave/FrequencyWords（MIT，OpenSubtitles 中文词频表）筛出 2–8 字简体新词，原始出现次数 ≥100，词频按 count/8 折算并限制在 20–30000。原始 8.3MB 词频文件不提交，脚本默认从 `tools/zh_cn_full.txt` 读取。
- 新增 `tools/wuhgit-extra-words.txt`（64 条）：是从 wuhgit/CustomPinyinDictionary（CC-BY-SA-4.0，GitHub 上 20260101 版本，1,498,781 条）人工挑选的常用短语/现代词，补齐中国人、美国人、大家好、在哪里、等一下、我知道了、软件更新、无线耳机等。
- `tools/common-extra-words.txt` 再补 15 条现代词（你好世界、今晚天气、中午好、会员订阅、电子身份证、智能客服、数据标注、探店、避坑、自助点餐、排队取号、隐私政策、用户协议、外卖员、配送员）。
- `tools/gen_dict.py` 的顺序：旧词表 → jieba 扩围 → THUOCL → `common-extra-words.txt`（允许提高旧低频词）→ `freq-extra-words.txt` → `wuhgit-extra-words.txt`；两个新来源只补缺失词条，不覆盖旧词频。旧词条/旧词频已验证保持不变；`chars.tsv.gz` 解压内容完全一致（gzip 头时间不同导致文件哈希会变）。
- 词库数量：`words.tsv.gz` 200,528 条 2–8 字词；单字仍 11,580 个；`extra-words.tsv.gz` 966,632 条 3–8 字扩展词（9,899,769 字节）。`words.tsv.gz` 3,719,257 字节。

### 2. 百万扩展词库层（新增）

- 资产：`app/src/main/assets/dict/extra-words.tsv.gz`，966,632 条 3–8 字词，来自 wuhgit 百万词库；生成时过滤繁体写法、排除主词库已有词，并按拼音排序（行格式 `词<TAB>拼音`）。
- 引擎：`PinyinEngine.ExtraWords` 用排序字节串 + 偏移表存放，`loadExtra(InputStream)` 单独加载；只在 26 键整串全拼精确匹配时补候选（最多 12 条），位置在主词库整词之后、整句推测之前；不参与简拼、模糊音、整句 DP、联想和主词库排序。
- `ImeService.loadDictionary()` 在主词典就绪后单独加载扩展层，失败只记日志、不影响主词库。扩展层加载完成由 `loadDictionary` 末尾的 `mainHandler.post(updateCandidatesUi)` 刷新候选。
- 宿主实测：主词典约 0.8–1.0 秒加载，扩展层约 0.3 秒；默认 26 键基线堆占用约 115MB，加入扩展层后约 157MB（`-Xmx512m` 下 `Runtime` 测量，仅作相对参考）。

### 3. 26 键推测优化

- 简拼：`PinyinEngine` 新增 `wordsByInitials`（用 tone 列的声部分界生成首字母，必要时按拼音音节回退切分）、词链 DP、辅助音节过滤（`n/m/ng/hm/hng` 不参与拼音判定），以及 `MIN_INITIALS_WORD_FREQ=50` 的最低词频门槛和 `WORD_CHAR_SUPPORT=0.25` 的字频支持度。`zgr→中国人`、`nh→你好`、`wm→我们`、`wsm→为什么`；`sh→是` 的拼音候选仍在简拼词之前。
- 长串整句：长度为 8 以上且 `parseAllPinyin` 成功的 26 键拼音进入 `bestSentenceStates`，词/字混合 beam，`SENTENCE_BEAM=8`、`SENTENCE_CHAR_TOP=4`、`SENTENCE_WORD_TOP=2`、`SEGMENT_PENALTY=2.0`、`WORD_CHAR_SUPPORT=0.25`；整词优先于整句，末尾半截音节不猜整句。示例：`woxiangqubeijing→我想去北京`、`nihaoshijie→你好世界`、`wobuzhidao→我不知道`、`jinwantianqi→今晚天气`、`zheshishenme→这是什么`。
- 邻键纠错：新增 QWERTY 键距表 `KEY_DISTANCE`（正交 1、对角 2、远键 3）；`typoFixes` 中缺字优先级 1、邻键替换 2、对角键替换 3、任意字母替换 4、多字 5，交换仍为 0。长串新增 `SentenceRepair`：从两端找不可解析窗口（要求前缀 ≥3 且窗口 ≤6），对窗口做一次交换/邻键替代/插入/删除等修正并用单最佳 DP 打分，`MIN_REPAIR_SCORE=2.0`；`nihaoshijje→nihaoshijie`（候选「你好世界」），`woxiangqv` 给出纠正整句；合法拼音、`nihao`、`nihaoshijie`、半截音节 `woxiangq` 不会被判为误触。
- 内存：`load()` 不再预建 T9、14 键、模糊音 T9 索引，改为 `ensureT9Index/ensure14Index/ensureFuzzyT9Index` 按需构建；26 键模糊音索引仍在加载时构建（鼻音输入几乎每次都会用到）。

### 4. 测试、构建与文档

- 已更新 `tools/PinyinCheck.java`（简拼、整句、扩展层；并修改了 4.0.0 原先“长串无整词不猜整句”的预期）、`tools/TypoCheck.java`（邻键、长串、半截音节、`woxiangqv`）。
- 主机侧通过：全量 `javac` 编译和 README 完整主机测试列表（14 项）：`PinyinCheck`、`ShiftStateCheck`、`CorrectionCheck`、`ContextCheck`、`TypoCheck`、`VoiceAudioCheck`、`VoiceCommaCheck`、`NextCharCheck`、`ZhConvertCheck`、`VoiceMediumCheck`、`ModelPackCheck`、`EmailSuffixCheck`、`WubiCheck`、`CalculatorCheck`。
- 4.1.0 APK（旧名、本地未发布，后被 4.1.1 接替）：`dist/qingyu-ime-4.1.0.apk`，76,625,355 字节（约 76.6MB），SHA-256 `e7c1662e8ac62b88aaf5e1b7df89adb4118c13f1114be01ac6b5589b135b8ec0`；已确认 versionName 4.1.0 / versionCode 108、签名通过、包含 `assets/dict/extra-words.tsv.gz`。
- 文档：已更新 README、CHANGELOG、新建 `RELEASE_NOTES_4.1.0.md`；新增许可证 `wuhgit-CC-BY-SA-4.0.txt`、`frequencywords-MIT.txt`，`THIRD_PARTY_NOTICES.txt` 新增第 27/28 条。
- **尚未完成真机复测**：扩展词库加载耗时/内存、候选栏滚动、4M 重排对整句/简拼的实际排序、长串纠错在真实输入中的体验都还没有实测。

## 五、当前保留的 4.0.0 约定（不要改坏）

- 4.0.0 的轻量 APK/模型包结构不变；4.3.0 继续使用 4.0.0 的 `qingyu-ime-4.0.0-voice-base.zip`、`qingyu-ime-4.0.0-sensevoice.zip` 两个附件，默认下载源仍指向 v4.0.0 Release。
- MacBERT4CSC 继续停用（`VOICE_CONTEXT_CORRECTION_ENABLED=false`），4.3.0 APK 不包含其权重。
- ONNX Runtime 仍为 1.28，不替换定制 `libonnxruntime.so`；不要改语音标点/模型包结构。
- 大模型权重和模型包不提交进 Git；`dist/`、签名密钥等仍忽略。
- 公开仓库不包含模型权重；模型包只在 Release 附件。

## 六、许可证与来源边界

- `tools/freq-extra-words.txt` 及其派生词条来自 FrequencyWords（MIT，OpenSubtitles 词频），原始 `zh_cn_full.txt` 不提交。
- `extra-words.tsv.gz` 和 `tools/wuhgit-extra-words.txt` 来自 wuhgit/CustomPinyinDictionary（CC-BY-SA-4.0）；扩展层的扫描文件要保留 `wuhgit-CC-BY-SA-4.0.txt` 与第三方声明，对外分发时该派生部分继续按 CC-BY-SA 4.0。
- 重新生成主词库：先准备 `tools/zh_cn_full.txt`（或跳过 `build_freq_words.py`，直接用已提交的 `tools/freq-extra-words.txt`），然后 `python3 tools/gen_dict.py`。`gen_dict.py` 不生成 `extra-words.tsv.gz`；扩展层用 `tools/build_extra_words.py --input wuhgit_dump.txt` 从 wuhgit 文本 dump 重新过滤生成（要求 3–8 字、简体、排除主词库已有词），主词库变化后要重跑以免重复。
- 视频里的“百万词库”原始 123 云盘链接已失效；本次实际使用的是 GitHub 上同类的 wuhgit/CustomPinyinDictionary，并做过同词频核对。若用户之后提供原包，可按同样方式只补缺失词并保留当前许可/排序策略。

## 七、下一步建议

1. 真机安装 4.3.0，首先检查三种新输入法：仓颉编码选字（尤其 X=難、Z 不用）、笔画前缀/重输、摩斯左右大键与多行面板；摩斯中文详情是否要跟随当前高亮候选（目前使用首候选）。
2. 检查首次安装引导：模型多选/体积汇总/排队下载、输入法勾选与 ↑↓ 排序、至少保留一个、旧包升级不重复弹；同时确认模型下载仍在设置页可见。
3. 检查用户提供的方形/圆形图标在桌面和输入法管理页的裁切，以及旧桌面快捷方式缓存是否需要刷新；4.3.0 已去掉 adaptive 图层。
4. 回归语音/标点/4M/手写等既有功能；若整句排序不理想，在有 4M 模型和无 4M 模型两种状态下分别评估，再调参数。
5. 若摩斯预测噪声过大，优先考虑加入字母/音节分隔或调整候选排序；不要无分隔地继续扩大词表而不验证候选可读性。
6. 视需要把扩展词覆盖接到九键/14 键（当前只在 26 键全拼精确匹配），或给扩展词补充词频/声调注音；这会增加索引/体积，先评估内存。
7. 用户明确要求发布时：确认版本号/签名/模型包附件，提交、打 tag、发 Release；4.3.0 不需要重建模型包。如果用户要改 GitHub 仓库名，注意旧链接会重定向但仍需同步 README/脚本；目前仓库仍为 `Explorer-TS/QingYu-IME`。
8. 不要重新启用 MacBERT，不要改 ORT；除非用户明确要求，不要直接推送或发版。
