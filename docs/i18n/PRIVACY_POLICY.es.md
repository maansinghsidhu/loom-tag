# LoomTag — Política de Privacidad

**Última actualización:** 2026-12-03 · **ID de paquete:** `io.appfactory.loomtag`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Decodificación de Cuidado en el Dispositivo Primero
El preprocesamiento de cámara (CLAHE), el OCR, la decodificación de símbolos de cuidado ISO 3758 / ASTM D5489, el análisis de mezclas de fibras, el triaje químico de manchas y las comprobaciones de compatibilidad de carga se ejecutan **100 % en tu dispositivo**. Los fotogramas de cámara y las fotos de etiquetas nunca salen de tu teléfono.

## 2. Cero Anuncios y Cero Rastreadores
LoomTag no contiene **ningún SDK publicitario**, **ninguna analítica de comportamiento** ni **ninguna biblioteca de rastreo de terceros**.

## 3. Modo Sin Conexión de Código Abierto (Variante `foss`)
La compilación de código abierto `foss` (distribuida en F-Droid, IzzyOnDroid y GitHub Releases) declara **cero permiso `INTERNET`**. Las tarjetas guardadas del Armario Digital, el estado del temporizador de manchas y las exportaciones JSON/Markdown permanecen exclusivamente en el almacenamiento local del dispositivo.

## 4. Sincronización Opcional en la Nube y BYOK Gemini (Variante `play`)
El inicio de sesión es estrictamente opcional. Si eliges iniciar sesión con Google o Correo en la versión de Google Play, solo se sincronizan tus tarjetas de cuidado del armario y tus preferencias de visualización con tu espacio aislado de LoomTag en la nube (base de datos Firestore `loom-tag`). Si introduces una clave API personal de Gemini (BYOK), permanece guardada estrictamente en tu dispositivo y nunca se sube a las copias en la nube de LoomTag. Puedes cerrar sesión en un toque o eliminar permanentemente tu cuenta en la nube y tus datos sincronizados en cualquier momento desde **Ajustes**.

## 5. Control de Almacenamiento Local y Portabilidad de Datos
Tienes control total sobre tus datos en todo momento:
- Exporta o importa tu Armario Digital en JSON o exporta una hoja de cuidado en Markdown directamente desde **Armario** o **Ajustes**.
- Borra los archivos temporales en caché de exportación con un toque.
- Elimina permanentemente tu cuenta local o en la nube directamente dentro de la app.

## 6. Aviso Informativo sobre Cuidado y Manchas
LoomTag es una herramienta informativa de ayuda para el cuidado textil y el triaje de manchas — **no** sustituye las instrucciones del fabricante ni la tintorería profesional de conservación. Verifica siempre las etiquetas desgastadas y haz una prueba en una costura oculta antes de tratar tejidos delicados, teñidos o vintage.
