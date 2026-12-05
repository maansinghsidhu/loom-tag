# LoomTag — Complete Button, Control & Feature Audit Matrix

**App**: LoomTag (`io.appfactory.loomtag` FOSS / `com.loomtag` Play)  
**Stack**: Native Kotlin + Jetpack Compose + Material 3 (`foss` & `play` dual flavors)  
**Audit Date**: 2026-12-05

---

## 1. Global Navigation & Native Android Superpowers

| Surface | Control / Entry | Expected Real Function | Current Code Status |
|---|---|---|---|
| **Bottom NavigationBar / NavigationRail** | `Scan` tab | Navigates single-top to `ScanScreen` preserving state | **Real & Wired** (`AppRoot.kt`) |
| **Bottom NavigationBar / NavigationRail** | `Stain SOS` tab | Navigates single-top to `StainScreen` preserving state | **Real & Wired** (`AppRoot.kt`) |
| **Bottom NavigationBar / NavigationRail** | `Wardrobe` tab | Navigates single-top to `WardrobeScreen` preserving state | **Real & Wired** (`AppRoot.kt`) |
| **Bottom NavigationBar / NavigationRail** | `Settings` tab | Navigates single-top to `SettingsScreen` preserving state | **Real & Wired** (`AppRoot.kt`) |
| **Glance Home Widget (`LoomTagWidget`)** | Status Card (`No load planned yet` / summary) | Launches `MainActivity` directly into `Wardrobe -> Load Checker` | **Real & Wired** (`LoomTagWidget.kt`) |
| **Glance Home Widget (`LoomTagWidget`)** | `Scan` pill | Launches `MainActivity` into `ScanScreen` | **Real & Wired** (`LoomTagWidget.kt`) |
| **Glance Home Widget (`LoomTagWidget`)** | `Wine` / `Grease` / `Blood` pills | Launches `MainActivity` into `StainScreen` with matching `StainType` selected | **Real & Wired** (`LoomTagWidget.kt`) |
| **App Shortcuts (`shortcuts.xml`)** | `Scan tag` / `Stain SOS` / `Load check` | Launches directly into target route via `EXTRA_LAUNCH_MODE` | **Real & Wired** (`shortcuts.xml`, `MainActivity.kt`) |
| **Share Target (`ACTION_SEND`)** | Share `image/*` or `text/plain` into LoomTag | Opens `ScanScreen` and runs real OCR + vision fusion or `CareTextDecoder` | **Real & Wired** (`MainActivity.kt`, `AppRoot.kt`) |
| **Notification Actions (`LaundryNotifications`)** | `Next step` / `Finish` / `Done` | Advances or cancels ongoing stain timer in DataStore & updates notification | **Fixed (i18n)**: Now resolves localized step title & detail via `LocalizedText.resolve(context)` |

---

## 2. Scan Screen (`ScanScreen.kt`)

