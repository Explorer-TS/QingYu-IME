# 轻语输入法交接文档

- 文档日期：2026-12-27
- 对应构建：**4.0.0 / versionCode 107**
- 最新本地 APK：`dist/qingyu-ime-4.0.0.apk`（66,614,486 字节，约 67MB）
- APK SHA-256：`e75025ad92adc3f36fef94a5ba0cefedf985b4454fc3549c731996e4a39235a5`
- GitHub Release：<https://github.com/Explorer-TS/QingYu-IME/releases/tag/v4.0.0>（2026-12-27 发布，最新公开版本；3.37.0/3.38.0 未单独发布，内容并入 4.0.0）
- 源码提交 / 标签：`6bde8eb` / `v4.0.0` 已发布；上一个公开版本为 `221b7b2` / `v3.36.18`
- 工程目录：`/root/workspace/ime-app`
- 包名：`com.local.qingyuime`
- 3.36.14/3.36.15/3.36.16 已由用户真机安装并复测（19:20、19:41–19:42、19:55–19:57 设备诊断记录）；3.36.17 已由用户口头确认“成功了”（关闭时衔接处补标点生效，未提供新的诊断文本）；3.36.18 已构建、签名，并**由用户要求发布到 GitHub Releases**；尚未收到 3.36.18 的新语音诊断文本。3.37.0/3.38.0 为本地词库中间构建；4.0.0 按用户选择的 A 方案实现并构建，**已按用户要求发布到 GitHub Releases，模型包已上传**；4.0.0 尚未安装复测。
- 发布产物：GitHub Release 附件 `qingyu-ime-3.36.18.apk`（587,622,529 字节），源码已推到 `main`，并打了 `v3.36.18` 标签。公开对比说明为 `RELEASE_NOTES_3.36.18.md`（对比 3.28.2）。
- 4.0.0 变更：轻量底座 APK 66,614,486 字节；大模型移出 APK，改为下载包——语音基础包 `dist/qingyu-ime-4.0.0-voice-base.zip`（258,714,902 字节，SHA-256 `e8f1804e1ae21ac6ce5c99d09a480fc2e45e499eb5d5a649f1d658e4a4faf009`）和 SenseVoice 包 `dist/qingyu-ime-4.0.0-sensevoice.zip`（160,308,527 字节，SHA-256 `6a60f837a532fe276215a181bdd0b0422e13481abae12a07f4cd981f771b8794`）。APK 保留全部 native 运行时、词典、Handwritten、4M、ochwpro、fastText lid；默认语音已改为需下载语音基础包，未下载时语音键会打开模型管理页；首启有非强制推荐下载；MacBERT 默认停用且本次不随包发布。Release v4.0.0 已上传 APK 和两个模型包。
- 3.36.18 变更：保留 `开发者模式 → 语音自动标点` 开关并**默认关**（升级后一次性重置为关）；无论开关开/关，每次语音输入都调用衔接处模型；开启时整段补标点照常运行，下一次输入仍重判上一句末尾的自动标点——模型认为不需要就删除，认为需要就按模型判定替换标点（示例判为逗号）。MacBERT 仍停用。
- 3.38.0 变更：在 3.37.0 基础上，加入 THUOCL 地名/机构表（DF ≥500）和诗词表（DF ≥200）中旧词库没有的词，只取 2–8 字、按 DF 折算频率 30–200；词库由 192,024 增至 194,203（+2,179；相对 3.36.18 的 172,075 累计 +22,128）。旧词条全部保留、旧频率不变。补齐上都 shàng dū、都匀 dū yún、公安分局等读音覆盖。MacBERT、语音/标点模型、ORT、界面均未改。
- 3.37.0 变更：词库由 172,075 增至 192,024 条（+19,949）；旧词条全部保留、频率不变。新增自行整理的 `tools/common-extra-words.txt` 1,190 条现代常用词（只补缺词）；另扩充 jieba 覆盖 18,853 条（剩余频率≥15 的词 + 频率 5–14 的 2–4 字常见实词，过滤人名/地名/机构/数字等）。新增多音字读音覆盖。MacBERT、语音/标点模型、ORT、界面均未改。
- 3.36.17 变更：按用户澄清，关闭“语音自动标点”只停用整段补标点和末尾兜底；**下一次语音输入时仍调用模型判断上一段与当前段的衔接处是否需要补标点**（FireRedPunc 无判定时 ct-punc 兜底）。
- 3.36.16 变更：停用会把正确文字改错的 MacBERT 语音纠错（保留类和模型资产）；新增 `normalizePunctuationSpacing` 去掉全角中文标点旁空格；开关语义 B 不变。
- 3.36.15 变更：修复 3.36.7 符号改名后官方 ORT 库 GNU hash 未同步导致的 Java ORT 加载失败（FireRedPunc/MacBERT/4M 重排受影响）；补充 ORT/语音诊断字段。
- 3.36.14 变更：按用户确认的语义 B（关闭=保留识别器自带标点，只停用额外补标点）修正开关行为；开发者模式新增“语音诊断（最近记录）”。

新窗口开场可直接这样发：

> 请先读 `/root/workspace/ime-app/HANDOVER.md`，这是轻语输入法的交接文档。当前公开版本是 4.0.0（versionCode 107，源码提交 `6bde8eb`，标签 `v4.0.0`），已按用户选择的 A 方案改为轻量底座 APK（约 67MB），大模型拆成语音基础包和 SenseVoice 按需下载；3.36.18（versionCode 104，源码提交 221b7b2）是上一个公开版本。4.0.0 已发布，APK 和两个模型包都在 Release v4.0.0；**尚未真机复测**。下一步是让用户安装验证首启/下载/语音；不要重新启用 MacBERT，不要改 ORT 版本。

> 给接手者的最重要结论：4.0.0 已经发布，采用轻量底座 + 按需模型包（语音基础包 X-ASR+FireRedPunc+ct-punc；可选 SenseVoice）；语音/标点在包未下载时会被拦截并引导到模型管理页，离线打字不依赖下载；词库保持 194,203 条。底座与词库测试通过，Release 附件和默认下载 URL 已上传/可访问，但**尚未真机复测下载和语音加载**。MacBERT 停用且不再随包发布，ORT 版本未动。

---

## 1. 当前用户反馈（最新）

> **2026-12-27 更新**：用户要求再扩充词库，并提出“安装包只留框架/小资源，大模型在打开软件后再下载”的打包想法。词库已扩到 194,203 条；打包方案用户已选择 A，4.0.0 轻量 APK 和模型包已构建并发布到 GitHub Release v4.0.0，实现见 3.9；模型包已上传。用户尚未回传真机下载/语音测试结果。

> **2026-12-26 续接更新**：用户已确认关闭语义选 **B**（保留识别器自带标点，只停用 FireRedPunc/ct-punc 额外补标点和末尾兜底逗号）。3.36.14 已按 B 实现并加入语音诊断；用户 19:20 的 3.36.14 记录已发回。下表是这次真机记录的关键结论，之后是交接时的历史反馈。

### 3.36.14 真机记录（2026-12-26 19:20）

- 关（gen 1–3）：原文分别是 `你好， 我是头牛`、`我来帮你抵御僵尸`、`我吃一口尝尝咸蛋`，最终提交保留识别器原文（含 X-ASR 自带的逗号和空格），只跳过额外补标点——语义 B 生效。
- 开（gen 5–8）：`你好， 我是头牛` → `你好，我是头牛。`；`我来帮你抵御僵` → `我来帮你抵御僵。`；`我吃一口尝尝咸蛋` → `我吃一口尝尝咸蛋。`；`OK， 你试一下` → `OK，你试一下。`。每次都成功补标点，来源全部是 **ct-punc**。
- 标点模型初始化连续 3 次都是：FireRed 失败 `NoClassDefFoundError: <clinit> failed for class ai.onnxruntime.OrtEnvironment; see exception in other thread`，ct-punc 成功；所以 FireRed 实际从未工作。
- gen 6 的 `识别原文` 就已经是 `我来帮你抵御僵`（少“尸”），`最后预览`（3.36.15 起才记录）当时没有；这不是标点模型删字，而是 ASR 最终文本丢尾字。
- gen 1–3 与 gen 5–8 之间没有失败记录；`语音开始`、`语音结果` 的 gen 一一对应。

### 3.36.15 真机记录（2026-12-26 19:41–19:42）

- 标点模型初始化（19:41:24）：`FireRed: 成功`，自检 `今天天气很好，我们去公园吧。`；ct-punc 成功；MacBERT 已启动加载。**GNU hash 修复真机生效。**
- 开（gen 1–3）：最终提交分别是 `你好， 我是头牛。`、`我来帮你抵御僵尸。`、`我吃一口嚐嚐咸蛋。`。第三条的诊断里有 `纠错后: 我吃一口嚐嚐咸蛋。`，而 `识别原文` 是 `我吃一口尝尝咸蛋`，是 **MacBERT 把“尝尝”改成了“嚐嚐”**。
- 关（gen 7–9）：最终提交 `你好， 我是头牛`、`我来帮你抵御僵尸`、`我吃一口尝尝咸蛋`，保留 ASR 标点；同词“尝尝”没有被改，进一步确认误改来自 MacBERT。
- `最后预览` 首次生效：gen 7–9 分别是 `你好， 我是`、`我来帮你抵御`、`我吃一口`，最终 `识别原文` 都补齐了后续字；3.36.14 的“抵御僵”少字这次没有复现。
- 19:42:20 用户在关状态下说“还是不行”，gen 12 原样提交；结合上面的输出，用户不满的是开时的“嚐嚐”和标点旁空格。
- 开时 `你好， 我是头牛。` 中逗号后的空格被 FireRedPunc 保留（3.36.14 的 ct-punc 路径会去掉）；3.36.16 新增 `VoiceText.normalizePunctuationSpacing` 统一去掉全角标点旁空格。

### 3.36.16 真机记录（2026-12-26 19:55–19:57）与用户澄清

