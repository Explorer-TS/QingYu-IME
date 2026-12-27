# 墨海输入法（Mohai IME，原轻语输入法 / QingYu IME）

> **官方更名说明**：本应用原名「轻语输入法」（QingYu IME），现已正式更名为「墨海输入法」。包名 `com.local.qingyuime`、签名和原有设置/词库/学习记录保持不变，旧版可直接升级；不是盗版、重打包或第三方改版。应用设置页最下方也有同样的说明。GitHub 仓库地址暂时沿用 `Explorer-TS/QingYu-IME`。

一个以离线输入为主的 Android 中文输入法。目标是把「能装上、能打字、能切换」的
基础体验先跑通，后续可以在这个工程上继续加云词库、皮肤、更多手写模型等。
语音默认使用 X-ASR 中英流式模型；X-ASR 与语音标点模型打包为首次按需下载的「语音基础包」，SenseVoice 多语言模型是可选包；俄/法/德/西中档使用按需下载的轻量 Vosk 模型，小/大语音模型和其余离线翻译模型也按需下载；简繁转换词典已内置；下载完成后识别/翻译都在本机完成（见隐私）。安装包保留键盘、词典、手写、4M 候选重排、ochwpro 和 fastText 语种识别等基础能力；4.3.0 新增仓颉、笔画、摩斯输入和首次安装新手指引，并采用用户提供的方形/圆形图标；4.4.0 按反馈继续打磨这些输入法，加入剪贴板提示开关，并把设置和输入法统一为水墨的墨海风格；4.4.1 取消摩斯中文输入行、加粗匹配拼音，补齐与英文同高和笔画四行高度，并把主题改为灰白山水墨配色；4.5.0 把摩斯面板与其他输入法统一到 36dp，合并逗号/句号并支持长按滑动选择标点，删除移到最右，并把主题调成不带绿色偏色的中性灰白山水墨；4.5.1 把独立语音键并回加宽的空格键（原句号位），空格继续空白与长按语音共用。约 77.4MB。