| Control / Element | Type | Expected Real Function | Current Code Status |
|---|---|---|---|
| Top-bar Bookmark+ (`Save care card`) | `IconButton` | Opens `SaveGarmentDialog` | **Real & Wired** |
| Contrast / CLAHE Toggle | `IconToggleButton` | Toggles `claheEnabled` in preferences & re-renders enhanced care tag contrast | **Real & Wired** |
| Torch Toggle (live camera) | `IconToggleButton` | Enables/disables CameraX torch | **Real & Wired** |
| Freeze / Resume Frame (live camera) | `IconButton` | Freezes/resumes live frame analyzer | **Real & Wired** |
| `Macro Camera` / `Demo Bench` | `OutlinedButton` | Requests `CAMERA` permission if needed, or switches between live CameraX preview and Demo Bench (resets `isCameraUnavailable` on retry) | **Fixed**: Resets `isCameraUnavailable = false` on `SetDemoBench(false)` |
| `Photo` | `OutlinedButton` | Launches system `PickVisualMedia` photo picker & runs real OCR + vision pipeline | **Real & Wired** |
| `Tag Text` | `OutlinedButton` | Opens `PasteCareTextDialog` | **Real & Wired** |
| `PasteCareTextDialog` → `Decode` | `Button` | Runs `CareTextDecoder` + `FiberBlendParser`, updates all 6 ISO slots & text preview card | **Real & Wired** |
| `PasteCareTextDialog` → `Cancel` | `TextButton` | Dismisses dialog without changes | **Real & Wired** |
| Demo Preset Chips (4 presets: Merino, Denim, Linen, Silk) | `FilterChip` (`LazyRow`) | Loads preset synthetic tag + OCR text, runs `VisionFusion.analyze` & updates clarity + slots | **Real & Wired** |
| 6 ISO Care Slot Badges (`WASH`, `BLEACH`, `TUMBLE DRY`, `NATURAL DRY`, `IRON`, `PROFESSIONAL CARE`) | `StitchedCareBadge` | Opens `TumblerCorrectionSheet` for that category | **Real & Wired** |
| `TumblerCorrectionSheet` → Symbol Tiles | `TumblerDialTile` (`LazyRow`) | Previews symbol title & description + haptic click | **Real & Wired** |
| `TumblerCorrectionSheet` → `Clear Slot` | `OutlinedButton` | Clears slot symbol (`null`) and dismisses sheet | **Real & Wired** |
| `TumblerCorrectionSheet` → `Lock Symbol` | `Button` | Persists selected symbol with `SlotSource.MANUAL` badge & updates Safety Verdict | **Real & Wired** |
| `ProPreviewBanner` (Free tier) | Clickable `Surface` | Navigates to `SubscriptionScreen` (`Plans & Pro Features`) | **Real & Wired** |
| Fiber Blend & Tag Warnings (Pro tier) | `Surface` | Shows parsed fiber percentages & localized tag warnings | **Fixed (i18n)**: Warnings mapped via `localizedCareWarning()` across all 13 locales |
| `Save Care Card to Wardrobe (N)` | `Button` | Opens `SaveGarmentDialog` | **Real & Wired** |
| `SaveGarmentDialog` → Name / Category / 6 Cycle Chips / `Pin delicate alert to Widget` Checkbox / `Save Card` / `Cancel` | Dialog controls | Saves `GarmentCard` to Room DB (enforces 15-card Free limit), refreshes Glance widget, shows confirmation banner | **Real & Wired** |

---

## 3. Stain SOS & Symbol Glossary Screen (`StainScreen.kt`)

| Control / Element | Type | Expected Real Function | Current Code Status |
|---|---|---|---|
| `Stain SOS` / `Symbol Glossary` | `SingleChoiceSegmentedButtonRow` | Switches between Stain Triage and ISO Symbol Glossary tabs | **Fixed (UI)**: `maxLines = 2` prevents ellipsis clipping on long locales |
| 11 Stain Type Chips (`Red wine` … `Tomato sauce`) | `FilterChip` (`LazyRow`) | Updates `selectedStain` & recomputes `StainTriageEngine.triage` protocol | **Real & Wired** |
| 6 Fabric Type Chips (`Cotton & denim` … `Silk`) | `FilterChip` (`FlowRow`) | Updates `selectedFabric` & applies protein/delicate substitutions & temp caps | **Real & Wired** |
| Protocol Summary & Step Cards | Cards | Shows localized chemistry note, never-do warnings, and ordered steps | **Fixed (i18n)**: `StainTriageEngine` now emits `LocalizedText` for all titles, steps, cautions, chemistry notes & never-do rules across all 13 locales |
| `Pin Step Alert` / `Active in Notification` | `OutlinedButton` | Requests `POST_NOTIFICATIONS` if needed on API 33+, posts ongoing timer notification & highlights step | **Fixed (i18n)**: Notification displays localized step text |
| `Done` (when step timer active) | `OutlinedButton` | Clears timer preference & cancels notification | **Real & Wired** |
| `ProPreviewBanner` (Free tier) | Clickable `Surface` | Navigates to `SubscriptionScreen` | **Real & Wired** |
| Complex Advisor → 5 Trim Chips (`Vintage` … `Raw indigo`) | `FilterChip` (`LazyRow`) | Toggles `TrimFlag`s in state | **Real & Wired** |
| Complex Advisor → 4 Secondary Stain Chips + 4 Secondary Fiber Chips | `FilterChip` (`FlowRow`) | Selects secondary stain & blend fiber | **Real & Wired** |
| Complex Advisor → `Run Offline Chemistry Plan` | `Button` | Runs `ComplexStainAdvisor.advise` and displays ordered multi-stain plan & warnings | **Fixed (i18n)**: `ComplexStainAdvisor` emits `LocalizedText` across all 13 locales |
| Complex Advisor → `Ask Personal Gemini` (Play + BYOK key) | `OutlinedButton` | Calls user's BYOK Gemini endpoint and displays result/error | **Real & Wired** |
| Symbol Glossary → Search Field | `OutlinedTextField` | Filters ISO symbols & fabric care guides live | **Fixed (i18n)**: Matches localized symbol titles, descriptions & fiber names in all 13 locales |
| Symbol Glossary → 6 Category Filter Chips | `FilterChip` (`LazyRow`) | Toggles category filter on ISO symbol list | **Real & Wired** |

