# 墨海输入法交接文档（原名：轻语输入法）

- 更新时间：2027-01-02
- 当前公开版本：**4.21.0（versionCode 143，GitHub Release Latest）**
- 最新公开版本：**4.21.0（versionCode 143，GitHub Release Latest）**：<https://github.com/Explorer-TS/QingYu-IME/releases/tag/v4.21.0>
- 本次发布对比基线：**4.5.1（versionCode 115）**，GitHub Release：<https://github.com/Explorer-TS/QingYu-IME/releases/tag/v4.5.1>，源码标签 `v4.5.1`；上一次改版基线为 4.0.0。
- 发布记录：`v4.21.0`（versionCode 143）为最新 GitHub Release；附件 `mohai-ime-4.21.0.apk`（84,249,908 字节，SHA-256 `44cc68f06a16466281df856c47b0fc9de63a0956c7f3e6aae6b2a66a04bb4470`）；上一个公开 Release 为 `v4.5.1`（77,421,139 字节，SHA-256 `7fa808a979baa352f3bfa3a036a43d5ca818d7546984e231a1bdac3139c66fb9`）
- 工程目录：`/root/workspace/ime-app`
- 包名：`com.local.qingyuime`
- ABI：`arm64-v8a`（Android 7.0+）
- 旧版详细开发、语音标点排查和测试命令记录：`HANDOVER_LEGACY.md`（本文件记录 4.0.0 之后的状态）
- **下一个窗口先读下方「下一个窗口接手（优先读）」；4.5.0 及更早的编号章节用于历史追溯。**

## 下一个窗口接手（优先读）

- **当前工作版本**：4.21.0 / versionCode 143（已发布 GitHub Release）：模型下载/解压/排队中可取消；取消后 Snackbar 提供“重新下载”；ModelStore 下载与解压检查点可中断、清理临时文件，取消不触发镜像回退。保留 4.20.0 TinyASR 实时流式、4.20.1/4.20.2 语音标点修复、4.19 原顺序/现代视觉、两级模型页；词库 213,410 条（短语 12,614）、扩展库 962,315。`dist/mohai-ime-4.21.0.apk`；下载取消尚未真机验证。
- **上一个公开版本**：v4.5.1 / versionCode 115。
- **已发布**：v4.21.0 / versionCode 143 已推送 main 并发布为 GitHub Release（Latest）：<https://github.com/Explorer-TS/QingYu-IME/releases/tag/v4.21.0>。Release 只上传 `mohai-ime-4.21.0.apk`；语音/翻译模型包继续沿用 v4.0.0 Release 附件，默认下载源未改。
- **提交/标签**：发布快照为本次 GitHub Release 的 tag `v4.21.0`；此前公开快照为 `v4.5.1`（`858ab66`）。不要移动或复用已发布 tag。
- **发布范围**：上一个公开版本是 v4.5.1；4.5.2–4.20.2 是本地中间版本，4.21.0 是当前公开发布版本。用户要求以后也只发布最新版本，不推送中间版本。
- **发布说明写法**：按用户要求模仿 v4.0.0 Release 的结构；先强调「轻语 → 墨海」是脱胎换骨式的改版，再讲更新；必须同时说明包名、签名、设置、词库、模型包兼容、旧版可覆盖升级，不能误导用户。
- **用户要求/边界**：中文回复简短、面向手机；没有用户明确授权，不提交/推送/tag/Release；没有真机测试不能宣称真机通过；版本号不得复用，4.21.0 已发布，临时改动只能是内部文档。
- **当前验证**：4.21.0 Java 编译、d8、zipalign、签名通过；16 项主机测试通过；**下载取消/Snackbar 未真机验证；TinyASR 实时流式、语音标点和页面也待真机**。
- **环境**：`gh` 已登录 `Explorer-TS`（repo 权限）；工程在 `/root/workspace/ime-app`；`./build.sh` 需要 signing 环境并会生成 R.java。

## 4.21.0 本次更新（模型下载取消 + Snackbar）
- 模型页下载中/解压中/排队中行按钮变“取消”；取消后恢复“下载”，底部 Snackbar 「已取消下载「…」/ 重新下载」。
- ModelStore 下载与解压增加取消检查点；取消不触发备用地址、清理 zip.part/临时目录；ModelDownloadManager 增加 cancel/onModelCancelled。
- 视频参考：Snackbar、Inline Error、Modal Dialog、Toast 对应；不弹窗套弹窗。
- 版本 4.21.0 / 143；`dist/mohai-ime-4.21.0.apk`，84,249,908 字节，SHA-256 `44cc68f06a16466281df856c47b0fc9de63a0956c7f3e6aae6b2a66a04bb4470`；已发布 v4.21.0。
- 未验证：下载/解压/排队取消、清理、Snackbar 操作均待真机；网络卡住时可能等待当前读取返回。

## 4.20.2 本次更新（语音标点子项关闭时去掉末尾标点）
- 单独关闭“语音输入后的标点识别”：去除识别器末尾标点并停止语音/边界补标点；保留中间标点和其他开启的子项（书名号/冒号/引号/省略号）。
- 总开关关闭仍保持 4.20.1 的全量去标点；新增 `stripTrailingPunctuation` 与测试。
- 版本 4.20.2 / 142；`dist/mohai-ime-4.20.2.apk`，84,245,812 字节，SHA-256 `01e6512e5139e1e7744a43cf753b727cbdb495d7edbc966f4714f8be5a7b1d87`；未提交、未推送、未发布。
- 未验证：无真机麦克风测试；TinyASR JNI/实时识别仍待真机。

## 4.20.1 本次更新（智能标点关闭不再补标点）
- 关闭智能标点总开关时：先对语音结果及实时预览执行 `VoiceText.stripPunctuation`，去除识别器自带标点；跳过整段/末尾/边界补标点，也不再修订上一句自动标点。开启时原分支保持不变。
- 更新 Developer/Settings 帮助与 README；诊断“边界检查”改为“仅智能标点开”。
- 版本 4.20.1 / 141；`dist/mohai-ime-4.20.1.apk`，84,245,812 字节，SHA-256 `9c66068bd418584f57d8af40064e191906ca2bb84acddc8a91f31dba95216e59`；未提交、未推送、未发布。
- 未验证：无真机麦克风测试；TinyASR JNI/实时识别仍待真机。

