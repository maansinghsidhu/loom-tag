# LoomTag — Design Identity

> **Archetype: Tactile Woven Textile & Clean Utility Lab.**
> A laundry room reimagined as a calm material-science bench: unbleached linen, indigo denim,
> stitched woven labels, and precise detergent-lab accents. Not Editorial Ink (InkForm), not
> Darkroom (ChromaTrue), not Swiss mono (LabelRay) — LoomTag feels like *fabric you can touch*.

## 1. Brand Mood
- **Woven, stitched, tactile**: every ISO care symbol lives on a *stitched badge tile* — a rounded
  woven-label rectangle with a dashed inner "stitch" border drawn on Compose `Canvas`.
- **Clean utility**: a lab-bench calm. Generous whitespace, clear verdicts, zero clutter.
- **Instant value**: app opens directly on the Scan bench with a live **Demo Care-Tag Bench** —
  no login wall, no onboarding carousel.

## 2. Color System (`ui/theme/Color.kt`)
| Token | Light (Linen) | Dark (Indigo Denim) | Role |
|---|---|---|---|
| surface / background | `#F4F1EA` unbleached linen | `#121722` indigo denim | Canvas |
| surfaceContainer | `#ECE7DC` | `#1A2131` | Cards / tiles |
| primary | `#1D4ED8` Detergent Cobalt | `#9DB6FF` | Actions, wash slots |
| secondary | `#0D9488` Fresh Mint | `#5EDCCB` | Safe / compatible / "OK" |
| tertiary (caution) | `#B45309` Brass Caution | `#FBBF24` | Warm caution / mixed-load advisory |
| error / warning | `#BE123C` / `#E11D48` Iron Red | `#FF8FA6` | Do-not, conflicts, heat (`#BE123C` for AA+ text) |
| outline (stitch) | `#B9AF9C` thread | `#3A4560` thread | Dashed stitch borders |
| onSurface | `#1E2230` | `#E7E4DC` | Text (≥ 7:1 on linen) |

- Brand palette is the **default** so first impressions & screenshots are unmistakable.
- **Material You dynamic color** is an optional toggle in Settings (Android 12+).
- A subtle **woven twill texture** (diagonal hairlines, 4% alpha) is painted behind hero headers.

## 3. Typography (`res/font/`, all SIL OFL 1.1, bundled — zero runtime downloads)
- **Display / headlines**: *Bricolage Grotesque* SemiBold/Bold — rounded geometric grotesque with
  warm ink-trap character; used for screen titles, verdicts, and symbol temperature numerals.
- **Body / labels**: *Figtree* Regular/Medium/Bold — friendly geometric sans, highly legible at small
  sizes for tag instructions.
- Temperatures, percentages and counters use `fontFeatureSettings = "tnum"`.

## 4. Shapes
- Stitched-badge tiles: `RoundedCornerShape(14.dp)` with an inner dashed stitch at 5dp inset.
- Cards: 20dp corners; chips 10dp; bottom sheets 28dp top corners.

## 5. Signature Micro-Interactions & Haptics
1. **Tumbler-click slot correction** — tapping a symbol slot opens a horizontal "tumbler" of
   alternatives; each detent snap fires `HapticFeedbackType.TextHandleMove` (a crisp
   tumbler-dial click), confirm fires `LongPress`.
2. **Stitch-in reveal** — decoded symbol tiles animate in left→right (ISO order) with a staggered
   spring scale, as if being sewn onto the label.
3. **Rinse drum spinner** — load-planner cycles show a small rotating drum `Canvas` glyph.

## 6. Native Android Superpowers
- **Glance widget "Wash Load & Stain SOS"** — shows the next planned load + 3 one-tap stain SOS
  buttons (Wine, Grease, Blood) deep-linking into triage.
- **Persistent Rinse/Step notification** with inline `Next step` / `Done` actions to walk through a
  stain protocol hands-free at the sink.
- **Share Target** — share a store's care-tag photo (image/*) or product text (text/plain) to decode
  before buying.
- **App Shortcuts** — Scan tag, Stain SOS, Load check.

## 7. UX & Accessibility Contract
- `enableEdgeToEdge()`; Scaffold insets + `navigationBarsPadding()` / `imePadding()`.
- Adaptive: bottom `NavigationBar` < 600dp, `NavigationRail` ≥ 600dp; content max-width 720dp.
- All touch targets ≥ 48dp, every icon button has a `contentDescription`, symbol tiles expose
  full-text semantics ("Machine wash 30 °C, gentle").
- Text contrast ≥ 4.5:1 in both themes; layouts verified at 1.5× font scale (no fixed heights on text).
- Predictive back enabled (`enableOnBackInvokedCallback`), Compose Navigation back stack.
