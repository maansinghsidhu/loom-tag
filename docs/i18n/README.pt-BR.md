# LoomTag

> **Scanner offline de símbolos de lavagem, leitor de mistura de fibras, triagem química de manchas e verificador de carga de roupa — zero anúncios, zero rastreadores, zero cadastro obrigatório.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LoomTag_(Play_Flavor)-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.loomtag)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.loomtag/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-0D9488?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.loomtag)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-121722?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-1D4ED8)](../../LICENSE)

**ID do pacote:** `io.appfactory.loomtag` · **Versão:** `1.0.0` (`10000`) · **SDK:** `minSdk 26` / `targetSdk 35` · **Stack:** Kotlin, Jetpack Compose, Material 3, CameraX, Room, DataStore, Glance, Tesseract4Android / ML Kit

---

## Identidade Visual e Acabamento

O LoomTag foi construído em torno de uma linguagem visual **Têxtil Tecido Tátil e Laboratório Utilitário Limpo** ([`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)):

- **Superfícies Linho e Jeans Índigo**: Linho cru (`#F4F1EA`) no modo claro e jeans índigo profundo (`#121722`) no modo escuro, com acentos em Azul Cobalto Detergente (`#1D4ED8`), Menta Fresca (`#0D9488`) e Vermelho Alerta Ferro (`#E11D48`).
- **Emblemas Costurados de Cuidado**: Cada símbolo ISO 3758 / ASTM D5489 é exibido em uma etiqueta tecida com borda pontilhada costurada e tipografia tabular `Bricolage Grotesque` + `Figtree`.
- **Correção por Seletor Giratório**: Toque em qualquer emblema decodificado para abrir um seletor tátil e ajustar símbolos incertos com um gesto.

---

## Recursos Gratuitos e Pro

O LoomTag oferece recursos essenciais completos gratuitamente, planos opcionais LoomTag Pro (testáveis a qualquer momento via Desenvolvedor & Prévia em Configurações) e sincronização na nuvem estritamente opcional na edição Play.

### Gratuito
- **CameraX Macro ao Vivo + CLAHE + Lanterna**: Leitura macro em tempo real com CameraX, lanterna, importação de fotos, Bancada Demo de Etiquetas e realce de contraste CLAHE para etiquetas desbotadas.
- **Decodificador Offline ISO 3758 / ASTM**: Segmentação clássica de linha de glifos + fusão OCR com **correção por seletor em 1 toque** para Lavagem, Alvejante, Secadora, Secagem Natural, Ferro e Cuidado Profissional.
- **Glossário Pesquisável de Símbolos e Tecidos**: Catálogo filtrável de símbolos ISO 3758 / ASTM D5489 e perfis de lavagem de tecidos.
- **Triagem Interativa Mancha × Tecido + Ações de Temporizador**: 11 protocolos de manchas × 6 famílias de tecidos com substitutos proibidos, limites de temperatura, alertas de «Nunca faça» e notificações persistentes (`LaundryNotificationActionReceiver`).
- **Até 15 Cartões no Guarda-Roupa Digital**: Armazenamento local Room para etiquetas decodificadas, notas e emblemas delicados fixados.
- **Widget Glance de Carga e Tira-Manchas SOS (`LoomTagWidgetReceiver`)**: Widget da tela inicial exibindo o resumo fixado e atalhos em 1 toque para Tira-Manchas SOS.
- **Destino Share do Android (`ACTION_SEND`) e Atalhos Estáticos**: Aceita fotos `image/*` e trechos `text/plain` compartilhados, além de atalhos rápidos para *Escanear etiqueta*, *Manchas SOS* e *Checar lavagem*.

### Pro (Prévia 100% no Dispositivo)
- **Analisador Multi-Etiqueta e Mistura de Fibras + Avisos Especiais**: Extração multilíngue de percentuais de fibras (Algodão, Linho, Viscose/Modal/Lyocell, Lã, Caxemira, Seda, Poliéster, Poliamida/Nylon, Elastano, Acrílico, Acetato) e avisos ocultos.
- **Verificador Inteligente de Carga + Agrupamento Automático + Fixar Resumo no Widget**: Detecta conflitos de temperatura, agitação, alvejante e secagem, separa peças incompatíveis em subcargas seguras e fixa o resumo no widget Glance.
- **Cartões Ilimitados + Checklists Sazonais + Exportação/Backup Markdown (`.md`) e JSON (`.json`)**: Salve peças ilimitadas, controle checklists de armazenamento sazonal e exporte/importe em `.md` ou `.json`.
- **Consultor de Manchas Complexas e Peças Vintage**: Triagem 100% offline para fibras mistas e acabamentos frágeis (renda, lantejoulas, couro, miçangas, vintage), além de assistência opcional BYOK Gemini na variante `play`.

---

## Garantia de Privacidade e Backup na Nuvem

| Garantia | Comportamento do LoomTag |
| :--- | :--- |
| **Acesso à Rede (`foss`)** | **Zero permissão `INTERNET`** na variante open-source `foss` — offline por manifesto |
| **Acesso à Rede (`play`)** | Firebase Auth isolado e backup Firestore `loom-tag` (estritamente opcional em Configurações com exclusão de conta no app) |
| **Execução Offline** | Pipeline CLAHE, OCR, decodificação ISO, leitura de fibras e triagem de manchas **100% no dispositivo** |
| **Anúncios e Rastreadores** | **Zero anúncios, zero SDKs de anúncios, zero analytics, zero telemetria** |
| **Muro de Conta / Login** | **Zero cadastro obrigatório** — abre direto na bancada de leitura |
| **Propriedade dos Dados** | Guarda-roupa, histórico e preferências permanecem em Room / DataStore no `foss` (Login Google e BYOK Gemini opcionais apenas em Configurações `play`) |

---

## Build Reproduzível e Procedência do Modelo OCR

Para revisores de builds reproduzíveis do F-Droid / IzzyOnDroid:

- **Modelo OCR (`app/src/foss/assets/tessdata/eng.traineddata`)**: Dados de treino em inglês sem modificações do repositório oficial [`tessdata_fast`](https://github.com/tesseract-ocr/tessdata_fast) do Tesseract, sob **Apache License 2.0**, tamanho exato **4.113.088 bytes**.
- **Higiene de Build**: `dependenciesInfo` (`includeInApk = false`, `includeInBundle = false`) desativado e `traineddata` listado em `androidResources.noCompress`.

---

## Compilar do Código-Fonte e Licença

Licenciado sob **Apache License 2.0** ([`LICENSE`](../../LICENSE)). As fontes incluídas (`Bricolage Grotesque`, `Figtree`) seguem a licença SIL OFL 1.1. Requer **JDK 17** e **Android SDK 35**.

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

Para gerar o APK reproduzível de código aberto:

```bash
./gradlew assembleFossRelease
```