## 4.20.0 本次更新（TinyASR 实时预览）
- `TinyAsrSpeech` 改用 `TinyAsrSession`：100ms 音频块 push、解析 commit/partial/replace、约 200ms onPartial 发出累计文本、松手 finish 定稿；不再等整段录音结束后才识别。
- 中文 `zh-Hans`、英文 `en` 流式会话；取消/释放/切语言逻辑沿用。
- 设置帮助/开发者说明/首次引导/README 去掉“整段/无实时预览”旧文案。
- 版本 4.20.0 / 140；`dist/mohai-ime-4.20.0.apk`，84,245,812 字节，SHA-256 `4a591f86a2bf579beb95e57e771c1e7797bcebf24abf87536ad8542f733cba75`；未提交、未推送、未发布。
- 未验证：TinyASR AAR/JNI/麦克风/partial/finish/取消/切换/延迟/准确率均待真机。

## 4.19.0 本次更新（严格去 AI 味、长说明收进入口）
- 设置页保留原顺序和现代视觉；使用说明/隐私/致谢/改名从长卡片移到单行入口，点击后用单层对话框显示；删除自定义/高度/语音/粘贴/模式/测试等长说明。
- 状态卡始终有主行动：已启用当前→「选择输入法」，已启用未选中→「选择当前输入法」，未启用→「启用墨海输入法」；无 ①②/正常态绿标。
- 开发者说明收进入口；模型管理删 intro/缩 footer；首次引导压模型说明；键盘预览压说明；保留全部功能与顺序。
- 版本 4.19.0 / 139；`dist/mohai-ime-4.19.0.apk`，84,245,812 字节，SHA-256 `d85364df651f0e042a19ef3e1c2940db9ad4141906bc8b85fc6b3a70f029d714`；未提交、未推送、未发布。
- 未验证：页面截图/点击；TinyASR 实时识别仍暂停，JNI/下载/识别待真机。

## 4.18.0 本次更新（原顺序 + 干净现代视觉/重点）
- 保留 4.17 页面顺序/内容/功能；去掉 serif/印章/水墨渐变/大段营销式说明，改纯 windowBg、sans-serif 标题、统一圆角卡片与描边。
- 状态卡常显并作为重点：正常态中性安静，异常才警示并显示动作按钮；分区标签/卡片标题/值/说明/主次按钮/行箭头形成层级。使用指南/隐私/致谢/改名保留。
- 开发者页、键盘预览、首次引导、模型管理同步现代视觉，顺序/全部功能不变；模型页保留两级栏目与 TinyASR 基础包。
- 版本 4.18.0 / 138；`dist/mohai-ime-4.18.0.apk`，84,245,812 字节，SHA-256 `d683411770f7ae26802f7292f31b45fb8cf32aa5bd52b73751a3151b79fc1b69`；未提交、未推送、未发布。
- 未验证：页面截图/点击、TinyASR 真机 JNI/下载/识别；TinyASR 实时流式识别仍暂停，当前仍是整段录音后识别。

## 4.17.0 本次更新（恢复原顺序与墨海风格）
- 用户反馈 4.16 简化过头、顺序被改、没重点/寡淡；设置页恢复原顺序：品牌头（serif+印章+副标题）→开发者→状态卡→打字测试→自定义→外观与键盘（含语音/上下功能键/剪贴板/模式顺序）→基础使用说明→隐私→致谢→改名→页脚。恢复 ink-wash 渐变、serif/印章/卡片和原说明重量。
- 状态卡常显并作为重点：正常态中性墨色、无绿标/按钮，异常才警示并显示对应动作；去掉①②。
- 开发者页恢复原顺序/单卡；首次引导与模型页恢复墨海风格和原有顺序（模型页仍两级栏目）；键盘预览恢复原说明/标签。
- 版本 4.17.0 / 137；`dist/mohai-ime-4.17.0.apk`，84,245,812 字节，SHA-256 `f7866fbd063a58492512c9d307902fb74ef700e195f4bedf2e88930db4505c38`；未提交、未推送、未发布。
- 未验证：页面截图/点击、TinyASR 真机 JNI/模型下载/识别。

## 4.16.0 本次更新（全 App 页面 UI 精简）
- 设置页：按视频清单去掉 serif/印章/副标题/渐变/长说明，正常状态不显示大状态卡和① ②按钮；分组为输入、外观与键盘、语音、高级、关于、打字测试；整行可点+箭头；隐私/许可/改名/开发者模式收拢；全部功能和入口保留。
- 开发者模式：按模型/智能标点/手势/诊断与下载分组；去掉巨型 note。
- 模型管理：简洁标题/纯色背景，压缩 intro/footer，保留一级「语音输入模型/翻译模型」+ 子栏目/已下载分组；长说明仅留必要短句。
- 首次引导：去掉 serif/印章/长说明；保留 X-ASR/TinyASR 互斥选择、引擎写入、可选模型与输入法排序。
- 键盘预览：去掉长说明/多余标签，保留方向、高度滑块、实时预览。
- 版本 4.16.0 / 136；`dist/mohai-ime-4.16.0.apk`，84,237,620 字节，SHA-256 `d4f19af40e02acfb24eaa4122f7f0171717a5b0410428b0394a743956444bb5d`；未提交、未推送、未发布。
- 未验证：所有页面未真机截图/点击；TinyASR 的 AAR/JNI/模型下载/识别仍待真机。

## 4.14.0 本次更新（TinyASR 轻量基础包与两级下载页）
- TinyASR 语音包：`tinyasr-base`（zh + en-es-it-pt + Silero VAD，约 70MB）；AAR v0.1.1 arm64 JNI 与 Kotlin 封装进 APK；`TinyAsrSpeech` 文件模式识别（无实时预览）；`Prefs` 引擎值 `tinyasr`；ImeService 增加 TinyASR 分支。
- 首次引导：X-ASR 基础包 / TinyASR 轻量包二选一，选择后下载并作为默认语音引擎；开发者模式三项可选。
- 下载页：顶层「语音输入模型」「翻译模型」可点击展开；语音基础包/语音已下载/大中小、翻译已下载/翻译模型分组；已下载按 Kind 拆分。
- 版本 4.14.0 / 134；`dist/mohai-ime-4.14.0.apk`，84,245,812 字节，SHA-256 `fc68064e7d6430f056a2c099a50af82324b1f6bed02926ff70b3ba24b908bc36`；未提交、未推送、未发布。
- 风险：TinyASR AAR 是社区预编译封装（代码/模型 Apache-2.0）；仅 arm64；首次解压/加载可能停顿；TinyASR 识别准确率和内存尚未真机实测；无实时预览。