- 19:55:03 标点模型初始化：FireRed 成功、ct-punc 成功、`MacBERT: 已停用（会误改正确文字）`，MacBERT 停用真机生效。
- 开（gen 7–9、11–13）：`你好， 我是头牛` → `你好，我是头牛。`；`我来帮你抵御僵尸` → `我来帮你抵御僵尸。`；`我吃一口尝尝咸蛋` → `我吃一口尝尝咸蛋。`。逗号后空格已去掉，也没有“嚐嚐”；诊断里出现 `纠错: 停用（MacBERT 会误改正确文字）`。
- 关（gen 1–3）：最终提交 `你好，我是头牛`、`我来帮你体育僵尸`、`我吃一口尝尝咸蛋`（gen 2 的 ASR 把“抵御”识别成“体育”）；三句之间没有衔接处标点。
- **用户明确要求**：关闭“语音自动标点”（不再在每次语音输入结束时自动补标点）后，下一次语音输入时仍要调用模型判断上一段和当前段衔接处是否需要补标点。
- 3.36.17 按此实现：自动标点为关时每次检查衔接处；自动标点为开时仍保持整段补标点。

### 3.36.17/3.36.18 用户确认与最终要求（2026-12-26 晚）

- 用户确认 3.36.17 **成功**：关闭“语音自动标点”后，下一次语音输入会在衔接处由 ct-punc 补“，”。
- 用户补充要求：**保留**开发者模式里的“语音自动标点”选项，但**默认关**。开启时，检查上下文衔接的模型也不能关闭，仍然运行：
  - 如果边界模型认为自动标点没有必要，就删掉；
  - 如果认为有必要，就把句号改成逗号并自动衔接后面的句子；
  - 如果做得到，顺带让模型自动判断此处应选哪种标点（现有边界模型会返回标点类型）；做不到就算了。
- 3.36.18 实现：开关默认关（升级后一次性重置为关）；开启时整段补标点照常运行；边界模型在开/关两种模式下每次都运行。开启时若上一句末尾是本应用自动添加的标点，先剥掉该标点，再让边界模型判断：无判定就删除，有判定就删除旧标点并插入模型判定的标点（示例是 ct-punc 判为“，”）。最后一句末尾的自动标点要等下一次语音输入时才会被重判，不会预先删除。
- 用户没有提供 3.36.17 的新诊断文本；以上行为基于用户确认和现有模型的文本测试。FireRedPunc 在示例衔接处判为无标点，ct-punc 兜底判为“，”。

用户测试“语音自动标点”开关，给出的两句实际输出：

- 开启整段标点：
  `你好，我是头牛。我来帮你守护房子。`
- 关闭整段标点：
  `你好 我是头牛我来帮你首付房子`

其中第二句的“首付”是语音识别结果（第一句是“守护”）；两句话的识别结果不同，不能只按标点问题看。

用户原话：

> 你现在关掉以后为什么把原来同一个语音输入输入的句子当中的标点给省掉了  
> 然后多次语音输入之间还是没有识别成功。  
> 你把这个软件的现状以及问题什么的全都做成一个交接文档吧 好像另一个窗口去做

### 用户诉求中目前互相冲突的部分

1. 之前用户说“不管是开还是关掉那个设置，都会自动加标点”，要求关闭开关时不要自动标点。
2. 3.36.12/3.36.13 因此让“语音自动标点=关”跳过所有标点模型并清除标点。
3. 现在用户又说关闭后为什么把同一句里的标点省掉了，同时多次语音输入仍不成功。

所以“关闭自动标点”到底应该是哪一种，必须先向用户确认，不能再猜：

- A. 关闭 = 完全不加任何标点（当前 3.36.13 的实现）
- B. 关闭 = 只关闭 FireRedPunc/ct-punc 模型，但保留 X-ASR 自己输出的标点
- C. 关闭 = 保留模型补出的句内标点，只关闭末尾兜底逗号/语气句号
- D. 拆成两个开关：
  - “语音整段标点”（FireRedPunc/ct-punc）
  - “末尾自动补标点”（兜底逗号）

当前实现已改为用户确认的 **B**（3.36.14）；下面 A/B/C 说明保留作为历史背景。

---

## 2. 当前产品与工程状态

### 2.1 版本与产物

| 项目 | 当前值 |
|---|---|
| 版本号 | 4.0.0 |
| versionCode | 107 |
| 构建脚本 | `./build.sh` |
| 当前 APK | `dist/qingyu-ime-4.0.0.apk` |
| APK 大小 | 约 67MB（66,614,486 字节） |
| 签名 | v2/v3（与历史 APK 同证书） |
| GitHub 推送 | 4.0.0 已推送（`6bde8eb` / `v4.0.0`）；已创建 Release v4.0.0 并设为 latest，APK+两个模型包已上传 |
| Git 分支/最新提交 | `main` / `6bde8eb Release 4.0.0...`（仅 HANDOVER.md 未跟踪） |

4.0.0 的源码、发布说明、词库和模型包构建脚本已提交到 main；模型包作为 Release 附件而非 Git 文件。**不要用 `git diff HEAD` 或 `git show HEAD` 判断最新代码**，应以工作区文件为准。`app/src/main/lib/arm64-v8a/libonnxruntime.so` 仍是定制库；官方 ORT 库和 JNI 是额外文件。

### 2.2 设备与调试环境

- 设备：Redmi 24122RKC7C，Android 17 / SDK 37，arm64，11GB RAM，约 178GB 空闲存储。
- 用户手动安装和测试；没有自动化真机测试。
- 2026-12-26 通过手机设置页最底部确认过 **3.36.13**；随后用户安装了 **3.36.14**、**3.36.15** 和 **3.36.16**，分别回传 19:20、19:41–19:42、19:55–19:57 的语音诊断记录。用户口头确认 **3.36.17** 的关闭态衔接处补标点“成功了”，但没有提供 3.36.17 的诊断文本。3.36.18 已发布到 GitHub Release，但没有收到新的语音诊断文本；**3.37.0/3.38.0/4.0.0 尚未安装核对**。
- 手机工具状态：
  - `mcp__phone__open` / `screen` 可以打开轻语输入法设置页并读屏；系统“设置”页不允许读取。
  - `mcp__phone__android_shell` 目前失败：`errorCode: shizukuStopped`；Shizuku 应用已安装（`moe.shizuku.privileged.api`），但服务未启动。
  - 在 Ubuntu/proot 中直接执行 `/system/bin/logcat` 会挂起，读不到输入法日志。
  - `mcp__phone__diagnostics` 不包含输入法日志。
- 仍没有 logcat；开发者模式“语音诊断”已拿到 FireRed 初始化失败原文、3.36.15 的 FireRed 成功、3.36.16 的 MacBERT 停用记录，以及 gen 1–13 的语音记录；3.36.17 未拿到新记录。

### 2.3 功能概览

- 中文输入法：26 键、9 键、14 键、五笔、手写；表情、剪贴板、翻译、悬浮键盘等。
- 语音引擎默认 X-ASR（480ms 流式，中英标点能力）；SenseVoice 可选；Vosk 可选。
- 模型 / 功能状态：
  - MacBERT4CSC（语音上下文纠错；3.36.16 起暂时停用）
  - FireRedPunc（整段标点 + 衔接处判定）
  - ct-punc（兜底标点 / 衔接处兜底判定，见下）
  - 4M 候选重排（默认开）
- 手写默认 Handwritten 旧 NCNN；ochwpro 可选。
- 开发者模式保留“语音自动标点”开关，**3.36.18 起默认关**（升级后一次性重置为关，之后可手动开启）。关闭时不做整段/末尾补标点，但每次语音输入仍做衔接处模型判定；开启时整段补标点照常，并且下一次输入仍会重判上一句末尾的自动标点（不需要就删除，需要则按模型判定替换标点并衔接）。
- 词库：当前 194,203 条 2–8 字词 + 11,580 个单字；3.37.0 新增现代常用词，3.38.0 再补 THUOCL 地名/机构/诗词高 DF 词；全部旧词和旧词频保留，详见 3.7。
- 4.0.0 打包：底座 APK 约 67MB（全部 native 运行时、词典、Handwritten、4M、ochwpro、fastText lid）；X-ASR/SenseVoice/FireRedPunc/ct-punc 大模型改为按需下载；MacBERT 停用且不随 4.0.0 发布。首次打开推荐下载语音基础包；未下载时语音键打开模型管理页。模型包从 GitHub Release v4.0.0 下载，附件已上传。

---

## 3. 语音/标点当前实现

### 3.1 主流程（`ImeService.finishOfflineVoiceResult`，约 4201 行）

当前顺序：

1. 取 `keepVoicePartial()` 结果（实时预览文本兜底），并开始写“语音结果”诊断记录。
2. 捕获上一句“自动标点尾”状态（`voiceAutoTrailingPending/Pos/Count`），然后清掉标点替换/自动标点尾挂起状态；`startVoiceGesture()` 只清替换状态，不会在下一句开始前清掉它。
3. 读取 `Prefs.isVoiceAutoPunctuationEnabled(this)`：**3.36.18 起默认关**。
4. 如果自动标点为开：`punctuateVoiceText(text, diag)` 对**当前句**做整段标点（FireRedPunc 优先，ct-punc 兜底），并补末尾逗号；如果为关则跳过整段标点/末尾逗号，保留识别器自带标点。
5. **无论开关开/关**都调用 `addVoiceBoundaryPunctuation(text, diag, previousAutoPos, previousAutoCount)`：
   - 若上一句末尾是**本应用自动标点添加的**标点（含 `。`/`？`/`！`/`，`，支持英文逗号+空格），先从判断上下文中剥掉它，再让 FireRedPunc/ct-punc 判断衔接处；无判定则计划删除旧自动标点，有判定则计划删除并替换为模型判定的标点。当前句首已是标点时不再加前缀（若旧自动标点存在，则只删旧的）。
   - 否则前文已有标点时跳过，否则让模型在衔接处判一个标点（无前文/换行结尾跳过）；模型先 FireRedPunc 后 ct-punc。
