<div align="center">

# PDF 密匣 · SealPDF

**零联网权限 · 纯本地加密 · 深度元数据净化 · 跨端安全传阅**

[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-059669.svg)](LICENSE)
[![Android CI](https://github.com/bush911/sealPDF/actions/workflows/ci.yml/badge.svg)](https://github.com/bush911/sealPDF/actions/workflows/ci.yml)
[![Platform: Android 8.0+](https://img.shields.io/badge/Android-8.0%2B_(API_26%2B)-059669.svg)](#)
[![Zero Network](https://img.shields.io/badge/Network_Permission-ZERO-15803D.svg)](SECURITY.md)
[![Material 3 Expressive](https://img.shields.io/badge/UI-Material_3_Expressive-2563EB.svg)](#)

**简体中文** | [English](README_EN.md) | [常见问题 (FAQ)](docs/FAQ.md) | [安全模型](SECURITY.md)

</div>

---

## 为什么做 PDF 密匣？

在日常工作与生活中，我们经常需要通过**微信、邮件或网盘**发送敏感 PDF（合同、病历体检报告、证件扫描件、财务报表、内部方案）。但直接发送普通 PDF 存在三个容易被忽视的隐私隐患：

1. **明文裸奔**：聊天工具、云端同步和手机里其他扫描存储的应用都能直接读取文档内容；
2. **隐身元数据泄密**：一份看似干净的 PDF 背后，往往默默藏着**真实作者姓名、电脑用户名、导出软件（WPS / Word / Acrobat 版本）、精确创建修改时间、旧版缩略图，甚至删掉文字后的历史增量编辑记录**；
3. **跨端打开门槛**：发给苹果（iPhone）好友时，对方往往不想为了看一份文档专门去装第三方 PDF 软件。

**SealPDF（PDF 密匣）** 就是为了解决这一痛点而生的开源原生安卓工具——**从系统权限层彻底不申请联网权限**，在手机本地一键完成**深度元数据净空 + 强加密**，再把密文放心地通过微信发送给好友。

---

## 核心特性

* 🔒 **系统级零联网 & 零存储权限**：`AndroidManifest.xml` 不声明 `INTERNET`、`ACCESS_NETWORK_STATE` 或外部存储权限，禁用 Android 云备份（`allowBackup="false"`），应用设置页内置实时权限自检。
* 🍎 **苹果免装软件优先（通用口令加密 PDF）**：默认采用 **ISO 32000-2 AES-256（V5/R6）**（一键可切 **AES-128 高兼容模式**，绝不退化为不安全的 RC4）。iPhone 收到后无需安装任何第三方软件，用微信或系统自带「文件 / 图书」输入口令即可阅读。
* 🪪 **免传口令的 X.509 证书加密（ISO 32000 PKCS#7）**：内置**一键生成 RSA-2048 X.509 个人证书**与**好友公钥簿**；发出去后无需额外传文档口令，支持安卓本机免口令自动匹配解锁，以及与 PC 端 **Adobe Acrobat Reader / 福昕阅读器** 无缝互通。
* 🛡️ **安卓强制专享密匣（`.sealpdf` 可选模式）**：采用 **Argon2id（32 MiB）+ 分块 AES-256-GCM** 认证封装，微信内置、WPS、Acrobat 与浏览器均无法识别打开，强制仅限安卓端 PDF 密匣零联网防截屏阅览且禁止导出明文。
* 🧹 **深度隐私元数据体检与彻底剥离**：导入即扫描展示检出的全部敏感字段，加密时全量清空 `/Info`（含自定义字段）、Catalog/页面/内嵌图片 XMP 流、`/PieceInfo`、页面缩略图，并通过**非增量全量重写**丢弃历史编辑痕迹；支持输出文件名随机脱敏（如 `DOC_20261209_A7F2.pdf`）。
* 👁️ **隐身零联网防截屏离线阅读器**：收到加密 PDF、证书加密 PDF 或 `.sealpdf` 专享文件时，点「用其他应用打开 → PDF 密匣」即可在强制 `FLAG_SECURE` 防截屏沙箱中离线阅读，采用 **Unlink-While-Open** 机制不在磁盘留下明文路径，退出即彻底销毁。
* 🎨 **Material 3 Expressive 原生界面 & 中英双语**：支持跟随系统 / 浅色 / 深色模式、Android 12+ 动态取色及 6 套精选主题配色，支持应用内即时切换 **跟随系统 / 简体中文 / English**。

---

## 通俗原理解析（它是如何保护你的文件的？）

### 1. 整体流程：把微信只当成“运送保险箱的快递员”

```mermaid
flowchart LR
    A["手机本地原始 PDF"] --> B["① 隐私体检与元数据净空\n抹除作者/软件/XMP/历史痕迹"]
    B --> C["② 本地强加密\n口令 AES-256 / X.509 证书 / 专享密匣"]
    C --> D["③ 本地内存闭环自检\n无密拒开 + 验通 + 元数据净空校验"]
    D --> E["④ 微信发送密文\n服务器与云端只能看到乱码"]
    E --> F["⑤ 接收方本地解密阅读\niPhone 自带 / Acrobat / SealPDF 防截屏沙箱"]
```

只要**不在同一个微信聊天窗口明文发送打开口令**（或改用 X.509 证书加密彻底省去传口令），聊天服务器、云端审核以及手机上无权限的第三方软件拿到的永远只是一团密文，无法还原文档内容。

---

### 2. 三种保护模式怎么选？（生活化比喻）

| 保护模式 | 通俗比喻 | 底层密码学 | 谁能打开 | 最佳适用场景 |
| :--- | :--- | :--- | :--- | :--- |
| **通用加密 PDF（口令）** | **密码保险箱**：记住口令就能开，全世界通用 | ISO 32000-2 **AES-256** / PDF 1.6 **AES-128** + 32 位独立随机所有者密码 | ✅ iPhone 免装软件（微信/文件/图书）<br>✅ 安卓 MJ PDF / WPS / SealPDF<br>✅ PC 浏览器（Chrome/Edge/Firefox）与 Acrobat | **日常首选**：发给苹果好友或不想装软件的接收方（记得口令通过电话/短信分渠道告知） |
| **证书加密 PDF（X.509）** | **挂锁 + 专属钥匙**：朋友把“公开挂锁（`.cer`）”给你，你锁上寄出；只有他的“私密钥匙（`.p12`）”能开，**不用再传密码** | ISO 32000 **PKCS#7** 公钥加密 + **RSA-2048** + AES-256/128 | ✅ 安卓 **SealPDF**（支持本机免口令自动匹配解锁）<br>✅ PC **Adobe Acrobat / 福昕阅读器**<br>❌ 苹果自带预览与 PC 浏览器不支持 | **固定高频联系人 / 电脑专业办公**：一次交换 `.cer` 公钥，今后发文件免传口令，支持同时勾选多人公钥 |
| **密匣专享格式（`.sealpdf`）** | **防撬防拍黑盒**：只有同一品牌的专享开锁器能拆，且拆开时严禁截屏与复制带走 | **Argon2id**（32 MiB 抗 GPU 破解）+ 分块 **AES-256-GCM**（防篡改/防截断） | ✅ 仅限安卓 **SealPDF 离线防截屏沙箱**<br>❌ 微信、WPS、Acrobat、浏览器及改后缀 `.pdf` 均彻底无法打开 | **安卓对安卓高敏专发**：必须从技术上阻断微信内置/第三方软件解析，并强制防截屏、禁止导出明文 |

---

### 3. 为什么说“深度剥离元数据”很重要？

很多人以为把 PDF 加密了或者改个文件名就安全了，其实 PDF 文件内部像一个多层包裹，常常暗藏隐形信息：
* **`/Info` 文档字典**：记录真实姓名（Author）、WPS/Word 版本（Creator）、自定义内部编号；
* **XMP XML 流**：不仅藏在文档根节点，还可能藏在**每一页甚至内嵌图片对象**里（包含原文件路径、设备 UUID、编辑工具历史）；
* **`/PieceInfo` 与 `/Thumb`**：Adobe 等专业软件残留的工程信息、以及修改文档前生成的旧页面缩略图；
* **增量更新历史**：很多软件保存 PDF 时为了图快，只是在文件末尾“追加修改”，前面被你删掉的敏感段落其实还留在文件字节里！

SealPDF 在加密前会逐层扫描并清除以上全部位置，并通过**全量重写保存**把历史增量彻底丢弃，最后在本地自检确认 `/Info` 与 `/Metadata` 为 100% 空值才放行输出。

---

### 4. 安卓「离线防截屏沙箱」为什么不留明文痕迹？

当你在 SealPDF 中打开加密 PDF、证书加密 PDF 或 `.sealpdf` 专享文件时：
1. **强制 `FLAG_SECURE`**：从系统窗口层禁止截屏、录屏，并屏蔽后台多任务卡片缩略图；
2. **Unlink-While-Open（打开即抹除路径）**：解密流交给系统原生 `PdfRenderer` 拿到只读文件句柄后，**立刻把磁盘上的临时文件路径删除**——阅读期间文件系统里看不到任何明文文件，哪怕应用突然闪退或被杀后台，Linux 内核也会自动回收数据块；
3. **主动覆写销毁**：加密产生的临时文件清理时会先用随机字节覆写再删除。

---

## 快速上手指南

### 场景 A：发给苹果（iPhone）或通用好友（口令加密）
1. 打开 **PDF 密匣** → 选择 PDF（或在微信/文件管理器里点「分享 → 用 PDF 密匣加密」）；
2. 查看元数据体检结果（默认开启「深度剥离隐私元数据」）；
3. 输入或点击「离线随机生成强口令」（推荐「易读分组」如 `K7mP-4xNq-9vRt`，方便电话口述）；
4. 保持默认「通用加密 PDF + AES-256」，点「本地加密并净化元数据」；
5. 点「发送给微信好友」，**并通过电话、短信或口头另行告知口令**。
   * *iPhone 好友收到后*：微信直接点开输口令，或点右上角 `...` → **「用其他应用打开 → 图书 / 文件」**，全程无需安装任何第三方软件。

### 场景 B：免传口令的 X.509 证书加密（安卓 ↔ Windows Acrobat 互通）
1. **接收方**：进「证书与密钥管理 → 我的证书」点**「一键生成证书」**（建议开启「本机免口令自动匹配解锁」），然后点**「发公钥 .cer」**直接微信发给发送方（公钥不怕泄密）；
2. **发送方**：进「证书与密钥管理 → 好友公钥簿」导入对方 `.cer`；加密 PDF 时切换**「证书加密 (X.509)」**并勾选对方，发微信即可（**无需再传口令**）；
3. **接收方免口令打开**：
   * **安卓端**：微信点「用其他应用打开 → PDF 密匣」，本机自动匹配私钥免口令秒开；
   * **Windows 电脑端免口令技巧**：将自己导出的 `.p12` 备份文件在 Windows 中**双击导入到「当前用户 → 个人」系统证书存储区**（向导中**不勾选**“启用强私钥保护”），重启 Adobe Acrobat 后即可**双击 PDF 免输口令直接打开**！

---

## 透明的边界与安全自检

我们认为一款负责任的隐私工具必须诚实说明边界（完整威胁模型见 [SECURITY.md](SECURITY.md)）：
* **能防住**：微信/云盘服务器扫描、第三方无口令 App 扫描本地存储、元数据追踪、在 SealPDF 沙箱内阅读时的截屏/录屏与明文留盘；
* **防不住**：他人用另一台手机物理翻拍屏幕、已 Root 篡改的设备、以及拿到口令的接收方执意用其他无防截屏软件打开通用 `.pdf`（如需安卓端强管控，请选用 `.sealpdf` 专享模式）。

### 独立核验安装包零网络权限
```bash
aapt2 dump permissions SealPDF-v1.2.0-release.apk
```
确认输出中不含 `INTERNET`、`ACCESS_NETWORK_STATE` 或任何外部存储权限。

---

## 本地构建与测试

环境要求：JDK 17+（推荐 Temurin 21）、Android SDK（API 35）。

```bash
# 运行全部 20 项单元测试（加密、元数据净空、PKCS#7 证书、Argon2id/GCM 防篡改、双语与零权限审计）
./gradlew testDebugUnitTest

# 编译 Debug APK
./gradlew assembleDebug

# 编译 Release APK（需在 signing/keystore.properties 配置你自己的签名，参见 app/build.gradle.kts）
./gradlew assembleRelease
```

Windows PowerShell 也可直接运行 `./scripts/build_apk.ps1`。

---

## 开源协议与致谢

本项目基于 [GNU General Public License v3.0 (GPL-3.0)](LICENSE) 协议开源。感谢以下项目与伙伴：
* **Google Gemini** — 架构设计、密码学审查与全流程辅助开发
* [PdfBox-Android](https://github.com/TomRoush/PdfBox-Android) (Apache 2.0)
* [Bouncy Castle](https://www.bouncycastle.org/) (MIT)
* [Jetpack Compose & Material 3 Expressive](https://developer.android.com/compose) (Apache 2.0)
