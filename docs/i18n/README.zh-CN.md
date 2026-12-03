# 织标助手（LoomTag）

> **离线洗衣洗水标符号识别、纤维混纺解析、污渍化学急救与混洗冲突检查工具 — 零广告、零追踪器、零强制注册。**

> **语言：** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google_Play-LoomTag_(Play_Flavor)-1D4ED8?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.loomtag)
[![F-Droid](https://img.shields.io/badge/F--Droid-FOSS_Flavor-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.loomtag/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-FOSS_APK-0D9488?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.loomtag)
[![GitHub Releases](https://img.shields.io/badge/GitHub_Releases-Signed_FOSS_APK-121722?logo=github&logoColor=white)](../../../../releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-1D4ED8)](../../LICENSE)

**包名：** `io.appfactory.loomtag` · **版本：** `1.0.0` (`10000`) · **SDK：** `minSdk 26` / `targetSdk 35` · **技术栈：** Kotlin, Jetpack Compose, Material 3, CameraX, Room, DataStore, Glance, Tesseract4Android / ML Kit

---

## 视觉识别与工艺设计

织标助手基于 **触感织物标签与洁净工具实验室** 设计语言打造（[`docs/DESIGN_IDENTITY.md`](../../docs/DESIGN_IDENTITY.md)）：

- **亚麻与靛蓝牛仔表面**：浅色模式采用本色亚麻（`#F4F1EA`），深色模式采用深靛蓝牛仔（`#121722`），搭配洗涤剂钴蓝（`#1D4ED8`）、清新薄荷绿（`#0D9488`）和熨烫警示珊瑚红（`#E11D48`）。
- **缝线洗护徽章**：每个 ISO 3758 / ASTM D5489 符号均以带有虚线车缝边框的织标方格呈现，结合等宽数字排版的 `Bricolage Grotesque` 与 `Figtree` 字体。
- **滚轮槽位校对**：轻点任意解码出的符号徽章即可打开触感滚轮拨盘，单手轻滑即可修正磨损或模糊的图标。

---

## 免费与 Pro 功能

织标助手免费提供全部核心工具，可选 LoomTag Pro 方案（随时可在“设置 > 开发者与预览”中本地切换测试），Play 版还提供严格可选的云端衣橱同步。

### 免费功能
- **实时微距 CameraX + CLAHE + 手电筒**：CameraX 实时微距取景、补光灯开关、相册图片导入、交互式水洗标测试台，以及针对褪色标签的 CLAHE 对比度增强。
- **离线 ISO 3758 / ASTM 符号解码器**：经典图标行分割 + OCR 文本融合解码，支持水洗、漂白、烘干、自然晾晒、熨烫与专业干洗的 **一键滚轮修正**。
- **可搜索符号与面料辞典**：可筛选查询全套 ISO 3758 / ASTM D5489 洗护符号与各类织物洗护指南。
- **交互式污渍 × 面料分诊 + 通知计时操作**：11 种污渍 × 6 大面料分类，提供禁用洗涤剂替代方案、最高温度限制、“切勿操作”警示及常驻浸泡计时通知（`LaundryNotificationActionReceiver`）。
- **最多 15 张数字衣橱护理卡**：使用本地 Room 存储保存解码后的衣物标签、护理备注及置顶的精致衣物提醒。
- **Glance 洗衣负荷与污渍急救小组件（`LoomTagWidgetReceiver`）**：在主屏幕查看已置顶的洗衣摘要，并一键启动常用污渍急救方案。
- **Android 系统分享目标（`ACTION_SEND`）与静态快捷方式**：支持接收外部分享的 `image/*` 图片与 `text/plain` 洗护文本，以及长按图标快捷方式（*扫描标签*、*污渍急救*、*洗衣检查*）。

### Pro（100% 本地设备可预览）
- **多标签与纤维混纺解析器 + 特殊警告**：多语言提取纤维百分比（棉、麻、粘胶/莫代尔/莱赛尔、羊毛、羊绒、真丝、涤纶、锦纶/尼龙、氨纶、腈纶、醋酯纤维）并识别隐藏护理提示。
- **智能洗衣负荷检查器 + 自动分组 + 置顶到桌面小组件**：检测水温、转速、漂白与烘干冲突，将不兼容衣物自动拆分为安全洗衣组，并将结果置顶到 Glance 小组件。
- **无限数字衣橱卡片 + 换季收纳清单 + Markdown (`.md`) 与 JSON (`.json`) 导出备份**：保存不限数量的衣物卡片、跟踪换季收纳清单并支持 `.md` / `.json` 导出导入。
- **复杂污渍与复古衣物顾问**：面向混纺面料和脆弱装饰（蕾丝、亮片、皮革、串珠、复古衣物）的 100% 离线化学分诊，Play 版另支持可选 BYOK Gemini 辅助。

---

## 隐私保障与云备份

| 保障项目 | LoomTag 行为 |
| :--- | :--- |
| **网络权限（`foss`）** | 开源 `foss` 变体 **零 `INTERNET` 权限** — 清单级强制离线 |
| **网络权限（`play`）** | 租户隔离的 Firebase Auth 与专用 Firestore `loom-tag` 备份（严格在设置中自愿开启，支持应用内注销账号） |
| **离线运行** | CLAHE 视觉管线、OCR、ISO 符号解码、纤维解析与污渍分诊 **100% 设备端本地完成** |
| **广告与追踪器** | **零广告、零广告 SDK、零分析统计、零遥测上报** |
| **账号与登录门槛** | **零强制注册登录** — 打开应用直接进入扫描工作台 |
| **数据归属** | `foss` 版中衣橱、扫描记录与偏好均留在本地 Room / DataStore（Google 登录与 BYOK Gemini 仅存在于 `play` 版设置中） |

---

## 可复现构建与 OCR 模型来源

面向 F-Droid / IzzyOnDroid 可复现构建审核人员：

- **OCR 模型（`app/src/foss/assets/tessdata/eng.traineddata`）**：来自 Tesseract 官方 [`tessdata_fast`](https://github.com/tesseract-ocr/tessdata_fast) 仓库的未修改英语快速模型，采用 **Apache License 2.0** 许可，精确文件大小为 **4,113,088 字节**。
- **构建卫生**：已禁用 `dependenciesInfo`（`includeInApk = false`, `includeInBundle = false`），并在 `androidResources.noCompress` 中配置 `traineddata`。

---

## 从源码构建与开源协议

本项目基于 **Apache License 2.0**（[`LICENSE`](../../LICENSE)）开源。内置字体（`Bricolage Grotesque`, `Figtree`）采用 SIL OFL 1.1 许可。构建需 **JDK 17** 与 **Android SDK 35**。

```bash
./gradlew assembleFossDebug
./gradlew testFossDebugUnitTest
```

构建可复现开源发布版 APK：

```bash
./gradlew assembleFossRelease
```