## 4.13.0 本次更新（间距、保留英文与分类词库）
- 候选条每个候选左右内边距 3dp → 6dp，点击区域加宽。
- `LatinFallback` + `ImeService`：26 键中文拼音未选候选时，空格提交原始字母并补一个空格；中/英键或 Shift 切英文时原样提交未完成字母（WUBI/CANGJIE/STROKE 字母编码也保留；T9/14 数字不保留）。点候选和手写/摩斯/数字原有行为不变。
- 词库：新增 `tools/category-gap-4.13.0.txt` 414 条（App/品牌、汽车、银行金融、法律、医疗、教育、工作、旅行、餐饮、运动、娱乐），主词库 213,410（短语 12,614），扩展词库 962,315（扣 152 条重叠）；旧词条 0 改动。
- 测试：16 项通过，新增 `LatinFallback` 策略和分类词断言；README/SettingsActivity 帮助同步。
- 版本 4.13.0 / 133；`dist/mohai-ime-4.13.0.apk`，83,618,842 字节（约 83.6MB），SHA-256 `b5596fef96dd6b6283e2574e580097cb485dc06ff0ae3aa846fcecba4f62e85f`；未提交、未推送、未发布。

## 4.12.4 本次更新（拼音候选质量与读数修复）
- 生僻字降权：`chars.tsv` 字序按词内实际用字频率对低使用量的专名/生僻字形（如 銆/鄂）降权，`e` 首选变俄/恶/额，`mo` 首选末/摸/魔；唐/王等常见专名用字不受影响。
- 整句收紧：`SEGMENT_PENALTY` 2→6、`SENTENCE_BEAM` 16→12、`SENTENCE_CHAR_TOP` 6→3；普通整句词频门槛 300（修复/typo 路径仍用低词频 0），`woyihuiergeinidadianhua` 首选恢复“我一会儿给你打电话”。
- 读音：`emo了`、`二营长，你他娘的意大利炮呢` 等显式拼音词条按音节生成带声调读音（如 `emo le`）；`ImeView` 去掉候选读音 120dp 截断。
- 测试：16 项通过；新增首选/读音/生僻字断言；词库数量不变。
- 版本 4.12.4 / 132；`dist/mohai-ime-4.12.4.apk`，83,610,650 字节（约 83.6MB），SHA-256 `a6901990b35129923d9895eac92f94260bae6a3ca4de04416dbadc23e551d7ff`；未提交、未推送、未发布。

## 4.12.3 本次更新（按年份补全网络词）
- 新增 `tools/net-slang-chrono-4.12.3.txt`：按 `when` 年份（1976–2026）整理 389 条剩余多字网络词，包含标点、数字和中英混合写法，显式提供拼音键；`gen_dict.py` 新增显式拼音分支。例：二营长，你他娘的意大利炮呢 / 长江长江，我是黄河 / emo了 / 栓Q / 996工作制 / DNA动了。
- 过滤：源表 3,889 个唯一词条/别名中 3,637 个已精确进入主词库；未收的 252 个主要是 60 个单字梗（字库自带）、27 个大写缩写别名（小写已有）、99 个占位符模板、62 个纯英文/数字、4 个“单汉字+标点”碎片。曾加入单字梗和“啊？”导致 T9/整句候选测试退化，已移除。
- 词库：主词库 212,607 → 212,996 条（短语 11,811 → 12,200 条）；扩展词库保持 962,467 条；旧词条 0 改动。
- 验证：16 项主机测试通过；PinyinCheck 新增 chrono 词条断言；T9/整句原有断言保持通过。
- 版本 4.12.3 / 131；`dist/mohai-ime-4.12.3.apk`，83,614,746 字节（约 83.6MB），SHA-256 `7c61365256115d059aa5bf1c8855c97a0d3fc71639cb49453ed12ecb0b844f22`；未提交、未推送、未发布。

## 4.12.2 本次更新（网络流行语、缩写与粗口）
- 网络流行语：新增 `tools/net-slang-4.12.2.txt`，从 MIT 许可的 dsh-net-slang 1.2.2 提取 3,138 条中文词条/别名，实际并入主词库 2,788 条；新增 128 条纯字母缩写（yyds/xswl/awsl/emo/pua 等）。许可证见 `assets/licenses/dsh-net-slang-MIT.txt`，`THIRD_PARTY_NOTICES.txt` 第 31 项已署名。
- 粗口/生活口语：新增 `tools/profanity-4.12.2.txt`，452 条候选，实际并入 405 条；含妈的、傻逼、操你妈、死妈等粗口及部分生活口语，项目自行筛选。
- 词库：主词库 209,286 → 212,607 条（短语 8,490 → 11,811 条）；扩展词库 962,609 → 962,467 条（再扣 138 条重叠）；旧 205,574 条和旧词频逐条比对 0 改动。
- 验证：PinyinCheck 新增 yyds/emo/妈的/傻逼/操你妈/吃瓜群众/死妈断言；16 项主机测试通过；尚未真机复测。
- 版本 4.12.2 / 130；`dist/mohai-ime-4.12.2.apk`，83,602,458 字节（约 83.6MB），SHA-256 `cf04d6792f6737a717049234fe776b34fae49cdd312590782067c8e393fddd63`；未提交、未推送、未发布。
- 限制：不能穷尽所有网络新造词/粗口；语音纠错仍只用于古典名句；未重训 ASR。

## 4.12.1 本次更新（名句表扩充与连续纠错）