6. MacBERT 上下文纠错：**3.36.16 起停用**（`VOICE_CONTEXT_CORRECTION_ENABLED=false`），不再加载 MacBERT；诊断记录写 `纠错: 停用（MacBERT 会误改正确文字）`。旧路径 `correctVoiceWithContext` 保留但不会被调用。
7. `VoiceText.collapseRepeatedPunctuation(text)` 折叠相邻重复/冲突标点；随后 `VoiceText.normalizePunctuationSpacing(text)`（3.36.16）去掉全角中文标点旁多余空格，保留英文半角标点后的空格。
8. `finishVoiceLiveSession(false)` 清掉实时预览后，如果需要删除上一句的自动标点，会再次校验输入框前文并 `deleteSurroundingText`；失败则放弃替换/前缀。随后把衔接处前缀（若有）加到当前文本并再次折叠/清理空格。
9. 提交文本；自动标点为开且无句末标点时，`addCommaIfNeeded` 补逗号。提交后记录新挂起的 `voicePeriodPending`（现有标点键替换用）和 `voiceAutoTrailingPending`（只有当本次末尾标点确由自动标点添加时才挂起）。
10. `diag.field("最终提交", commitText).save(this)` 写入 SharedPreferences（翻译路径记“翻译原文”）。

### 3.2 标点模型加载与兜底

`ImeService.ensureVoicePunctuationInit()` 大约在 3467 行：

- 在单线程 `voicePunctuationExecutor` 上启动。
- 先创建 **FireRedPunc** `VoicePunctuation`，用样例 
  `今天天气很好我们去公园吧` 做自检；自检要求输出包含 `，`，否则视为失败。
- 无论 FireRedPunc 是否成功，都会创建 **ct-punc 兜底** `FallbackPunctuation`（3.36.10 之后）。
- 两者任一就绪就把 `voicePunctuationReady` 设为 true。
- 3.36.15 及以前之后会调用 `ensureVoiceCorrectorInit()` 加载 MacBERT；**3.36.16 起改为不加载**（`MacBERT: 已停用（会误改正确文字）`）。
- `voicePunctuationLatch` 用于首次语音结果最多等待 8 秒；未就绪会给主线程 toast「语音标点模型未就绪」。

`punctuateVoiceText` 大约在 3545 行（只在“语音自动标点”开启时用于当前句整段补标点）：

- 优先 `VoicePunctuation.punctuate(text)`。
- 如果 FireRedPunc 结果没有内部标点，再调用 `FallbackPunctuation.punctuate(text)`；如果 ct-punc 有内部标点就采用 ct-punc 结果。
- 不会再拼接两个模型的结果。
- 3.36.14 起接收 `VoiceDiagnostics.Record`，把实际使用的模型来源（FireRed / ct-punc 兜底 / 未就绪 / 无可用模型）写入诊断记录。

`addVoiceBoundaryPunctuation` 大约在 3634 行：

- 3.36.18 起不再依赖 `voiceBoundaryNeedsPunctuation`/`voiceBoundaryPos`（已删除）；**每次语音结果都会检查衔接处**。
- 如果上一句末尾是本应用自动标点添加的标点（`voiceAutoTrailingPending`，包括 `。`/`？`/`！`/`，`，支持英文逗号+空格），先从判断上下文中剥掉它：模型无判定 → 计划删除旧自动标点；模型有判定 → 计划删除旧标点并把它判定的标点作为前缀。当前文本已以标点开头时不再加前缀（有旧自动标点则只删旧的）。
- 没有旧自动标点时：无前文、前文以换行结尾、前文已有标点则跳过；否则根据上一段末尾 160 字和当前文本判断是否加前缀标点。
- 模型先 `VoicePunctuation.boundaryPunctuation`（FireRedPunc），无判定再用 `FallbackPunctuation.boundaryPunctuation`（ct-punc）；模型未就绪最多等 8 秒。
- 返回 `BoundaryResult(prefix, deletePrevious, pos, count)`；真正删除在 `finishVoiceLiveSession(false)` 之后根据输入框前文再次校验，校验失败则放弃删除和前缀。
- 用户三句示例中 FireRedPunc 在衔接处判为无标点、ct-punc 判为“，”。
- 相关状态：`voicePeriodPending/voicePeriodPos` 仍是“按标点键替换语音末尾标点”的旧机制；`voiceAutoTrailingPending/Pos/Count` 是 3.36.18 新增的“上一句自动标点可重判”机制。`startVoiceGesture()` 用 `clearVoicePeriodReplacementOnly()`，不会清掉后者；成功结果在进入处理时捕获并清除后者。输入/退格等普通操作会清理；删除前还会校验输入框，防止改到用户自行修改的文本。

### 3.3 模型文件

| 模型 | 路径/资产 | 说明 |
|---|---|---|
| FireRedPunc 动态 int8 | `assets/firered/punc.int8.onnx`（102,558,533 字节） | Java ORT；有词表 `assets/firered/vocab.txt` |
| FireRed 运行时副本 | `filesDir/firered-punc/punc.int8.v3.onnx` | 3.36.8 起使用新文件名并精确校验大小；旧的 `punc.int8.onnx`/`punc.q8w.onnx` 会删除 |
| ct-punc 兜底 | `assets/punc/model.int8.onnx`（75,519,198 字节） | 通过 sherpa-onnx `OfflinePunctuation` 运行 |
| MacBERT4CSC | `assets/csc/model_quantized.onnx`（约 115MB） | Java ORT |
| X-ASR | `assets/xasr/`（encoder.int8.onnx 约 149MB 等） | sherpa-onnx 流式 |
| 4M 重排 | `assets/ime-lm-4m.onnx` 等 | Java ORT |

FireRedPunc 接口（已修过）：

- `input_ids: [batch, seq]` int64
- `lengths: [batch]` **一维** int64（之前是 2D，导致 ORT 运行时异常被吞掉，3.36.3 修复）
- 输出 `[batch, seq, 5]`：`<space>`, `，`, `。`, `？`, `！`
- 不补 CLS/SEP，原始 token。

### 3.4 双 ONNX Runtime（关键历史问题）

3.36.5 曾把整个应用的 `libonnxruntime.so` 换成 Maven 官方 1.28，**语音直接不可用**：sherpa/X-ASR 必须使用原先的定制库。3.36.6 起采用双库：

| 库 | 大小 | 用途 |
|---|---|---|
| `libonnxruntime.so` | 22,249,560 | 定制 1.28；给 sherpa/X-ASR 和 ct-punc |
| `libonnxruntime_official.so` | 28,642,057 | 官方 1.28；给 Java 的 FireRedPunc/MacBERT/4M |
| `libonnxruntime4j_jni.so` | 约 142,857 | 官方 JNI，NEEDED 已改指 official 库 |

3.36.7 还修改了官方库和官方 JNI 的入口符号，避免先加载的定制库把官方符号抢走：

- `OrtGetApiBase` → `OrtGetApiBasZ`
- `OrtSessionOptionsAppendExecutionProvider_CPU` → `..._CPZ`
- `OrtSessionOptionsAppendExecutionProvider_Nnapi` → `..._Nnapj`

`libonnxruntime_official.so` 的 SONAME 已改为 `libonnxruntime_official.so`。

**3.36.15 修复（关键）**：3.36.7 的改名没有同步重算 `.gnu.hash`——chain 项和 bloom 位仍按旧名字 `OrtGetApiBase` / `..._CPU` / `..._Nnapi` 计算。Android linker 解析 `libonnxruntime4j_jni.so` 的 `OrtGetApiBasZ` 等未定义符号时查不到，于是 `System.loadLibrary("onnxruntime4j_jni")` 失败，`OrtEnvironment.<clinit>` 抛错，后续所有 Java ORT 调用都变成 `NoClassDefFoundError`（FireRedPunc、MacBERT、4M 重排都受影响）。

- 修复脚本：`tools/fix_ort_symbol_hashes.py`，按当前 `.dynsym` 名字重算 `.gnu.hash` 的 chain 项和 bloom 位（该库 `nbuckets == 1`，不需要重排符号）。
- 验证方法：在 proot 里用设备自带 `/apex/com.android.runtime/bin/linker64` 加载 JNI（用 `/system/lib64/libz.so` 顶替 libandroid 以绕过缺失的 linkerconfig）；修复前报 `cannot locate symbol "OrtGetApiBasZ"`，修复后与 AAR 原版一样完成加载（随后按预期因不是可执行文件报 SIGILL）。
- `build.sh` 现在会在构建前运行 `python3 tools/fix_ort_symbol_hashes.py --check`，不匹配就失败。
- 不要把符号名改回 `OrtGetApiBase` 等旧名；会和定制 `libonnxruntime.so` 冲突。如果重新生成官方库，必须重新跑脚本。

**不要**：

- 只用官方 ORT 替换所有库（3.36.5 语音失效）。
- 升级到 ONNX Runtime 1.32（sherpa ABI 不兼容，3.36.1 后语音不可用）。
- 删除定制 ORT 或取消双库，除非重新构建 sherpa。
- 重复用同一个版本号覆盖不同内容（3.36.3 曾出现同 versionCode 多构建，用户设备可能保留旧包，之后才改用 3.36.4）。

### 3.5 标点开关（当前 3.36.18）

- 偏好键：`Prefs.KEY_VOICE_AUTO_PUNCTUATION = "voice_auto_punctuation"`；**3.36.18 起默认 `false`**。升级后第一次读取会用 `voice_auto_punctuation_default_off_migrated` 标记做一次性迁移，把旧值重置为 `false`；之后用户手动开启会正常保留。
- 开发者模式行：**「语音自动标点」**，值 `开`/`关`。
  - `开`：运行整段标点（FireRedPunc，失败用 ct-punc 兜底）并在无句末标点时补末尾逗号；**边界模型仍每次运行**。下一次语音输入会重判上一句末尾由本应用自动添加的标点：模型不需要就删除，需要就按模型判定的标点替换（示例判为“，”）。
  - `关`：跳过整段标点和末尾兜底逗号，**不再调用 `stripPunctuation`**，保留 X-ASR/SenseVoice 识别器自己输出的标点；但每次语音输入仍调用边界模型判断上一段与当前段衔接处是否需要标点（FireRedPunc 无判定时 ct-punc 兜底）。
