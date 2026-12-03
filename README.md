# LoomTag

![LoomTag Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="loom-tag screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="loom-tag screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="loom-tag screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="loom-tag screenshot 4" /> |
<!-- SCREENSHOTS:END -->

> **Offline laundry care symbol scanner, fiber-blend reader, stain chemistry triage & wardrobe load checker — zero ads, zero trackers, zero mandatory sign-up.**

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

[![Website](https://img.shields.io/badge/Website-Northfield_Software-0D9488?logo=googlechrome&logoColor=white)](https://maansinghsidhu.github.io/northfield-software-ltd/apps/loom-tag.html)
[![Google Play](https://img.shields.io/badge/Google_Play-LoomTag_(Play_Flavor)-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.loomtag)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.loomtag/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-0D9488?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.loomtag)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-121722?logo=github&logoColor=white)](https://github.com/maansinghsidhu/loom-tag/releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-1D4ED8)](LICENSE)

**Product Page:** [Northfield Software — LoomTag](https://maansinghsidhu.github.io/northfield-software-ltd/apps/loom-tag.html) · **Releases:** [GitHub Releases](https://github.com/maansinghsidhu/loom-tag/releases) · **Package ID:** `io.appfactory.loomtag` · **Version:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, CameraX, Room, DataStore, Glance, Tesseract4Android / ML Kit

---

## Visual Identity & Craft

LoomTag is built around a **Tactile Woven Textile & Clean Utility Lab** design language ([`docs/DESIGN_IDENTITY.md`](docs/DESIGN_IDENTITY.md)):

- **Linen & Indigo Denim Surfaces**: Unbleached linen (`#F4F1EA`) in light mode and deep indigo denim (`#121722`) in dark mode, accented by Detergent Cobalt (`#1D4ED8`), Fresh Mint (`#0D9488`), and Coral-Warning Iron Red (`#E11D48`).
- **Stitched Care Badges**: Every ISO 3758 / ASTM D5489 symbol renders inside a woven-label tile with a dashed stitch perimeter and tabular `Bricolage Grotesque` + `Figtree` typography.
- **Tumbler Slot Correction**: Tap any decoded symbol tile to open a haptic tumbler selector and refine uncertain glyphs in one swipe.

---

## Free & Pro Features

LoomTag provides full core features for free, optional LoomTag Pro plans (testable anytime via Developer & Preview in Settings), and strictly optional cloud wardrobe sync in the Play edition.

### Free
- **Live Macro CameraX + CLAHE + Torch**: Real-time CameraX macro scanning with torch toggle, photo import, Demo Care-Tag Bench, and CLAHE contrast enhancement for faded labels.
- **Offline ISO 3758 / ASTM Symbol Decoder**: Classical glyph-row segmentation + OCR text fusion with **1-tap tumbler slot correction** across Wash, Bleach, Tumble Dry, Natural Dry, Iron, and Professional Care.
- **Searchable Symbol & Fabric Glossary**: Filterable catalog of ISO 3758 / ASTM D5489 symbols and fabric laundering profiles.
- **Interactive Stain × Fabric Triage + Notification Step Actions**: 11 stain protocols × 6 fabric families with forbidden-agent substitutions, temperature caps, "Never do" alerts, and persistent sink-timer notifications (`LaundryNotificationActionReceiver`).
- **Up to 15 Digital Wardrobe Care Cards**: Local Room storage for decoded garment tags, care notes, and pinned delicate badges.
- **Glance Wash Load & Stain SOS Widget (`LoomTagWidgetReceiver`)**: Home screen widget displaying pinned load status and 1-tap Stain SOS shortcuts.
- **Android Share Target (`ACTION_SEND`) & Static App Shortcuts**: Accept shared `image/*` photos and `text/plain` care snippets, plus long-press shortcuts for *Scan tag*, *Stain SOS*, and *Load check*.

### Pro (100% On-Device Preview)
- **Multi-Tag & Fiber-Blend Parser + Special Care Warnings**: Multilingual fiber percentage extraction (Cotton, Linen, Viscose/Modal/Lyocell, Wool, Cashmere, Silk, Polyester, Polyamide/Nylon, Elastane, Acrylic, Acetate) and special care warning detection.
- **Smart Laundry Load Compatibility Checker + Auto Sub-Load Grouping + Pin Summary to Widget**: Detect wash temperature, agitation, bleach, and drying conflicts, group incompatible garments into safe sub-loads, and pin the active summary to the Glance widget.
- **Unlimited Digital Wardrobe Care Cards + Seasonal Storage Checklists + Markdown (`.md`) & JSON (`.json`) Export/Backup**: Store unlimited garments, track seasonal storage preparation checklists, and export/import care cards as `.md` or `.json`.
- **Complex Stain & Vintage Garment Advisor**: 100% offline mixed-fiber and fragile-trim triage (lace, sequins, leather, beading, vintage), plus optional BYOK Gemini assistance in the `play` flavor.

---

## Privacy Guarantee & Cloud Backup

| Guarantee | LoomTag Behavior |
| :--- | :--- |
| **Network Access (`foss`)** | **Zero `INTERNET` permission** in the open-source `foss` flavor — offline by manifest enforcement |
| **Network Access (`play`)** | Tenant-isolated Firebase Auth & named Firestore `loom-tag` backup (strictly opt-in via Settings with in-app account deletion) |
| **Offline Execution** | **100% on-device** CLAHE vision pipeline, OCR, ISO symbol decoding, fiber parsing, and stain triage |
| **Ads & Trackers** | **Zero ads, zero ad SDKs, zero analytics, zero telemetry** |
| **Account & Login Wall** | **Zero mandatory sign-up** — opens directly onto the Scan bench |
| **Data Ownership** | Garment wardrobe, scan history, and preferences stay locally in Room / DataStore in `foss` (opt-in Google Sign-In & BYOK Gemini only in `play` Settings) |

---

## Reproducible Build & OCR Model Provenance

For F-Droid / IzzyOnDroid reproducible-build reviewers:

- **OCR Model (`app/src/foss/assets/tessdata/eng.traineddata`)**: Unmodified English traineddata from Tesseract's official [`tessdata_fast`](https://github.com/tesseract-ocr/tessdata_fast) repository (tag/release English fast model), licensed under **Apache License 2.0**, exact file size **4,113,088 bytes**.
- **Build Hygiene**: `dependenciesInfo` (`includeInApk = false`, `includeInBundle = false`) is disabled, and `traineddata` is listed in `androidResources.noCompress`.

---

## Build From Source & License

Licensed under the **Apache License 2.0** ([`LICENSE`](LICENSE)). Bundled fonts (`Bricolage Grotesque`, `Figtree`) are licensed under SIL OFL 1.1. Requires **JDK 17** and **Android SDK 35**.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

To build the reproducible open-source release APK:

```bash
./gradlew assembleFossRelease
```
