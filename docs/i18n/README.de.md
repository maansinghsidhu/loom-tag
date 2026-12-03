# LoomTag

> **Offline-Scanner für Wäschepflegesymbole, Faseranteil-Reader, Fleckenchemie-Triage & Waschladungs-Prüfer — keine Werbung, keine Tracker, kein Registrierungszwang.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LoomTag_(Play_Flavor)-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.loomtag)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.loomtag/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-0D9488?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.loomtag)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-121722?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-1D4ED8)](../../LICENSE)

**Paket-ID:** `io.appfactory.loomtag` · **Version:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, CameraX, Room, DataStore, Glance, Tesseract4Android / ML Kit

---

## Visuelle Identität & Handwerk

LoomTag folgt einer klaren **Taktilen Webtextil- & Utility-Labor**-Designsprache ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **Leinen- & Indigo-Denim-Oberflächen**: Ungebleichtes Leinen (`#F4F1EA`) im hellen Modus und tiefes Indigo-Denim (`#121722`) im dunklen Modus, akzentuiert durch Waschmittel-Kobalt (`#1D4ED8`), Frische Minze (`#0D9488`) und Bügeleisen-Korallrot (`#E11D48`).
- **Vernähte Pflegeabzeichen**: Jedes ISO 3758 / ASTM D5489-Symbol erscheint auf einer gewebten Etikettenkachel mit gestrichelter Naht und tabellarischer `Bricolage Grotesque` + `Figtree`-Typografie.
- **Drehrad-Korrektur**: Tippe auf jede erkannte Symbolkachel, um ein haptisches Drehrad zu öffnen und unsichere Zeichen mit einem Wisch anzupassen.

---

## Kostenlose & Pro-Funktionen

LoomTag bietet alle Kernfunktionen kostenlos, optionale LoomTag-Pro-Pläne (jederzeit testbar über Entwickler & Vorschau in den Einstellungen) und streng optionale Cloud-Synchronisation in der Play-Edition.

### Kostenlos
- **Live-Makro-CameraX + CLAHE + Taschenlampe**: Echtzeit-Makro-Scan mit CameraX, Taschenlampe, Fotoimport, Demo-Pflegeetiketten-Werkbank und CLAHE-Kontrastanhebung für verblasste Etiketten.
- **Offline-ISO 3758 / ASTM-Symboldecoder**: Klassische Glyphen-Segmentierung + OCR-Textfusion mit **1-Tipp-Drehrad-Korrektur** für Waschen, Bleichen, Trockner, Naturtrocknen, Bügeln und Profireinigung.
- **Durchsuchbares Symbol- & Stoffglossar**: Filterbarer Katalog aller ISO 3758 / ASTM D5489-Symbole und Stoff-Waschprofile.
- **Interaktive Fleck × Stoff-Triage + Timer-Benachrichtigungen**: 11 Fleckenprotokolle × 6 Stofffamilien mit Ersatzmitteln für verbotene Reiniger, Temperaturlimits, „Nie tun“-Warnungen und dauerhaften Benachrichtigungs-Timern (`LaundryNotificationActionReceiver`).
- **Bis zu 15 Karten im Digitalen Kleiderschrank**: Lokale Room-Speicherung für erkannte Etiketten, Notizen und angepinnte Feinwäsche-Hinweise.
- **Glance-Widget für Waschladung & Flecken-SOS (`LoomTagWidgetReceiver`)**: Startbildschirm-Widget mit angepinntern Waschstatus und 1-Tipp-Flecken-SOS-Kurzbefehlen.
- **Android Share-Target (`ACTION_SEND`) & Statische App-Verknüpfungen**: Empfängt geteilte `image/*`-Fotos und `text/plain`-Pflegetexte sowie Schnellaktionen für *Etikett scannen*, *Flecken-SOS* und *Ladung prüfen*.

### Pro (100 % On-Device-Vorschau)
- **Multi-Etiketten- & Faseranteil-Parser + Sonderwarnungen**: Mehrsprachige Erkennung von Faserprozenten (Baumwolle, Leinen, Viskose/Modal/Lyocell, Wolle, Kaschmir, Seide, Polyester, Polyamid/Nylon, Elastan, Acryl, Acetat) und speziellen Warnhinweisen.
- **Smart Laundry Load Checker + Auto-Aufteilung + Widget-Pin**: Erkennt Temperatur-, Schleuder-, Bleich- und Trocknerkonflikte, teilt unverträgliche Stapel in sichere Teilladungen und pinnt die Übersicht ans Glance-Widget.
- **Unbegrenzte Karten + Saison-Checklisten + Markdown (`.md`) & JSON (`.json`) Export/Backup**: Speichere unbegrenzt Kleidungsstücke, pflege Saison-Checklisten und exportiere/importiere als `.md` oder `.json`.
- **Ratgeber für komplexe Flecken & Vintage-Teile**: 100 % Offline-Triage für Mischfasern und empfindliche Verzierungen (Spitze, Pailletten, Leder, Perlen, Vintage) sowie optionale BYOK-Gemini-Hilfe in der `play`-Variante.

---

## Datenschutzgarantie & Cloud-Backup

| Garantie | Verhalten von LoomTag |
| :--- | :--- |
| **Netzwerkzugriff (`foss`)** | **Keine `INTERNET`-Berechtigung** in der Open-Source-Variante `foss` — offline per Manifest |
| **Netzwerkzugriff (`play`)** | Isoliertes Firebase Auth & benannte Firestore-Datenbank `loom-tag` (streng optional via Einstellungen mit In-App-Kontolöschung) |
| **Offline-Ausführung** | **100 % On-Device**: CLAHE-Bildpipeline, OCR, ISO-Dekodierung, Faseranalyse & Fleckentriage |
| **Werbung & Tracker** | **Keine Werbung, keine Werbe-SDKs, keine Analytik, keine Telemetrie** |
| **Konto- & Login-Zwang** | **Keine Pflichtanmeldung** — startet direkt auf der Scan-Werkbank |
| **Dateneigentum** | Kleiderschrank, Scanverlauf und Präferenzen bleiben in `foss` lokal in Room / DataStore (Google Sign-In & BYOK Gemini optional nur in `play`-Einstellungen) |

---

## Reproduzierbarer Build & OCR-Modellherkunft

Für F-Droid- / IzzyOnDroid-Prüfer reproduzierbarer Builds:

- **OCR-Modell (`app/src/foss/assets/tessdata/eng.traineddata`)**: Unverändertes englisches Sprachmodell aus Tesseracts offiziellem [`tessdata_fast`](https://github.com/tesseract-ocr/tessdata_fast)-Repository, lizenziert unter **Apache License 2.0**, exakte Dateigröße **4.113.088 Bytes**.
- **Build-Hygiene**: `dependenciesInfo` (`includeInApk = false`, `includeInBundle = false`) ist deaktiviert und `traineddata` steht in `androidResources.noCompress`.

---

## Aus dem Quellcode bauen & Lizenz

Lizenziert unter der **Apache License 2.0** ([`LICENSE`](../../LICENSE)). Gebündelte Schriftarten (`Bricolage Grotesque`, `Figtree`) stehen unter SIL OFL 1.1. Erfordert **JDK 17** und **Android SDK 35**.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Um das reproduzierbare Open-Source-Release-APK zu bauen:

```bash
./gradlew assembleFossRelease
```
