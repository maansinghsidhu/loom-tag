# LoomTag — Deep QA, Button Execution & 13-Language Visual Audit Report

- **App / Package**: LoomTag (`io.appfactory.loomtag` FOSS / `com.loomtag` Play)
- **Repository / PR**: `https://github.com/maansinghsidhu/loom-tag` · [PR #3](https://github.com/maansinghsidhu/loom-tag/pull/3) (`feat/deep-qa-button-i18n-audit` → `main`)
- **Final Verified CI Run**: [`47541596300`](https://github.com/maansinghsidhu/loom-tag/actions/runs/47541596300) (**PASSED** — Stage 1 in `3m31s`, Stage 2 in `17m18s`, `0` failures)
- **Maestro E2E Suite**: 4/4 flows **PASSED** in `355.69s` on KVM API 33 `google_apis` (`pixel_6`), `0` failures (`41/41` button screenshots + `26/26` 13-locale screenshots captured)
- **i18n Validator**: `python scripts/validate_i18n.py loom-tag` → `[PASS] loom-tag: all i18n checks passed` (`671` string keys × 13 locales, `android:supportsRtl="true"`, complete `locales_config.xml`)

---

## 1. Executive Summary

Every screen, interactive control, Free vs. Pro tier flow, notification timer, widget pin action, dialog, and sheet catalogued in `docs/BUTTON_AUDIT_MATRIX.md` was verified against the compiled `foss` debug APK on a live KVM Android API 33 emulator via Maestro E2E (`01_scan_buttons_e2e.yaml` through `04_settings_plans_auth_pro_e2e.yaml`), followed by a clean 13-locale launch & Stain SOS visual sweep (`en, es, pt-BR, fr, de, it, ja, ko, zh-CN, hi, id, tr, ar`) with `0 FATAL EXCEPTION`s in `adb logcat`.

All unit tests across `app/src/test/java/io/appfactory/loomtag/` (`7` test files) were audited for fake-green or stubbed behavior (none found) and expanded in `LocalizationTest.kt` (`allThirteenLocalesResolveStainComplexAndLoadCompatibilityWithoutEnglishLeftovers`) to assert non-English resolution across domain engines in all 13 locales.

---

## 2. Bugs & Visual Defects Found and Fixed

| # | Area | Root Cause Discovered | Fix Applied | Verification |
|---|---|---|---|---|
| 1 | **Scan (`ScanViewModel.kt`)** | `SetDemoBench(false)` did not clear `isCameraUnavailable`, leaving users unable to retry `Macro Camera` once camera binding failed. | `setDemoBench(false)` now resets `isCameraUnavailable = false`. | Unit & static checks pass; `Macro Camera` retry path clean. |
| 2 | **Domain i18n (`StainTriageEngine`, `ComplexStainAdvisor`, `LoadCompatibilityEngine`, `LaundryNotifications`)** | Domain engines and ongoing notification alerts emitted hardcoded English titles, steps, chemistry notes, never-do warnings, load conflicts, sub-loads, and care warnings on non-English locales. | Added `LocalizedText.resolve(context)` + `localizedCareWarning()` in `LocalizedText.kt`, wired `LocalizedText` across domain models/ViewModels/UI/notifications, and added `179` localized string keys (`671` total) across all 13 `strings.xml` files. | `validate_i18n.py` pass; `LocalizationTest` pass; 13-locale `*_02_stain.png` visually confirmed translated. |
| 3 | **Glossary & Wardrobe Search i18n** | Searching symbols or garments only matched English model labels instead of localized titles/fibers. | Updated `StainViewModel` & `WardrobeViewModel` search matching to include localized strings and synonyms. | Stage 1 unit tests + `02`/`03` Maestro search flows green. |
| 4 | **Long-Locale Card Clipping (`StitchedCareBadge.kt`)** | `NATÜRLICHES TROCKNEN` (`de`), `SECAGEM NATURAL` (`pt-BR`), and `ASCIUGATURA NATURALE` (`it`) clipped at `maxLines = 1` in category headers, and German badge titles (`Maschinenwäsche 30 °C`) / descriptions clipped or split awkwardly at `14.sp`/`maxLines = 2`. | Allowed `maxLines = 2` on category header, tightened tile padding (`10.dp`) and glyph size (`34.dp`), set `13.sp` / `lineHeight = 17.sp` with `maxLines = 3` (`4` on large font) for titles and `maxLines = 3` (`5` on large font) for descriptions. | Visually re-inspected `de_01_home.png`, `pt-BR_01_home.png`, `it_01_home.png`: zero clipping or mid-word truncation. |
| 5 | **German Preset Title (`values-de/strings.xml`)** | `demo_denim_title` still read `Raw Selvedge Denim` in German (`de_01_home.png`). | Updated `demo_denim_title` to `Roher Selvedge-Denim`. | Visually verified in `i18n_contact_sheet.png` (`de_01_home.png`). |
| 6 | **Segmented Tabs (`StainScreen`, `WardrobeScreen`, `AuthScreen`)** | `maxLines = 1` on `SingleChoiceSegmentedButtonRow` labels risked ellipsis clipping in verbose locales. | Changed segmented button labels to `maxLines = 2` with `TextAlign.Center`. | Visually verified across all 13 locales (`*_02_stain.png`). |
| 7 | **Settings Banner Off-Screen (`SettingsScreen.kt`)** | `SettingsStatusBanner` was rendered as a `LazyColumn` item at the top of the list, so bottom actions (`Clear Cache`) displayed status confirmations out of the viewport. | Anchored `SettingsStatusBanner` to `Alignment.BottomCenter` in the outer `Box` (matching `ScanScreen` and `WardrobeScreen`) and increased bottom `LazyColumn` padding (`72.dp`). | Verified in `34_settings_cache_cleared.png`: banner + `OK` visible at bottom. |
| 8 | **Play Package URL (`SettingsSectionCards.kt`, `SubscriptionScreen.kt`)** | `launchRateApp` and `openPlaySubscriptions` hardcoded `io.appfactory.loomtag` instead of dynamic flavor package ID. | Switched Play URLs to `${BuildConfig.APPLICATION_ID}`. | Stage 1 FOSS & Play lint/compile green. |
| 9 | **Wardrobe Search Clear UX (`WardrobeScreen.kt`)** | Clearing search queries required manual cursor backspacing. | Added trailing `Clear` (`Icons.Outlined.Close`) `IconButton` on `ClosetFilterControls` search field when non-empty. | Verified in `20_wardrobe_search.png` → `Clear` restores full closet before `22_wardrobe_delete_dialog.png`. |
| 10 | **Language Picker & Comparison Wrapping (`SettingsSectionCards.kt`, `SubscriptionScreen.kt`)** | Tight trailing spacing in `LanguageSectionCard` and unconstrained availability label width in `FeatureComparisonCard`. | Added `padding(end = 8.dp)` on `LanguageSectionCard` row and `widthIn(max = 148.dp)` + `TextAlign.End` on `FeatureComparisonCard`. | Visually verified in `32_settings_language_dialog.png` and `35_plans_comparison.png`. |
| 11 | **CI / Emulator Determinism (`.github/scripts/run-maestro.sh`, `TumblerCorrectionSheet.kt`, `SettingsLegalDialogs.kt`)** | Emulator boot intermittently raised `Pixel Launcher isn't responding` ANR overlay; Ubuntu 24.04 PEP 668 blocked bare `pip install pillow`; Maestro `takeScreenshot` paths needed collection from working/debug paths. | Added `uiautomator` ANR dismissal helper + Maestro `Close app` guard, `testTagsAsResourceId = true` (with `@OptIn(ExperimentalComposeUiApi::class)`) on dialogs/`tumbler_row`, `python3-pil` install, and screenshot collection/non-zero enforcement. | CI Run `47541596300` Stage 2 green with 41 button + 26 i18n screenshots and contact sheets. |

---

## 3. Button-by-Button E2E Verification (`41/41` Screenshots Captured)

Source: `ci-review-artifacts-47541596300/maestro-artifacts/buttons/` and `buttons_contact_sheet.png` (`41 tiles`), executed by Maestro JUnit suite (`0` failures).

### Flow 1 — `01_scan_buttons_e2e.yaml` (`97.016s`, PASSED)
| Screenshot | Control(s) Exercised | Observed Functional & Visual Result |
|---|---|---|
| `01_scan_launch.png` | Cold launch | `LoomTag Lab` renders default Merino Wool Sweater preset (`Tag clarity: 78 → 98`, 5-icon preview, 6 care badges). |
| `02_scan_clahe_off.png` | `High-contrast boost` toggle | Toggles off and back on; updates clarity score & CLAHE preview state. |
| `03_scan_preset_denim.png` | `Raw Selvedge Denim` preset chip | Switches care slots to denim profile (`Machine wash 30 °C · gentle`, `Line dry`, clarity `83 → 100`). |
| `04_scan_paste_dialog.png` | `Tag Text` button | Opens `Decode Care Tag Text` modal dialog with prefilled multi-line label text. |
| `05_scan_text_decoded.png` | `Decode` button | Runs `CareTextDecoder` + `FiberBlendParser`; populates `TEXT CARE LABEL` card and updates slots. |
| `06_scan_tumbler_sheet.png` | `WASH` `StitchedCareBadge` | Opens `Adjust Wash Symbol` bottom sheet scrolled to `wash_30_gentle`. |
| `07_scan_symbol_locked.png` | `tumbler_row` swipe + `Do not wash` + `Lock Symbol` | Persists `Do not wash` (`USR` source badge) and shows `Caution: Do not wash`. |
| `08_scan_save_dialog.png` | `Save Care Card to Wardrobe (0)` + form fields | Opens `Save Care Card`; inputs `"Indigo Denim Jacket"`, selects `Darks Cold`, checks `Pin delicate alert to Widget`. |
| `09_scan_saved_to_wardrobe.png` | `Save Card` button | Saves garment to Room, updates CTA to `Save Care Card to Wardrobe (1)`, shows confirmation banner. |

### Flow 2 — `02_stain_glossary_buttons_e2e.yaml` (`53.030s`, PASSED)
| Screenshot | Control(s) Exercised | Observed Functional & Visual Result |
|---|---|---|
| `10_stain_initial.png` | Bottom nav `Stain SOS` tab | Opens `Stain & Symbol Lab` (`Red wine on Cotton & denim`). |
| `11_stain_blood_wool.png` | `Blood` + `Wool & cashmere` chips | Recomputes protocol (`Blood on Wool & cashmere`, protein enzyme caution, `1. Blot, never rub`). |
| `12_stain_timer_active.png` | `Pin Step Alert` (+ permission allow) | Displays `Active in Notification` and `Done` control for step timer. |
| `13_stain_timer_stopped.png` | `Done` button | Cancels ongoing notification and returns card to inactive state. |
| `14_glossary_initial.png` | `Symbol Glossary` segmented button | Switches tab cleanly, shows search box, 6 category chips, and full ISO 3758 catalog. |
| `15_glossary_filter_bleach.png` | `Bleach` category `FilterChip` | Filters list exclusively to bleach symbols (`Any bleach allowed`, `Oxygen / non-chlorine`, `Do not bleach`). |
| `16_glossary_search_silk.png` | Search field (`"silk"`) | Filters symbols (`Iron, medium heat`) and fabric guide (`Silk · Max 30 °C`). |

### Flow 3 — `03_wardrobe_buttons_e2e.yaml` (`59.565s`, PASSED)
| Screenshot | Control(s) Exercised | Observed Functional & Visual Result |
|---|---|---|
| `17_wardrobe_empty.png` | Bottom nav `Wardrobe` tab | Renders empty state (`No garments saved yet`, `Scan Tag`, `Load 4 Samples`). |
| `18_wardrobe_seeded.png` | `Load 4 Samples` button | Inserts 4 sample cards into Room DB and updates header counter to `4 / 15 free cards`. |
| `19_wardrobe_filter_cycle.png` | `Darks Cold` cycle `FilterChip` | Filters visible list to `Selvedge Indigo Jeans`; clears cleanly on second tap. |
| `20_wardrobe_search.png` | Search field (`"Oxford"`) + trailing `Clear` | Filters exclusively to `Heavy Oxford Shirt`; `Clear` icon button restores full closet list. |
| `21_wardrobe_import_dialog.png` | `Import Backup` → `Cancel` | Opens `Import Backup` modal (`Paste backup text`) and cancels cleanly. |
| `22_wardrobe_delete_dialog.png` | `Remove Merino Crewneck` icon | Opens `Remove Garment?` confirmation alert dialog (`Remove` / `Cancel`). |
| `23_wardrobe_deleted_undo.png` | `Remove` button | Deletes `Merino Crewneck`, decrements header to `3 / 15 free cards`, shows `Undo` snackbar. |
| `24_wardrobe_restored.png` | `Undo` button | Restores `Merino Crewneck` (`4 / 15 free cards` + `Restored "Merino Crewneck".`). |
| `25_wardrobe_load_free_gate.png` | `Load Checker` segmented tab | Shows Free tier upgrade banner (`Smart Laundry Load Checker · Pro` → `Plans`). |

### Flow 4 — `04_settings_plans_auth_pro_e2e.yaml` (`146.028s`, PASSED)
| Screenshot | Control(s) Exercised | Observed Functional & Visual Result |
|---|---|---|
| `26_settings_initial.png` | Bottom nav `Settings` tab | Renders Local Profile, Subscription Free card, Preferences, Language, Data & Privacy, About, Developer preview. |
| `27_auth_foss.png` | `Set Local Closet Label` | Opens `Account` screen (`Offline-First Privacy`, `100% Local FOSS Edition`). |
| `28_settings_local_profile_saved.png` | Label input (`"Studio Closet"`) + `Save Label` | Saves label locally and shows `Studio Closet` / `Stored on this device only` + `Log Out`. |
| `29_settings_logged_out.png` | `Log Out` → `dialog_confirm_logout` | Clears local label, restores `Set Local Closet Label`, shows signed-out status banner. |
| `30_settings_dark_theme.png` | `Indigo Denim` theme chip | Applies dark indigo Material 3 theme cleanly with high legibility across cards & bottom banner. |
| `31_settings_prefs_toggled.png` | `Unbleached Linen` + `Show Temperatures in Fahrenheit (°F)` | Restores light theme and toggles Fahrenheit switch on. |
| `32_settings_language_dialog.png` | `Language` row → `Cancel` | Displays all 14 language options (`System Default` + 13 locales) with clean spacing. |
| `33_settings_privacy_sheet.png` | `Privacy Policy` → `Close` | Opens offline FOSS Privacy Policy bottom sheet and closes cleanly. |
| `34_settings_cache_cleared.png` | `Clear Cache` → `dialog_confirm_clear_cache` | Clears cache and surfaces bottom-anchored `SettingsStatusBanner` (`Cache is already clean. Saved wardrobe intact.`). |
| `35_plans_comparison.png` | `Manage Plan & Compare Features` | Displays `LoomTag Free Plan`, 9-row `Free vs Pro Comparison` table, and Monthly/Yearly/Lifetime selector. |
| `36_plans_pro_unlocked.png` | `Lifetime` + `Unlock LoomTag Pro ($39.99)` | Transitions hero to `LoomTag Pro Active` with Pro banner + `OK` dismiss. |
| `37_scan_pro_fibers.png` | Scan tab (Pro active) | Unlocks `Fiber Blend & Tag Warnings (Pro)` showing `100% Wool` pill (replaces Free upgrade gate). |
| `38_stain_pro_complex_advisor.png` | `Vintage / fragile` + `+ Grease & oil` + `Run Offline Chemistry Plan` | Generates ordered multi-stain plan (`Grease & oil → Red wine on Cotton & denim`) & caution bullets. |
| `39_wardrobe_pro_seasonal.png` | `Seasonal Storage Checklist (0/5)` | Expands interactive 5-step wool storage checklist inside `GarmentCareCardRow`. |
| `40_wardrobe_pro_load_report.png` | `Load Checker` → `Select All` | Selects all 4 garments; renders `2 conflict(s) found — split into 3 sub-load(s).` + `Pin Load Summary to Widget`. |
| `41_wardrobe_pro_load_pinned.png` | `Pin Load Summary to Widget` | Updates Glance widget store and displays bottom confirmation `Pinned load plan to Home Widget.`. |

---

## 4. 13-Language Visual & RTL Audit (`26/26` Screenshots Verified)

Source: `ci-review-artifacts-47541596300/maestro-artifacts/i18n/` and `i18n_contact_sheet.png` (`26 tiles`), `0 FATAL EXCEPTION`s in `adb logcat`.

| Locale | Screenshots Verified | Translation & Domain Engine Verdict | Layout / RTL / Typography Verdict |
|---|---|---|---|
| `en` | `en_01_home.png`, `en_02_stain.png` | Complete baseline English (`LoomTag Lab`, `Stain & Symbol Lab`). | Clean alignment, crisp spacing, zero clipping. |
| `es` | `es_01_home.png`, `es_02_stain.png` | Full Spanish UI & stain triage (`Vino tinto en Algodón y denim`); `Suéter de lana merino` / `Denim Selvedge Crudo`. | Clean chip & badge wrapping; `Laboratorio Manchas y Símbolos` wraps cleanly inside hero. |
| `pt-BR` | `pt-BR_01_home.png`, `pt-BR_02_stain.png` | Full Portuguese (BR) UI & stain protocol (`Vinho tinto em Algodão e jeans`). | `SECAGEM NATURAL` and `Lavar à máquina 30 °C` fit cleanly after `StitchedCareBadge` fix. |
| `fr` | `fr_01_home.png`, `fr_02_stain.png` | Full French UI & stain protocol (`Vin rouge sur Coton et denim`). | `Épingler cette étape`, `SÉCHAGE NATUREL`, `Ne pas sécher en machine` fit without clipping. |
| `de` | `de_01_home.png`, `de_02_stain.png` | Full German UI & domain triage (`Rotwein auf Baumwolle & Denim`, `Roher Selvedge-Denim`). | Fixed `NATÜRLICHES TROCKNEN`, `Maschinenwäsche 30 °C`, and `Nicht im Trockner trocknen` render without truncation. |
| `it` | `it_01_home.png`, `it_02_stain.png` | Full Italian UI & stain protocol (`Vino rosso su Cotone e denim`). | Fixed `ASCIUGATURA NATURALE`, `Lavaggio in lavatrice 30 °C`, and segmented tabs fit cleanly. |
| `ja` | `ja_01_home.png`, `ja_02_stain.png` | Complete Japanese CJK UI & chemistry protocol (`綿・デニムの赤ワイン`, `漂白禁止`). | Clean CJK glyph metrics across badges, chips, and step cards. |
| `ko` | `ko_01_home.png`, `ko_02_stain.png` | Complete Korean Hangul UI & chemistry protocol (`면 & 데님의 레드 와인`, `기계 건조 금지`). | Clean Hangul wrapping & bottom bar alignment. |
| `zh-CN` | `zh-CN_01_home.png`, `zh-CN_02_stain.png` | Complete Simplified Chinese UI & chemistry protocol (`棉与牛仔上的红酒`). | Clean glyph spacing and compact badge layout. |
| `hi` | `hi_01_home.png`, `hi_02_stain.png` | Complete Devanagari UI & chemistry protocol (`सूती और डेनिम पर रेड वाइन`). | Devanagari matras render cleanly without vertical clipping in chips, badges, or nav tabs. |
| `id` | `id_01_home.png`, `id_02_stain.png` | Complete Indonesian UI & protocol (`Anggur merah pada Katun & denim`). | Long phrases (`PENGERINGAN ALAMI`, `Cuci mesin 30 °C`) wrap cleanly inside 2-column grid. |
| `tr` | `tr_01_home.png`, `tr_02_stain.png` | Complete Turkish UI & protocol (`Pamuk & denim üzerinde Kırmızı şarap`, `Ham Selvedge Denim`). | Clean diacritic rendering (`ş, ğ, ü, ö, ç, İ`) with zero overlap or clipping. |
| `ar` | `ar_01_home.png`, `ar_02_stain.png` | Complete Arabic UI & protocol (`نبيذ أحمر على قطن ودنيم`) with zero English leftovers. | Full RTL mirroring verified: top-bar bookmark, nav tabs (`الإعدادات` → `المسح`), caution banner, 2-column badges, and segmented toggle mirror cleanly. |

---

## 5. Final CI & Release Gate Summary

- **Stage 1 (`compile-check`, `3m31s`)**: `./gradlew spotlessCheck detekt lintFossDebug compileFossDebugKotlin compilePlayDebugKotlin testFossDebugUnitTest testPlayDebugUnitTest --no-daemon` — **PASSED**
- **Stage 2 (`release-and-maestro`, `17m18s`)**:
  - `./gradlew assembleFossRelease assemblePlayRelease assembleFossDebug --no-daemon` — **PASSED**
  - FOSS Dependency & Manifest Purity Check (zero Firebase/GMS/Billing/GoogleID/`INTERNET`) — **PASSED**
  - KVM API 33 Emulator + 4 Maestro Flows (`01`..`04`) + 13-Locale Sweep + Contact Sheets — **PASSED (`0` failures)**