---

## 4. Digital Wardrobe Screen (`WardrobeScreen.kt`)

| Control / Element | Type | Expected Real Function | Current Code Status |
|---|---|---|---|
| `Closet Cards` / `Load Checker` | `SingleChoiceSegmentedButtonRow` | Switches between Closet list and Load Compatibility Checker | **Fixed (UI)**: `maxLines = 2` prevents ellipsis clipping |
| Empty State → `Scan Tag` | `Button` | Navigates back to `ScanScreen` | **Real & Wired** |
| Empty State → `Load 4 Samples` | `OutlinedButton` | Seeds 4 sample garments into Room DB & shows banner | **Real & Wired** |
| Closet Search Field | `OutlinedTextField` | Filters garments by name, category, or fiber | **Fixed (i18n)**: Matches localized fiber names in all 13 locales |
| 6 Cycle Filter Chips (`Everyday 40°C` … `Dry Clean`) | `FilterChip` (`LazyRow`) | Toggles cycle filter | **Real & Wired** |
| `Export Backup` | `OutlinedButton` | Writes `loomtag-wardrobe-backup.json` to cache & opens Android share sheet | **Real & Wired** |
| `Import Backup` | `OutlinedButton` | Opens `ImportBackupDialog` (`Paste backup text` + `Import` + `Cancel`) & imports JSON into Room | **Real & Wired** |
| `Care Sheet` (Pro tier) | `OutlinedButton` | Writes `loomtag-wardrobe-care.md` & opens Android share sheet | **Real & Wired** |
| Garment Card → Pin Delicate (`Bookmark`) | `IconButton` | Toggles `isPinnedDelicate` in Room & refreshes Home Widget | **Real & Wired** |
| Garment Card → Delete (`DeleteOutline`) | `IconButton` | Opens `Remove Garment?` confirmation dialog (`Remove` / `Cancel`) | **Real & Wired** |
| Delete Banner → `Undo` | `TextButton` | Restores last deleted garment back into Room DB | **Real & Wired** |
| Garment Card → `Seasonal Storage Checklist (x/5)` (Pro tier) | `TextButton` + 5 `Checkbox` rows | Expands 5 seasonal storage tasks and persists checked state in Room | **Real & Wired** |
| `ProPreviewBanner` (Free tier) | Clickable `Surface` | Navigates to `SubscriptionScreen` | **Real & Wired** |
| Load Checker → `Select All` / `Clear` | `TextButton` | Selects up to 6 garments or clears selection | **Real & Wired** |
| Load Checker → Garment Checkboxes | `LoadGarmentSelectionRow` | Toggles garment in load compatibility analysis | **Real & Wired** |
| Load Checker → `Pin Load Summary to Widget` | `OutlinedButton` | Persists localized summary in DataStore, refreshes Glance widget & shows banner | **Fixed (i18n)**: `LoadCompatibilityEngine` emits `LocalizedText` & widget pins localized summary |

---

## 5. Settings Screen (`SettingsScreen.kt` & `SettingsSectionCards.kt`)