- 这个 UI 在 3.36.13 之前是反向的「关闭语音自动标点」，曾让用户把“开”当成开启，实际是关闭；这是长期困惑的来源之一。
- 3.36.11 曾把“关闭”做成只跳过末尾补逗号、仍保留模型句内标点；3.36.12 又改成关闭全部；3.36.13 再去掉 ASR 自带标点；3.36.14 按用户确认改为保留 ASR 自带标点、只停用额外补标点；3.36.17 补上“关时仍做衔接处边界判定”；3.36.18 保留开关、默认关，并让开时也保留边界模型、重判上一句自动标点。**这段历史是当前用户不满的直接背景。**

### 3.6 设备端语音诊断（3.36.14 新增，3.36.15–3.36.18 补充）

- 新类 `app/src/main/java/com/local/qingyuime/VoiceDiagnostics.java`：用 `Prefs.shared` 的 SharedPreferences 存最近 30 条记录；字段以换行分隔，记录之间空一行，字段值内的换行会转义并截断到 300 字。
- `ImeService` 写入点：
  - `startOfflineVoice`：“语音开始”——gen、引擎、自动标点值、标点模型状态、**边界检查=每次**、**上句自动标点**（有/无）、启动成功/失败与错误。
  - `finishOfflineVoiceResult`：“语音结果”——原始识别文本、是否保留预览、**最后预览**（3.36.15 新增）、标点模型来源及是否改动、`纠错`（3.36.16 起为 `停用（MacBERT 会误改正确文字）`）、**边界检查/上句自动标点/边界模型/边界处理/边界删除**、最终提交文本。
  - `finishOfflineVoiceError`（约 4336 行）：“语音错误”——错误信息、预览文本、是否改用预览。
  - `ensureVoicePunctuationInit`（约 3467 行）：“标点模型初始化”——FireRed 成功/失败（完整异常链）与自检输出、ct-punc 成功/失败、是否可用于补标点、MacBERT 状态（3.36.16 起为 `已停用（会误改正确文字）`）。
  - 3.36.15 新增：`Java ORT 初始化（4M 重排）`、`Java ORT 初始化（语言检测）`、`MacBERT 初始化` 三条失败记录（仅在初始化抛异常时写），用于抓到最早的真实异常链。
- 开发者模式入口：“语音诊断（最近记录）”行 → 弹窗显示全部记录，按钮“复制”“清空”“关闭”；复制到系统剪贴板后可直接粘贴到对话里。
- 诊断只用于定位问题，不改变用户可见的标点结果；不要把它当成功判据，真机仍需复测。
- 注意：“语音结果”记录里“标点模型”会出现两次——开头的模型就绪状态，以及标点处理后的实际来源（后者覆盖前者，判读时以靠后的来源为准）。

**3.36.14 诊断记录判读（拿到记录后按此走）：**

- 某 `gen` 只有“语音开始”、没有同 `gen` 的“语音结果/语音错误”：ASR 最终回调没到，或在 `gen != voiceGeneration` 时被静默丢弃。3.36.14 **尚未记录被丢弃的回调**，也未记录取消/重复 start；若出现此模式，下一版需在 `finishOfflineVoiceResult`/`finishOfflineVoiceError` 开头和 `XAsrSpeech.finishSession` 记录 stale gen、回调耗时和 session 占用。
- 出现“语音错误”且“处理: 改用预览文本”：最终结果走了 `onError`，文本来自 `voicePartialText`；随后会再记一条“语音结果”（保留预览=是）。这不是标点模型失败。
- “语音结果”存在，但“标点模型”字段是“未就绪（等待 8 秒后仍未加载）”或“无可用模型”：看同批“标点模型初始化”记录里 FireRed/ct-punc 的失败原因与自检输出。
- “标点模型: FireRed”且“模型是否改动文本: 否”，也没有切到 ct-punc：FireRed 没给出内部标点；3.36.14 还不能区分“推理异常被 analyze 吞掉”和“模型输出全是无标点”。若出现此模式，下一版给 `VoicePunctuation.analyze` 和 `FallbackPunctuation` 记录异常/输出统计。
- 开关为关时（3.36.17/3.36.18）：预期“标点处理: 关闭：跳过整段标点，仅检查与上一句衔接处”；`边界检查: 每次`；同时看“边界模型”和“边界处理”。若前文已有标点会记“前文已有标点，跳过”；没有前文会记“无前文”；正常情况应记“补「，」（ct-punc）”等。
- 开关为开时（3.36.18）：上一句末尾自动标点会挂起为“上句自动标点: 有”。下一句结果中若它仍有效，`边界处理` 会记“删掉上一句自动标点「。」（模型判定不需要）”或“用「，」替换上一句自动标点「。」（ct-punc）”；`边界删除` 记录输入框删除结果（已删掉/前文长度变化/标点已变化/翻译模式不改动）。若旧自动标点不是本应用加的（例如 ASR 自带），不会挂起，前文已有标点时记“前文已有标点，跳过”。

**3.36.15 诊断补充**：

- `语音结果` 现在记录 `最后预览`（进入定稿时 `voicePartialText` 的最后一版实时文字），与 `识别原文` 对照可判断是 ASR 最终结果丢字还是预览本来就缺字。
- 4M/语言检测/MacBERT 的 Java ORT 初始化异常会写入独立记录（异常类 + 消息 + cause 链，最多 4 层）；FireRed/ct-punc 的失败记录也改成完整异常链。
- `tools/fix_ort_symbol_hashes.py --check` 会在构建前检查官方 ORT 的 GNU hash 是否与当前符号名一致。

**3.36.16 诊断变化**：

- `语音结果` 不再出现 `纠错后`，改为 `纠错: 停用（MacBERT 会误改正确文字）`；`标点模型初始化` 里 `MacBERT` 变为 `已停用（会误改正确文字）`。
- 最终文本会经过 `VoiceText.normalizePunctuationSpacing`，`识别原文` 保持 ASR 原样，`最终提交` 可能比它少一些全角标点旁空格。
- 如果还想验证 MacBERT，不能只在诊断里看“加载成功”，必须在主机/真机对正确句子做误改测试；当前模型不可用。

**3.36.17 诊断变化**：

- `语音开始`/`语音结果` 新增 `边界检查`：`开（仅删标点后）` / `关（每次）`。
- 边界判定会记录 `边界模型`（FireRedPunc / ct-punc / 未判定）和 `边界处理`（补「，」（ct-punc）/ 未补（模型判定不需要）/ 前文已有标点，跳过 / 无前文 等）。
- 开关为关时不再只有“跳过标点模型”一行；现在仍会看到边界模型调用。

**3.36.18 诊断变化**：

- `边界检查` 固定为“每次”；去掉旧字段“边界待补”（已不存在 `voiceBoundaryNeedsPunctuation`）。
- 新增 `上句自动标点`（有/无）和 `边界删除`（输入框删除结果或“翻译模式：不改动上一句自动标点”）。
- 开启“语音自动标点”时，边界模型仍会记录 `边界模型`/`边界处理`；上一句自动标点被判为不需要则记录删除，判为需要则记录用模型标点替换。
- 开关默认值改为关；升级后第一次读取会做一次性重置，诊断里的 `自动标点` 字段应变为 `关`（除非用户主动打开）。

**已知盲点**：被 gen 校验丢弃的最终回调、`cancelOfflineVoice`/start 冲突、`XAsrSpeech` 内部 session 占用和回调延迟仍没有专门记录；`VoicePunctuation.analyze`/`FallbackPunctuation` 的异常仍被吞，只能从“模型是否改动文本”间接判断。语音识别丢尾字（如“僵尸”→“僵”）尚未修复，3.36.15 只补了“最后预览”字段供复现；若再次出现且 `最后预览` 也缺字，再查 X-ASR 松手时未读完 AudioRecord 缓冲（`READ_SAMPLES=1600`，约 100ms）等方向。

### 3.7 词库生成与 3.37.0/3.38.0 扩充

- 生成脚本 `tools/gen_dict.py`：读取 jieba `dict.txt`（MIT）、`tools/thuocl`（MIT）、`tools/chinese-xinhua-*.txt`（MIT）、`tools/common-extra-words.txt`（本项目自行整理，Apache-2.0）和 pypinyin，输出 `app/src/main/assets/dict/words.tsv.gz` 与 `chars.tsv.gz`。
- **旧词条频率不变**：先按历史规则建立 word_dict（jieba 频率 ≥15 的前 80,000 条 + `EXTRA_PHRASES` + THUOCL 只补缺 + 新华只补缺），再追加 jieba 新词；这样已有词条的频率不会被新来源覆盖。3.37.0 与 3.36.18、3.38.0 与 3.37.0 逐条对比：旧词全部保留，旧词频 0 条降低/0 条提高。
- 3.37.0 新增 19,949 条：`jieba_extra_added=18,853`（其余频率 ≥15 的词，以及频率 5–14、2–4 字、词性白名单 `n/v/a/i/l/nz/vn/an/ad/vd/z` 的中频实词；过滤人名、地名、机构、数字、缩写等）+ `common_extra_new=1,096`。`tools/common-extra-words.txt` 共 1,190 条，其余 94 条也落在 jieba 新增词里并被提升到目标频率。最终 192,024 条。
- 3.38.0 新增 2,179 条（192,024 → 194,203）：`thuocl_extra_added=2,180`（其中 1 条与 `common-extra-words.txt` 重合），来源为 `tools/thuocl/THUOCL_diming.txt`（DF ≥ 500）和 `tools/thuocl/THUOCL_poem.txt`（DF ≥ 200）。只取 2–8 字、只补旧词库没有的词，按 `max(30, min(200, df // 20))`（地名）和 `// 5`（诗词）折算频率。它们放在 jieba 扩围之后、自整理词之前合并，且只补缺，因此不会改变 3.37.0 的任何旧词频。示例：购物中心、国际机场、批发市场、中心医院、实验小学、人才市场、公安局、房地产市场、更上一层楼、民以食为天、温故而知新、每逢佳节倍思亲、润物细无声。
- 3.38.0 的这批来源更偏常见地点/机构/设施名和古典名句，不是单纯的现代生活词；现代生活高频词仍由 `common-extra-words.txt` 覆盖。新增 `上都 shàng dū`、`都匀 dū yún`、`公安分局 gōng ān fēn jú` 读音；`PinyinCheck` 增加购物中心、国际机场、批发市场、实验小学、民以食为天、每逢佳节倍思亲、上都、都匀 8 条断言。
- 自行整理的现代常用词按层写入目标词频（1500/800/600/500/400/300），覆盖数码/网络、居家/家电、工作/学习、购物/外卖、出行/汽车、健康/医疗、住房/金融、婚恋/育儿、娱乐/游戏、运动、饮食、服饰、服务、网络用语、政策/科技热词。示例：充电宝、朋友圈、小程序、直播间、短视频、点赞、主播、直播带货、网约车、共享单车、充电桩、自动驾驶、大模型、提示词、智能体、智能门锁、扫地机器人、空气炸锅、洗碗机、保温杯、洗衣液、抽纸、洗手液、吹风机、内卷、躺平、打工人、搭子、显眼包、官宣、领证、带娃、三胎、考公、考编、应届生、内推、复盘、居家办公、网课、双减、健康码、流调。
- 追加多音字覆盖：调休 tiáo xiū、还款 huán kuǎn、还车 huán chē、差旅 chāi lǚ、乐评 yuè píng、弹窗 tán chuāng、应援 yìng yuán、炸鸡 zhá jī、长筒袜 cháng tǒng wà、截长图 jié cháng tú、长隆 cháng lóng、育儿假 yù ér jià、朋友圈 péng you quān、发圈 fà quān、发夹 fà jiā、发膜 fà mó、直发 zhí fà、植发 zhí fà、干衣机 gān yī jī、干发帽 gān fà mào、速干衣 sù gān yī、银发经济 yín fà jīng jì。
- `tools/PinyinCheck.java` 新增充电宝、朋友圈、点赞、直播间、内卷、调休、还款、乐评、差旅、弹窗、长筒袜的断言；全量编译、`PinyinCheck`、`VoiceCommaCheck`、`CalculatorCheck` 和 ORT GNU hash 检查通过。
- 产出（3.37.0）：`words.tsv.gz` 3,576,181 字节；（3.38.0）：`words.tsv.gz` 3,620,106 字节；`chars.tsv.gz` 未变（93,170 字节）。

