# LoomTag

> **Scanner offline di simboli di lavaggio, lettore di composizione fibre, triage chimico delle macchie e controllo carico bucato — zero pubblicità, zero traccianti, nessuna registrazione obbligatoria.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LoomTag_(Play_Flavor)-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.loomtag)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.loomtag/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-0D9488?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.loomtag)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-121722?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-1D4ED8)](../../LICENSE)

**ID pacchetto:** `io.appfactory.loomtag` · **Versione:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, CameraX, Room, DataStore, Glance, Tesseract4Android / ML Kit

---

## Identità Visiva e Cura Costruttiva

LoomTag adotta un linguaggio di design **Tessile Intessuto Tattile & Laboratorio Utilità Pulito** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **Superfici Lino e Denim Indaco**: Lino grezzo (`#F4F1EA`) in modalità chiara e denim indaco profondo (`#121722`) in modalità scura, con accenti Blu Cobalto Detersivo (`#1D4ED8`), Menta Fresca (`#0D9488`) e Rosso Ferro Corallo (`#E11D48`).
- **Targhette di Cura Cucite**: Ogni simbolo ISO 3758 / ASTM D5489 appare in una tessera di etichetta tessuta con cucitura tratteggiata e tipografia tabellare `Bricolage Grotesque` + `Figtree`.
- **Correzione a Tamburo**: Tocca qualsiasi tessera decodificata per aprire il selettore aptico e correggere simboli incerti con uno scorrimento.

---

## Funzioni Gratuite e Pro

LoomTag offre tutte le funzioni principali gratuitamente, piani opzionali LoomTag Pro (testabili in qualsiasi momento da Sviluppatore e Anteprima in Impostazioni) e sincronizzazione cloud strettamente facoltativa nell'edizione Play.

### Gratis
- **CameraX Macro Live + CLAHE + Torcia**: Scansione macro CameraX in tempo reale con torcia, importazione foto, Banco Demo Etichette e miglioramento contrasto CLAHE per etichette sbiadite.
- **Decodificatore Offline ISO 3758 / ASTM**: Segmentazione classica della riga di glifi + fusione OCR con **correzione a tamburo in 1 tocco** per Lavaggio, Candeggio, Asciugatrice, Asciugatura Naturale, Stiro e Cura Professionale.
- **Glossario Ricercabile di Simboli e Tessuti**: Catalogo filtrabile dei simboli ISO 3758 / ASTM D5489 e profili di lavaggio dei tessuti.
- **Triage Interattivo Macchia × Tessuto + Azioni Timer**: 11 protocolli macchia × 6 famiglie tessili con sostituti ai prodotti vietati, limiti di temperatura, avvisi «Mai fare» e notifiche timer persistenti (`LaundryNotificationActionReceiver`).
- **Fino a 15 Schede nel Guardaroba Digitale**: Archiviazione locale Room per etichette decodificate, note e avvisi per delicati fissati.
- **Widget Glance Carico Bucato & SOS Macchie (`LoomTagWidgetReceiver`)**: Widget sulla schermata Home con riepilogo fissato e scorciatoie SOS Macchie in 1 tocco.
- **Target Share Android (`ACTION_SEND`) & Scorciatoie Statiche**: Riceve foto `image/*` e testo `text/plain`, oltre alle scorciatoie rapide *Scansiona etichetta*, *SOS Macchie* e *Controlla carico*.

### Pro (Anteprima 100% su Dispositivo)
- **Analizzatore Multi-Etichetta & Fibre + Avvisi Speciali**: Estrazione multilingua delle percentuali di fibre (Cotone, Lino, Viscosa/Modal/Lyocell, Lana, Cashmere, Seta, Poliestere, Poliammide/Nylon, Elastan, Acrilico, Acetato) e rilevazione di avvertenze speciali.
- **Controllo Intelligente del Carico + Suddivisione Auto + Fissa sul Widget**: Rileva conflitti di temperatura, centrifuga, candeggina e asciugatura, suddivide capi incompatibili in carichi sicuri e fissa il riepilogo nel widget Glance.
- **Schede Illimitate + Checklist Cambio Stagione + Esportazione/Backup Markdown (`.md`) e JSON (`.json`)**: Salva capi illimitati, gestisci le checklist stagionali ed esporta/importa in `.md` o `.json`.
- **Consulente Macchie Complesse & Capi Vintage**: Triage 100% offline per fibre miste e finiture fragili (pizzo, paillettes, pelle, perline, vintage), più supporto opzionale BYOK Gemini nella variante `play`.

---

## Garanzia di Privacy e Backup Cloud

| Garanzia | Comportamento di LoomTag |
| :--- | :--- |
| **Accesso alla Rete (`foss`)** | **Zero permessi `INTERNET`** nella variante open-source `foss` — offline per manifesto |
| **Accesso alla Rete (`play`)** | Firebase Auth isolato e backup Firestore `loom-tag` (strettamente facoltativi in Impostazioni con eliminazione account in-app) |
| **Esecuzione Offline** | Pipeline CLAHE, OCR, decodifica ISO, analisi fibre e triage macchie **100% sul dispositivo** |
| **Pubblicità e Traccianti** | **Zero pubblicità, zero SDK pubblicitari, zero analitica, zero telemetria** |
| **Muro Account / Accesso** | **Nessuna registrazione obbligatoria** — apre direttamente sul banco di scansione |
| **Proprietà dei Dati** | Guardaroba, cronologia e preferenze restano in Room / DataStore in `foss` (Google Sign-In e BYOK Gemini opzionali solo in Impostazioni `play`) |

---

## Build Riproducibile e Provenienza Modello OCR

Per i revisori F-Droid / IzzyOnDroid di build riproducibili:

- **Modello OCR (`app/src/foss/assets/tessdata/eng.traineddata`)**: Modello inglese non modificato dal repository ufficiale [`tessdata_fast`](https://github.com/tesseract-ocr/tessdata_fast) di Tesseract, sotto **Apache License 2.0**, dimensione esatta **4.113.088 byte**.
- **Igiene di Build**: `dependenciesInfo` (`includeInApk = false`, `includeInBundle = false`) disabilitato e `traineddata` elencato in `androidResources.noCompress`.

---

## Compilazione da Sorgente e Licenza

Rilasciato sotto **Apache License 2.0** ([`LICENSE`](../../LICENSE)). I font inclusi (`Bricolage Grotesque`, `Figtree`) sono sotto licenza SIL OFL 1.1. Richiede **JDK 17** e **Android SDK 35**.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Per compilare l'APK open-source riproducibile:

```bash
./gradlew assembleFossRelease
```