| 项目 | 值 |
| --- | --- |
| 包名 | `com.local.qingyuime`（保留原包名以支持从轻语输入法直接升级） |
| 版本 | 4.5.1（GitHub Release） |
| 最新 APK | [GitHub Releases](https://github.com/Explorer-TS/QingYu-IME/releases/latest) |
| 最新公开版本 | [4.5.1 Release](https://github.com/Explorer-TS/QingYu-IME/releases/tag/v4.5.1) |
| 发布说明 | [4.5.1 相对 4.0.0 的更新](RELEASE_NOTES_4.5.1.md)、[4.5.0 摩斯语音键与中性灰白](RELEASE_NOTES_4.5.0.md)、[4.4.1 灰白水墨、摩斯同高与笔画四行](RELEASE_NOTES_4.4.1.md)、[4.4.0 墨海风格与输入法细节](RELEASE_NOTES_4.4.0.md)、[4.3.0 仓颉、笔画、摩斯与新手引导](RELEASE_NOTES_4.3.0.md)、[4.2.0 图标、表情与标点](RELEASE_NOTES_4.2.0.md)、[4.1.1 更名与设置说明](RELEASE_NOTES_4.1.1.md)、[4.1.0 功能更新](RELEASE_NOTES_4.1.0.md) |
| 模型包 | 沿用 4.0.0 的 Release 附件 `qingyu-ime-4.0.0-voice-base.zip`、`qingyu-ime-4.0.0-sensevoice.zip` |
| ABI | `arm64-v8a`（手写 JNI 仅打包了 arm64） |

## 基础使用说明

安装 APK 后，在系统设置里启用并设为当前输入法，即可在任意输入框使用。下面按场景说明常用操作。

### 一、开始使用

- 启用并设为当前输入法后，点任意输入框即可输入。
- 首次安装打开设置页会先进入两步新手指引：第一步勾选要下载的语音/翻译模型（可跳过），第二步勾选要启用的输入法并用 ↑↓ 调整切换顺序；之后这些都能在设置里修改，旧版升级不会重复弹出。
- 中文拼音输入时，点候选上屏，空格输入首选词；没有拼音时，空格仍然是空格，长按空格开始语音。

### 二、中文输入

- 26 键：输入全拼，点候选上屏；整串拼音不是已知词时，会按词或音节分段给出候选，最多显示 100 个。
- 九键：按 2–9 输入拼音，支持词组和逐字选择；左侧标点、数字角标、重输/0 与底行功能键都可直接点按。
- 仓颉：26 键布局，键帽只显示仓颉字根（日、月、金、木、水、火、土、竹、戈、十、大、中、一、弓、人、心、手、口、尸、廿、山、女、田、難、卜），不再标注拉丁字母；字根字号缩小，键帽高度与其他布局一致；不用的 Z 位改为「重」清空当前编码。输入完整仓颉编码后从候选选字，候选条保留编码行。
- 笔画：四行布局——上排一/丨/丿，下排丶/乙居中，第三行单独放重输/删除，底层放符号、123、空格、中/英、换行；四行 46dp 与其他输入法一致，笔画键大小不变，字根与新按键字体适当放大。候选按频次显示所有匹配前缀的字，候选条保留笔画编码行。
- 摩斯：顶部三行换成左右两半的点、横大键（点=短，横=长）；底行从左到右为 符号、123、逗号、空格、中/英、换行、删除（最右）。逗号键长按默认选句号，长按后左右滑动可选逗号/句号/省略号/叹号/问号；原句号位并入空格键，空格轻点输入空格、长按语音。默认输出英文，点「中/英」切换到中文。英文按单词/单个字母的摩斯前缀预测，中文按拼音字母的摩斯前缀预测；顶部多行候选面板显示候选及摩斯，中文还显示当前拼音字母和对应摩斯；输入点横行已取消，匹配的候选拼音加粗。中文与英文候选面板同为 36dp（与普通候选条一致）。
- 手写：默认使用 Handwritten（3755 字，NCNN 图像），可在设置→开发者模式切回 ochwpro（7356 字，笔画轨迹 ONNX）；开发者模式还可切换语音（X-ASR/SenseVoice）和开关 4M 候选重排；手写最多给出 16 个候选；抬笔约 1 秒后墨迹自动淡出清空。手写内容区与 26/9 键同高（188dp）；右侧为 26 键式删除键（上滑清除前面内容，键体缩小后更多空间分给 ，。？！ 标点）和四枚标点键，底部为符号、123、空格（复用 26 键同款麦克风水印，浅色模式下为浅灰白，长按语音）、中/英、换行；候选条显示候选读音，首个及同音候选读音加粗，识别/联想出现时顶部功能键由候选条覆盖。
- 候选与联想：候选栏只在输入拼音/出现候选时出现，空闲时不显示；候选会结合光标前后的文字和本机使用习惯；提交汉字后候选栏直接显示下一个字，同一前字后接某字越频繁，它就越靠前。移动光标或退格会更新，空格、标点等会断开。
- 个性化学习：选中的完整词、逐字组出的词句会按原拼音记住；下次输入同样拼音时更容易排在前面。
- 纠错：中文支持前后鼻音互推以及漏打、错打、相邻字母打反；英文输入会给出拼写纠正与补全。
- 拼音修改：点按或拖动拼音行可放置光标，再输入或退格修改；九键同样支持。

### 三、英文、标点与编辑

- 英文 QWERTY：输入字母后，当前英文单词和补全预测合并显示在同一行：已匹配的字母加粗，预测后缀用灰蓝强调色显示；不显示单独的顶部输入行，候选条与其他输入法同为 36dp。完整单词会继续保留显示，按空格才结束当前单词并补一个词间空格；输入的词与预测不一致时按空格只输入用户输入的词。点选候选仍会替换当前单词，不会悄悄改字。
- 大写与删除：点一次 ⇧ 下一个字母大写，点两次大写锁定，再点一次取消；短按删除一字，长按连续删除；任意输入键（字母、九键、数字、符号、删除等）向下滑可收起键盘，按住删除键向上滑可删除光标前全部文字。
- 符号与数字：符号页按常用、中文、英文、网络分类，网格支持上下滚动；左侧有 **123**（进入数字输入）和返回，选一个符号后返回键盘；123 页提供数字、运算符和等号栏。
- 回车：当编辑器请求 `IME_ACTION_DONE` 时，输入法不再显示“完成”，统一显示“回车”并插入换行；搜索、发送、前往、下一项等动作键保持原动作。
- 剪贴板：支持复制、粘贴和本次会话历史；在输入法内复制后，或从外部复制后再打开输入法，会在上方文本框显示一次可点击的粘贴内容（剪贴板预览），最右侧有「返回」可关闭，只显示一次，密码框不显示；摩斯页、手写页同样显示。设置中的「复制后显示粘贴提示」可关闭自动提示，关闭后仍可用顶部粘贴键或剪贴板面板手动粘贴。
- 邮箱后缀：输入 `@` 后，邮箱后缀候选会覆盖顶部功能键（不再压在原功能键上方），列出 `qq.com`、`gmail.com`、`163.com`、`outlook.com`、`foxmail.com` 等常用后缀；点选直接补全，选得越多越靠前。
- 自定义输入：设置→「自定义输入」可填写自定义邮箱和自定义词汇；邮箱在 @ 后缀中优先显示，中文词在对应拼音/9键/14键候选中优先显示，首次使用后转入正常词频和联想。
- 智能标点：输入左括号会自动补全并停在中间；在空括号中间按删除会一次删掉一对；已有右括号时再次输入会跳过。

### 几个独特用法

- **任意输入键按住向下拉**：直接收起键盘；**按住删除键向上滑**：删除光标前的全部内容。
- **复制键没有选中文字时**：默认复制当前输入框的全部文本。
- **等号键**：先输出等号；再按一次等号，会对前面的算式进行计算并追加结果。
- **撤回键**：按动作顺序撤销最近输入——普通空格可先撤回，删除内容（普通退格、选区、长按连续删除和删除键上滑全删）随后恢复；粘贴内容作为一次动作，按一次撤回即可删掉整段粘贴内容；多次撤回可继续往前。

### 四、语音、翻译与模型

- 语音：长按空格开始，单击空格仍是空格；按住后可滑到「取消」「翻译」「换行」松手选择，其他位置松手直接输入识别结果。默认 X-ASR（480ms 流式，中英标点，首次语音前需下载约 259MB 语音基础包）；可在设置→开发者模式→语音模型测试切回 SenseVoice 多语言中模型（需单独下载约 160MB 包；中文/English/日本語/한국어）。X-ASR 边录边出字，松手后补一段静音收尾并提交最终结果。俄/法/德/西中档使用按需下载的轻量 Vosk 模型，小/大模型也可按需下载。
- 语音结果：说话时实时预览，松手后定稿；提前松手时即使引擎没有返回最终文本，也会保留并提交最后一段实时文字。开发者模式“语音自动标点”开关（默认关）：开启时由 FireRedPunc 对整段补标点（初始化/自检失败用 ct-punc 兜底）；中文整段会保留模型的逗号/句号/问号/感叹号，并结合模型问号置信度与保守规则识别问句、感叹句、省略号和常见书名/影视名/歌曲名的书名号；有实际文字、模型没有给句末标点时按句义补句号、问号、感叹号或省略号（不再一律补逗号）；关闭时不做整段和末尾额外补标点，保留 X-ASR/SenseVoice 识别器自己输出的标点。无论开关开/关，每次语音输入都会调用衔接处模型判断上一句与本句之间是否补标点（FireRedPunc 无判定时 ct-punc 兜底）；开启时，下一次语音输入还会重判上一句末尾的自动标点——模型认为不需要就删掉，认为需要就按模型判定换成标点并衔接。之后按任意标点键会替换末尾句末标点（。？！……或英文逗号）；按删除键则正常删除。提交前会去掉全角中文标点（，。？！、；：）前后多余空格，英文半角标点后的空格保留。MacBERT4CSC 语音上下文纠错当前暂时停用（实测会把正确文字误改，4.0.0 轻量包不内置该模型）。静音或只有标点时不插入内容。
- 翻译：把底部功能键设为「翻译」后可打开面板，选择识别语种和目标语种，在当前输入框或选中文字上本机翻译；源语言选「自动」时用内置 fastText lid.176 识别文字语言（拉丁文字不再一律当英语）；翻译页语言区与底部按钮之间有「语音输入（按住）」键，可把语音结果直接作为原文，已有目标语言时自动翻译；语言按钮放大到 12.5sp，原文/译文各排成两行、不再横向滚动，面板高度 296dp。支持简体中文、繁體中文、English、한국어、日本語、Русский、Français、Deutsch、Español；简繁互转直接使用内置词典，无需下载；其他翻译首次使用需下载所需模型。韩语目前仅支持作为原文。
- 模型管理：在「语音与翻译模型」里，语音基础包、大/中/小模型和翻译模型可点标题折叠；SenseVoice 改为按需下载，简繁转换已内置，无需下载；下载完成的模型集中显示在「已下载」，删除后回到原分类。
- 模型包下载源：默认 GitHub Release v4.0.0；可在设置→开发者模式→「模型包下载源」改成可用的镜像目录。

### 五、键盘与设置

- 底部功能栏：四个功能键可分别设置为切换输入模式、复制、粘贴、剪贴板、手写、26 键、九键、14 键、五笔、仓颉、笔画、摩斯、收起键盘、翻译或设置，也可以设为「无」；中间滑动区可移动拼音光标或输入框光标。
- 输入模式：把功能键设为「切换输入模式」后，默认按 中文拼音 → 9键 → 14键 → 五笔 → 仓颉 → 笔画 → 摩斯 → 手写 循环；可在设置→「输入模式切换顺序」中勾选启用并用 ↑↓ 调整顺序；普通中文输入时中/英键切换到英文，摩斯页的中/英键切换摩斯英文/中文输出；所有语言键都标为「中/英」，当前所在语言的一侧使用强调色+普通粗体（中文高亮加粗「中」，英文高亮加粗「英」），另一侧保持中等字重文本色；按键上的中文标签统一恢复为原来的 sans-serif-medium 字重。
- 上方功能键：6 个，默认从左到右为表情、复制、粘贴、悬浮键盘、撤回、收起键盘；可在设置里分别改成其他功能或「无」。输入拼音/9键/14键时，顶部功能栏隐藏，候选条不再单独显示输入拼音行，只显示候选读音和候选字；第一个候选的读音加粗；只要基础拼音相同，声调不同也一并加粗。输入五笔/仓颉/笔画时保留编码行；摩斯模式用多行预测面板替代候选条和顶部功能栏，中文与英文面板同为 36dp；语音面板打开时顶部功能栏始终保留；手写识别/联想时，候选条直接覆盖顶部功能键（只显示读音和候选字）。拼音/邮箱后缀/普通/英文候选条高 36dp，功能栏和粘贴建议栏同为 36dp；五笔/仓颉/笔画编码行候选条也为 36dp（只保留编码和候选字，36dp 内放不下读音）；候选读音 8sp（首个及同基础拼音候选加粗，加粗字重适中）、候选字 15sp；拼音组合仍显示在输入框内，底部光标移动区移动的是拼音光标，字母和退格都按该位置修改；组合内定位会按当前输入框里的组合范围修正，不再因多次滑动把光标推到最前面；输入时候选条底部留 2dp，普通候选条留 5dp；字符联想时最右侧有“返回”，可直接回到顶部功能键。粘贴建议出现时优先显示粘贴并隐藏顶部栏。
- 悬浮键盘、表情与分体键盘：悬浮键切换可移动的悬浮窗口（顶部把手可拖动，左右/下边框可直接拖动缩放，另有 −/+ 按钮按整体比例缩小/放大：范围 60%–100%，默认 96%；宽度和键盘高度同步缩放，避免变形）；表情面板有 832 个常用 emoji，分 9 类（笑脸/手势/爱心/动物/食物/运动/出行/物品/符号），顶部标签可跳转，6 列网格可上下滚动查看；底部左「返回」右「删除」；横屏下 26键/英文/九键/14键/五笔/仓颉的前三行左右分体，左右键组缩窄靠外，给拇指留出可达范围。
- 字母提示与长按：字母上方显示数字/符号提示；长按字母可选择大写、符号或小写。
- 外观与高度：自动跟随系统或手动选择浅色/深色；浅色为灰白水墨、墨色文字、灰蓝点缀与朱红印章，深色为中性墨灰、浅灰白文字与灰蓝，设置页、新手引导、键盘、候选条以及系统对话框与复选框统一使用墨海风格，设置页/新手引导有衬线标题、小印章和淡墨渐变，键盘背景也有轻微淡墨渐变；竖屏键盘高度可在 60%–150% 调整（100% 等于旧版 135% 的实际高度），横屏可在 80%–120% 调整（100% 等于旧版 95% 的高度），分别保存、互不影响；在设置页拖动当前方向的高度滑块时，会在当前设置页底部弹出内嵌键盘并实时变化，不再跳转页面；若调到另一方向的滑块，会提示先把手机旋转到对应方向。旧版高度会在升级时按物理高度一次性迁移。

## 功能与实现细节

- 英文 QWERTY 输入，并带离线拼写纠正：当前输入单词已提交在输入框里，候选条不再
  单独显示顶部单词行；每个候选单词直接显示为“已匹配前缀 + 预测后缀”，已匹配字母
  加粗、预测后缀灰蓝强调色，候选上方仍用更小字号显示中文意思；完整单词会继续留在候选条，
  按空格结束当前单词并补一个词间空格，空格不会用预测词覆盖用户输入的词。点按候选
  会替换当前单词，不会悄悄自动改字。
- 中文 26 键全拼：候选栏点选，空格选首选，拼音组合下删除优先删拼音。没有输入拼音或汉字、也没有候选时，候选栏的拼音行和汉字行整条隐藏。
  只输入一个字母或未完成的拼音时会给出前缀汉字候选（例如 `s`、`sh`），
  继续输入会逐步缩小范围；最多显示 100 个候选。
- 中文九键 T9：2–9 字母映射、词组与逐字候选。
- 离线手写中文：默认 Handwritten 旧 NCNN 模型（3755 字），ochwpro ONNX 模型（7356 个汉字）也保留，可在设置→开发者模式切换；
- 离线语音模型：默认 X-ASR（480ms 流式，中英标点，需下载语音基础包）；设置→开发者模式→语音模型测试可切回 SenseVoice（可选下载包）；
- 候选重排：默认开启 chinese-ime-lm 4M；设置→开发者模式→候选重排模型（4M，实验）可关闭；它按上文的整句模型对覆盖整个拼音的候选重新排序；
  支持退一画、空格选首选/长按语音、换行；右侧删除键上滑可清除前面内容。识别使用笔画轨迹序列（每笔最多 8 点、固定 200 步），再结合前后文词频重排，最多给出 16 个候选。左侧是书写区，右侧是 26 键式
  删除键和 ，。？！ 标点列，底部是符号、123、空格（长按语音）、中/英、换行。
  顶部不显示“手写”标签；抬笔后先短暂等待续笔，约 1 秒内墨迹由粗到细淡出清空；
  手写候选出现时候选条覆盖顶部功能键，候选条与顶部功能键同高，避免页面上下抖动。
- 大写状态机：
  - 点一次 ⇧：下一个字母大写（单次大写）；
  - 再点一次：大写锁定；
  - 再点一次：取消大写；
  - 单次大写输入一个字母后自动恢复小写，锁定状态一直保留；
  - 中文 26 键下点 ⇧ 会切到英文并进入单次大写。
- 删除：短按删一个字符（支持组合字符/emoji 边界），长按连续删除；长按删除键后
  向上滑，会删除光标前的全部文字；任意按键向下滑可直接收起键盘，不会输入或删除字符（符号面板同样适用）。
- 撤回：顶部默认第五个功能键是「撤回」。它记录普通空格、删除动作（普通退格、选区删除、空括号对、长按连续退格、删除键上滑全删）以及整段粘贴；点击后先移除最近空格，再按顺序恢复更早删除的文字。输入其他文字或切换输入框后清空历史。
- 符号面板：左侧是「常用 / 中文 / 英文 / 网络」分类栏，下面有 **123**（进入数字输入）和「返回」；
  右侧是 4×5 标点网格，每个分类有较多符号，支持上下滚动（顶部/底部会露出半行），
  左右滑动网格仍可切换分类。每个分类内的符号按本机使用频次从高到低排序，重复项合并；频次保存在本机。点一个符号后返回键盘。符号页会隐藏候选栏；分类数据在 `SymbolPanelView` 中。
- 数字与字符：123 数字页，含 `0-9 . 空格 返回 回车`，左侧为 `+ - × / =` 运算符列，等号下方是缩小的 `符号` 键；等号连点两下可完成计算；底行空格键支持长按语音输入。
- 剪贴板：复制选中文字；未选中时复制当前输入框全部文字，并提示「已复制全部内容」；复制选中文字后会自动收起选区，紧接着第一次点「粘贴」也会生效（不会再用同样的选区内容替换一次）；粘贴内容可用撤回键一次整段撤回；
  本次会话内的剪贴板历史面板（不落盘）。复制后会显示一条「剪贴板：…」建议：
  如果键盘已打开就立即显示，否则第一次打开键盘时显示；显示过一次后，再次点开输入框
  不会重复出现，只有再次复制才会重新出现。点一下即可粘贴（密码框不显示）；建议条
  与顶部功能栏同为 36dp，出现时优先显示粘贴并暂时隐藏顶部功能栏，避免挤压；
  建议条最右侧带有一个与联想候选“返回”同款的小返回按钮，点一下即可收起建议；
  为避免覆盖原文字，不会自动往输入框写入。摩斯页和手写页也会显示同样的粘贴建议；设置→上方功能键（6个）后面的「复制粘贴提示」可关闭自动提示，关闭后仍可用顶部粘贴键或剪贴板面板手动粘贴。
- 输入模式切换：把任意一个底部功能键设为「切换输入模式」（默认 1 号键）后，点击按设置中的顺序循环，默认 中文拼音 → 9键 → 14键 → 五笔 → 仓颉 → 笔画 → 摩斯 → 手写；设置→「输入模式切换顺序」可勾选启用并用 ↑↓ 调整顺序；系统输入法的启用和选择在设置页上方完成。
- 顶部功能栏：6 个可配置位置，默认 表情/复制/粘贴/悬浮键盘/撤回/收起键盘；撤回用曲线箭头图标。粘贴建议优先于该栏显示，出现时该栏隐藏；顶部功能栏、粘贴建议和候选条统一 36dp 高。
- 底部功能栏：4 个可配置位置，默认 切换输入模式 / 翻译 / 设置 / 剪贴板（最右，4.2.0 起；此前最右默认是复制）。已有用户明确保存过的功能键设置保持不变。
- 悬浮键盘：宽度和文字/按键高度同步缩放；顶部「≡ 悬浮键盘 · 拖动/边框缩放」把手可拖动窗口，左右和底部边框也可直接拖动缩放（保持整体比例，60%–100%，默认 96%，会记住设置）；旁边仍有 −/+ 按钮。默认位于右下角。
- 横屏分体：左右键组只占半宽 70% 并贴近两侧，中央空隙加大，单个按键更窄，方便拇指够到更多键。
- 长按字母：弹出三项「大写 / 符号 / 小写」，按住不放左右滑动选择后松手；
  不滑动直接松手等于中间的特殊符号。字母上方一直保留自己的数字/符号提示。
- 字母提示：1.6 起在字母上方居中显示数字/符号提示：
  Q–P 上方是 1–9、0；A~、S!、D@、F#、G%、H“、J”、K*、L?；
  Z(、X)、C-、V_、B:、N;、M/。长按弹窗中间的符号也使用这些值。
- 字库/词库：目前单字 11,580 个（jieba 词频词典中的全部 CJK 单字）、
  2–8 字主词条 200,528 条：保留历史词条，并补充现代常用词、口语短语、jieba 中频实词和高 DF 的地名/机构/名句；
  另有 `extra-words.tsv.gz` 约 96.7 万条 3–8 字扩展词库，只在 26 键全拼整串完全匹配时出现，
  用来补足专名、领域词和生僻词的覆盖，不参与简拼、模糊音、长句推测和主词库排序。
  整串是已知词时优先显示整词；整串能切成完整音节时会给出整句推测（如 `woxiangqubeijing→我想去北京`、
  `nihaoshijie→你好世界`）；只输入声母时按简拼给出整词（如 `zgr→中国人`、`nh→你好`）；
  输入末尾还是半截音节时仍只给已输入部分的候选，不猜整句。
- 个性化词频：完整候选词被用户点选（或用空格选首选）后，会按「输入方式 + 当前拼音/九键串 + 词」
  在本机记数；再次以同样输入时，词频高的候选会排在前面。英文纠错候选被点选后也按
  「拼错的词 + 建议词」记住。数据保存在 SharedPreferences，不联网；最多保留约 4000 条。
- 人工逐字组词也会学习：长拼音没有合适整词时，用户逐字/分音节选出整段词句后，完整词句
  会按原始拼音串记入个性化；下次同一串拼音会直接把它放进候选。改拼音、退格或切页会取消
  本次人工组词记录。改过拼音的中间状态不会误记。
- 上下文候选：输入候选会参考光标前/后已经提交的文字。例如前面刚输入「电」，再打 `shi`
  时，「视」会因为「电视」收词而排到前面；没有上下文时不改变原排序。上下文只是本地词表
  匹配，不是神经网络语言模型。
- 自动联想：用 26 键、九键、14 键、五笔、仓颉、笔画或手写提交一个汉字后，候选栏会直接显示可能的下一个字（不显示“联想”标签）；摩斯页使用自己的预测面板，不显示普通联想。
  候选由词典里以该字开头的词组的接续频率，与自己的「前字→后字」输入记录共同排序；越常接
  某个字，它越靠前。点联想候选会再提交一个字并继续联想。联想只在本次输入会话中提交汉字后
  触发；移动光标/退格会按新的前一个字刷新；标点、空格或其他非汉字会断开前字。
- 翻译：在可配置的功能键里放上「翻译」图标即可打开翻译面板，支持
  简体中文、繁體中文、English、한국어、日本語、Русский、Français、Deutsch、Español；
  原文语言默认自动识别，也可手动选择（한국어 目前仅支持作为原文；韩→英/中可用，英→韩暂缺可靠离线模型）；可翻译当前输入框全文或选中文字，预览结果、复制译文
  或替换原文。简繁互转使用内置 OpenCC 词典，不下载模型即可使用；其他语种在本机离线运行，
  在「语音与翻译模型」里下载「中英互译」及需要的语种插件，非 English 语种之间会自动经 English 中转（可能需要下载两个插件）。
  模型未下载时只提示并指导去设置下载，不上传文字。
- 模型管理：设置 →「语音与翻译模型」页把语音基础包、大模型、中模型、小模型、翻译模型分成可折叠的分组；语音基础包默认展开，其余分类默认折叠；下载完成的模型会自动出现在最上面的「已下载」，删除后回到原分类。
- 中文拼音纠错：输入拼音若出现漏打、错打或相邻字母打反，最多一次编辑的范围内会给出
  纠正候选；纠错候选读音前显示「⇄」（字母打反）或「→」（漏打/错打）。英文词典里
  已有的英文单词不会被中文纠错误抢。
- 语音输入：长按空格开始语音，单击空格仍然是空格（中文、英文模式相同）。默认使用 X-ASR 中英流式模型，SenseVoice 多语言中模型是可选下载包（sherpa-onnx 运行时，中文/English/日本語/한국어 共用一个 int8 模型），不调用
  Android 系统语音服务；中档的俄/法/德/西使用轻量 Vosk 模型，小/大 Vosk 模型及其他语种模型在「语音与翻译模型」里按需下载。录音会先在本机做自动音量增益与限幅，小声音会被放大后再交给模型；低于说话电平的静音录音不送识别，避免不说话时模型凭空输出 “yeah okay” 这类内容；
  识别语言可选跟随键盘、中文、English、自动（中/英）及韩/日/俄/法/德/西，模型档位可选小/中/大（中模型：中/英/日/韩用下载的 SenseVoice，俄/法/德/西用中档轻量 Vosk；韩语暂无大模型）。语音面板显示「松手结束」、
  取消/翻译/换行三个选项和波形；按住并滑到某个选项后松手执行对应动作，在其他位置松手则
  直接提交识别结果。语音翻译会把识别文字放进翻译面板，选目标语言后再翻译；语音「换行」
  会在识别文字后追加换行。语音面板高度现在只占键盘区域，不再撑满 IME 窗口把输入框顶掉；
  三个选择按钮的文字按实际 sp 字号绘制、按钮缩小，并上移到面板中部；顶部不显示候选条提示，
  “松手结束”在底部波点下方。说话过程中，当前识别结果会实时显示在输入框中（松手后再用最终结果定稿；
  滑动取消会撤回预览文本并恢复原选区）。语音结果末尾是句末标点（。？！……或英文逗号）时，紧接着从键盘或符号页
  选择任意标点会自动替换成该标点；输入其他内容、移动光标、复制粘贴或空格/回车后不再替换。
  开启语音自动标点时，正常松手提交如果识别到实际文字且末尾没有标点，中文会按句义补句号/问号/感叹号/省略号，英文仍保留逗号兜底；关闭自动标点时不额外追加。静音或只有标点的结果不插入任何字符。
  三个语音动作按钮继续上移；空格键的麦克风图标缩小并淡化。首次使用需允许麦克风权限。
- 底部功能栏：最底一行是 1、2 号功能键 + 光标滑动区 + 3、4 号功能键。四个功能键的位置
  都能在设置页分别选择，任意功能（切换输入模式、复制、粘贴、剪贴板、手写、26 键、九键、14 键、五笔、仓颉、笔画、摩斯、
  收起键盘、翻译、设置）都可以放到任意位置；空格键的麦克风图标位于“空格”文字下层；
  中间滑动区左右滑可移动拼音光标或输入框
  光标，滑到两端继续按住会自动连续移动。设置页还可调键盘高度（竖屏 60%–150%、横屏 80%–120%）、默认输入法、
  语音识别语言、语音模型档位、模型下载管理与麦克风权限。
- 智能标点：输入左括号（( [ { （ 【 《 「 等）会自动补全右括号并把光标放进中间；
  在已成对的括号中间按删除会一次删掉一对。右括号/右引号若紧邻已有配对字符，
  再输入一次会直接跳过而不是重复插入。
- 更宽、更容易点中的按键：减小了按键间距，触摸命中区包含按键之间的缝隙；
  松手时只要不漂移很远，仍会按最初按下的键触发，降低“按了没反应”的感觉。
- 标点键帽：中文模式下逗号/句号键帽显示为 `，` / `。`，英文模式下显示 `,` / `.`；14 键中逗号/句号长按会弹出 `，`/`！`、`。`/`？` 两个选择（默认长按选后者）；
  实际输入跟随当前语言。
- 候选条改为上下两行，并在 1.4 进一步收紧：输入拼音行改用更小字号（11.5sp 基础）、
  高度 16dp；候选之间水平内边距从 10dp 减到 4dp。每个候选上方用 9.5sp 小字显示
  带声调的详细读音（如 `shēng`、`nǐ hǎo`）；英文候选上方改为简单中文释义。
  因此不再用 `≈` 标记纠错候选，UI 中所有 `≈` 都已移除。
- 顶部模式栏（中/英、26、九、手写、剪贴板、粘贴那一排）已在 1.5 移除。
  语言仍用键盘底部的中/英键切换；九键、手写、剪贴板、粘贴可通过设置页的
  四个底部功能键分配进入。
- 拼音自由编辑：点击或拖动输入拼音行的任意位置会出现竖线光标（`|`），可以把光标
  放到两个字（字母/数字）之间，再直接输入或按退格修改；默认位于末尾。拼音行显示
  光标本身，但不写入宿主文字。
- 中文前后鼻音纠错：26 键与九键都会把 `an/ang`、`en/eng`、`in/ing` 归一化后互推，
  纠正候选靠其带声调读音与精确候选区分（例如输入 `shen` 能看到 `shēng` 的
  生/声，输入 `xian` 能看到 `xiàng` 的向/想）。`PinyinEngine` 内建模糊索引，完全离线。
- 九键界面（1.3 起）：左侧为 `，。？！` 标点列，中间是
  `ABC / DEF / GHI / JKL / MNO / PQRS / TUV / WXYZ` 九宫格（数字做小角标），
  右侧为删除 / 重输 / 0，底行为符号 / 123 / 空格 / 中英 / 回车。
  「重输」会清空当前九键拼音缓冲，不删已上屏文字。
- 浅色/深色外观：默认随系统自动切换；在设置页可固定为浅色或深色。
- 键盘高度：设置页有两个独立的 SeekBar，竖屏 60%–150%（100% 为旧版 135% 高度），横屏 80%–120%（100% 为旧版 95% 高度），缩放整个键盘（候选栏、按键和文字一起缩放），互不影响；升级时旧百分比按实际物理高度一次性迁移；拖动当前方向的高度滑块时，会在当前设置页底部弹出内嵌键盘，随滑块实时变化，不再跳转页面；调到另一方向时会提示先旋转手机。
- 底部功能键：键盘底部有四个功能槽位，滑动区夹在
  2、3 号键之间。默认 1「切换输入模式」、2「翻译」、3「设置」、4「复制」；四个槽位
  都可在设置里分别换成任意功能，也支持恢复默认。顶部模式栏移除后，九键/手写/剪贴板/
  粘贴等入口由这里分配。
- 设置/测试页：最上方有「开发者模式」，内含手写模型测试、语音模型测试、4M 候选重排、语音自动标点和语音诊断（最近记录，可查看/复制/清空）；语音边界补标点已内置，MacBERT 语音上下文纠错暂时停用（会误改正确文字），不再放在开发者模式；默认是 Handwritten + X-ASR + 4M 开、自动标点关（3.36.18 起，升级后首次读取会把旧值重置为关一次）；状态卡和启用/选择输入法按钮之后紧接着文字测试框，自定义输入之后、基础说明之前是外观与键盘，再下面是隐私说明与致谢；
  「打字测试」只有一个通用输入框，竖屏和横屏共用，旋转后会保留已输入文本；
  「外观与键盘」卡片集中放置上述外观/高度/按键设置。

## 设计说明

### 拼音与九键

`tools/gen_dict.py` 从 jieba 词频词典取全部 11,580 个 CJK 单字和 2–8 字词：保留历史词表频率不变
（jieba 词频 ≥ 15 的前 80,000 条、口语短语、THUOCL 9 个领域词表中频率 ≥ 20 的词条、新华字典 3 万余条成语和 5 万余条 3–8 字词语；3.38.0 再补入 THUOCL 地名/诗词表中 DF ≥ 500/200 的高 DF 词条），再补入 jieba 其余频率 ≥ 15 的词、频率 5–14 的 2–4 字常见实词（过滤人名/地名/机构/数字等），以及 `tools/common-extra-words.txt` 中 1,190 个现代常用词。4.1.0 再补入 `tools/freq-extra-words.txt` 中 6,246 条由 OpenSubtitles 中文词频表筛出的常用新词（出现次数 / 8 折算为词频）、`tools/wuhgit-extra-words.txt` 中 64 条从百万词库人工挑选的常用短语和 `common-extra-words.txt` 新增的 15 条现代词，共 200,528 条。另生成 `extra-words.tsv.gz`（966,632 条 3–8 字扩展词，由 `tools/build_extra_words.py` 从 wuhgit 百万词库的文本 dump 过滤生成，来源见许可证说明），它只做 26 键整串全拼精确匹配，不进入主词库索引和排序。用 pypinyin 生成（`TONE_OVERRIDES` 修正常见多音字/轻声词）
不带声调的拼音，输出两个 gzip TSV：

- `chars.tsv.gz`：每个音节的候选字（主读音优先、按字频排序），
  同时记录每个字的频率用于候选排序。
- `words.tsv.gz`：词条、拼音、词频。

`PinyinEngine` 负责：

- 26 键：完整拼音词优先；单音节输入时单字优先；非单音节输入如果整串没有已知词，
  不再做整句拼字猜测，而是只显示最长的第一个词候选和首音节候选，让用户逐段选择。
  如果完全不是合法拼音（例如 `hello`），英文原串会优先保留（英文词典里的单词
  还会过滤掉中文纠错候选），方便在中文模式里顺手输入英文。
- 候选上限 100，单音候选字上限提高到 80（“键”等常用字不再被截掉）；新增 `prefixCharsByPinyin` 前缀索引，输入 `s`、`sh` 等
  尚未构成完整音节的拼音时，把可能的前缀汉字放到原文候选之前。
- 九键：把词和字的拼音映射到 2–9 数字串，支持词组和逐段前缀候选，同样不猜整句。
- 两种输入方式都会在候选末尾保留原文，作为空格无候选时的回退。

### 手写

`OchwproRecognizer` 使用 ONNX Runtime 加载 `assets/ochwpro.onnx` 和
`assets/char_index.json`；模型来自 MIT 许可的 ochwpro 项目。它把每笔的原始坐标序列交给模型：
每笔最多抽 8 个点，拼成固定 200 步的 5 维输入（归一化坐标、增量、落笔标志），训练数据为 CASIA-OLHWDB。
旧 Handwritten 路径仍保留：`HCCRRecognizer` 读取 `mbv2_aug.int8.ncnn.*` 和 `charset.json`，
使用 `libhccr_jni.so` 的 NCNN 推理；两条路径都打包，默认走 ochwpro。

### 模糊音与英文纠错

- 中文前后鼻音：`PinyinEngine.nasalNormalize()` 把 `ang/eng/ing` 归一化为
  `an/en/in`，加载时分别建立 26 键和九键的归一化索引；查询时过滤掉与输入
  原拼音相同的条目，只把不同的鼻音写法作为纠正候选，插在精确候选前几项之后。
  九键还通过「删去 n（6）后面的 g（4）」生成归一化数字串来查纠错。
- 英文：`assets/dict/english.tsv.gz` 是 pyspellchecker MIT 词频词表（按频率排序），
  第三列是从 ECDICT 与 high-frequency-vocabulary（均 MIT）裁剪出的简短中文释义。
  `EnglishDictionary.suggest()` 做一次编辑（含相邻换位）、对前 3000 高频词做
  Damerau/OSA 距离 ≤2 的补充，并按编辑距离、前缀、同首字母和词频排序；
  结果在网络之外完成，不需要联网。
- 英文输入不建立 composing 区域，直接提交字母；服务从光标前取当前 ASCII 单词，
  展示纠正候选。用户点候选时只删除并替换这个单词，因此不会悄悄改动未点选的输入。
- 候选读音：`tools/gen_dict.py` 在 `chars.tsv.gz` 和 `words.tsv.gz` 中分别写入
  每个音节的带声调拼音（例如 `生:22579:1:shēng`）和每个词的逐音节声调串
  （例如 `生日` 的 `shēng rì`）。`PinyinEngine` 把这些读音挂到每个
  `Candidate.reading` 上；无法给出读音的原始拉丁串则留空。
- 拼音编辑：`ImeService` 维护 `pinyinCaret`（0..composition.length()）。
  `ImeView` 在输入拼音行插入一个可见的竖线光标（`|`）并处理点击坐标换算；
  `ImeService.onPinyinTap()` 设置光标，输入字符时在光标处插入，退格删除光标前的字符。
  九键的数字串也使用同一套光标。原先的音节选区实现已移除。

### 个性化词频与删除手势

- 词频学习：`ImeService` 使用 `learned` 映射，键为
  「26/9/en + 输入串 + 词」。只有候选完整覆盖当前输入时才记录，避免把前缀字误当成
  整词学习。候选生成后按学习次数从高到低稳定排序，相同次数保留引擎原本顺序；
  再次输入同一拼音/九键串时，用过的词自然更靠前。计数会去抖写回
  `SharedPreferences`，最多保存约 4000 条，超出时先淘汰用得少的条目。
- 邮箱后缀：在 26 键、九键、英文、数字或符号页，光标前最后一个字符是 `@` 时，
  `ImeService.buildEmailCandidates()` 在候选栏展示常用邮箱后缀；`onCandidate()` 先处理
  邮箱候选，点击后把后缀直接接在 `@` 后面。默认顺序为
  `qq.com`、`gmail.com`、`163.com`、`outlook.com`、`foxmail.com`、`126.com`、`icloud.com`、`sina.com`；
  每次点选在 `qingyu_learned / email_suffixes` 中累计次数，次数多的靠前，次数相同保持默认顺序。
  密码/验证码输入框不展示邮箱联想。
- 自定义输入：设置页的「自定义输入」卡片把邮箱列表保存在 `qingyu_prefs/custom_emails`，
  把中文词/短语列表保存在 `qingyu_prefs/custom_words`。自定义邮箱会从完整地址中取 `@`
  后面的域名；未使用过的自定义邮箱后缀在 `@` 候选里排最前，选中后计入
  `email_suffixes` 的普通使用次数。自定义中文词用 `PinyinEngine.pinyinForText()`/
  `t9ForText()`/`fourteenForText()` 得到拼音、九键和 14 键串；未使用过的词在对应候选里优先置顶，在下一个字联想中
  优先给出词内相邻字。选中后由 `recordLearned()`/`learnNextChars()` 转入普通词频和
  相邻字联想，不再特殊优先。密码/验证码框不展示邮箱和自定义词建议。
- 删除手势：`KeyboardView` 在删除键长按（420ms）并继续向上滑过阈值时触发
  `onDeleteAllBeforeCursor`；任意按键向下滑过阈值时触发 `onHideKeyboard()` 收起键盘，
  并跳过松手时的字符输入/删除；长按本身的连续删除仍保留。符号面板的符号键同样支持向下滑收起。
  服务先清掉自己的拼音组合，
  再用 `InputConnection` 分批删除光标前的文字，支持很长输入，且避免在分块边界拆开
  emoji 代理对。

### 人工组词与上下文排序

- `manualInput/manualText`：第一次选中只消耗部分拼音的候选时，记住原始完整拼音；后续
  每次选字继续拼接，拼音全部消耗时把最终词句写入 `learned`，键仍是
  「26/9 + 原始输入串 + 词」。这使 `shenduqiusuo` 这类词典里没有的整段文本，在用户
  人工选成「深度求索」后，下次也能由 `injectLearnedCandidates()` 直接放进候选。
  改拼音、按退格、切页、回车、删除等都会取消这个追踪，避免把不完整或错位的结果记错。
- 上下文：`PinyinEngine.contextScore(before, candidate, after)` 检查候选与光标前后
  若干个已提交汉字拼接后是否形成词典词条，按词频给对数分。服务在排序时先查前文
  和后文（当前拼音串会剥掉），按上下文分做稳定排序，再用个性化词频排序；因此词频
  高的用户词仍然优先，同词频时上下文可以改变顺序。上下文只使用当前输入框里的内容。
- 翻译：3.8.0 改为本机离线 `OpusMtEngine`（`app/src/main/java/com/local/qingyuime/offline/translation`），
  使用 Xenova 导出的 Opus-MT ONNX int8 模型和 ONNX Runtime Java API；模型由 `ModelStore`
  从 hf-mirror/官方源按需下载到 `filesDir/model_store/translation/...`。`ImeService.onTranslateTarget()`
  在后台线程加载并缓存一个方向的模型；输入先做 NFKC 规范化（全角逗号/问号等转成词表里的半角形式，
  否则全角逗号会截断翻译）；短文本也会先按句切分再逐句翻译，避免部分 Opus-MT 模型只翻第一句；
  非 English 语种之间会串联「源语种→English」和「English→目标语种」两个插件。打开翻译页前会先收掉当前拼音组合；原文语言可自动识别或手动选择；
  有选区时翻译选区，否则翻译整个输入框。「替换」前会核对原文字是否仍是翻译时的快照；原文改变/
  选区变化就要求重新打开，避免覆盖别的内容。替换整框时用 InputConnection 分批删前后文字，再写入译文。
  模型不随 APK 内置；缺少模型/中转插件时会提示下载。
- 拼音纠错：`PinyinEngine.typoFixesIfAllowed()` 在输入不是合法音节/整词、且没有
  安全的前缀词时生成一次编辑以内的候选（相邻交换、缺字母、错字母、多字母）；
  `correctionForPinyin()` 把错误位置交给 `ImeView` 在顶部拼音行加红色下划线，
  纠错候选读音前加「⇄」或「→」。`EnglishDictionary.containsWord()` 用于避免把
  英文单词误判成中文拼音错误。当前纠错只覆盖整串单音节/整词的一次编辑，不覆盖长句
  中间任意位置的拼写纠错。
- 语音：长按空格触发 `KeyboardView` 的长按 → `ImeService.onVoiceStart()`；默认引擎
  `XAsrSpeech` 使用下载的 X-ASR 文件；可选的 `OfflineSpeech` 用 `sherpa-onnx` 的
  `OfflineRecognizer` 和下载的 SenseVoice int8 模型。模型包安装到
  `filesDir/model_store/voice/sensevoice-medium`（X-ASR 及标点在 `filesDir/model_store/packs/voice-base`），
  用私有 `AudioRecord` 以 16kHz 单声道录音，
  先过 `VoiceAudio.normalize()` 自动增益，再创建 `OfflineStream` 交给模型识别。
  没有系统 `SpeechRecognizer` 或系统语音服务调用。按住时滑到「取消/翻译/换行」松手选择，
  其他位置松手直接上屏；翻译动作会选中识别文字并打开本机翻译页，换行动作在识别文字后插入
  换行。录音线程约每 600ms 对累计音频做一次局部解码，通过 `setComposingText` 把阶段性结果
  实时写入宿主输入框，松手后再以最终解码结果定稿；取消或失败时会清掉 composing 文本并恢复
  原选区。模型选择由 `VoiceSelection` 解析：中档的中/英/日/韩使用下载的 SenseVoice，语言提示由
  `Prefs.voiceRecognitionHint()` 决定（跟随键盘时用当前中/英键盘语言，也可手动中/英/日/韩或自动）；
  中档的俄/法/德/西以及小/大档使用 `VoskSpeech` 和按 `Prefs.voiceLanguageTag()` 选择的已下载 Vosk 模型。
  首次使用时通过 `VoicePermissionActivity` 申请麦克风权限。
- 离线语音资源：SenseVoice 模型来自 `sherpa-onnx-sense-voice-zh-en-ja-ko-yue-int8-2024-07-17`，
  运行时为 sherpa-onnx 2.0.4（Android AAR）。X-ASR、SenseVoice 权重不随 4.0.0 APK 打包，
  而是在模型管理页按需下载；SenseVoice 覆盖中/英/日/韩；
  中档的俄/法/德/西以及小/大 Vosk 模型由设置页按需下载（`VoskSpeech`，Vosk 0.3.75 + JNA 5.13.0），下载后解压到
  `filesDir/model_store/voice/...`。录音不会上传；语音模型、Java/Kotlin 运行时、
  `libonnxruntime.so`、sherpa JNI、Vosk/JNA 及许可文本随工程打包。
- 底栏：`utilityBar` 的四个槽位都是可配置的 `UtilityKeyView`，槽位 1、2 和 3、4 之间
  放光标滑动区 `CursorPadView`；滑动区按每次 8dp 位移移动一格，在左右边缘按住会以
  46ms 间隔自动重复直到松手。输入拼音时移动 `pinyinCaret`，否则用方向键移动输入框光标。
- 本版本只有主动下载语音/翻译模型时才联网（hf-mirror / alphacephei / Hugging Face）；
  拼音、手写、语音识别和翻译都在本机完成，录音和输入文字不上传。

### 状态

输入法状态集中在 `ImeService`：

- 当前语言（中/英）、中文布局（26/九/14/五笔/仓颉/笔画/摩斯/手写）、临时页面（符号/数字/剪贴板）；
- 拼音组合串、候选列表、宿主 composing text；
- 剪贴板会话历史；
- 手写模型的后台初始化与识别回调。

`KeyboardView` 是自绘键盘，不依赖 AndroidX；`ImeView` 负责候选栏、页面切换和
底部功能键；`ShiftStateMachine` 是纯 Java 的大写状态机，可在主机上测试。
`SymbolPanelView` 是 1.3 新增的符号面板；`EnglishDictionary` 负责英文拼写纠正及释义；
`ImeView` 的拼音行点击回调用于分段修改拼音。

### 长按三选一与数字布局

- 长按弹窗由 `KeyboardView` 自己绘制并处理：按住字母键超过约 0.42 秒后出现，
  左/中/右依次是「大写、该键的 hint 符号、小写」。手指不离开屏幕，左右滑动
  切换高亮项，松手提交；手指不动直接松手得到中间符号。
- 数字页在 `buildNumbers()` 中用 5 列布局，前三行的第 1 列是填充占位；
  `extraKeys` 在第 1 列叠放 `+ - × / = 符号` 六个较小的键，其中 `符号` 最下方；底行是空格/语音键、返回和回车。
- 14 键：`buildFourteen()` 按参考布局：第一行 QW/ER/TY/UI/OP（小字 1–5），第二行 AS/DF/GH/JK/L（小字 6–0），第三行 ⇧/ZX/CV/BN/M/⌫，底行 符号/123/，/空格/。/中英/回车；`PinyinEngine` 用 `to14()` 把拼音字母映射到 14 个键组，`candidatesFor14()` 给出歧义拼音候选。
- 五笔：五笔 86 码表来自 MIT 许可的 `rime-wubi86-jidian`，生成
  `assets/dict/wubi.tsv.gz`。`WubiEngine` 按编码查询单字/词语候选；`onOpenCnWubi()` 打开五笔页。
- 仓颉：码表来自 MIT 许可的 [Jackchows/Cangjie5](https://github.com/Jackchows/Cangjie5)（Cangjie5_SC.txt），
  生成 `assets/dict/cangjie.tsv.gz`。`CangjieEngine` 按完整编码查询候选；`onOpenCnCangjie()` 打开仓颉页。
- 笔画：笔顺数据来自 CC0 的 [takushun-wu/han-ideographs-stroke-order](https://github.com/takushun-wu/han-ideographs-stroke-order)，
  生成 `assets/dict/stroke.tsv.gz`。`StrokeEngine` 用 1横 2竖 3撇 4点 5折 的前缀索引按字频排序查询候选；`onOpenCnStroke()` 打开笔画页。
- 摩斯：`MorseEngine` 复用内置英语、中文词库和单字表，整串点/横按前缀匹配（英文单词和单字母、中文词/字按拼音字母）；`onOpenCnMorse()` 打开摩斯页，摩斯的英文/中文输出由 `morseChinese` 控制。
- 模式顺序：`Prefs.getInputModeOrder()/setInputModeOrder()` 保存启用模式及顺序
  （默认 `QWERTY,T9,FOURTEEN,WUBI,CANGJIE,STROKE,MORSE,HANDWRITING`）；模式切换键按此顺序循环。
- 自动括号规则在 `ImeService.insertSmart()` 与 `deleteEmptyPair()` 中；使用
  `InputConnection` 的左右方向键把光标移入新括号对（兼容大多数 EditText）。

### 主题与高度

- `UiPalette` 提供完整的浅色/深色调色板，键盘、候选栏、手写板、剪贴板、
  底部工具键和设置页都从同一调色板取色。
- 设置写入 `SharedPreferences`；输入法服务监听变更后即时刷新外观、高度和
  底部按键功能，不需要重启输入法。
- 系统深浅色切换时，输入法服务在 `onConfigurationChanged` 中重新取色；
  设置页使用 `values-night` 主题并按系统配置重建。
- 高度百分比按竖屏/横屏分别保存在 `Prefs`（`height_percent` / `landscape_height_percent`）中，`ImeView` 和自绘键盘/手写板按比例调整
  LayoutParams、行高、图标和字号；横屏不再自动压缩，完全使用横屏高度设置。
- 候选栏显隐不再做高度动画；候选栏出现时系统按其高度调整宿主内容区，避免覆盖应用内输入框。手写页仍保持候选栏固定占位。

## 公开仓库 / GitHub

公开仓库只包含源码、资源、脚本和许可文本。`.gitignore` 已排除 `build/`、`dist/`、
`tmp/`、`ref/`、签名密钥、`.env` 文件和模型权重；4.0.0 起大模型权重不再打进 APK，
而是作为 Release 页的独立模型包发布。发布到 GitHub 前的完整风险清单、签名配置和
推送步骤见 [PUBLISHING.md](PUBLISHING.md)。

## 构建

本工程不依赖 Gradle。`build.sh` 用 Android SDK 的 build-tools 完成：

1. `aapt2 compile/link` 资源和清单（link 时生成 R.java；只包含底座 assets，大模型权重不打包）；
2. `javac` 编译 Java 8 兼容源码；
3. `d8` 生成 dex（包含 sherpa-onnx 和 Kotlin stdlib 的 class）；
4. 把 arm64 手写 `.so`、`libonnxruntime.so`、`libsherpa-onnx-{c-api,cxx-api,jni}.so`、
   `libvosk.so`、`libjnidispatch.so`、`libonnxruntime4j_jni.so` 打进 APK；
   classpath/d8 还包含 Vosk 0.3.75、JNA 5.13.0 和 ONNX Runtime Android 1.28.0 Java API；
5. `zipalign` + `apksigner` 签名。

4.5.1 的底座 APK 约 77.4MB（4.0.0 为 67MB），保留全部 native 运行时、词典、Handwritten、4M、ochwpro 和
fastText lid；可以直接离线打字。大模型改为独立下载包：语音基础包（X-ASR + FireRedPunc +
ct-punc）258,714,902 字节（约 259MB），SenseVoice 包 160,308,527 字节（约 160MB）。
首次打开应用会进入两步新手指引，可多选语音/翻译模型并配置要启用的输入法；不下载也能用键盘，语音键在包未下载时会打开模型管理页。
小/大 Vosk 模型和离线翻译模型一直按需下载。语音模型只在内存中保留一份，切换语言/档位会重建识别器。

公开仓库不包含大模型权重（SenseVoice、X-ASR、FireRedPunc、ct-punc、MacBERT），也不包含签名密钥。4.0.0 起大模型不再打进 APK，而是作为 Release 独立模型包提供；源码构建和生成模型包前，可以先从 `qingyu-ime-3.36.18.apk`（最后一个包含全部模型权重的公开完整 APK）提取权重，或把 4.0.0 模型包解压到对应 `assets/` 目录。下面先以 3.36.18 完整 APK 为例提取权重，避免覆盖源码里已更新的词库（SenseVoice 也可以单独运行 `python3 tools/fetch_sensevoice.py` 下载，约 163MB 归档/239MB 模型）：

```bash
APK=qingyu-ime-3.36.18.apk
unzip -o "$APK" \
  'assets/xasr/*.onnx' 'assets/firered/*.onnx' \
  'assets/punc/*.onnx' 'assets/lid/*.onnx' 'assets/sensevoice/*.onnx' \
  'assets/ime-lm-4m.onnx' 'assets/ochwpro.onnx' \
  -d app/src/main/
mkdir -p ~/.config/qingyu
cp signing.env.example ~/.config/qingyu/signing.env
chmod 600 ~/.config/qingyu/signing.env  # 编辑该文件，填真实 keystore 路径和口令
python3 tools/build_model_packs.py      # 产物仍是 4.0.0 的两个语音模型包
./build.sh                              # 产物：dist/mohai-ime-4.5.1.apk
```

发布 4.0.0 时 APK 和两个模型包需要一起上传；4.1.0–4.5.1 只更新 APK，模型包继续使用 4.0.0 Release 附件，发布说明里给出 4.0.0 模型包链接即可。

没有发布密钥时，可以先生成一个放在仓库外的 keystore（`keytool` 会交互式询问口令）：

```bash
keytool -genkeypair -keystore ~/.config/qingyu/qingyu-release.keystore \
  -alias qingyu -keyalg RSA -keysize 2048 -validity 10000
```

新密钥的证书与旧版本不同，不能覆盖旧 APK；需要全新安装或另起应用包名。

`build.sh` 从环境变量读取签名：`QINGYU_KEYSTORE`、`QINGYU_KEYSTORE_PASS`、
`QINGYU_KEY_ALIAS`（默认 `qingyu`）、`QINGYU_KEY_PASS`（默认同 keystore 口令）。
也可以把变量写进仓库外的 `~/.config/qingyu/signing.env`。不要提交 keystore 或口令到 Git。
只做功能测试可以执行 `QINGYU_UNSIGNED=1 ./build.sh` 生成未签名 APK。

SDK/tool 路径默认取 `ANDROID_SDK_ROOT`；当前这个 arm64 环境使用 qemu-x86_64，
可通过 `QINGYU_BUILD_TOOLS`、`QINGYU_ANDROID_JAR`、`QINGYU_QEMU`、`QINGYU_XROOT`
覆盖。见 `build.sh` 顶部注释。首次安装/更换密钥会改变签名证书，可能导致无法覆盖旧 APK；
如果只是继续发布原版本，请保留原来的 keystore，不要公开它。

## 主机测试

```bash
mkdir -p build/host
javac -encoding UTF-8 -d build/host \
  app/src/main/java/com/local/qingyuime/ime/Candidate.java \
  app/src/main/java/com/local/qingyuime/ime/PinyinEngine.java \
  app/src/main/java/com/local/qingyuime/ime/PinyinCorrection.java \
  app/src/main/java/com/local/qingyuime/ime/NextCharRanker.java \
  app/src/main/java/com/local/qingyuime/ime/ZhVariantConverter.java \
  app/src/main/java/com/local/qingyuime/ime/ShiftStateMachine.java \
  app/src/main/java/com/local/qingyuime/ime/EnglishDictionary.java \
  tools/PinyinCheck.java tools/ShiftStateCheck.java tools/CorrectionCheck.java \
  tools/ContextCheck.java tools/TypoCheck.java \
  app/src/main/java/com/local/qingyuime/ime/VoiceAudio.java \
  app/src/main/java/com/local/qingyuime/ime/PunctuationRefiner.java \
  app/src/main/java/com/local/qingyuime/ime/TitleLexicon.java \
  app/src/main/java/com/local/qingyuime/ime/VoiceText.java \
  tools/VoiceAudioCheck.java tools/VoiceCommaCheck.java \
  tools/NextCharCheck.java tools/ZhConvertCheck.java \
  app/src/main/java/com/local/qingyuime/model/OfflineModel.java \
  app/src/main/java/com/local/qingyuime/model/ModelCatalog.java \
  tools/VoiceMediumCheck.java tools/ModelPackCheck.java \
  app/src/main/java/com/local/qingyuime/ime/EmailSuffixes.java \
  app/src/main/java/com/local/qingyuime/ime/WubiEngine.java \
  app/src/main/java/com/local/qingyuime/ime/CangjieEngine.java \
  app/src/main/java/com/local/qingyuime/ime/StrokeEngine.java \
  app/src/main/java/com/local/qingyuime/ime/MorseEngine.java \
  app/src/main/java/com/local/qingyuime/ime/ArithmeticEvaluator.java \
  tools/EmailSuffixCheck.java tools/WubiCheck.java tools/CalculatorCheck.java \
  tools/ShapeInputCheck.java tools/MorseCheck.java
java -cp build/host PinyinCheck
java -cp build/host ShiftStateCheck
java -cp build/host CorrectionCheck
java -cp build/host ContextCheck
java -cp build/host TypoCheck
java -cp build/host VoiceAudioCheck
java -cp build/host VoiceCommaCheck
java -cp build/host NextCharCheck
java -cp build/host ZhConvertCheck
java -cp build/host VoiceMediumCheck
java -cp build/host ModelPackCheck
java -cp build/host EmailSuffixCheck
java -cp build/host WubiCheck
java -cp build/host CalculatorCheck
java -cp build/host ShapeInputCheck
java -cp build/host MorseCheck
```

`PinyinCheck` 当前覆盖：
`ni→你`、`nihao→你好`、`nihaoma→你好吗`、`shenduqiusuo→深度求索`、
`qiusuo→求索`、`zhongguo→中国`、`xianzai→现在`、`hello→hello`、
单字母 `s→是` / `sh→是` / `w→我`（同时保留原文候选），以及九键
`96→我`、`64426→你好` 等。4.1.0 起断言简拼 `nh→你好`、`wm→我们`、
`wsm→为什么`、`zgr→中国人`；长串整句 `nihaoshijie→你好世界`、
`wobuzhidao→我不知道`、`jinwantianqi→今晚天气`、`woxiangqubeijing→我想去北京`、
`zheshishenme→这是什么`；扩展词库精确匹配 `aaitaren→阿埃塔人`，且部分串
`aaitare` 不会出现该扩展词。

`tools/ContextCheck.java` 会断言上下文加分：前面是「电」时「视」有分、「是」无分；
「深度」+「求索」有分，「求所」无分；没有上下文返回 0。

`tools/TypoCheck.java` 断言中文拼写纠错：`shne→shen`（打反，标出 2..4 并带「⇄」），
`shn` 候选含 `shen` 类缺字纠正，`shendo` 候选含 `深度`，合法音节 `shen` 不误标。
4.1.0 起还覆盖邻键误触 `nijao→nihao`、`nihap→nihao`，长串中的一处误触
`nihaoshijje→nihaoshijie` 并给出纠正后的整句，半截音节 `woxiangq` 不当作误触，
`woxiangqv` 会给出纠正后的整句候选。

`tools/VoiceAudioCheck.java` 断言自动音量增益：很轻的声音会被放大且峰值受控，正常
音量不会被过度放大，静音保持静音，短语音片段也会被提升。

`tools/VoiceCommaCheck.java` 断言语音结果规则：纯标点/空结果不提交；中文在模型没有给出
句末标点时按句义补句号/问号/感叹号/省略号，并识别「吗」问句、疑问词（含「我知道你去哪里」
这类嵌入陈述的保护）和常见感叹句；问/叹独立分句会把逗号升级为问号/感叹号；常见书名、
影视名和歌曲名补《》，模糊标题需要「书/电影/看过/听过」等提示；英文仍保留逗号兜底。

`tools/NextCharCheck.java` 断言词典接续候选（「你」后能接「好」、「电」后能接「视」）以及
个性化排序随使用次数提高；同时验证相邻汉字学习遇到标点会断开。

`tools/ZhConvertCheck.java` 验证 OpenCC 简繁词典：简体↔繁体短语转换（如「软件」「鼠标」
「一目了然」）和繁简自动判断。

`tools/VoiceMediumCheck.java` 验证中模型语种解析：日语/韩语使用 SenseVoice，
俄/法/德/西使用模型管理中可见的 Vosk 轻量中档模型。

`tools/EmailSuffixCheck.java` 验证邮箱后缀默认顺序包含 QQ 邮箱和 Gmail，并验证选择次数
多的后缀会排到最前、次数相同保持默认顺序，以及自定义邮箱后缀首次优先、使用后正常排序。
`PinyinCheck` 还验证 `墨海输入法` 的 `mohaishurufa` 拼音和 `664247487832` 九键串。
`tools/WubiCheck.java` 验证五笔码表的 `a`、`aa`、`aaaa` 能给出“工”“式”“恭恭敬敬”。
`tools/ShapeInputCheck.java` 验证仓颉 `a/ab/vnd/wirm` 的“日/明/好/國”、Z 不参与编码（键帽上的 Z 位现为清空编码的「重」），以及笔画前缀和符号归一化。
`tools/MorseCheck.java` 验证摩斯的英文/中文整串前缀预测、单字母回退、显示符号归一化与中文候选自带拼音/摩斯。
`tools/CalculatorCheck.java` 验证数字页等号的算式解析（加减乘除、括号、小数与非法表达式）。
`PinyinCheck` 还验证 14 键 `bu` 能给出“你”。

翻译引擎在桌面用 Opus-MT 中英/英中 int8 模型做过烟测：`生活就像一盒巧克力。` →
`Life is like a box of chocolate.`，`Life is like a box of chocolates.` →
`生命就像一盒巧克力`；另验证了英文→法语、韩语→English 模型、中文→English→法语中转，
以及多句文本（逐句切分后不再丢句）。主机测试需 `onnxruntime-1.28.0.jar` 与 `org.json`，
模型不随仓库提供。

纠错与读音主机检查另见 `tools/CorrectionCheck.java`，会断言：
- `shen` 的前 20 项含 `生` 且标记为纠正，`sheng` 含 `身`；
- `shenri` 含 `生日`、`qinnian` 含 `青年`；
- 九键 `7436` 含 `生`、`74364` 含 `身`；
- 英文 `helo → hello`、`wrold → world`、`recieve → receive`；
- 每个候选的 `reading`：`shen` 的 `生` 为 `shēng`，`nihao` 的 `你好` 为 `nǐ hǎo`；
- 英文候选释义：`hello → 喂；表示问候`、`address → 演说；地址`；


## 安装与启用

1. 安装 [最新 GitHub Release 的 APK](https://github.com/Explorer-TS/QingYu-IME/releases/latest)。
2. 打开「墨海输入法」，点「启用墨海输入法」，在系统列表勾选；
3. 首次打开会进入两步新手指引：先勾选要下载的语音/翻译模型（可跳过），再勾选要启用的输入法并用 ↑↓ 调整顺序；不下载也能直接用键盘离线打字；
4. 返回点「选择当前输入法」，选中「墨海输入法」；
5. 在设置页下方的测试输入框里测试；未下载语音基础包时按语音键会打开「语音与翻译模型」页下载。

也可以在系统设置 → 输入法里启用和切换。键盘底部功能键设为「切换输入模式」
时会在 26键拼音、九键、14键、五笔、仓颉、笔画、摩斯、手写之间循环，不再打开系统输入法选择器；启用和选择系统输入法请用设置页。

## 隐私

- 清单声明了 `INTERNET` 和 `RECORD_AUDIO` 权限：`INTERNET` 只用于主动下载模型（语音基础包、
  SenseVoice、Vosk、翻译模型；默认从 GitHub Release，或开发者设置中指定的镜像下载），
  `RECORD_AUDIO` 只用于长按空格的离线语音输入；拼音词库、手写模型、4M 候选重排、ochwpro
  和 fastText 语种识别在 APK 内，语音基础包、SenseVoice 下载后保存在应用私有目录。
- 翻译模型默认不安装；下载后本机离线运行，当前输入框文字或选中文字不会发送到服务器。
  翻译只读取当前输入框内的文字，不读取其他应用的整屏画面；查词/输入/个性化词频不会上传。
- 语音输入默认使用下载的 X-ASR 中英流式模型；可选 SenseVoice 多语言模型（中/英/日/韩）及 Vosk 小/大模型、中档的俄/法/德/西轻量模型。录音先做本机自动增益，再由本机模型识别；不调用系统语音服务，也不上传录音。语音面板的「翻译」只把文字交给本机离线翻译面板，模型未下载时只提示下载。
- 剪贴板历史只保存在内存，不写数据库，服务销毁即清空。
- 个性化词频保存在本机 SharedPreferences（墨海自己的偏好文件），不联网。
  自动联想的「前字→后字」频率也单独保存在本机，不写入任何远程服务。
  自定义邮箱后缀、自定义词汇和它们的使用次数也只保存在本机（`qingyu_prefs` / `qingyu_learned`），不联网。
- 密码/验证码类输入框不显示、也不记录自动联想频率；输入法本身不会主动上传数据。

## 已知限制 / 后续可做

- 手写 JNI 仅含 `arm64-v8a`，x86 模拟器上英文/拼音可用，手写会提示不可用。
- 手写是单字识别；抬笔约 1 秒内笔迹会由粗到细淡出消失，候选由下一次书写更新，多字不会自动成句。
- 26 键暂不接云端词库；整句推测只针对“整串能切成完整音节”的拼音，并把最可能的
  8 条整句假设交给可选的 4M 候选重排模型继续排序；同音字/分词歧义没有上下文时仍可能
  猜错。末尾还是半截音节（如 `woxiangq`）时按正常输入处理，不自动补全成完整词。
  可把想要的短语补进 `tools/gen_dict.py` 的 `EXTRA_PHRASES`，多音字/轻声词读音在
  `TONE_OVERRIDES` 中覆盖（如文曲星 wén qǔ xīng、重置 chóng zhì）。单字来自 jieba 的
  11,580 个 CJK 单字，不含 CJK 扩展区全部生僻字。
- 扩展词库约 96.7 万条只在 26 键整串全拼精确匹配时参与候选（最多取前 12 条），不参与
  九键/14 键、简拼、模糊音、整句推测和词典联想；这些词条不带词频和声调注音，所以不会
  压过主词库的常用词排序。
- 中文拼写纠错可处理整串的一次编辑（交换、缺字、多字、错字）以及长串中一处无法解析的
  误触窗口；邻键/对角键误触优先于任意字母，半截音节不当作误触。多处错误、拼音本身
  可解析但语义不对（例如把 `nihao` 打成同样合法的其他音节）不会自动纠正。
- 离线语音的语音基础包（X-ASR + FireRedPunc + ct-punc，下载约 259MB）和可选的 SenseVoice 多语言模型（中/英/日/韩，下载约 160MB）需要先下载；语音模型首次使用前需要准备/加载，期间长按会提示稍后再试。识别在本机 CPU 上运行，语速/延迟取决于手机性能；中模型的中/英/日/韩使用下载的 SenseVoice，俄/法/德/西使用需下载的轻量 Vosk 模型。自动音量增益会把很小的声音放大，但环境
  噪音很大或几乎没有说话时，识别效果仍会下降。语音实时预览会边录边用当前累计音频
  重新解码，因此松手前看到的是阶段性结果，松手后的最终结果可能修正它。语音面板的「翻译」
  会先上屏语音并打开翻译页，由用户再选目标语言；「换行」会在识别文字后追加换行。
- 4.5.1 底座 APK 约 77.4MB（4.0.0 约 67MB）；语音基础包下载约 259MB，解压后的模型文件约 348MB；SenseVoice 下载约 160MB，解压后约 240MB。未下载语音基础包时语音键会打开模型管理页，键盘打字不受影响。模型包下载中请保持本应用在前台，当前没有断点续传；下载失败可以重试。小/大 Vosk 模型（约 40MB–2GB/个）和翻译插件（约 113–227MB/个）
  需额外下载；大模型占用大量内存，低配设备可能加载很慢或失败。
- 四个功能槽位都可单独配置；光标滑动区固定在 2、3 号键之间，不参与功能选择；
  光标滑动依赖宿主输入框响应左右方向键，个别自定义输入框可能不移动。
- 4.0.0 的键盘高度实时预览、竖屏/横屏独立高度、候选栏输入时显示、简繁转换，以及语音模型下载/切换、Vosk 小/大模型、离线翻译模型下载与多语种翻译尚未完成本轮真机验收。
- 为避免候选栏遮挡应用内文本框，候选栏显隐仍会改变输入法窗口高度；在部分应用中输入时输入框可能仍有轻微跳动。
- 翻译离线模型必须先在设置里下载；中英互译模型双向约 227MB，其他双向语种插件约 205–227MB；韩语目前只有韩→English 单向插件（约 114MB）。
  非 English 语种之间的翻译会经 English 中转，需要先下载两个插件；首次加载模型和长文本
  翻译在手机上会明显变慢。翻译对象仅限当前输入框全文或选区，无法读取其他应用整屏文字；
  人工输入翻译请先在输入框打字或粘贴，再打开翻译。
- 底部功能栏四个槽位都可改；中间光标滑动区固定在 2、3 号键之间，不参与功能选择。
- 九键拼音只使用 2–9；0 键直接插入数字 0，@# 键直接插入 @（重输清空当前拼音缓冲）。
- 模型测试：设置→开发者模式（位于设置页最上方）提供三个选项：
  1. 手写模型测试：ochwpro（`assets/ochwpro.onnx`）与 Handwritten（`assets/mbv2_aug.int8.ncnn.*`）；
  2. 语音模型测试：SenseVoice 与 X-ASR（需要先下载对应模型包）；
  3. 候选重排模型（4M，实验）：chinese-ime-lm 4M（`assets/ime-lm-4m.onnx` + `ime-lm-vocab.json`）。
  底座小模型随 APK 打包，语音基础包和 SenseVoice 按需下载；默认 Handwritten + X-ASR + 4M 开，三项都可以在开发者模式中修改。手写/语音切换后立即生效，4M 开关打开后后台加载，加载完成后下一轮候选更新开始重排。
- 尚未做更多输入法皮肤、按键音效开关和横屏/平板布局。

## 第三方

详见 `app/src/main/assets/licenses/THIRD_PARTY_NOTICES.txt` 与
`assets/licenses/` 下的许可证原文：

- ochwpro（MIT）：默认手写 ONNX 模型与 7356 字字表；
- Handwritten（Apache-2.0）：旧手写运行时与 3755 字 NCNN 模型；
- NCNN（BSD-3-Clause）：旧 `libhccr_jni.so` 内嵌的推理引擎；
- sherpa-onnx 2.0.4（Apache-2.0）：离线语音运行时；
- Kotlin stdlib 1.9.24（Apache-2.0）：sherpa-onnx Kotlin API 运行时；
- SenseVoice Small（MIT，FunASR/SenseVoice）：提供中/英/日/韩离线语音模型；
- X-ASR（Apache-2.0）：默认的 X-ASR-zh-en 480ms 流式中英语音模型；
- fastText lid.176（CC-BY-SA 3.0，OpenVoiceOS ONNX 导出）：翻译页自动源语言检测；
- chinese-ime-lm 4M（权重 Apache-2.0）：可选的整句候选重排模型，训练仓库 GPL-3.0，权重单独授权；
- Vosk 0.3.75（Apache-2.0）与 JNA 5.13.0（Apache-2.0/LGPL-2.1）：可选小/大语音模型运行时；
- Opus-MT 翻译引擎（MIT 移植）与 Opus-MT/Xenova 模型（CC BY 4.0）：可选离线翻译；
- OpenCC 词典（Apache-2.0）：内置简体/繁体转换数据；
- ONNX Runtime 1.28.0（MIT）：ochwpro 手写模型、chinese-ime-lm 4M、fastText 语言检测与可选翻译模型共用推理运行时（与 sherpa 共用核心库）；
- jieba 0.42.1（MIT）：词频词典；
- wuhgit/CustomPinyinDictionary 百万词库（CC-BY-SA 4.0）：扩展词库层 `extra-words.tsv.gz` 与人工精选短语；
- FrequencyWords（MIT，OpenSubtitles 中文词频）：筛选并折算新增的常用新词；
- pypinyin 0.55.0（MIT）：拼音生成；
- pyspellchecker 0.9.1（MIT）：英文词频词表，用于离线拼写纠正；
- ECDICT（MIT）：英文候选的中文释义；
- high-frequency-vocabulary（MIT）：补充的常用词中文释义。

## 致谢

感谢以下开源项目及其贡献者。本项目在实现中借鉴或使用了它们的成果：

- 手写识别：[ochwpro](https://github.com/ximeiorg/ochwpro)、[Handwritten](https://github.com/Ismantic/Handwritten)、[NCNN](https://github.com/Tencent/ncnn)
- 语音上下文纠错：[MacBERT4CSC](https://huggingface.co/shibing624/macbert4csc-base-chinese)
- 语音标点：[FireRedPunc](https://huggingface.co/FireRedTeam/FireRedPunc)（Apache-2.0，动态 int8 ONNX）
- 标点兜底：[CT-Transformer punctuation](https://huggingface.co/ranger810/sherpa-onnx-punct-ct-transformer-zh-en-vocab272727-2024-04-12-int8)
- 语音识别：[sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx)、[SenseVoice](https://github.com/FunAudioLLM/SenseVoice)、[X-ASR](https://github.com/Gilgamesh-J/X-ASR)、[Vosk](https://github.com/alphacep/vosk-api)、[JNA](https://github.com/java-native-access/jna)
- 输入法语言模型：[chinese-ime-lm](https://github.com/metasequoiaime/chinese-ime-lm)
- 语言检测：[fastText lid.176](https://github.com/facebookresearch/fastText)（ONNX 导出：OpenVoiceOS-Model-Exports/lid176-onnx）
- 离线翻译：[ONNX Runtime](https://github.com/microsoft/onnxruntime)、[Opus-MT](https://github.com/Helsinki-NLP/Opus-MT)、[Xenova 模型](https://huggingface.co/Xenova/opus-mt-zh-en)、[M2M100 Java 示例](https://github.com/nwdxlgzs/M2M100_418M_ONNX_Java_AndroidCoreCode)
- 简繁转换：[OpenCC](https://github.com/BYVoid/OpenCC)、[OpenCC4J](https://github.com/houbb/opencc4j)
- 五笔码表：[rime-wubi86-jidian](https://github.com/KyleBing/rime-wubi86-jidian)（MIT）
- 仓颉码表：[Jackchows/Cangjie5](https://github.com/Jackchows/Cangjie5)（MIT）
- 笔画数据：[han-ideographs-stroke-order](https://github.com/takushun-wu/han-ideographs-stroke-order)（CC0 1.0）
- 中文词库与纠错：[THUOCL（MIT）](https://github.com/thunlp/THUOCL)、[chinese-xinhua（MIT）](https://github.com/pwxcoo/chinese-xinhua)、[jieba](https://github.com/fxsjy/jieba)、[wuhgit/CustomPinyinDictionary（CC-BY-SA 4.0）](https://github.com/wuhgit/CustomPinyinDictionary)、[FrequencyWords（MIT）](https://github.com/hermitdave/FrequencyWords)、[pypinyin](https://github.com/mozillazg/python-pinyin)、[pyspellchecker](https://github.com/barrust/pyspellchecker)、[ECDICT](https://github.com/skywind3000/ECDICT)、[high-frequency-vocabulary](https://github.com/arstgit/high-frequency-vocabulary)
- 运行时：[Kotlin](https://github.com/JetBrains/kotlin)

各项目的许可证原文见 `app/src/main/assets/licenses/`。

---

版本：4.5.1
