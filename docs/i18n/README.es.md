# LoomTag

> **Escáner sin conexión de símbolos de lavado, lector de mezcla de fibras, triaje químico de manchas y comprobador de carga de colada — cero anuncios, cero rastreadores, cero registro obligatorio.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LoomTag_(Play_Flavor)-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.loomtag)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.loomtag/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-0D9488?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.loomtag)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-121722?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-1D4ED8)](../../LICENSE)

**ID de paquete:** `io.appfactory.loomtag` · **Versión:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, CameraX, Room, DataStore, Glance, Tesseract4Android / ML Kit

---

## Identidad Visual y Artesanía

LoomTag está construido en torno a un lenguaje de diseño **Textil Tejido Táctil y Laboratorio de Utilidad Limpia** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **Superficies Lino y Denim Índigo**: Lino sin blanquear (`#F4F1EA`) en modo claro y denim índigo profundo (`#121722`) en modo oscuro, acentuados con Azul Cobalto Detergente (`#1D4ED8`), Menta Fresca (`#0D9488`) y Rojo Plancha Coral (`#E11D48`).
- **Insignias Cosidas de Cuidado**: Cada símbolo ISO 3758 / ASTM D5489 se muestra dentro de una ficha de etiqueta tejida con borde punteado cosido y tipografía tabular `Bricolage Grotesque` + `Figtree`.
- **Corrección por Dial Giratorio**: Toca cualquier ficha de símbolo decodificado para abrir un selector giratorio háptico y ajustar glifos dudosos en un deslizamiento.

---

## Funciones Gratuitas y Pro

LoomTag ofrece funciones principales completas gratis, planes opcionales LoomTag Pro (probables en cualquier momento mediante Desarrollador y Vista previa en Ajustes) y sincronización opcional en la nube en la edición Play.

### Gratis
- **CameraX Macro en Vivo + CLAHE + Linterna**: Escaneo macro con CameraX en tiempo real, linterna, importación de fotos, banco de pruebas de etiquetas y mejora de contraste CLAHE para etiquetas desgastadas.
- **Decodificador ISO 3758 / ASTM sin conexión**: Segmentación clásica de filas de glifos + fusión OCR con **corrección por dial de 1 toque** para Lavado, Lejía, Secadora, Secado Natural, Plancha y Cuidado Profesional.
- **Glosario Buscable de Símbolos y Tejidos**: Catálogo filtrable de símbolos ISO 3758 / ASTM D5489 y perfiles de lavado de tejidos.
- **Triaje Interactivo Mancha × Tejido + Acciones de Temporizador**: 11 protocolos de manchas × 6 familias de tejidos con sustitutos prohibidos, límites de temperatura, alertas de «Nunca hacer» y notificaciones persistentes (`LaundryNotificationActionReceiver`).
- **Hasta 15 Tarjetas en Armario Digital**: Almacenamiento local Room para etiquetas decodificadas, notas e insignias delicadas fijadas.
- **Widget Glance de Carga y Manchas SOS (`LoomTagWidgetReceiver`)**: Widget de inicio con estado de carga fijado y accesos directos de 1 toque a Manchas SOS.
- **Destino Share de Android (`ACTION_SEND`) y Accesos Directos Estáticos**: Acepta fotos `image/*` y textos `text/plain` compartidos, más accesos directos de pulsación larga para *Escanear etiqueta*, *Manchas SOS* y *Comprobar carga*.

### Pro (Vista Previa 100 % en el Dispositivo)
- **Analizador Multi-Etiqueta y Mezcla de Fibras + Advertencias Especiales**: Extracción multilingüe de porcentajes de fibras (Algodón, Lino, Viscosa/Modal/Lyocell, Lana, Cachemira, Seda, Poliéster, Poliamida/Nylon, Elastano, Acrílico, Acetato) y detección de avisos especiales.
- **Comprobador Inteligente de Carga + Agrupación Automática + Fijar Resumen al Widget**: Detecta conflictos de temperatura, agitación, lejía y secado, divide prendas incompatibles en subcargas seguras y fija el resumen en el widget Glance.
- **Tarjetas Ilimitadas + Listas Estacionales + Exportación/Respaldo Markdown (`.md`) y JSON (`.json`)**: Guarda prendas ilimitadas, gestiona listas de almacenamiento estacional y exporta/importa en `.md` o `.json`.
- **Asesor de Manchas Complejas y Prendas Vintage**: Triaje 100 % sin conexión para mezclas de fibras y remates frágiles (encaje, lentejuelas, cuero, abalorios, vintage), además de asistencia opcional BYOK Gemini en la variante `play`.

---

## Garantía de Privacidad y Copia en la Nube

| Garantía | Comportamiento de LoomTag |
| :--- | :--- |
| **Acceso de Red (`foss`)** | **Cero permiso `INTERNET`** en la variante `foss` de código abierto — sin conexión por manifiesto |
| **Acceso de Red (`play`)** | Firebase Auth aislado y respaldo Firestore `loom-tag` (estrictamente opcional en Ajustes con eliminación de cuenta en la app) |
| **Ejecución Sin Conexión** | Canal de visión CLAHE, OCR, decodificación ISO, análisis de fibras y triaje de manchas **100 % en el dispositivo** |
| **Anuncios y Rastreadores** | **Cero anuncios, cero SDKs de anuncios, cero analítica, cero telemetría** |
| **Muro de Cuenta / Registro** | **Cero registro obligatorio** — abre directamente en el banco de escaneo |
| **Propiedad de Datos** | El armario, historial de escaneo y preferencias quedan en Room / DataStore en `foss` (Google Sign-In y BYOK Gemini opcionales solo en Ajustes `play`) |

---

## Compilación Reproducible y Procedencia del Modelo OCR

Para revisores de compilaciones reproducibles en F-Droid / IzzyOnDroid:

- **Modelo OCR (`app/src/foss/assets/tessdata/eng.traineddata`)**: Datos entrenados en inglés sin modificar del repositorio oficial [`tessdata_fast`](https://github.com/tesseract-ocr/tessdata_fast) de Tesseract, bajo **Apache License 2.0**, tamaño exacto **4,113,088 bytes**.
- **Higiene de Compilación**: `dependenciesInfo` (`includeInApk = false`, `includeInBundle = false`) desactivado, y `traineddata` incluido en `androidResources.noCompress`.

---

## Compilar desde el Código Fuente y Licencia

Bajo licencia **Apache License 2.0** ([`LICENSE`](../../LICENSE)). Las fuentes incluidas (`Bricolage Grotesque`, `Figtree`) tienen licencia SIL OFL 1.1. Requiere **JDK 17** y **Android SDK 35**.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Para compilar el APK reproducible de código abierto:

```bash
./gradlew assembleFossRelease
```