### 3.8 打包方案评估与用户选择（2026-12-27）

- 当时完整 APK（3.38.0）588.0MB。压缩占用：SenseVoice 160.2MB、X-ASR 129.9MB、MacBERT 101.7MB（停用）、FireRedPunc 68.3MB、ct-punc 61.2MB、native libs 31.3MB、4M 9.5MB、fastText lid 9.1MB、ochwpro 6.2MB、Handwritten 4.3MB、字典 4.6MB。
- 当时估算底座约 57.5MB（保留 native libs、字典、Handwritten、4M、ochwpro，去掉大模型和 lid），语音基础包约 259.5MB；可选 SenseVoice 160.2MB、MacBERT 101.7MB、lid 9.1MB。**用户选择了 A：轻底座 + 语音包按需下载（推荐）**。
- 最终底座保留了 fastText lid（9.1MB）以保持翻译语种识别可用，实际 66,614,486 字节（约 67MB）；语音基础包 258,714,902 字节，SenseVoice 160,308,527 字节。MacBERT 当前停用，4.0.0 默认包不包含。实现细节见 3.9。
- 技术基础：`ModelStore`/`ModelManagerActivity` 已有 Vosk/翻译模型的下载、解压、本地存放逻辑；SenseVoice 已有 `OfflineRecognizer(null, cfg)` + 文件绝对路径的加载方式；X-ASR/FireRedPunc/ct-punc 本次改为从下载包目录加载。native libs 留在底座，避免从下载目录加载 `.so`。
- 主要风险（仍未解决或未验证）：模型包托管与国内下载速度、离线首装、旧版完整 APK 升级时的模型迁移、下载断点续传/存储检查、真机下载与语音复测。GitHub Release 可托管模型包，但国内访问可能不稳定，需要镜像/备用源。

### 3.9 4.0.0 轻量打包实现（2026-12-27）

- **底座 APK**：`./build.sh` 只把基础 assets 复制到 `build/assets-lite`，排除 `xasr/`、`firered/`、`punc/`、`sensevoice/`、`csc/`；保留全部 native libs、词典、Handwritten、4M、ochwpro、fastText lid。APK 66,614,486 字节，versionCode 107 / versionName 4.0.0，v2/v3 签名通过，APK 内无被排除目录。
- **模型包**：`python3 tools/build_model_packs.py` 生成 `dist/qingyu-ime-4.0.0-voice-base.zip`（X-ASR + FireRedPunc + ct-punc；258,714,902 字节，SHA-256 `e8f1804e1ae21ac6ce5c99d09a480fc2e45e499eb5d5a649f1d658e4a4faf009`）和 `dist/qingyu-ime-4.0.0-sensevoice.zip`（SenseVoice；160,308,527 字节，SHA-256 `6a60f837a532fe276215a181bdd0b0422e13481abae12a07f4cd981f771b8794`）。每个 zip 顶层是一个目录（`voice-base/` 或 `sensevoice/`），含对应模型和许可证。
- **目录与校验**：`OfflineModel.Kind.PACK` 新增 `voice-base` 包；`ModelCatalog` 中 SenseVoice 改为可下载（`bundled=false`）；`ModelStore` 支持 PACK 目录、`pack:` 相对 URL 解析、ZIP SHA-256 校验、下载源覆盖。`ModelPackCheck` 校验包元数据；`VoiceMediumCheck` 断言 SenseVoice 可下载。
- **加载器**：`XAsrSpeech` 从 `filesDir/model_store/packs/voice-base/xasr/` 加载 X-ASR；`VoicePunctuation` 从同包 `firered/` 加载；`FallbackPunctuation` 从同包 `punc/` 加载；`OfflineSpeech` 从 `filesDir/model_store/voice/sensevoice-medium/` 加载。`ImeService` 在语音包缺失时跳过 X-ASR/标点预加载，并在语音键入口提示并打开 `ModelManagerActivity`；`onStartInputView` 会在包就绪后触发预加载/标点初始化。MacBERT 不再被默认加载。
- **UI**：`ModelManagerActivity` 增加「语音基础包」分组、把 SenseVoice 改为可下载；`SettingsActivity` 首次打开弹出非强制下载推荐，点「去下载」直接开始下载并打开管理页，点「稍后再说」仍可离线打字；`DeveloperActivity` 增加「模型包下载源」，默认 `https://github.com/Explorer-TS/QingYu-IME/releases/download/v4.0.0/`。
- **验证**：最终 APK 构建通过；ORT hash 校验、全量编译、`PinyinCheck`、`ModelPackCheck`、`VoiceMediumCheck`、`VoiceCommaCheck`、`CalculatorCheck` 通过；两个模型包 SHA/大小与元数据一致。**尚未做真机安装，也未实际下载/加载模型包做语音复测**。
- **发布状态**：4.0.0 已提交 `6bde8eb`、打标签 `v4.0.0` 并发布为 GitHub Release latest；APK、语音基础包和 SenseVoice 包均已上传，资产 URL 已用 Range 请求验证为 206/正确大小。默认下载地址已生效。此前本地测试用的 18080 HTTP 服务已关闭。**尚未有用户真机下载/语音复测结果**。旧版 `filesDir/firered-punc`、`filesDir/offline_voice/sensevoice-2024-07-17` 缓存没有迁移清理。

---

## 4. 已知问题（按优先级）

### P1. 关闭自动标点后，同一句里的内部标点也没了（3.36.14 已按语义 B 修改，真机已验证）

- 3.36.13 的现状：`VoiceText.stripPunctuation` 会把识别文本里的 `，。？！` 等全部删除。
- 用户最新示例：自动开启时 `你好，我是头牛。我来帮你守护房子。`，关闭后 `你好 我是头牛我来帮你首付房子`。
- 用户认为“同一个语音输入输入的句子当中的标点”被省掉了。
- 这可能是需求冲突，不是单纯 bug：此前用户又要求关闭开关时不要自动标点。用户已于 2026-12-26 确认选 **B**；3.36.14 已删除该路径上的 `stripPunctuation` 调用，关闭时保留识别器自带标点，只跳过模型补标点和末尾兜底逗号。
- 2026-12-26 19:20 的 3.36.14 真机记录确认：关时 gen 1–3 的最终提交分别是 `你好， 我是头牛`、`我来帮你抵御僵尸`、`我吃一口尝尝咸蛋`，ASR 自带标点保留；语义 B 生效。
- 3.36.16 新增 `normalizePunctuationSpacing`：全角中文标点（，。？！、；：）旁多余空格会被去掉；只是空白格式，不改语义 B 保留的标点。
- 相关代码：`ImeService.finishOfflineVoiceResult`（约 4201 行）、`VoiceText.stripPunctuation`（`VoiceText.java`，方法保留但主流程不再调用）。

### P1. 衔接处补标点（3.36.17 关闭态已被用户确认；3.36.18 开启态也会重判）

