# 安全策略与威胁模型 (Security Policy & Threat Model)

## 1. 零网络权限与可核验承诺

SealPDF（PDF 密匣）在操作系统层面坚持**最小权限原则**：
- **0 项网络权限**：`AndroidManifest.xml` 不声明 `INTERNET`、`ACCESS_NETWORK_STATE`、`ACCESS_WIFI_STATE`。
- **0 项外部存储权限**：全程通过 Android SAF（Storage Access Framework）访问用户主动勾选的单个文件，不申请 `READ_EXTERNAL_STORAGE` / `MANAGE_EXTERNAL_STORAGE`。
- **禁用系统云备份**：`android:allowBackup="false"`，且 `data_extraction_rules.xml` 与 `backup_rules.xml` 显式排除所有域，防止系统自动备份私钥或临时文件到云端。

你可以通过 Android SDK 自带的 `aapt2` 随时对任何发布的 APK 执行独立审计：

```bash
aapt2 dump permissions SealPDF-v1.2.0-release.apk
```

正常输出应**仅**包含 AndroidX 内部隔离声明 `cn.sealpdf.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`，绝不出现任何网络或存储权限。

---

## 2. 密码学规范摘要

| 模式 | 规范与算法 | 关键参数 |
| :--- | :--- | :--- |
| **通用加密 PDF（口令）** | ISO 32000-2 AES-256（V5/R6）或 PDF 1.6 AES-128（V4/R4，`preferAES=true`） | 绝不退化为 RC4；自动生成 32 位独立随机所有者密码隔离权限；强制生成合规文档 `/ID` |
| **X.509 公钥证书加密** | ISO 32000 Public-Key Security Handler（`/Adobe.PubSec`，PKCS#7 / CMS） | 内置生成 RSA-2048 X.509 v3 证书（`keyEncipherment \| dataEncipherment`），兼容 Adobe Acrobat / Foxit；支持多接收人 |
| **密匣专享容器（`.sealpdf`）** | `SEALPDF1` 64 字节认证头 + **Argon2id** + 分块 **AES-256-GCM** | Argon2id（32 MiB、3 轮、128-bit 随机盐，读取端严格限制参数上限防 DoS）；64 KiB 分块独立衍生 96-bit Nonce，AAD 绑定头部与分块序号防篡改与截断 |
| **本机私钥免口令托管** | AndroidKeyStore 硬件级 AES-256-GCM 封装 | 仅在用户开启「本机免口令自动匹配」时，用不可导出的 Keystore 主密钥加密存储 `.p12` 保护密码 |

---

## 3. 诚实的威胁模型（什么能防，什么防不住）

### 能有效防护的威胁
1. **即时通讯/云盘服务器与内容审核扫描**：文件在离开手机前已在本地完成强加密，只要**打开口令不发在同一个聊天窗口**（或使用 X.509 公钥证书免传口令），传输管道与云端备份只能看到密文。
2. **第三方 App 扫描本地存储**：未持有口令/私钥的其他应用无法读取密文，且应用内生成的临时副本保存在私有缓存并支持覆写销毁。
3. **PDF 隐私元数据追踪**：深度剥离 `/Info`（含自定义字段）、Catalog/Page/XObject XMP 流、`/PieceInfo`、页面缩略图 `/Thumb`，并以非增量全量重写丢弃历史增量编辑记录。
4. **阅读期截屏、录屏与明文留痕**（使用 SealPDF 离线沙箱时）：强制启用 `FLAG_SECURE` 阻止系统截屏/录屏/多任务缩略图；解密后通过 Unix **Unlink-While-Open** 立即移除磁盘路径，退出即释放句柄。

### 无法从技术上彻底杜绝的边界
1. **物理翻拍**：任何软件都无法阻止他人拿另一台手机对着屏幕拍照。
2. **标准 PDF 跨端通用性与强管控的天然权衡**：为了兼容苹果免装第三方软件打开，通用加密 PDF 必须遵循公开 ISO 标准——拿到口令的接收方若执意改用其他无限制软件或在电脑上打开，标准 PDF 本身无法限制其行为（若需安卓端强制仅限 SealPDF 打开并防截屏，请使用 `.sealpdf` 专享模式）。
3. **在闭源联网宿主内直接输入口令**：如果接收方直接在微信内置预览里敲密码，口令会短暂进入微信客户端内存；高敏场景建议使用 iPhone 系统「文件/图书」或安卓 SealPDF 离线沙箱打开。
4. **已 Root / 篡改系统的设备**：系统底层已被 Root 或注入 Hook 框架的设备不在应用级沙箱防护范围内。

---

## 4. 漏洞反馈

如发现任何密码学实现缺陷、元数据剥离遗漏或权限异常，请通过 GitHub Issues 或 Private Security Advisory 反馈：
https://github.com/bush911/sealPDF/security
