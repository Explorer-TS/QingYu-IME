# TinyASR 技术验证（2027-01-01）

> 仅验证记录。后续 4.14.0 已按“并列可选基础包”把 TinyASR 接入 App；本文件中的“尚未接入”是验证当时的状态。测试环境：Android 手机内 Ubuntu 24.04 proot，aarch64，8 核；Rust 1.101；官方 TinyASR 源码（Apache-2.0）；4 线程；中文模型 `zh.tzf`（`zh-Hans/zh-Hant`，gzip 37,248,428 字节，解压 48MiB）和 Silero VAD（解压 2.2MiB）。

## 结果

| 项目 | 结果 |
| --- | --- |
| 模型加载 | 0.29–0.43 秒 |
| 常驻/峰值内存 | 约 84–143 MiB |
| 60 秒录音，整段完整上下文模式 | 1.07 秒，约 56× 实时；峰值 143 MiB |
| 60 秒录音，流式模式 | 19.41 秒，约 3.1× 实时；峰值 127 MiB |
| 5.6 秒中文样本 | 流式/整段结果一致，识别为“开放时间早上9点日下午5点。” |
| 60 秒中英混合样本 | 标点和分段较好；品牌/专名较弱，出现“清语输入法→请与输入法”“本机→本期”“26键9键→26件九件”等错误 |

对比：现有 X-ASR 模型约 168 MiB，同一 60 秒样本流式耗时约 24.2 秒；其专名/品牌识别更好（“轻语输入法”“本机”等正确），但 TinyASR 的整段模式快很多且自带标点。

## 结论

TinyASR **可用**，在 35.5MiB 中文包/48MiB 解压体积下表现合理，适合做**可选的轻量语音模型**，尤其适合长录音转写；不建议直接替换默认 X-ASR（中文专名/品牌准确率还有差距）。许可证 Apache-2.0，可商用，需保留许可证/署名。

## Android 侧

- 已检查社区 AAR `tinyasr-android` v0.1.1（Apache-2.0）：含 arm64/x86_64 `libtinyasr.so`、`libtinyasr_jni.so` 和 Kotlin 封装；AAR 仅约 1.35MB，模型需另下载。
- 尚未完成真机 JNI 加载/麦克风流测试；需要把 AAR 和模型做成测试包或正式可选模型包后再验证。当前 App 仍只有 X-ASR/SenseVoice/Vosk。

## 复现材料

- 源码：`dkaraush/tinyasr`（Apache-2.0），模型：`TelegramMessenger/TinyASR`（Apache-2.0）。
- 主机探针 C 源文件：`/tmp/tinyasr_probe.c`；官方库在 `/tmp/tinyasr-src/target/release/libtinyasr.a`。
- 测试音频：现有 SenseVoice 镜像的 `test_wavs/zh.wav`（5.6 秒）；60 秒中英混合样音来自工作区宣传片音频，已转 16kHz 单声道。