- **用户 2026-12-26 19:57 明确要求**：关闭“语音自动标点”（不再在每次语音输入结束时自动补标点）后，下一次语音输入时仍要调用模型判断上一段与当前段衔接处是否需要补标点。
- **用户已确认 3.36.17 成功**：“关闭时，下一次输入会在衔接处补标点”。没有提供新的诊断文本。
- 3.36.16 关时真机输出（19:55）：`你好，我是头牛`、`我来帮你体育僵尸`、`我吃一口尝尝咸蛋`，三句之间没有标点；开时输出 `你好，我是头牛。我来帮你抵御僵尸。我吃一口尝尝咸蛋。`（无误改、无空格）。
- 3.36.17 实现：自动标点为关时每次都检查 `voiceContextBefore` 与当前文本的衔接处；前文为空、前文已有标点、当前文本以标点开头或前文以换行结尾时跳过；模型未就绪最多等 8 秒。3.36.18 已改为开/关都每次检查，并移除旧的 `voiceBoundaryNeedsPunctuation` 触发标志。
- 边界判定先 FireRedPunc，无判定时 ct-punc 兜底。用用户三句在主机（ORT 1.28 同模型）验证：FireRedPunc 在衔接处均判为无标点，ct-punc 判为“，”。因此关时期望输出 `你好，我是头牛，我来帮你…，我吃一口…`（最后一句末尾不自动加标点）。
- **3.36.18 新增用户要求**：保留“语音自动标点”开关、默认关；开启时整段补标点照常，但衔接处模型也不关闭——如果上一句末尾的自动标点不必要就删除；如果必要，就按模型判定的标点替换（示例会把句号换成“，”并衔接下一句）。已实现为：上一句自动添加的末尾标点会挂起，下一次结果先剥掉它再做边界判断；模型无判定→删除旧自动标点，有判定→删除旧标点并插入模型判定的标点。最后一句末尾的自动标点要等下一次输入才重判，不会提前删除。
- 历史：3.36.15 没再出现“连续无标点”；FireRedPunc 已真机确认可加载；MacBERT 误改已由 3.36.16 停用；ASR 丢尾字未复现。
- 用户原话：“多次语音输入之间还是没有识别成功。”
- 3.36.9–3.36.11 曾反复出现：“第一句有标点，紧接着第二句没有标点，也没有提示”。
- 以下为此前没有设备日志时的候选原因，保留作背景：
  - 自动标点被关闭（当前关闭就完全不标点）；
  - 第二次语音的最终结果走了 `finishOfflineVoiceError`/预览兜底；
  - 标点模型调用异常被吞；
  - 会话/线程状态；
  - 标点模型输出只有句末标点，而某次被后续逻辑删除；
  - 用户删除了上一句末尾标点后触发了边界补标点路径。
- 重要代码：
  - `ImeService.finishOfflineVoiceResult` 约 4201 行
  - `beginVoiceLiveSession` 约 4381 行
  - `startOfflineVoice` 约 4071 行（`gen = ++voiceGeneration`）
  - `VoiceCallbacks.onResult/onError` 约 4061–4066 行
  - `addVoiceBoundaryPunctuation` 约 3634 行、`armVoiceAutoTrailing` 约 4509 行、`deleteVoiceTrailingPunctuation` 约 4530 行
  - `XAsrSpeech.finishSession`（约 325 行）会清掉 session 并 `main.post` 回调
  - `VoicePunctuation.analyze` 吞掉所有推理异常并返回 false
  - `FallbackPunctuation.punctuate` 吞掉异常并返回原文
- 承接测试建议：安装 3.36.16 后连续说三句（自动标点开），到开发者模式 → 语音诊断复制记录；重点看 MacBERT 标记是否已停用、`识别原文` 是否完整、最终文本是否只多了标点/少了全角标点旁空格。若再丢字且 `识别原文` 也缺，再查 X-ASR 松手时未读完 `AudioRecord` 缓冲（`READ_SAMPLES=1600`，约 100ms）或结束静音/解码流程。
- **ASR 丢尾字候选修复（尚未实施，等 3.36.15 记录确认）**：`XAsrSpeech.captureLoop` 在主循环条件看到 `stopRequested` 为真时会直接退出；如果此时 `recorder.read()` 已经返回、但解码期间新录到的音频还在系统缓冲里，这部分会丢。候选改法：退出主循环后，在 `stopRequested && error == null && !cancelled` 时用 `AudioRecord.read(short[], int, int, READ_NON_BLOCKING)`（API 23+，minSdk 24）把缓冲里最后一段（建议上限 200–500ms）也 `acceptWaveform`/decode，再走现有的 1s 静音 + `inputFinished`。实施前必须避免重复喂同一段、避免无限阻塞，并保持 `keepVoicePartial` 与 `hasSpeechForRecognition` 逻辑不变。

### P2. 出错时没有可见提示

- 语音标点模型失败时仍只依赖 `Toast`；Android 上输入法 Toast 可能被系统抑制，用户多次反馈“没有任何提示”。
- 3.36.14 已在开发者模式加入“语音诊断（最近记录）”：把模型来源、初始化失败原因、错误和每次输入输出写到 SharedPreferences，可查看/复制/清空（见 3.6）。
- 尚未做的是键盘候选栏里的实时状态提示；当前仍依赖 Toast。后续如需要，可在候选栏提示“标点模型未就绪/无输出”。不要只依赖 Toast。

### P2. 偶发两个标点

- 用户 3.36.10 反馈“一次输入两个标点”。
- 3.36.11 起做了：
  - `endsWithPunctuation` 忽略尾部空白，避免模型标点后接空格再补逗号；
  - `collapseRepeatedPunctuation` 折叠相同/逗号冲突的相邻标点；
  - 语音交界处若当前文本已经以标点开头则不前置；
  - 关闭自动标点时保留模型标点（但 3.36.12 又改了开关语义）。
- 3.36.11 之后未得到用户明确“双标点已修复”的确认；需要复测。

### P2. MacBERT 上下文纠错会误改正确文字（3.36.16 已停用）

- 3.36.15 真机记录：`识别原文: 我吃一口尝尝咸蛋`，`纠错后: 我吃一口嚐嚐咸蛋。`，最终提交保留了“嚐嚐”。MacBERT 在加载成功之后就出现了过纠错。
- 主机用同一模型 + ORT 1.28 复查（脚本化复现，不依赖真机）：`我们一起去公园玩吧` → `靓们一堙去公园十吧`；`今天新情很好`（带上下文）→ `今天斬情很好`；`我是头牛我来帮你守护房子` → `我昭头靓我来帮你守护房子`；`今天下午我门要去打蓝球` → `今天下午我门要去打菘球`（并未把“门/蓝”纠正成“们/篮”）。属于系统性过纠错，不是偶发。
- 3.36.16 处理：`VOICE_CONTEXT_CORRECTION_ENABLED=false`，语音结果不再调用 MacBERT，`ensureVoicePunctuationInit` 也不再启动加载 MacBERT；模型类仍在源码中，但 4.0.0 起权重不随 APK 发布。诊断标记 `纠错: 停用（MacBERT 会误改正确文字）`、`MacBERT: 已停用（会误改正确文字）`。
- 重新启用前必须先确认模型/分词/置信度策略：现有实现只看 argmax、无阈值，会把正确字替换成错误字；不要直接改回 `true`。

### P3. 大模型分发（4.0.0 已拆包）

- 4.0.0 底座 APK 66,614,486 字节；语音基础包和 SenseVoice 包须按需下载。旧问题“APK 561MB、下载慢”已有方案，但下载/解压/首启流程尚未真机验收。
- Release v4.0.0 已上传模型包且默认下载地址可访问；剩余风险是国内下载速度和首次真机实测。
- 剩余风险：国内下载速度、旧缓存未迁移、无断点续传/存储预检。不要为了减小 APK 删除兜底或语音依赖，除非已验证。

### P3. Git 状态脏

- 4.0.0 已提交 `6bde8eb` 并推送到 `origin/main`，标签 `v4.0.0` 已推送；APK 和两个模型包已作为 Release 附件上传。
- 工作区只剩内部 `HANDOVER.md` 未跟踪（按约定不提交到公开仓库）；不要用旧分支/旧提交判断最新源码。
- 后续修改如需发布，仍应先征得用户同意再提交/推送/发 Release。

---

## 5. 近期版本演变

| 版本 | versionCode | 关键变化 | 结果/问题 |
|---|---:|---|---|
| 3.36.0 | 86 | 切 FireRedPunc q8w | 用户无标点、预览闪烁 |
| 3.36.1 | 87 | 动态 int8 + ORT 1.32 | 语音不可用（sherpa ABI） |
| 3.36.2 | 88 | 回退 ORT 1.28 | 语音恢复 |
| 3.36.3 | 89 | FireRedPunc `lengths` 一维修复、等待模型 | 同版本多次构建，设备可能装旧包 |
| 3.36.4 | 90 | 版本号提升，强制新包 | 确认安装 3.36.4 后仍无标点 |
| 3.36.5 | 91 | 换成官方 ORT 1.28 | 语音再次不可用 |
| 3.36.6 | 92 | 双 ORT：定制给 sherpa，官方给 Java | 语音恢复，标点仍无 |
| 3.36.7 | 93 | 重命名官方 ORT 符号 | 仍有问题；语音可用 |
| 3.36.8 | 94 | FireRedPunc 新文件名 `v3` + 精确大小校验 | 用户仍无标点/提示 |
| 3.36.9 | 95 | FireRed 自检 + ct-punc 兜底 | 用户仍无标点/提示 |
| 3.36.10 | 96 | 始终加载 ct-punc，FireRed 无内部标点时用 ct | 开始有标点；出现双标点、第二句无标点 |
| 3.36.11 | 97 | 保留模型句末标点、句尾空白判断、折叠重复标点、交界去重 | 开关语义改成“只关闭兜底逗号”，用户说开/关都还加标点 |
| 3.36.12 | 98 | 开关改成关闭整段标点、末尾补标点 | 用户示例关闭后无标点，但用户又抱怨句内标点被省 |
| 3.36.13 | 99 | 开关改成正向“语音自动标点”；关闭时清除全部识别标点 | 用户反馈关闭后句内标点也没了；2026-12-26 确认语义 B |
| 3.36.14 | 100 | 按语义 B：关闭保留识别器自带标点，只停用额外补标点；新增开发者模式语音诊断 | 真机记录确认 B 生效；FireRed 因 Java ORT 加载失败只能用 ct-punc；gen 6 ASR 丢“尸” |
| 3.36.15 | 101 | 修复官方 ORT 库 GNU hash（符号改名后未同步）；补充“最后预览”和 ORT 初始化失败诊断 | 真机确认 FireRed 成功；MacBERT 误改“尝尝”→“嚐嚐”；开时逗号后留空格 |
| 3.36.16 | 102 | 停用会误改正确文字的 MacBERT；去掉全角中文标点旁空格 | 真机确认 MacBERT 已停用、开时无空格/嚐嚐；用户要求关时仍做衔接处判定 |
| 3.36.17 | 103 | 自动标点为关时，下一次语音输入仍调用模型判断上一段与当前段衔接处标点 | 用户确认“成功了”；关闭态衔接处会补“，” |
| 3.36.18 | 104 | 保留“语音自动标点”开关且默认关；开时边界模型仍运行，重判上一句自动标点（删/换为用户要求的标点） | **已发布** GitHub Release v3.36.18（提交 `221b7b2`）；与 3.28.2 的公开对比见 `RELEASE_NOTES_3.36.18.md`；未收到新的真机诊断文本 |
| 3.37.0 | 105 | 扩充现代常用词库：旧词频保持，新增 19,949 条（jieba 扩围 + 自行整理的现代常用词） | **本地构建**；尚未真机复测/发布 |
| 3.38.0 | 106 | 第二轮词库：加入 THUOCL 地名/机构、诗词高 DF 词，新增 2,179 条；旧词频保持 | **本地构建**；尚未真机复测/发布 |
| 4.0.0 | 107 | 轻量底座 APK + 按需下载语音基础包/SenseVoice；首启推荐下载与语音键引导；模型包 SHA 校验；MacBERT 不再随包 | **已发布** GitHub Release v4.0.0（`6bde8eb`），APK+两个模型包已上传；尚未真机复测 |

