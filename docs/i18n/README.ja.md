# ルームタグ（LoomTag）

> **オフライン洗濯表示スキャナー・混紡素材リーダー・シミ抜き化学トリアージ＆洗濯仕分けチェッカー — 広告ゼロ、トラッカーゼロ、登録強制ゼロ。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LoomTag_(Play_Flavor)-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.loomtag)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.loomtag/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-0D9488?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.loomtag)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-121722?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-1D4ED8)](../../LICENSE)

**パッケージ ID:** `io.appfactory.loomtag` · **バージョン:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **スタック:** Kotlin, Jetpack Compose, Material 3, CameraX, Room, DataStore, Glance, Tesseract4Android / ML Kit

---

## ビジュアルアイデンティティと設計

LoomTag は **触覚的な織りタグ×清潔なユーティリティラボ** のデザイン言語で構築されています（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)）：

- **リネン＆インディゴデニム面**: ライトモードでは生成りリネン（`#F4F1EA`）、ダークモードでは深いインディゴデニム（`#121722`）を基調に、デタージェントコバルト（`#1D4ED8`）、フレッシュミント（`#0D9488`）、アイロン注意コーラルレッド（`#E11D48`）を配色。
- **ステッチ入りケアバッジ**: すべての ISO 3758 / ASTM D5489 記号が破線ステッチ枠の織りタグ風タイルに表示され、等幅数値の `Bricolage Grotesque` + `Figtree` フォントで判読性を高めます。
- **タンブラーダイヤル補正**: 解読された記号タイルをタップすると触覚クリック付きダイヤルが開き、迷いやすい記号をワン操作で修正できます。

---

## 無料機能と Pro 機能

LoomTag は主要機能をすべて無料で提供し、任意の LoomTag Pro プラン（設定の「開発者＆プレビュー」でいつでも試用可能）と、`play` 版での任意クラウド同期を備えています。

### 無料
- **ライブマクロ CameraX ＋ CLAHE ＋ ライト**: リアルタイム CameraX マクロスキャン、ライト切替、写真インポート、デモケアタグベンチ、色褪せたタグ向けの CLAHE コントラスト強調。
- **オフライン ISO 3758 / ASTM デコーダー**: 記号行セグメンテーション＋OCR融合解読と、洗濯・漂白・タンブル乾燥・自然乾燥・アイロン・専門ケアの **1タップダイヤル補正**。
- **検索可能な記号＆素材辞典**: ISO 3758 / ASTM D5489 記号一覧と素材別洗濯プロファイルを検索可能。
- **対話型シミ × 素材トリアージ ＋ 通知タイマー操作**: 11種のシミ × 6種の素材群で禁止薬品の代替案、温度上限、「絶対NG」警告、通知タイマー操作（`LaundryNotificationActionReceiver`）を提供。
- **最大 15 枚のデジタルワードローブカード**: 解読した衣類タグ、メモ、デリケートピン留めを端末内 Room に保存。
- **Glance 洗濯＆シミ SOS ウィジェット（`LoomTagWidgetReceiver`）**: ピン留め洗濯まとめと 1タップ シミ SOS をホーム画面に表示。
- **Android 共有ターゲット（`ACTION_SEND`）＆ 静的ショートカット**: 共有された `image/*` 写真や `text/plain` ケア文を受け取り、アプリアイコン長押しから *タグをスキャン*・*シミ SOS*・*洗濯チェック* を起動。

### Pro（100% 端末内プレビュー可能）
- **マルチタグ＆混紡率パーサー ＋ 注意警告**: 多言語の繊維％抽出（綿・麻・レーヨン/モダール/リヨセル・ウール・カシミヤ・絹・ポリエステル・ポリアミド/ナイロン・ポリウレタン・アクリル・アセテート）と特殊警告の抽出。
- **スマート洗濯仕分けチェッカー ＋ 自動グループ分け ＋ ウィジェット固定**: 水温・水流・漂白・乾燥の衝突を検出し、安全なグループへ自動分割して Glance ウィジェットへピン留め。
- **無制限ワードローブカード ＋ 季節収納チェックリスト ＋ Markdown（`.md`）/ JSON（`.json`）書き出し**: 無制限の衣類保存、衣替えチェックリスト管理、`.md`/`.json` でのバックアップと復元。
- **複合シミ＆ヴィンテージ顧問**: 混紡や繊細な装飾（レース・スパンコール・革・ビーズ・ヴィンテージ）の 100% オフライン判定に加え、`play` 版では任意の BYOK Gemini 支援に対応。

---

## プライバシー保証とクラウドバックアップ

| 保証項目 | LoomTag の動作 |
| :--- | :--- |
| **ネットワーク通信（`foss`）** | オープンソース `foss` 版は **`INTERNET` 権限ゼロ** — マニフェストレベルで完全オフライン |
| **ネットワーク通信（`play`）** | 分離された Firebase Auth と専用 Firestore `loom-tag` バックアップ（設定から完全任意、アプリ内削除可） |
| **オフライン実行** | CLAHE 画像処理、OCR、ISO 記号解読、混紡解析、シミ抜き判定は **100% 端末内で完結** |
| **広告・トラッカー** | **広告ゼロ、広告 SDK ゼロ、解析ゼロ、テレメトリゼロ** |
| **ログイン強制** | **強制サインアップなし** — 起動直後からスキャンベンチが開きます |
| **データ所有権** | `foss` ではワードローブ・履歴・設定が Room / DataStore に留まります（Google ログインと BYOK Gemini は `play` の設定のみ） |

---

## 再現可能ビルドと OCR モデル来歴

F-Droid / IzzyOnDroid の再現可能ビルド審査向け情報：

- **OCR モデル（`app/src/foss/assets/tessdata/eng.traineddata`）**: Tesseract 公式 [`tessdata_fast`](https://github.com/tesseract-ocr/tessdata_fast) リポジトリ由来の未改変英語モデル、**Apache License 2.0**、正確なファイルサイズ **4,113,088 バイト**。
- **ビルド衛生**: `dependenciesInfo`（`includeInApk = false`, `includeInBundle = false`）は無効化され、`traineddata` は `androidResources.noCompress` に指定されています。

---

## ソースからのビルドとライセンス

**Apache License 2.0**（[`LICENSE`](../../LICENSE)）のもとで公開されています。同梱フォント（`Bricolage Grotesque`, `Figtree`）は SIL OFL 1.1 ライセンスです。**JDK 17** および **Android SDK 35** が必要です。

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

再現可能なオープンソース版リリース APK をビルドするには：

```bash
./gradlew assembleFossRelease
```
