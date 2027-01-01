# 墨海输入法 4.14.0

> 本地构建，尚未提交/推送/发布；上一个公开版本 v4.5.1。
> 本次新增 TinyASR 中/英轻量语音基础包、首次语音引擎选择和下载页两级栏目。

## TinyASR 轻量语音包

- 新增 **TinyASR 中/英轻量语音包**：中文 `zh` + 英文/西/意/葡 `en-es-it-pt` + Silero VAD，下载约 **70MB**。
- 与现有 **X-ASR 基础包（约 259MB）** 并列，不替换 X-ASR；首次引导让用户二选一，也可以先跳过。
- 设为默认语音引擎后，长按空格使用 TinyASR；中文/英文按当前输入语言对应模型。
- 当前 TinyASR 采用**整段录音结束后识别**，没有实时预览；首次加载会解压 `.tzf/.onnx`，可能有一次停顿。
- 开发者模式可切换 X-ASR / TinyASR / SenseVoice。
- 来源：TinyASR、TelegramMessenger/TinyASR 模型、tinyasr-android AAR，均为 Apache-2.0；许可证在 `assets/licenses/TinyASR-APACHE-2.0.txt`。

## 下载页

- 顶层分成「**语音输入模型**」和「**翻译模型**」两个可点击栏目。
- 语音下显示：语音基础包（含 X-ASR 基础包和 TinyASR 轻量包）、语音已下载、大模型、中模型、小模型。
- 翻译下显示：翻译已下载、翻译模型。
- 下载完成归入对应的「已下载」，删除后回到原分类；两个顶层栏目点击可展开/收起（手风琴）。

## 版本与验证

- **4.14.0 / versionCode 134**；`dist/mohai-ime-4.14.0.apk`，84,245,812 字节（约 84.2MB），SHA-256 `fc68064e7d6430f056a2c099a50af82324b1f6bed02926ff70b3ba24b908bc36`。
- 16 项主机测试通过；Java 全量编译、d8/zipalign/签名成功，APK 内含 `libtinyasr.so`、`libtinyasr_jni.so`、TinyASR 类与许可证。
- **尚未真机验证**：TinyASR AAR 加载、模型下载/解压、中英文识别、首次选择/引擎切换、下载页点击和 arm64 运行都需要真机确认。
- 只有 arm64-v8a 打包 TinyASR；其他 ABI 会提示引擎不可用。

## 升级与限制

- 包名、签名、SharedPreferences、学习记录、4.0.0 模型包不变；4.13.0 可直接覆盖安装。
- TinyASR 是可选基础包，不下载仍可离线打字；X-ASR 功能保留。
- TinyASR 首次使用会解压模型到应用私有目录，额外占用数十 MB；下载失败/模型文件变更会导致未安装状态，需要重新下载。