版本号已对照 `dist/qingyu-ime-*.apk` 的 manifest 核对：4.0.0 已用 aapt2 dump badging 确认 versionCode 107；3.38.0 已确认 106；3.37.0 已确认 105；3.36.18 已确认 104；3.36.17 已确认 103，3.36.16 已确认 102。

其他历史事实：

- 用户明确要求删除旧 ct-punc，但 3.36.9 为兜底重新引入；用户未对此明确表态。
- 用户曾要求移除 MacBERT 开发者模式行，已移除；模型仍常开。
- 默认 X-ASR。
- 用户此前关闭了负向开关“关闭语音末尾自动标点”（当时=关闭），导致长期以为标点失效；这可能是早期所有问题的背景。
- 3.36.4 已在手机设置底部确认安装；后续版本未逐个核对。

---

## 6. 关键文件索引

| 文件 | 作用 |
|---|---|
| `app/src/main/java/com/local/qingyuime/ImeService.java` | 语音会话、标点、MacBERT、提交、Toast、生命周期 |
| `app/src/main/java/com/local/qingyuime/ime/VoicePunctuation.java` | FireRedPunc 动态 int8 推理和渲染 |
| `app/src/main/java/com/local/qingyuime/ime/FallbackPunctuation.java` | ct-punc via sherpa 兜底 |
| `app/src/main/java/com/local/qingyuime/ime/VoiceText.java` | 标点判断、补逗号、去重、全角标点旁空格规范化、当前 `stripPunctuation` |
| `app/src/main/java/com/local/qingyuime/ime/XAsrSpeech.java` | X-ASR 流式会话、最终回调 |
| `app/src/main/java/com/local/qingyuime/ime/MacBertCorrector.java` | MacBERT 上下文纠错 |
| `app/src/main/java/com/local/qingyuime/Prefs.java` | `voice_auto_punctuation` 等偏好 |
| `app/src/main/java/com/local/qingyuime/DeveloperActivity.java` | 开发者模式 “语音自动标点” 开关、语音诊断查看/复制/清空 |
| `app/src/main/java/com/local/qingyuime/VoiceDiagnostics.java` | 3.36.14 新增：语音诊断记录（SharedPreferences，最近 30 条） |
| `app/src/main/java/com/local/qingyuime/SettingsActivity.java` | 设置页、说明、致谢 |
| `app/src/main/lib/arm64-v8a/` | 双 ORT 原生库 |
| `build.sh` | 构建脚本（aapt2/javac/d8/zipalign/sign） |
| `README.md` / `CHANGELOG.md` | 当前功能说明和版本记录 |
| `tools/VoiceCommaCheck.java` | 标点工具测试 |
| `tools/CalculatorCheck.java` | 计算器测试 |
| `tools/fix_ort_symbol_hashes.py` | 3.36.15 新增：修复官方 ORT 库改名后未同步的 `.gnu.hash`（支持 `--check`） |

关键行号（3.36.18 工作区，可能随修改偏移）：

- `ensureVoicePunctuationInit`：约 3467
- `punctuateVoiceText`：约 3545
- `addVoiceBoundaryPunctuation`：约 3634
- `startOfflineVoice`：约 4071
- `finishOfflineVoiceResult`：约 4201
- `finishOfflineVoiceError`：约 4336
- `beginVoiceLiveSession`：约 4381
- `armVoiceAutoTrailing`：约 4509
- `deleteVoiceTrailingPunctuation`：约 4530
- `VoiceText.normalizePunctuationSpacing`：约 76
- `VoicePunctuation.analyze`：约 134
- `VoiceText` 的 `endsWithPunctuation` / `collapseRepeatedPunctuation` / `stripPunctuation`

---

## 7. 构建与验证

### 7.1 构建

在 proot Ubuntu 中：

```bash
cd /root/workspace/ime-app
./build.sh
```

- 需要 `sandbox_permissions: "danger-full-access"`，并写清理由。
- 脚本会先运行 `python3 tools/fix_ort_symbol_hashes.py --check`，再执行 aapt2 compile/link、javac、d8、原生库复制、zipalign、v2/v3 签名。
- 产物：`dist/qingyu-ime-<VERSION>.apk`。
- 当前版本文件：`build.sh`、`AndroidManifest.xml`、`ModelStore.java`、`README.md`、`CHANGELOG.md`、`HANDOVER.md`。
- 不要用同一 versionCode 再次覆盖不同内容；每次交付前递增版本并写 CHANGELOG。

### 7.2 编译检查

```bash
rm -rf /tmp/qycheck && mkdir -p /tmp/qycheck
javac -source 8 -target 8 -encoding UTF-8 \
  -classpath "/root/workspace/android-sdk/android-34-ext12/android.jar:app/libs/sherpa-onnx-2.0.4.jar:app/libs/kotlin-stdlib-1.9.24.jar:app/libs/vosk-android-0.3.75.jar:app/libs/jna-5.13.0.jar:app/libs/onnxruntime-android-1.28.0.jar" \
  -d /tmp/qycheck $(find app/src/main/java -name '*.java' | sort)
```

### 7.3 现有测试

```bash
# 标点工具
rm -rf /tmp/voicecheck && mkdir -p /tmp/voicecheck
javac -encoding UTF-8 -d /tmp/voicecheck \
  app/src/main/java/com/local/qingyuime/ime/VoiceText.java tools/VoiceCommaCheck.java
java -cp /tmp/voicecheck VoiceCommaCheck

# 计算器
rm -rf /tmp/calc && mkdir -p /tmp/calc
javac -encoding UTF-8 -d /tmp/calc \
  app/src/main/java/com/local/qingyuime/ime/ArithmeticEvaluator.java tools/CalculatorCheck.java
java -cp /tmp/calc CalculatorCheck

# 拼音/词库（3.37.0/3.38.0 增加新词断言）
rm -rf /tmp/pinyincheck && mkdir -p /tmp/pinyincheck
javac -encoding UTF-8 -d /tmp/pinyincheck \
  app/src/main/java/com/local/qingyuime/ime/Candidate.java \
  app/src/main/java/com/local/qingyuime/ime/EnglishDictionary.java \
  app/src/main/java/com/local/qingyuime/ime/PinyinCorrection.java \
  app/src/main/java/com/local/qingyuime/ime/PinyinEngine.java \
  tools/PinyinCheck.java
java -cp /tmp/pinyincheck PinyinCheck

# 模型目录与下载包元数据
rm -rf /tmp/packcheck && mkdir -p /tmp/packcheck
javac -encoding UTF-8 -d /tmp/packcheck \
  app/src/main/java/com/local/qingyuime/model/OfflineModel.java \
  app/src/main/java/com/local/qingyuime/model/ModelCatalog.java \
  tools/VoiceMediumCheck.java tools/ModelPackCheck.java
java -cp /tmp/packcheck VoiceMediumCheck
java -cp /tmp/packcheck ModelPackCheck

# 词库重新生成
python3 tools/gen_dict.py
```

### 7.4 主机端模型验证（不是真机）

之前用 `/tmp/firered/punc.int8.dynamic3.onnx`（与 APK 内文件同 SHA）和官方 ONNX Runtime 1.28 Java 在 Linux 主机上测试：

- 输入：
  `欧阳修在五代史临关传序中记载李承旭将李克用留给他的三支箭藏到祖庙中其后用兵作战装有锦囊背在身前负债`
- 输出：
  `欧阳修在五代史临关传序中记载，李承旭将李克用留给他的三支箭藏到祖庙中，其后用兵作战，装有锦囊背在身前负债。`

说明模型与 Java 代码本身能补标点；**没有证据说明设备上的失败是模型文件/ORT/JNI 还是业务状态**。接手者应优先做设备端诊断。

ct-punc 主机 Python 验证：

```bash
python3 - <<'PY'
import sherpa_onnx
m = sherpa_onnx.OfflinePunctuationModelConfig(
    ct_transformer="/tmp/punc/model.int8.onnx", num_threads=2)
p = sherpa_onnx.OfflinePunctuation(sherpa_onnx.OfflinePunctuationConfig(model=m))
for _ in range(3):
    print(p.add_punctuation("今天天气真好我们下午一起去公园散步吧"))
PY
```

主机连续多次调用正常；这说明主机上 ct-punc 可复用，不排除 Android 侧差异。

### 7.5 验证当前 APK

```bash
aapt2 dump badging dist/qingyu-ime-4.0.0.apk | head -2
apksigner verify --verbose dist/qingyu-ime-4.0.0.apk
unzip -l dist/qingyu-ime-4.0.0.apk | grep -E 'assets/(xasr|sensevoice|firered|punc|csc|lid|dict)/|libonnxruntime.*\.so'
```

