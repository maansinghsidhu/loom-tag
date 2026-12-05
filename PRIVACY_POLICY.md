# LoomTag — Privacy Policy

**Last Updated:** 2026-12-03 · **Package IDs:** `com.loomtag` (Google Play) · `io.appfactory.loomtag` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. On-Device Care Decoding First
Camera preprocessing (CLAHE), OCR, ISO 3758 / ASTM D5489 care-symbol decoding, fiber-blend parsing, stain chemistry triage, and load compatibility checks run **100% on your device**. Camera frames and garment label photos never leave your phone.

## 2. Zero Ads & Zero Trackers
LoomTag contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) declares **zero `INTERNET` permission**. Saved Digital Wardrobe cards, stain timer state, and JSON/Markdown exports stay exclusively in local device storage.

## 4. Optional Cloud Sync, BYOK Gemini & Firebase Scope (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google (Credential Manager) or Email/Password in the Google Play build, authentication uses the isolated `loom-tag-hk233` Firebase Auth tenant and only your wardrobe care cards and display preferences (protected in transit via TLS and encrypted at rest by Google Cloud Firestore) sync to your isolated `loom-tag` named Cloud Firestore database. The `play` flavor uses Firebase Authentication and Cloud Firestore only — it does **not** bundle Firebase Crashlytics, Firebase Analytics, or Firebase Remote Config. If you enter a personal Gemini API key (BYOK), it stays stored strictly on your device and is never uploaded to LoomTag cloud backups. You can log out with one tap or permanently delete your cloud account and synced data anytime from **Settings** (with two-step re-authentication) or via our [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#loom-tag). See also the unified [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#loom-tag).

## 5. Local Storage Control & Data Portability
You have full control over your data at all times:
- Export or import your Digital Wardrobe as JSON or export a Markdown care sheet directly from **Wardrobe** or **Settings**.
- Clear temporary export cache files with one tap.
- Permanently delete your local or cloud account directly inside the app.

## 6. Informational Care & Stain Disclaimer
LoomTag is an informational garment care and stain triage aid — **not** a substitute for manufacturer instructions or professional dry-cleaning conservation. Always verify worn tags and spot-test delicate, dyed, or vintage fabrics in an inconspicuous seam before treatment.
