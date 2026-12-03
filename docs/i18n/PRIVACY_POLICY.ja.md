# ルームタグ（LoomTag）— プライバシーポリシー

**最終更新日:** 2026-12-03 · **パッケージ ID:** `io.appfactory.loomtag`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 端末内ローカル処理を最優先
カメラ前処理（CLAHE）、OCR、ISO 3758 / ASTM D5489 洗濯記号の解読、混紡率解析、シミ抜き化学トリアージ、洗濯仕分け判定は **100% お使いの端末内で実行** されます。カメラ映像や衣類タグの写真が外部に送信されることはありません。

## 2. 広告ゼロ・トラッカーゼロ
LoomTag には **広告 SDK**、**行動解析**、**サードパーティ製トラッキングライブラリ** が一切含まれていません。

## 3. オープンソース完全オフライン版（`foss` フレーバー）
F-Droid、IzzyOnDroid、GitHub Releases で配布されるオープンソース `foss` ビルドは **`INTERNET` 権限を一切宣言しません**。デジタルワードローブの保存カード、シミ抜きタイマー状態、JSON / Markdown エクスポートは端末内のローカルストレージのみに保持されます。

## 4. 任意クラウド同期と BYOK Gemini（`play` フレーバー）
アカウントへのログインは完全に任意です。Google Play 版で Google またはメールアドレスでサインインした場合、分離された LoomTag 専用クラウド領域（`loom-tag` Firestore データベース）にワードローブのケアカードと表示設定のみが同期されます。個人の Gemini API キー（BYOK）を入力した場合も端末内にのみ保存され、LoomTag クラウドにアップロードされることはありません。**設定** からいつでもワンタップでログアウト、またはクラウドアカウントと同期データを完全削除できます。

## 5. ローカルストレージ管理とデータ可搬性
ユーザーは常に自身のデータを完全に管理できます：
- **ワードローブ** または **設定** からデジタルワードローブを JSON で書き出し／読み込み、または Markdown ケアシートを書き出せます。
- 一時エクスポートキャッシュをワンタップで削除できます。
- アプリ内からローカルまたはクラウドのアカウントを完全削除できます。

## 6. 衣類ケア・シミ抜き情報の免責事項
LoomTag は衣類の洗濯ケアおよびシミ抜き手順の参考支援ツールであり、メーカー表示や専門クリーニング店の判断を **代替するものではありません**。薄れたタグは必ず確認し、デリケート素材・染色品・ヴィンテージ品は目立たない縫い代で試してから処理してください。
