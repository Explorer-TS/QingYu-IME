# 公开到 GitHub 前的安全清单

本文记录把墨海输入法（原名轻语输入法）公开到 GitHub 时的风险与当前工程的防护措施。仓库**不应**
包含发布签名密钥、密码、本地 APK、参考工程、测试安装包或几十 MB 的测试模型。

## 已经处理

- **发布签名密钥与密码移出仓库**：原来的 `build/qingyu.keystore` 和脚本里的
  固定密码已移除。现在的 `build.sh` 从环境变量或仓库外的
  `~/.config/qingyu/signing.env` 读取签名信息；密码不会出现在源码、命令参数
  或 Git 历史中。
- **构建产物不入库**：`.gitignore` 排除 `build/`、`dist/`、`*.apk`、`*.idsig`。
  APK 应上传到 GitHub Releases，而不是提交到源码树。
- **本地私有材料不入库**：`ref/`（第三方参考源码/参考 APK）、`tmp/`（测试模型、
  截图、日志和临时文件）全部忽略。它们不是本工程产品的一部分，许可和隐私状态
  也需要单独确认。
- **超大的模型不入库**：SenseVoice int8 模型约 239 MB，GitHub 普通 Git 会
  拒绝超过 100 MB 的文件。模型路径已从 Git 忽略，并提供
  `tools/fetch_sensevoice.py` 按上游归档和模型 SHA-256 校验后下载。
  如有需要也可以改用 Git LFS，但 Release 模型包 + 下载脚本更适合普通使用者。
- **4.0.0 起大模型不随 APK 打包**：X-ASR、FireRedPunc、ct-punc、SenseVoice
  等权重改为作为 GitHub Release 的独立模型包（`qingyu-ime-4.0.0-voice-base.zip`、
  `qingyu-ime-4.0.0-sensevoice.zip`）发布；APK 只带底座小模型。源码构建和生成
  模型包时按 README 提取权重，不要把这些权重提交进 Git。
- **补充 NCNN 许可**：手写 JNI 内嵌了 NCNN；它使用 BSD-3-Clause，并包含
  zlib / BSD-2 / BSD-3 组件。许可原文已放入
  `app/src/main/assets/licenses/NCNN-BSD-3-Clause.txt`，第三方声明已更新。
- **模型和词典许可**：SenseVoice、Handwritten、sherpa-onnx、Vosk、JNA、
  Opus-MT、ONNX Runtime、jieba、pypinyin、pyspellchecker、ECDICT 等许可
  原文在 `app/src/main/assets/licenses/`；公开仓库请保留整个目录。
- **开发辅助工具**：`tools/upload_server.py` 现在默认只监听 `127.0.0.1`，
  并要求 `QINGYU_UPLOAD_TOKEN`；不会成为无鉴权的公网文件接收端口。
- **根许可证**：项目根目录已有 Apache-2.0 的 `LICENSE`，并补充了 `NOTICE`
  说明第三方组件的归属。

## 仍需你确认的风险

1. **签名口令强度**：当前发布密钥仍沿用原来的口令。如果这个口令曾经发给别人、
   写进其他文档，或旧 `build.sh` 曾被公开，那么签名密钥应视为已泄露。请在
   **保留现有安装升级能力**和**更换新密钥重新发布**之间选择：
   - 保留升级：更换 keystore 口令，并继续妥善保管原 keystore/私钥；
   - 更换密钥：签名证书会变化，已安装的旧版本不能直接覆盖升级，需要卸载重装。
   无论哪种情况，都不要把 keystore 或口令提交到 GitHub。
2. **参考代码的许可**：`ref/` 里有 SimeApp、Handwritten 等第三方工程和 APK。
   即使部分组件是 Apache-2.0，也不要把整个 `ref/` 当作项目源码发布；本工程只
   在产品中使用了已列明许可的 Handwritten 运行时/模型（以及其 NCNN 依赖）。
3. **其他模型的上游条款**：Vosk 模型、Opus-MT/Xenova 模型是运行时按需下载，
   不在本仓库里；如果以后改变做法把它们打包，发布前要重新核对各自模型卡和
   数据集许可。
4. **隐私检查**：`tmp/` 可能包含真实输入截图、测试语音、日志或下载模型；一定
   不要手动把该目录压缩上传。发布前复查 README、CHANGELOG、脚本和截图，确保
   没有个人路径、设备信息、账号或令牌。
5. **包名和名称**：`com.local.qingyuime` 是为了从旧版直接升级而保留的本地风格
   包名；应用在 4.1.1 由「轻语输入法」官方更名为「墨海输入法」，设置页最下方
   写明原名和官方更名说明。GitHub 源码发布通常不受影响；如果以后上应用商店，
   需要确认名称、图标、商标和包名的可用性，并保留原包名以免旧用户无法升级。
6. **不要用压缩包绕过 Git**：不要直接上传整个项目文件夹的 ZIP；`.gitignore`
   只在 Git 暂存/提交时生效，ZIP 仍会带上 `build/`、`tmp/`、`ref/` 和旧 APK。
   请使用下面的 `git add .` 后检查暂存文件，或只上传 `git archive` 生成的源码包。

## 推送到 GitHub 的步骤

```bash
cd ime-app
git init -b main
git add .
git status --short          # 确认没有 build/、tmp/、ref/、*.keystore、模型
git commit -m "Initial public source"
git remote add origin git@github.com:<your-account>/<repo>.git
git push -u origin main
```

首次构建前：

```bash
# 大模型权重按 README 从最后一个完整 APK（3.36.18）提取到 app/src/main/assets/
python3 tools/fetch_sensevoice.py
mkdir -p ~/.config/qingyu
cp signing.env.example ~/.config/qingyu/signing.env
# 编辑该文件，填入仓库外的 keystore 路径和口令
python3 tools/build_model_packs.py      # 需要大模型权重；生成两个 release 模型包
./build.sh
```

然后到 GitHub 仓库的 **Releases** 页面新建版本，把 `dist/` 下签名 APK 作为附件；不要把 APK 或模型包提交进 Git。
4.0.0 的两个模型包（voice-base、sensevoice）已在 v4.0.0 Release；4.1.0–4.5.1 只更新 APK，
模型包继续沿用 v4.0.0 附件（只有模型本身变化时才需要重新上传）。
若只测试功能、没有发布密钥，可用
`QINGYU_UNSIGNED=1 ./build.sh` 生成未签名 APK。

## 如果曾误提交秘密

如果 keystore、口令、token 或真实用户数据曾经进入 Git 历史，**仅删除文件不够**：
历史提交、fork 和缓存仍可能保留。应立即更换对应密钥/口令，使用
`git filter-repo` 或 BFG 清理历史，并确认没有旧分支/tag；如果已推送到公开仓库，
最稳妥的办法是删除仓库并用干净历史重新创建。GitHub 的密钥扫描提示只能辅助
发现，不能替你撤销泄露。