- 名句表：`app/src/main/assets/dict/classical-quotes.txt` 442 → **3,885 条**；新增 3,443 条来自 `THUOCL_poem.txt`（MIT）DF ≥ 4 的诗词名句/片段，其中 3,245 条实际新并入主词库；语音纠错可用的 6 字以上条目为 **2,262 条**。5 字名句留在主词库供打字匹配。
- 词库：主词库 206,041 → **209,286 条**；短语词条 5,245 → **8,490 条**；扩展词库 965,848 → **962,609 条**（再扣 3,239 条重叠）；旧 205,574 条和旧词频仍逐条比对 0 改动。
- 语音：`ClassicalPhraseCorrector` 候选上限 2,000 → 5,000，支持同一最终结果连续纠正多条名句（最多 8 轮），保留标点/空格；目标“先帝创业未半而中道奔走”仍会纠正为“中道崩殂”。
- 署名：`THIRD_PARTY_NOTICES.txt` 第 17 项已把 `THUOCL_poem.txt` 列入 THUOCL 文件并说明用于名句表/语音纠错。
- 测试：`VoiceCommaCheck` 增加连续纠正多条名句断言；16 项主机测试全部通过。
- 版本 4.12.1 / 129；`dist/mohai-ime-4.12.1.apk`，83,524,551 字节（约 83.5MB），SHA-256 `a14ed875d106357058f856de1ada0be7d9ce6e495339b61d0e61bcfc791e71b4`，签名沿用原密钥。尚未真机复测，未提交、未推送、未发布。
- 限制：语音纠错只处理 6 字以上的等长近似；5 字及以下只用于打字词库；没有重新训练 ASR。

## 4.12.0 本次更新（词库扩充与古典名句纠错）

- 词库：新增 `tools/common-extra-words-4.12.txt`（111 条现代常用词）和 `assets/dict/classical-quotes.txt`（442 条古典名句/名篇片段，356 条实际新并入主词库）。主词库 206,041 条（2–15 字）；`extra-words.tsv.gz` 扣除新增重叠 267 条后 965,848 条；旧 205,574 条词条和旧词频逐条比对 0 改动。长名句带短语标记，只用于整词候选/整句分词，不进入相邻字/简拼索引。
- 重点修复：加入 `崩殂`、`中道崩殂`、`先帝创业未半`、`先帝创业未半而中道崩殂`；`xiandichuangyeweibanerzhongdaobengcu` 首选完整名句，`bengcu`/`zhongdaobengcu`/`xiandichuangyeweiban` 也精确命中。主词库生成器 `gen_dict.py` 允许从名句表加入超过 8 字词条（上限 20 字）；引擎原有 30 字母句子词长限制不变，完整名句走精确整词查找。
- 语音：新增 `ClassicalPhraseCorrector`，在 `ImeService` 语音最终结果、标点处理前运行；按 6 字以上名句做等长 CJK 模糊匹配（最多约 20% 字符不同），只替换字符位置，保留标点和空格；`fromAsset` 读取 `assets/dict/classical-quotes.txt`。目标例“先帝创业未半而中道奔走”纠正为“先帝创业未半而中道崩殂”；普通文本不改。
- 测试：`tools/PinyinCheck.java` 增加 5 个词句命中断言；`tools/VoiceCommaCheck.java` 增加保守纠错、标点保留、普通文本不变及实际名句表加载断言；`ClassicalPhraseCorrector.java` 加入 README 主机编译列表。16 项主机测试全部通过。
- 文档与条目：README、CHANGELOG、HANDOVER、`RELEASE_NOTES_4.12.0.md`、`SettingsActivity` 语音帮助同步；README 词库数量更新为 206,041 / 965,848。
- 版本 4.12.0 / 128；`dist/mohai-ime-4.12.0.apk`，83,426,247 字节（约 83.4MB），SHA-256 `4b8ecb92620e015f39098a24d9665db7d8598ce5e549b206c022fc4ed536cfe1`，签名沿用原密钥。尚未真机复测，未提交、未推送、未发布。
- 限制：语音纠错只覆盖名句表中的等长近似，不改长度不同的说话内容；没有重新训练 ASR；完整名句打字仍需输入完整拼音。

## 4.11.0 本次更新（8M 重排可选与垃圾候选清理）

- 开发者模式“候选重排模型”从关/开改为关/4M/8M，默认 **4M**；新增 `Prefs.KEY_IME_LM_MODEL`（`4m`/`8m`，缺省 `4m`）和 `setImeLmChoice`，旧的 `ime_lm_enabled` 继续生效；旧用户升级后仍保持原 4M 行为。
- 8M 接入：使用 `pinyin-ime-keystroke-reranker-8M`（6x256，Apache-2.0，`rerank-v2`）。新增 `assets/ime-lm-8m.ort`、`ime-lm-8m-model.json`、`ime-lm-8m-vocab.json`、`assets/licenses/ime-lm-8m-NOTICE.txt`；新增 `ImeReranker` 接口、`ImeReranker` 的两个实现（4M `ImeLmReranker`、8M `ImeLm8Reranker`/`ImeLm8Model`）。8M 每次调用独立编码上下文和候选前缀树，不保留跨按键缓存，避免退格/切模型后旧缓存污染；主机 Java ORT 已验证多字候选与 N=0 单字候选。`ImeService` 异步加载所选模型，切换使旧加载失效，推理时用 `imeLmUseLock` 防止关闭中的会话被并发使用；加载失败保留旧模型继续工作。
- 垃圾候选清理：`PinyinEngine.candidatesForPinyin` 在完整拼音命中主词典整词（`hasFullWord`）时，不再生成整句拼接候选、扩展词库猜测和简拼词猜测。`linlangmanmu` 不再出现「林浪漫目/林浪漫木」、`mingtian` 不再出现「命题按」、`jianyi` 不再出现「冀安怡」；没有完整词典词的长句/生词仍保留整句候选，否则无法整句输入。
- 主机测试：`PinyinCheck` 新增无「林浪漫目/命题按/冀安怡」断言；16 项主机测试全部通过。另用主机 `onnxruntime` + `json` jar 跑 `tools/Lm8ModelCheck.java`，8M 选「琳琅满目」和 N=0 路径通过（不计入 16 项常规测试）。
- 文档与许可：README、CHANGELOG、HANDOVER、`RELEASE_NOTES_4.11.0.md`、`assets/licenses/THIRD_PARTY_NOTICES.txt`、`ime-lm-8m-NOTICE.txt` 同步；README 主机编译列表仍含 `LmRerankPolicy.java`，测试说明提及 `tools/Lm8ModelCheck.java`。
- 版本 4.11.0 / 127；`dist/mohai-ime-4.11.0.apk`，83,409,785 字节（约 83.4MB），SHA-256 `7da9f1a4f3c80b7ea89743b618246cfee77d92614d8351fb716c369f00aea376`，签名沿用原密钥。尚未真机复测，未提交、未推送、未发布。
- 已知限制：8M 当前未做跨按键缓存，真机延迟未验证；默认仍是 4M。无完整词典词的长句仍显示整句拼接候选。

