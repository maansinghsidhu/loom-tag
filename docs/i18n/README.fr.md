# LoomTag

> **Scanner hors ligne de symboles d'entretien du linge, lecteur de mélange de fibres, triage chimique des taches et vérificateur de lessive — zéro pub, zéro traceur, zéro inscription obligatoire.**

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LoomTag_(Play_Flavor)-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.loomtag)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.loomtag/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-0D9488?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.loomtag)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-121722?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-1D4ED8)](../../LICENSE)

**ID du paquet :** `io.appfactory.loomtag` · **Version :** `1.0.0` (`10000`) · **SDK :** `minSdk 26` / `targetSdk 35` · **Stack :** Kotlin, Jetpack Compose, Material 3, CameraX, Room, DataStore, Glance, Tesseract4Android / ML Kit

---

## Identité Visuelle et Savoir-Faire

LoomTag s'appuie sur un langage graphique **Textile Tissé Tactile & Laboratoire Utilitaire Épuré** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)) :

- **Surfaces Lin & Denim Indigo** : Lin écru (`#F4F1EA`) en mode clair et denim indigo profond (`#121722`) en mode sombre, relevés par du Bleu Cobalt Lessive (`#1D4ED8`), Menthe Fraîche (`#0D9488`) et Rouge Fer Corail (`#E11D48`).
- **Écussons d'Entretien Cousus** : Chaque symbole ISO 3758 / ASTM D5489 s'affiche dans une étiquette tissée à bordure pointillée avec typographie tabulaire `Bricolage Grotesque` + `Figtree`.
- **Correction par Molette Haptique** : Touchez n'importe quelle vignette décodée pour ouvrir une molette tactile et corriger les symboles incertains d'un geste.

---

## Fonctionnalités Gratuites et Pro

LoomTag propose gratuitement toutes les fonctions essentielles, des formules optionnelles LoomTag Pro (testables à tout moment via Développeur & Aperçu dans Paramètres) et une synchronisation cloud facultative dans l'édition Play.

### Gratuit
- **CameraX Macro en Direct + CLAHE + Torche** : Scan macro temps réel avec CameraX, torche, import photo, Banc Démo d'étiquettes et amélioration de contraste CLAHE pour les étiquettes délavées.
- **Décodeur Hors Ligne ISO 3758 / ASTM** : Segmentation classique des glyphes + fusion OCR avec **correction par molette en 1 geste** (Lavage, Blanchiment, Sèche-linge, Séchage naturel, Repassage, Entretien pro).
- **Glossaire Consultable des Symboles & Textiles** : Catalogue filtrable des symboles ISO 3758 / ASTM D5489 et fiches d'entretien des tissus.
- **Triage Interactif Tache × Textile + Actions de Minuteur** : 11 protocoles de taches × 6 familles textiles avec substituts aux produits interdits, limites de température, alertes « À ne jamais faire » et notifications persistantes (`LaundryNotificationActionReceiver`).
- **Jusqu'à 15 Fiches dans la Garde-robe Numérique** : Stockage local Room pour étiquettes décodées, notes et rappels de linge délicat épinglés.
- **Widget Glance Charge & SOS Taches (`LoomTagWidgetReceiver`)** : Widget d'accueil affichant la lessive épinglée et des raccourcis SOS Taches en 1 toucher.
- **Cible de Partage Android (`ACTION_SEND`) & Raccourcis Statiques** : Reçoit images `image/*` et textes `text/plain`, avec raccourcis d'appui long *Scanner étiquette*, *SOS Taches* et *Vérif. lessive*.

### Pro (Aperçu 100 % sur l'Appareil)
- **Analyseur Multi-Étiquettes & Fibres + Alertes Spéciales** : Extraction multilingue des pourcentages de fibres (Coton, Lin, Viscose/Modal/Lyocell, Laine, Cachemire, Soie, Polyester, Polyamide/Nylon, Élasthanne, Acrylique, Acétate) et détection d'avertissements spéciaux.
- **Vérificateur Intelligent de Lessive + Regroupement Auto + Épinglage Widget** : Détecte les conflits de température, essorage, javel et séchage, divise les piles incompatibles en lots sûrs et épingle le résumé au widget Glance.
- **Fiches Illimitées + Listes Saisonnières + Export/Sauvegarde Markdown (`.md`) & JSON (`.json`)** : Enregistrez un nombre illimité de vêtements, suivez le rangement saisonnier et exportez/importez en `.md` ou `.json`.
- **Conseiller Taches Complexes & Vêtements Vintage** : Triage 100 % hors ligne pour fibres mixtes et finitions fragiles (dentelle, paillettes, cuir, perles, vintage), plus assistance optionnelle BYOK Gemini dans la variante `play`.

---

## Garantie de Confidentialité et Sauvegarde Cloud

| Garantie | Comportement de LoomTag |
| :--- | :--- |
| **Accès Réseau (`foss`)** | **Aucune permission `INTERNET`** dans la variante open-source `foss` — hors ligne par manifeste |
| **Accès Réseau (`play`)** | Firebase Auth isolé et sauvegarde Firestore `loom-tag` (strictement optionnels via Paramètres avec suppression de compte intégrée) |
| **Exécution Hors Ligne** | Pipeline vision CLAHE, OCR, décodage ISO, lecture de fibres et triage des taches **100 % sur l'appareil** |
| **Publicités & Traceurs** | **Zéro publicité, zéro SDK publicitaire, zéro analytique, zéro télémétrie** |
| **Mur de Compte / Connexion** | **Aucune inscription obligatoire** — ouverture directe sur le banc de scan |
| **Propriété des Données** | Garde-robe, historique et préférences restent dans Room / DataStore sous `foss` (Google Sign-In et BYOK Gemini optionnels uniquement dans Paramètres `play`) |

---

## Build Reproductible et Provenance du Modèle OCR

Pour les vérificateurs F-Droid / IzzyOnDroid :

- **Modèle OCR (`app/src/foss/assets/tessdata/eng.traineddata`)** : Modèle anglais non modifié issu du dépôt officiel [`tessdata_fast`](https://github.com/tesseract-ocr/tessdata_fast) de Tesseract, sous **Apache License 2.0**, taille exacte **4 113 088 octets**.
- **Hygiène de Build** : `dependenciesInfo` (`includeInApk = false`, `includeInBundle = false`) désactivé et `traineddata` déclaré dans `androidResources.noCompress`.

---

## Compiler depuis les Sources et Licence

Sous licence **Apache License 2.0** ([`LICENSE`](../../LICENSE)). Les polices incluses (`Bricolage Grotesque`, `Figtree`) sont sous licence SIL OFL 1.1. Requiert **JDK 17** et **Android SDK 35**.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Pour générer l'APK open-source reproductible :

```bash
./gradlew assembleFossRelease
```
