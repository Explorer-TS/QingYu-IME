# 墨海输入法 4.20.0

> 本地构建，尚未提交/推送/发布；上一个公开版本 v4.5.1。
> 本次让 TinyASR 支持实时语音输入预览。

## TinyASR 实时识别

- `TinyAsrSpeech` 从整段文件识别改为 AAR 的流式 `TinyAsrSession`：
  - 录音时每约 100ms 推送一块 PCM；
  - 解析 `commit`、`partial`、`replace` 事件；
  - 约每 200ms 通过 `onPartial` 发出当前累计文本（已定稿部分 + 当前未定稿部分）；
  - 松手后调用 `finish()` 定稿并提交最终结果。
- 中文使用 `zh-Hans`、英文使用 `en` 会话；取消、释放、切语言和主线程回调逻辑保持。
- 首次引导、设置帮助、开发者说明和 README 已去掉“整段录音后识别/无实时预览”的描述。

## 版本与验证

- **4.20.0 / versionCode 140**；`dist/mohai-ime-4.20.0.apk`，84,245,812 字节（约 84.2MB），SHA-256 `4a591f86a2bf579beb95e57e771c1e7797bcebf24abf87536ad8542f733cba75`。
- 16 项主机测试通过；Java 编译、d8、zipalign、签名通过。
- **未真机验证**：TinyASR AAR 加载、流式事件、麦克风、延迟、取消/切换和识别准确率都还需要真机确认；不能宣称已通过。

## 升级与限制

- 包名、签名、SharedPreferences、学习记录、4.0.0 模型包不变；可覆盖升级。
- TinyASR 仍为 arm64-v8a；首次加载会解压模型，可能有一次停顿。