## 4.10.2 本次更新（4M 重排保留主词典整词）

- 用户举例：输入 `linlangmanmu`，前几个候选是 `林浪漫墓/林浪漫木/林浪漫目` 等拆字组合，正确成语 `琳琅满目` 在后面。实际用 `ime-lm-4m.onnx` 在主机 onnxruntime 中打分：`林浪漫木` 约 -6.50、`林浪漫目` 约 -6.60、`琳琅满目` 约 -7.43；引擎原始候选顺序本来把 `琳琅满目` 排第一，是 4M 重排按模型分整体重排导致。原实现没有上下文或记忆也会发生。
- 修复：新增 `LmRerankPolicy`；`ImeLmReranker` 增加主词典整词集合参数，最终顺序“主词典且非纠错的完整词”优先，4M 只在该组内部和拆词组内部按分重排；`ImeService.applyImeLmRerank` 用 `PinyinEngine.containsWord()`、`!corrected`、`consume == composition.length()` 构建集合。4M 模型、词典、4M 重排开关和上下文逻辑没改。
- 版本说明：用户要求以 4.10.0 为基础升新版本，随后明确“原来 4.10.1 版本的更新不要”。因此新包从 4.10.0 代码重新打包，撤回 4.10.1 的全部候选排序改动（`PinyinEngine` 精确候选头恢复为 4、对应测试和文档同步撤回），只保留本次 4M 修复；4.10.2 可直接覆盖 4.10.0。4.10.1 记为未采用版本。未提交、未推送、未发布。
- 主机测试：`PinyinCheck` 增加 `linlangmanmu` 首选 `琳琅满目` 和 `LmRerankPolicy` 反例分数断言；16 项主机测试通过。另用 `python3 onnxruntime 1.32.0` 实跑模型复核了修复前后的排序。
- README 主机编译列表加入 `LmRerankPolicy.java`，文档同步。
- 版本 4.10.2 / 126；`dist/mohai-ime-4.10.2.apk`，77,494,867 字节（约 77.5MB），SHA-256 `01a0af509d20dfa1ec17d3d4d1fb59e5c7f9df455e228811439c21bafbb160ea`，签名沿用原密钥。尚未真机复测，未提交、未推送、未发布。

### 候选重排模型调研（2026-12-31；8M 已在 4.11.0 接入）

- 同项目 `chinese-ime-lm` 的 `pinyin-ime-keystroke-reranker-8M`（7.96M 参数、8.2MB `lm_step.ort`、Apache-2.0）官方基准优于 4M（有上文 90.1% vs 79.5%，无上文 83.0% vs 76.1%；Pixel 3 XL 按键 p95 9.3ms vs 38–40ms）。它的 `lm_step.ort` 需要 cache/visible/steps 输入；4.11.0 已用 `ImeLm8Model` 接入，但为降低缓存错用风险，当前每次调用独立编码、不做跨按键缓存；默认仍是 4M。
- `pinyin-ime-reranker-25M`（整句模型）：官方 60 条句集 52/56 vs 4M 49/56（差异不显著），但计算量约 6 倍、25.5MB、格式是 safetensors（Rust 参考实现），官方明确不建议用于每次按键的移动端键盘。`chinese-ime-tiny-rerank` 是 9.67/12.93MB 的 ONNX 交叉编码器（MIT/Apache-2.0），但依赖上下文同音消歧，仓库自己建议按需触发、不要当全局主链重排器。两者都未接入。

## 4.10.1 本次更新（拼音精确候选优先于模糊纠错；未采用）

> 用户已明确不要这一版的更新；4.10.2 从 4.10.0 重新打包，不包含以下改动。

- `PinyinEngine.mergeWithCorrections` 原先在 4 个精确候选后插入最多 6 个纠错/前后鼻音候选；没有学习词频时，`jian` 的精确字「兼/件/渐」会被「激昂/将/讲/江」等挤到 11 位后，`xiang` 的「乡/项/象」被「西安/西岸/先/县」挤后。将 `CORRECTION_EXACT_HEAD` 设为 30：26 键/九键/14 键共用的合并逻辑先放前 30 个精确候选，再放纠错候选；单音节多同音时纠错约在第 31–36 位（仍在 ImeService 的 50 个显示上限内）；`jain` 这种精确候选很少的真实错拼仍优先显示纠错。未改 4M 重排窗口、词库、个性化排序和其他候选生成。
- 主机测试：`tools/PinyinCheck.java` 新增精确候选在首个纠错候选之前（键=29，首个纠错=31）及 `jain` 真实错拼纠错仍第一的断言；`tools/CorrectionCheck.java` 中文纠错存在性查询改用 100 项（与生产请求上限一致），确认纠错未丢失，只是放在精确候选之后。
- 文档与帮助：README、CHANGELOG、RELEASE_NOTES_4.10.1.md 同步。
- 版本 4.10.1 / 125；`dist/mohai-ime-4.10.1.apk`，77,490,771 字节（约 77.5MB），SHA-256 `1a7d9c3111a1a31aa95dd389c7913b412e27a953b6f92e16fed16fb84836b535`，签名沿用原密钥。尚未真机复测，未提交、未推送、未发布。
- 已知限制：本轮只修纠错候选插队；整句分词候选（如「命题按」「优酷哀乐」）和扩展词库生僻词仍可能在正确词之后出现；如用户提供具体拼音与键盘模式，可继续做语义/词库质量优化。