当前环境里 aapt2/aapt 是 x86 二进制，需按 `build.sh` 的方式用 qemu 运行；2026-12-27 已确认 **4.0.0** 的 versionCode=107、versionName=4.0.0，v2/v3 签名通过。APK 66,614,486 字节；APK 内 `words.tsv.gz` 与源码 SHA-256 一致，194,203 行；`assets/xasr`、`assets/firered`、`assets/punc`、`assets/sensevoice`、`assets/csc` 均不在 APK 内；`assets/lid`、`assets/dict`、`assets/ime-lm-4m.onnx`、`assets/ochwpro.onnx`、`assets/mbv2_aug.int8.ncnn.*` 存在。`libonnxruntime_official.so` 的 SHA-256 仍与仓库一致（`d5378987…`）。两个模型包的大小/SHA 与 `ModelCatalog`/`model-packs-4.0.0.json` 一致：voice-base 258,714,902 字节（`e8f1804e…`），SenseVoice 160,308,527 字节（`6a60f837…`）。尚未安装到设备做真实下载和语音复测。3.36.18 的 versionCode=104、v2/v3 签名与 classes.dex 文案此前已核对。Android linker 测试记录：3.36.14 包报 `cannot locate symbol "OrtGetApiBasZ"`，3.36.15/3.36.16 包可完成加载（随后因不是可执行文件报 SIGILL）；3.36.17/3.36.18/3.37.0/3.38.0/4.0.0 未改该库。

### 7.6 上次公开版本（3.36.18）

公开上传（2026-12-26）：

- 源码提交 `221b7b2` 已推到 `origin/main`，标签 `v3.36.18` 已推送；远端 main 与标签已核对。
- GitHub Release：<https://github.com/Explorer-TS/QingYu-IME/releases/tag/v3.36.18>，已设为 latest；附件 `qingyu-ime-3.36.18.apk` 大小 587,622,529 字节，与本地一致。发布说明 `RELEASE_NOTES_3.36.18.md` 对比上一个公开版本 3.28.2。
- 首次用 draft 创建 Release，上传 APK 成功后再 `--draft=false --latest` 发布；GitHub 直连（github.com）偶发不通，API 和 `uploads.github.com` 可用。
- 源码仓库不提交大模型权重（SenseVoice/X-ASR/FireRedPunc/ct-punc/MacBERT/lid176/4M/ochwpro），`.gitignore` 已覆盖；README 说明可从 Release APK 的 `assets/` 提取。内部 `HANDOVER.md` 未提交到公开仓库。

---

## 8. 下一步建议（按顺序）

1. **安装 4.0.0**：GitHub Release <https://github.com/Explorer-TS/QingYu-IME/releases/tag/v4.0.0>（或本地 `dist/qingyu-ime-4.0.0.apk`，SHA-256 `e75025ad…`），设置页最底部核对 versionName 4.0.0。Release 附件已包含 APK 和两个模型包。
2. **首启与模型管理**：首次打开设置页应弹出「下载语音基础包」；点「稍后再说」后验证键盘仍可离线打字；再点「语音与翻译模型」应看到未下载的「语音基础包」。点下载应走默认 GitHub v4.0.0 地址。
3. **验证下载包安装和语音**：下载语音基础包（约 259MB）应校验 SHA-256 后解压；未下载时按语音键应提示并打开模型管理页；下载完成后重新回到键盘，长按空格验证 X-ASR 及自动标点/边界标点（沿用 3.36.18 的开关语义与三句测试）。查看语音诊断是否还有 X-ASR/标点初始化错误。可选：下载 SenseVoice 包（约 160MB）并在开发者模式切换验证。
4. **验证底座功能**：手写 Handwritten、ochwpro、4M 候选重排、fastText 语种识别、词典与拼音输入应不依赖下载即可用；删除已下载语音包后语音键应重新引导。
5. **验证词库回归**：`chongdianbao`→充电宝、`pengyouquan`→朋友圈、`dianzan`→点赞、`zhibojian`→直播间、`tiaoxiu`→调休、`huankuan`→还款、`yueping`→乐评、`tanchuang`→弹窗、`changtongwa`→长筒袜，以及 3.38.0 的 `gouwuzhongxin`→购物中心、`guojijichang`→国际机场、`minyishiweitian`→民以食为天等。
6. **观察 ASR 丢尾字**：若复测再出现，复制诊断并把 `识别原文`、`最后预览` 对照发回，再决定是否实施 `XAsrSpeech.captureLoop` 的 AudioRecord 尾音排空候选修复。
7. **不要重新启用 MacBERT**：`VOICE_CONTEXT_CORRECTION_ENABLED=false`；4.0.0 没有把它打进 APK，重新启用前需先做可选模型包并解决误改问题。
8. **根据记录修复**后再按版本规则升版本（当前 4.0.0 / versionCode 107 → 下一次至少 4.0.1 / 108 或 4.1.0），写 CHANGELOG，更新 README/APK 大小，构建、测试；只有用户明确要求时才提交/推送/发 Release。每次交付都要更新本文档，并明确哪些结论来自真机、哪些只是主机验证。

---

## 9. 不要做的事 / 容易踩的坑

- 不要只替换 `libonnxruntime.so` 为官方 1.28：sherpa/X-ASR 语音会坏（3.36.5 已验证）。
- 不要升级 ONNX Runtime 到 1.32：sherpa ABI 不兼容（3.36.1 已验证）。
- 不要删除定制 ORT；ct-punc 也依赖 sherpa 运行时。
- 不要删除官方 ORT/JNI 或撤销符号重命名，除非重新设计双运行时。
- 不要只改官方 ORT/JNI 的符号名而不更新 `.gnu.hash`（3.36.7 的坑，3.36.15 才修好）；重新生成官方库后必须先跑 `tools/fix_ort_symbol_hashes.py`，`--check` 不通过不要构建。
- 不要在验证前把 `VOICE_CONTEXT_CORRECTION_ENABLED` 改回 `true`：MacBERT4CSC 当前实现无置信度阈值，会把正确文字改成错误字（“尝尝”→“嚐嚐”、“我们”→“靓们”）。
- 不要把 `voice_auto_punctuation` 又改回反向开关“关闭语音自动标点”；已在 3.36.13 改为正向“语音自动标点”，3.36.18 起默认关（带一次性迁移）。
- 不要关闭自动标点开启时的边界模型调用，也不要删除“语音自动标点”开关（用户 2026-12-26 最终明确要求保留，默认关）；边界模型开/关两种模式都每次运行，且开时要重判上一句自动标点，不能直接当“前文已有标点”跳过。
- 不要把 ASR 自己输出的标点当作“自动标点尾”删除/替换；只有 `voiceAutoTrailingPending`（本应用整段模型添加的末尾标点）才允许在下一句边界重判。
- 不要在未经输入框前文校验时删除旧自动标点；用户可能在两次语音之间把标点改掉了。
- 不要把关闭语义再改回 `stripPunctuation` 清除识别器标点：用户 2026-12-26 已明确选 B。
- 不要依赖 Toast 作为唯一失败反馈。
- 不要再在同一个 versionCode 下覆盖不同内容（3.36.3 的教训）。
- 除非用户明确要求，不要自动 `git push` 或发布 Release；本次 3.36.18 已按用户要求推送并发布。
- 不要把主机模型测试或 proot 里的 Android linker 加载测试当成真机 UI 测试；3.36.18 已发布但没有收到新的真机诊断文本（3.36.17 已被用户口头确认成功）；3.37.0/3.38.0/4.0.0 尚未真机复测。
- 不要把大模型权重提交进源码仓库；4.0.0 起也不要打进 APK，它们应作为 Release 模型包附件发布。新增/重建模型包时同步更新 `ModelCatalog` 的 bytes/SHA/URL、`ModelPackCheck`、README/PUBLISHING 和 Release 附件。
- 不要把 `xasr/`、`firered/`、`punc/`、`sensevoice/`、`csc/` 再放回基座 APK；构建后必须检查 APK 中没有这五个目录。默认语音包下载源指向 Release v4.0.0，当前附件已上传且 URL 可访问；后续发布时漏传模型包仍会导致语音下载 404。
- 不要破坏 4.0.0 的「不下载也能离线打字」：首启提示必须可跳过，语音/标点模型缺失不能让 IME 启动崩溃；`ImeService` 在包缺失时应跳过预加载，只在语音键入口引导下载。
- 模型包下载没有断点续传，也没有存储空间预检；下载中断只能重试。首次使用新包后要确认解压路径（`packs/voice-base`、`voice/sensevoice-medium`）和 SHA 校验，不要只测 build 不测真机下载。
- 不要声称“已修复”而没有真机复测；交接文档只能描述当前代码与已知反馈。
- 不要覆盖已有词条的频率：生成顺序是旧词表（jieba 前 80,000 + 口语/THUOCL/新华）→ jieba 扩围 → THUOCL 地名/诗词高 DF 词 → 合并 `common-extra-words.txt`；每次生成后都要与上一版词库逐条核对“旧词 0 缺失、0 降频、0 提高”。
- 不要把 THUOCL 地名/诗词全量塞进词库：它们分别约 44,805 和 13,703 条，会混入大量乡村街道、人名和生僻诗句；3.38.0 只取地名 DF ≥500、诗词 DF ≥200，且频率上限 200。若用户要求更多/更少，应先确认范围再调阈值。
- 不要把 jieba 频率 5–14 的词全部塞入：必须保留 2–4 字、实词词性白名单，并滤掉人名/地名/机构/数字/缩写；否则只会增加大量专名和碎片。
- 不要丢掉或随意改写 `tools/common-extra-words.txt`：它是本项目的现代常用词源（Apache-2.0，自行整理），只补旧词库没有的词；新增词时同步补 `TONE_OVERRIDES` 并跑 `PinyinCheck`。

---

## 10. 当前一句话总结

4.0.0 已发布为 GitHub Release v4.0.0 且设为 latest（源码提交 `6bde8eb`，标签 `v4.0.0`，2026-12-27；上一个公开版本为 3.36.18 / `221b7b2`）。底座 APK 66,614,486 字节；大模型拆为语音基础包 258,714,902 字节和 SenseVoice 包 160,308,527 字节，两个模型包均已在 Release 附件中；首启推荐下载、语音键缺少包时引导下载，离线打字不依赖下载；词库 194,203 条。主机编译/测试与资产/哈希核对通过；**4.0.0 尚未真机复测下载/语音加载**。MacBERT 停用且不随包发布，ORT 版本未动。
