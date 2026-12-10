<div align="center">

# SealPDF (PDF 密匣)

**Zero-Network · Local PDF Encryption · Deep Metadata Sanitization · Secure Offline Viewing**

[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-059669.svg)](LICENSE)
[![Android CI](https://github.com/bush911/sealPDF/actions/workflows/ci.yml/badge.svg)](https://github.com/bush911/sealPDF/actions/workflows/ci.yml)
[![Platform: Android 8.0+](https://img.shields.io/badge/Android-8.0%2B_(API_26%2B)-059669.svg)](#)
[![Zero Network](https://img.shields.io/badge/Network_Permission-ZERO-15803D.svg)](SECURITY.md)
[![Material 3 Expressive](https://img.shields.io/badge/UI-Material_3_Expressive-2563EB.svg)](#)

[简体中文](README.md) | **English** | [FAQ (中文)](docs/FAQ.md) | [Security Policy](SECURITY.md)

</div>

---

## Why SealPDF?

Sharing sensitive PDFs (contracts, medical reports, ID scans, financial statements) via messaging apps like WeChat, email, or cloud storage exposes three often-overlooked risks:

1. **Plaintext exposure** on servers, chat backups, and local storage scanned by third-party apps.
2. **Hidden metadata leaks**: Author names, computer usernames, authoring tools (Word / WPS / Acrobat), exact timestamps, old thumbnails, and even deleted text retained inside incremental PDF edit history.
3. **Cross-platform friction**: Recipients on iOS often don't want to install a dedicated third-party PDF reader just to open one protected file.

**SealPDF** is an open-source native Android app built with **zero network permissions** and **zero external storage permissions**. It deeply strips hidden metadata, encrypts your PDF locally, runs a self-verification check, and hands off only the ciphertext for sharing.

---

## Key Features

* 🔒 **Strictly Zero Network & Zero Storage Permissions**: Declares no `INTERNET`, `ACCESS_NETWORK_STATE`, or external storage permissions; disables cloud backup (`allowBackup="false"`), with live runtime permission auditing in Settings.
* 🍎 **iOS Zero-App-Install Priority (Standard Password PDF)**: Defaults to **ISO 32000-2 AES-256 (V5/R6)** with a one-tap **AES-128 compatibility toggle (V4/R4, `preferAES=true`, never RC4)** and isolated 32-char random Owner Passwords. iPhone users can open directly via native QuickLook / Files / Books without installing third-party PDF apps.
* 🪪 **Passwordless X.509 Certificate Encryption (ISO 32000 PKCS#7)**: Built-in **RSA-2048 X.509 v3** self-signed identity generator, recipient public certificate (`.cer/.crt/.pem`) book, multi-recipient encryption, optional AndroidKeyStore-backed passwordless local unlocking, and full desktop interoperability with **Adobe Acrobat Reader & Foxit PDF**.
* 🛡️ **Android Exclusive Vault Format (`.sealpdf`, Optional)**: Streaming **Argon2id (32 MiB) + chunked AES-256-GCM** authenticated container (`SEALPDF1` header + AAD tamper protection). Unreadable by WeChat, WPS, Acrobat, or browsers — enforces Android SealPDF-only offline `FLAG_SECURE` anti-screenshot viewing with no plaintext export.
* 🧹 **Deep Metadata Audit & Sanitization**: Inspects and thoroughly strips `/Info` (standard + custom keys), Catalog/Page/XObject XMP streams, `/PieceInfo`, page `/Thumb` thumbnails, and discards incremental revision history via full non-incremental rewrite. Includes optional randomized filename obfuscation (`DOC_YYYYMMDD_XXXX.pdf`).
* 👁️ **Stealth Anti-Screenshot Offline Viewer**: Enforces `FLAG_SECURE` and uses Linux **Unlink-While-Open** descriptors with Android's native `PdfRenderer`, leaving zero plaintext file paths on disk while reading.
* 🎨 **Material 3 Expressive & Bilingual UI**: System / Light / Dark mode, Android 12+ Dynamic Color, 6 curated accent themes, and instant in-app **System / 简体中文 / English** language switching.

---

## How It Works (At a Glance)

| Mode | Analogy | Cryptography | Compatible Viewers | Best For |
| :--- | :--- | :--- | :--- | :--- |
| **Standard PDF (Password)** | Combination safe | ISO 32000-2 **AES-256** / PDF 1.6 **AES-128** | iOS QuickLook / Files / Books, Android viewers, Desktop browsers, Acrobat | Sharing with iPhone or zero-install recipients (deliver password via a separate channel) |
| **Certificate PDF (X.509)** | Public padlock (`.cer`) + private key (`.p12`) | ISO 32000 **PKCS#7** + **RSA-2048** + AES-256/128 | **SealPDF** (passwordless local auto-match), Desktop **Adobe Acrobat / Foxit** | Frequent contacts & desktop workflows — exchange `.cer` once, zero document password needed |
| **Exclusive Container (`.sealpdf`)** | Tamper-evident black box | **Argon2id** (32 MiB) + chunked **AES-256-GCM** | **Android SealPDF** offline anti-screenshot sandbox only | Strict Android-to-Android protection blocking WeChat/third-party parsing & screenshots |

> **Tip for passwordless Windows Adobe Acrobat viewing**: Double-click your exported `.p12` file in Windows Explorer and import it into **Current User → Personal** certificate store (leaving "strong private key protection" unchecked). Restart Acrobat to open certificate-encrypted PDFs with zero password prompts.

---

## Verify Zero Network Permissions Yourself

```bash
aapt2 dump permissions SealPDF-v1.2.0-release.apk
```

See [SECURITY.md](SECURITY.md) for the complete cryptographic specification and honest threat model.

---

## Build & Test

Requirements: JDK 17+ (Temurin 21 recommended), Android SDK (API 35).

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

---

## License & Acknowledgments

Licensed under the [GNU General Public License v3.0 (GPL-3.0)](LICENSE). Special thanks to:
* **Google Gemini** — Architecture design, cryptographic review, and end-to-end development assistance
* [PdfBox-Android](https://github.com/TomRoush/PdfBox-Android) (Apache 2.0)
* [Bouncy Castle](https://www.bouncycastle.org/) (MIT)
* [Jetpack Compose & Material 3 Expressive](https://developer.android.com/compose) (Apache 2.0)