## 4.10.0 本次更新（自定义书名号、冒号、对话引号、省略号与分项开关）

- 人工书名号学习：`Prefs.KEY_CUSTOM_TITLES="custom_titles"`，`addCustomTitle` 规范化为 2–40 字、拒绝换行和《》，按新到旧去重、最多 500 条。`ImeService` 新增 `manualTitleLearningPending`：`onInsertText`/`onPunctuation` 输入《或》时开始等待，`tryLearnPendingManualTitle` 在光标前出现完整《…》、光标移出（`onUpdateSelection`）或结束输入（`onFinishInputView` 允许看光标后的》）时记录；`onPaste`/`onClipboardItem` 用 `learnManualTitlesIn` 扫描整段《…》。下次语音把 `Prefs.getCustomTitles()` 放入 `PunctuationRefiner.Options.customTitles`，`TitleLexicon.wrapTitles` 支持自定义标题并按最长匹配优先（无需提示词，引号内自定义标题也会转书名号）；是否自动补仍由“书名号识别”开关控制。
- 对话与冒号：新增 `DialoguePunctuation`（在 `README` 主机编译列表已加入）。说话动词后接逗号/冒号时补冒号与“”；冒号直接判为直接引语；逗号分支中，如引语以“他/她/它/他们/她们/它们”开头且不是问句/感叹句/句末语气词，则判为转述不加引号；没有逗号/冒号不做改；“据说/听说/简单来说/比如说/小说/访问/演讲”等非对话结尾被排除。直接引语处逗号可升级为冒号；另有“比如/例如/如下/原因是/也就是说/换句话说/注意/原因很简单”等冒号提示。冒号和双引号是两个独立开关。
- 省略号：`normalizeEllipsis` 将“..”“...”及连续句号归一为“……”；新增 `normalizeTrailingPause` 把句末停顿逗号/顿号转省略号；扩充迟疑/未完尾句提示（“怎么说呢”“怎么讲”“让我想想”“等一下”“另外”“例如”等）；`默认`和`enhanceSymbols` 各自按省略号开关执行，关闭时保留模型自带省略号。
- 开关与 UI：`Prefs` 新增 `smart_punctuation_titles` / `_colon` / `_quotes` / `_ellipsis`，均默认 true；旧 `smart_punctuation_symbols` 通过一次性 `smart_punctuation_symbols_migrated` 写入四项，旧值关闭则四项仍关闭。`DeveloperActivity` 用四个分项行取代原“其他标点符号的自动识别”，与“语音输入后的标点识别”一起归在“智能标点”下，总开关关闭时隐藏；各行的 `valueAt` 索引更新为 9–13。`PunctuationRefiner` 增加 `Options`（titles/colon/quotes/ellipsis/customTitles）、`refine(text, Options)`、`enhanceSymbols`；`VoiceText.addSentenceEndingIfNeeded` 增加 Options 重载；`ImeService.smartPunctuationOptions()` 把总开关、四个分项和自定义标题组合后传入，诊断显示五项状态。
- 主机测试：`VoiceCommaCheck` 增加直接引语/第三人称转述/冒号提示/“据说”/自定义书名号/省略号/分项关闭等断言；16 项全部通过。
- 文档与帮助：README、CHANGELOG、RELEASE_NOTES_4.10.0.md、设置页帮助、开发者模式说明同步。
- 版本 4.10.0 / 124；`dist/mohai-ime-4.10.0.apk`，77,494,867 字节（约 77.5MB），SHA-256 `e2ab8c28aaa63d17d2ab8494a81428662b9c7a836f43db52facdcecd9643d2ff`，签名沿用原密钥。未提交、未推送、未发布；尚未真机复测。
- 已知限制：自定义书名号当前没有单独的清空/管理入口；对话判定为规则启发式，无法覆盖所有转述/直接引语歧义。

## 4.9.0 本次更新（智能标点总开关与两个子选项）

- 设置界面：开发者模式“语音自动标点”改为“智能标点”；总开关仍沿用 `voice_auto_punctuation` 存储键及旧默认关/一次性迁移逻辑。总开关开启后显示两个子行：“语音输入后的标点识别”（`smart_punctuation_voice`，默认 true）和“其他标点符号的自动识别”（`smart_punctuation_symbols`，默认 true），关闭总开关时隐藏两行并都不生效。`DeveloperActivity` 新增两行、两个对话框和显隐逻辑；原有诊断、模型包下载源和手势设置行的 `valueAt` 索引已顺延到 6–10。
- 逻辑拆分：`ImeService` 按总开关与子项得到 `voicePunctuation`、`otherPunctuation`；`PunctuationRefiner.refine(text, includeSymbols)` 可跳过书名号/引号增强，新增 `refineSymbols(text)` 只处理书名号/引号；`VoiceText.addSentenceEndingIfNeeded` 增加 `includeSymbols` 重载。关闭语音标点但开启其他标点时只补书名号/引号；只开语音标点时不做标题符号；两个都关时不做整段处理。句子边界检查保持原有每次执行；键盘输入的括号配对不受总开关影响。
- 诊断：`ImeService` 的语音开始/结果/错误记录显示“智能标点”总状态及两个子项；标点增强字段改为“句末与标点增强”。
- 主机测试：`tools/VoiceCommaCheck.java` 增加 `refine(..., false)`、`refineSymbols`、`addSentenceEndingIfNeeded(..., false/true)` 的断言；16 项全部通过。
- 文档与帮助：README、CHANGELOG、RELEASE_NOTES_4.9.0.md、设置页帮助和开发者模式说明同步。
- 版本 4.9.0 / 123；`dist/mohai-ime-4.9.0.apk`，77,486,675 字节（约 77.5MB），SHA-256 `7dfa09e8600112d8302ff2b56ee62e04f05a0e58fa9ea1a11ea8e8d52dd85e25`，签名沿用原密钥。未提交、未推送、未发布；尚未真机复测。

## 4.8.2 本次更新（语音书名号识别修正）

