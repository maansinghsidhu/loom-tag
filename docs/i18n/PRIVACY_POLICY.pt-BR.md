# LoomTag — Política de Privacidade

**Última atualização:** 2026-12-03 · **ID do pacote:** `io.appfactory.loomtag`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Decodificação de Cuidados no Dispositivo Primeiro
O pré-processamento de câmera (CLAHE), o OCR, a decodificação de símbolos ISO 3758 / ASTM D5489, a análise de mistura de fibras, a triagem química de manchas e as verificações de carga de lavagem rodam **100% no seu dispositivo**. Quadros de câmera e fotos de etiquetas de roupas nunca saem do seu telefone.

## 2. Zero Anúncios e Zero Rastreadores
O LoomTag não contém **nenhum SDK de publicidade**, **nenhuma análise comportamental** e **nenhuma biblioteca de rastreamento de terceiros**.

## 3. Modo Offline de Código Aberto (Variante `foss`)
A compilação de código aberto `foss` (distribuída no F-Droid, IzzyOnDroid e GitHub Releases) declara **zero permissão `INTERNET`**. Cartões salvos do Guarda-Roupa Digital, estado do temporizador de manchas e exportações JSON/Markdown permanecem exclusivamente no armazenamento local do aparelho.

## 4. Sincronização Opcional na Nuvem e BYOK Gemini (Variante `play`)
O login é estritamente opcional. Se você optar por entrar com Google ou E-mail na versão do Google Play, apenas seus cartões de cuidado e preferências de exibição são sincronizados com seu espaço isolado do LoomTag na nuvem (banco de dados Firestore `loom-tag`). Se você inserir uma chave pessoal da API Gemini (BYOK), ela permanece armazenada exclusivamente no dispositivo e nunca é enviada para backups na nuvem do LoomTag. Você pode sair com um toque ou excluir permanentemente sua conta na nuvem e dados sincronizados a qualquer momento em **Configurações**.

## 5. Controle de Armazenamento Local e Portabilidade de Dados
Você tem controle total sobre seus dados a qualquer momento:
- Exporte ou importe seu Guarda-Roupa Digital em JSON ou exporte uma ficha de cuidados em Markdown direto do **Guarda-Roupa** ou **Configurações**.
- Limpe arquivos temporários do cache de exportação com um toque.
- Exclua permanentemente sua conta local ou na nuvem diretamente dentro do aplicativo.

## 6. Aviso Informativo de Cuidados e Manchas
O LoomTag é um auxílio informativo para cuidados com roupas e triagem de manchas — **não** substitui instruções do fabricante nem lavanderia profissional especializada. Verifique sempre etiquetas desgastadas e teste em uma costura discreta antes de tratar tecidos delicados, tingidos ou vintage.