| Control / Element | Type | Expected Real Function | Current Code Status |
|---|---|---|---|
| `Set Local Closet Label` (FOSS) / `Sign In / Create Account` (Play) | `Button` | Navigates to `AuthScreen` | **Real & Wired** |
| Signed-In Card → `Sync Now` (Play) | `Button` | Syncs Room wardrobe & preferences with Firestore | **Real & Wired** |
| Signed-In Card → `Log Out` | `OutlinedButton` | Opens `LogoutConfirmDialog` (`Log Out` / `Cancel`) and clears session safely | **Real & Wired** |
| Signed-In Card → `Delete Account` (Play) | `TextButton` | Opens 2-step `DeleteAccountTwoStepDialog` + `ReauthBeforeDeleteDialog` if needed | **Real & Wired** |
| Signed-In Card (FOSS Local Profile) | Display card | Displays local profile name, local note & provider | **Fixed (i18n)**: Localizes `"Local Profile"` & `"Stored on this device only"` |
| `Manage Plan & Compare Features` | `OutlinedButton` | Navigates to `SubscriptionScreen` | **Real & Wired** |
| Theme Chips (`Follow System`, `Unbleached Linen`, `Indigo Denim`) | `FilterChip` (`FlowRow`) | Persists `ThemePreference` & switches light/dark theme immediately | **Real & Wired** |
| `Material You Dynamic Color` | `Switch` row | Persists `useDynamicColor` & applies dynamic palette on Android 12+ | **Real & Wired** |
| `Tumbler-Click Haptics` | `Switch` row | Persists `hapticsEnabled` | **Real & Wired** |
| `High-Contrast Label Boost` | `Switch` row | Persists `claheEnabled` | **Real & Wired** |
| `Show Temperatures in Fahrenheit (°F)` | `Switch` row | Persists `useFahrenheit` & updates Glossary fabric cards | **Real & Wired** |
| `Language` Card (`Choose Language` → `Cancel` / 14 radio options) | Clickable `Surface` + `AlertDialog` | Applies per-app locale via `LocaleManager` (API 33+) or `AppCompat`/recreate | **Fixed (UI)**: Added trailing padding to prevent crowding on long locale names |
| `Personal Gemini API Key` (Play) → Field, Eye Toggle, `Save Locally`, `Clear` | Card controls | Saves/clears BYOK key locally in DataStore | **Real & Wired** |
| `Export Backup` / `Import Backup` / `Clear Cache` | `OutlinedButton`s | Exports JSON, opens `SettingsImportBackupDialog`, or opens `ClearCacheConfirmDialog` & clears `cacheDir/exports` | **Real & Wired** |
| `Privacy Policy` / `Terms of Service` / `Licenses` | `TextButton`s | Opens `LegalInfoSheet` `ModalBottomSheet` with `Close` button | **Real & Wired** |
| `Rate App` / `Share LoomTag` / `Send Feedback` | `OutlinedButton`s | Opens F-Droid/Play listing (now uses `${BuildConfig.APPLICATION_ID}`), system share chooser, or GitHub Issues | **Fixed**: Uses `${BuildConfig.APPLICATION_ID}` instead of hardcoded `io.appfactory.loomtag` |
| `Developer & Preview` → Expand row & `Free Tier Active` / `Pro Preview Active` switch | Collapsible card + `Switch` | Toggles `AppTier.FREE` ↔ `AppTier.PRO` across all screens | **Real & Wired** |

---

## 6. Auth Screen (`AuthScreen.kt`) & Plans Screen (`SubscriptionScreen.kt`)

| Screen | Control / Element | Expected Real Function | Current Code Status |
|---|---|---|---|
| **AuthScreen** | TopBar `Back` (`IconButton`) & `Skip` (`TextButton`) | Pops back to `SettingsScreen` | **Real & Wired** |
| **AuthScreen (FOSS)** | `Local Closet Label` field, `Save Label`, `Continue Offline` | Saves local profile label or returns offline | **Real & Wired** |
| **AuthScreen (Play)** | `Continue with Google` | Runs Credential Manager + Firebase Auth (or Preview fallback when unprovisioned) | **Real & Wired** |
| **AuthScreen (Play)** | `Sign In` / `Create Account` segmented buttons, Display Name, Email, Password, Eye toggle, `Forgot Password?` dialog, Submit, `Continue Offline (Not Now)` | Validates credentials, authenticates, or sends password reset | **Fixed (UI)**: `maxLines = 2` on segmented buttons |
| **SubscriptionScreen** | TopBar `Back` (`IconButton`) | Pops back to caller screen | **Real & Wired** |
| **SubscriptionScreen** | `Monthly` / `Yearly` / `Lifetime` plan rows | Selects `BillingPlan` radio option | **Real & Wired** |
| **SubscriptionScreen** | `Unlock LoomTag Pro` / `Switch Active Preview` | Activates Pro preview & persists selected plan + shows localized banner | **Fixed (i18n)**: Banner now resolves via `LocalizedText` |
| **SubscriptionScreen** | `Restore Purchases` | Refreshes entitlements & shows localized status banner | **Fixed (i18n)**: Banner now resolves via `LocalizedText` |
| **SubscriptionScreen** | `Manage Subscription` (Play only) | Opens Google Play subscriptions page for `${BuildConfig.APPLICATION_ID}` | **Fixed**: Uses `${BuildConfig.APPLICATION_ID}` |
| **SubscriptionScreen** | `Privacy Policy` / `Terms of Service` | Opens `LegalInfoSheet` | **Real & Wired** |