- 软标题跨逗号：`TitleLexicon.softTitleAllowed` 增加 `cueAfterCommaCopula`。标题后若紧跟逗号，逗号后分句以系词（是/就是/也是/还是/真是/确实是/这是/那是等）开头并在同一分句出现作品类提示（一首/歌曲/小说/电影/电视剧/专辑/主演/导演等），仍补《》。修复“周杰伦的晴天，是我非常喜欢的一首歌”中《晴天》未被识别；“我的朋友，他看了一部电影”仍不误补。
- 别名书名号：`STRONG_TITLES` 增加《石头记》；新增 `ALIAS_TITLES={"石头城"}` 与 `aliasTitleAllowed`：标题前紧邻“又名/原名/又称/别称/别名/又叫/旧称/古称/俗称/全名/简称/全称/本名”（含“是/为”变体），并且同一句前面出现过已知强标题时才补《》。“红楼梦又名石头城”→“《红楼梦》又名《石头城》”，“红楼梦又名石头记”→“《红楼梦》又名《石头记》”，“南京又名石头城”不误补。
- 主机测试：`tools/VoiceCommaCheck.java` 新增 7 条书名号断言；16 项主机测试全部通过。
- 文档与帮助：README、CHANGELOG、RELEASE_NOTES_4.8.2.md、设置页帮助同步。
- 版本 4.8.2 / 122；`dist/mohai-ime-4.8.2.apk`，77,482,579 字节（约 77.4MB），SHA-256 `edb403f61f3a20cf75005b78ff8c4a33778fcee88488ac2e3590c7f0141edc11`，签名沿用原密钥。未提交、未推送、未发布；尚未真机复测。

## 4.8.1 本次更新（智能括号支持中间隔文字）

- 智能标点：`ImeService.shouldReuseExistingCloser(ic, open, close)` 改为从 `getTextAfterCursor(200000)` 返回的光标后文字中按顺序扫描，先遇到 `close` 就返回 true（只插入 `open` 复用该右符号），先遇到 `open` 或扫完都没有 `close` 就返回 false（保持原有自动补全）。这样右括号与新输入左括号之间可以隔着普通文字或其他类型符号，只要中间没有同类型的左括号即可；不再要求右括号紧邻光标，也不再检查光标前的文字。直引号 `"` 左右同形跳过；有选区仍覆盖；`getTextAfterCursor` 返回 null 时回退。
- 文档与帮助：README、CHANGELOG、RELEASE_NOTES_4.8.1.md、设置页帮助同步。
- 版本 4.8.1 / 121；`dist/mohai-ime-4.8.1.apk`，77,482,579 字节（约 77.4MB），SHA-256 `f7c7f6e46b28db92c3beea39379f6c8bef4aec0e2bf75d19added28733376fd6`，签名沿用原密钥。未提交、未推送、未发布；尚未真机复测。
- README 主机测试 16 项通过；智能括号逻辑在 Android `ImeService` 中，主机测试不覆盖；全量编译通过。

## 4.8.0 本次更新（智能括号复用已有右括号）

- 智能标点：`ImeService.insertSmart` 在插入左括号/左引号前调用新增的 `shouldReuseExistingCloser(ic, open, close)`：先看 `getTextAfterCursor(1)` 是否就是对应右符号；再读取光标前后文字（各 200000 字符）的 `getTextBeforeCursor`/`getTextAfterCursor`，用 `containsChar` 检查是否没有同类型左符号。满足时只 `commitText` 左符号并返回，复用已有右符号；其他情况保持原有自动补全（插入成对符号并把光标放中间）或跳过右符号的行为。直引号 `"` 左右同形不适用；有选区、读取不到前后文字时回退原行为。
- 文档与帮助：README、CHANGELOG、RELEASE_NOTES_4.8.0.md、设置页帮助同步。
- 版本 4.8.0 / 120；`dist/mohai-ime-4.8.0.apk`，77,482,579 字节（约 77.4MB），SHA-256 `d5056f2e42c1555199e942d1d117bfe5b0de86a855531ce7ee7ba4fad67e120e`，签名沿用原密钥。未提交、未推送、未发布；尚未真机复测。
- README 主机测试 16 项通过；智能括号逻辑在 Android `ImeService` 中，主机测试不覆盖；全量编译通过。

## 4.7.0 本次更新（摩斯顶部切换、开发者手势开关）

- 摩斯顶部：`ImeView.updateCandidateBarVisibility()` 在 `Page.MORSE` 不再无条件显示 `MorsePanelView`；只有当 `lastComposing` 或 `lastCandidates` 非空时才显示预测面板，空闲时隐藏面板并在 `updateInputStrip()` 显示顶部功能键。剪贴板建议和语音面板原有优先级不变；面板与功能栏同为 36dp。`updateInputStrip()` 去掉了摩斯页单独隐藏功能栏的分支，改为和普通模式一样由组合/候选决定。
- 开发者模式手势设置：`Prefs` 新增 `swipe_down_hide`（默认 true）、`delete_swipe_up`（默认 true）、`delete_swipe_up_all`（默认 false，即只删光标前）。`DeveloperActivity` 新增「下滑收起键盘」「删除键上滑删除」「上滑删除范围」三行；删除上滑关闭时隐藏范围行。`KeyboardView` 下滑收起关闭时仍吞掉手势（不输入字符也不收起），删除键上滑关闭时不触发全删；`SymbolPanelView` 下滑收起也受开关控制；`HandwritingView` 删除键上滑受 `delete_swipe_up` 控制。`ImeService.onDeleteAllBeforeCursor()` 先检查开关；`delete_swipe_up_all` 为 true 时在分批删除光标前文字后再分批删除光标后文字，清空整个输入框，提示「已删除输入框全部内容」，仍记入撤回历史。
- 文档与帮助：README、CHANGELOG、RELEASE_NOTES_4.7.0.md、设置页帮助、开发者模式说明同步。
- 版本 4.7.0 / 119；`dist/mohai-ime-4.7.0.apk`，77,482,579 字节（约 77.4MB），SHA-256 `75e509511309a323e45481f6823179f4cdebf987382c08601c047a66ab278d21`，签名沿用原密钥。未提交、未推送、未发布；尚未真机复测。
- README 主机测试 16 项通过；全量编译通过。

## 4.6.0 本次更新（生词个性词库、扩词与长句）

- 生词自动入个性化词库：`ImeService` 新增 `qingyu_learned/pending_words` 待确认映射。26/9/14 键逐字或分音节组出的中文生词，若主词库没有、也没有手工加入自定义词汇，第一次输入只暂存 1 次；第二次输入同一模式+拼音串+词时转入 `learned`，计数记为 2（含第一次），之后继续累加；旧版已确认词条和手工自定义词保持原行为。待确认上限 4000，按插入顺序淘汰。`PinyinEngine.containsWord()` 用于判断主词库成员。
- 词库扩充：主词条 200,528 → 205,574（新增 5,046 条）。`tools/common-extra-words.txt` 追加 1,584 条现代常用词/日常短语（带 `p` 第三列标记的词条视为短语）；新增 `tools/gen_phrase_words.py` 与 `tools/phrase-extra-words.txt`（3,462 条短语）；`extra-words.tsv.gz` 扣除并入主词库的 517 条后为 966,115 条。`gen_dict.py` 在 `words.tsv.gz` 第四列后给 4,889 条短语写标记 `1`；`PinyinEngine` 用短语标记把它们排除出相邻字和简拼索引（整词候选、整句分词仍可用），保证 `NextCharCheck` 的「你→好」「电→视」不被大量短语挤掉。旧 200,528 条词条与词频已比对无改动。
- 长句/长短语：`PinyinEngine` 的 `CHAR_PENALTY` 8→10、`SENTENCE_BEAM` 8→16、`SENTENCE_WORD_TOP` 2→3、`SENTENCE_CHAR_TOP` 4→6；`ImeLmReranker.MAX_CANDIDATES` 8→16，并跳过纯拼音原文和非汉字候选。内部 100 句/88 句自测集（非真机）：4M 重排 top1 58/100、53/88 → 79/100、79/88；关闭 4M 时 32/100、36/88 → 53/100、62/88。
- 版本 4.6.0 / 117；`dist/mohai-ime-4.6.0.apk`，77,482,579 字节（约 77.5MB），SHA-256 `7bb4b0c598fc815448b7502b57ef8e5f723331c8ab14ac7a8b482c8ac6df6bc2`，签名沿用原密钥。未提交、未推送、未发布；尚未真机复测。
- README、CHANGELOG、RELEASE_NOTES_4.6.0.md、SettingsActivity 帮助文案同步更新；主机测试 16 项（PinyinCheck 增加新词/长句断言）与全量编译通过。

## 4.5.2 本次修正（表情面板越界）

- 问题：表情面板滚动时，表情行未裁剪到网格区域，半行表情会画到顶部 9 个分类标签上，也会出现在底部「返回/删除」按钮附近，看起来表情出现/消失的位置不对。
- 修复：`EmojiPanelView.onDraw` 绘制表情行和按压高亮前，用圆角网格路径裁剪（与 `SymbolPanelView` 的裁剪方式一致）；分类标签、滚动位置、表情插入逻辑不变。
- 版本 4.5.2 / 116；`dist/mohai-ime-4.5.2.apk`，77,421,139 字节（约 77.4MB），SHA-256 `65d044f307068e1f65b69f631ed98e64c199ad7b4a0fedcb6fb470d696b5a8f9`，签名沿用原密钥。未提交、未推送、未发布；尚未真机复测。
- README、CHANGELOG、RELEASE_NOTES_4.5.2.md 和本文件同步更新；主机测试 16 项和全量编译通过。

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
- 重新生成主词库：先准备 `tools/zh_cn_full.txt`（或跳过 `build_freq_words.py`，直接用已提交的 `tools/freq-extra-words.txt`），需要时先运行 `python3 tools/gen_phrase_words.py` 生成 `tools/phrase-extra-words.txt`，然后 `python3 tools/gen_dict.py`。`gen_dict.py` 不生成 `extra-words.tsv.gz`；扩展层用 `tools/build_extra_words.py --input wuhgit_dump.txt` 从 wuhgit 文本 dump 重新过滤生成（要求 3–8 字、简体、排除主词库已有词），主词库变化后要重跑以免重复；没有 dump 时至少从 `extra-words.tsv.gz` 中删除新并入主词库的词（4.6.0 删除了 517 条）。
- 视频里的“百万词库”原始 123 云盘链接已失效；本次实际使用的是 GitHub 上同类的 wuhgit/CustomPinyinDictionary，并做过同词频核对。若用户之后提供原包，可按同样方式只补缺失词并保留当前许可/排序策略。

## 七、下一个窗口的下一步

1. 先安装 `dist/mohai-ime-4.21.0.apk` 做真机复测：模型下载中/解压中/排队中分别点“取消”，确认连接中止、无 zip.part/临时目录残留、行恢复“下载”并出现“已取消下载…/重新下载”Snackbar，点重新下载可再次开始；设置页原顺序与干净现代视觉；使用说明/隐私/致谢/改名仅在入口后的单层对话框；正常态状态卡保留“选择输入法”主按钮/无绿标，异常态显示对应动作；开发者说明入口；模型管理/首次引导/键盘预览精简说明；验证 TinyASR 模型下载/解压/arm64 JNI 与中英文识别。当前没有真机验收结论。
2. 若用户提出修改：先判断是否需要新版本（4.5.1 已发布，4.6.0–4.21.0 是本地未发布版本；按语义化规则升 4.21.1/4.22.0 等），同步 `build.sh` 与 AndroidManifest 的版本字段，更新 README/CHANGELOG/HANDOVER/RELEASE_NOTES；跑 16 项主机测试和 `./build.sh`，核对 APK 版本、签名、附件哈希。
3. 只有用户明确授权后才 commit/push/tag/Release；只发布最新版本，不推送中间版本。新 Release 只上传 APK，模型包继续使用 v4.0.0 附件（除非模型本身变更）。
4. 发布说明先写与上一个公开 Release 的对比，重点说明「轻语 → 墨海」的脱胎换骨；不要夸大功能、不要隐瞒尚未真机复测，也不要让用户误以为需要重新安装或会丢设置。
5. 不要在发布后移动已发布的 tag；若发布后只补文档，在 main 记录提交，并注意 tag 源码快照与 GitHub Release 正文可能不同（本次 4.5.1 就是如此）。
