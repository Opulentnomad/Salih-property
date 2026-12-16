# SANAD (سند) — Brand Guidelines & Design System (Phase 0)

The approved brand identity (spec §4) is fixed. This document turns it into **reusable tokens and rules** for implementation. Values marked *derived* aren't part of the approved palette. They're implementation shades needed for accessibility or dark mode, and they need your approval.

## 1. Brand essentials

* Name: **سند** (Arabic) / **SANAD** (English).
* **No tagline, ever**, including under the logo.
* Personality: trustworthy, scholarly, premium, calm, contemporary, respectful, simple.
* Style: modern minimalism + restrained Islamic heritage. Not crowded, not old-fashioned.

## 2. Color tokens

### Approved palette (exact)
| Token | Name | HEX |
|---|---|---|
| `brand.primary` | Forest Green | `#153D32` |
| `brand.secondary` | Deep Green | `#245747` |
| `brand.background` | Warm Ivory | `#EDE8DA` |
| `brand.accent` | Antique Gold | `#C5A66B` |
| `brand.textDark` | Charcoal | `#252B28` |

### Measured contrast ratios (WCAG 2.x formula, computed 2026-12-15)
AA requires 4.5:1 for normal text and 3:1 for large text and icons.

| Foreground on background | Ratio | Use |
|---|---|---|
| Charcoal on Ivory | 11.79:1 | ✅ Body and Hadith text (light) |
| Forest Green on Ivory | 9.83:1 | ✅ Headings, icons, buttons |
| Deep Green on Ivory | 6.78:1 | ✅ Secondary text and icons |
| Ivory on Forest Green | 9.83:1 | ✅ Text on primary buttons and top bars |
| Gold on Forest Green | 5.18:1 | ✅ Small gold accents on green |
| Ivory on Charcoal | 11.79:1 | ✅ Dark-mode text |
| Gold on Charcoal | 6.21:1 | ✅ Dark-mode accents |
| Gold on Deep Green | 3.57:1 | ⚠️ Large text and icons only |
| **Gold on Ivory** | **1.90:1** | ❌ **Never** for text or meaningful icons on light backgrounds. Decorative only (e.g. logo nodes beside the green book, thin dividers). |

### Derived shades

> Owner decision (Phase 1): `#7A5C24` is **approved** as the accessible gold for text and small meaningful icons on light backgrounds. It never replaces the logo gold `#C5A66B`. The other derived neutrals below are implementation shades documented in Phase 0 and used in `SanadPalette.kt`. Changing any of them requires owner approval.

| Token | HEX | Why | Contrast |
|---|---|---|---|
| `accent.onLight` (*derived*) | `#7A5C24` | Dark gold for the rare small gold label on Ivory | 5.07:1 on Ivory ✅ |
| `dark.background` (*derived*) | `#1E2321` | Slightly deeper than Charcoal so Charcoal can be the card surface | Ivory on it 13.02:1 |
| `dark.surface` | `#252B28` (Charcoal) | Cards in dark mode | Ivory 11.79:1 |
| `dark.surfaceGreen` (*derived*) | `#1C3A30` | Deep-green surfaces in dark mode (nav bar, selected chips) | Ivory 10.11:1, Gold 5.33:1 |
| `light.surface` (*derived*) | `#F6F2E8` | Cards slightly lighter than the Ivory background | To verify in Phase 1 |
| `outline` (*derived*) | `#5C6660` | Borders and dividers | 4.87:1 on Ivory |

### Material 3 role mapping
| M3 role | Light | Dark |
|---|---|---|
| primary | #153D32 | #C5A66B (gold, used sparingly) or #EDE8DA, decided in Phase 1 with a preview |
| onPrimary | #EDE8DA | #252B28 |
| secondary | #245747 | #245747 |
| background | #EDE8DA | #1E2321 |
| surface | #F6F2E8 | #252B28 |
| onBackground / onSurface | #252B28 | #EDE8DA |
| tertiary (accent) | #C5A66B | #C5A66B |

**Verification states** never rely on color alone. Each has a **text label plus an icon shape**, and colors stay within the brand greens and charcoal. Red "fake" styling is deliberately avoided.

## 3. Typography

| Role | Font | Notes |
|---|---|---|
| UI: headings, labels, buttons, nav | **IBM Plex Sans Arabic** | Weights: Regular 400, Medium 500, SemiBold 600 |
| Hadith reading and long Arabic text | **Noto Naskh Arabic** | Regular 400, Bold 700 (for chapter titles). Must render full tashkeel correctly. |
| Latin, numbers, technical labels | **Inter** | Regular, Medium |

All three fonts are distributed under the **SIL Open Font License 1.1**. This was confirmed from each font's own licence file (`licenses/fonts/`). Since Phase 6, the licence texts are bundled in the app and shown on the "Open-source licences" screen (Settings → التراخيص مفتوحة المصدر). Fonts are packaged locally in `res/font`, with no runtime downloading, so they work offline.

### Type scale (in `sp`, so it respects Android font scaling)
| Token | Font | Size / line height |
|---|---|---|
| display | Plex Arabic SemiBold | 32 / 44 |
| headline | Plex Arabic SemiBold | 24 / 34 |
| title | Plex Arabic Medium | 18 / 28 |
| body | Plex Arabic Regular | 16 / 26 |
| label | Plex Arabic Medium | 14 / 20 |
| caption | Plex Arabic Regular | 12 / 18 |
| **hadithBody** | Noto Naskh Regular | **default 22 / 40**, user-adjustable 18–34 in steps. Line height ≈ 1.8× for tashkeel. |
| reference | Plex Arabic Regular + Inter for numerals | 14 / 22 |

## 4. Spacing, shape, elevation

* Spacing scale (dp): 4, 8, 12, 16, 24, 32, 48. The reading margin is at least 20dp on phones, and text is constrained to ≤ 680dp wide on tablets.
* Corner radius: 12dp for cards, 24dp for search fields and chips, 8dp for small elements.
* Elevation: flat by default. Cards use a 1dp outline or tonal surface, not heavy shadows. No gradients.
* Motion: Material defaults, 150–250ms fades and slides only. No decorative animation.
* Touch targets ≥ 48×48dp.

## 5. Layout and direction

* The default locale is Arabic and the layout is **RTL**. `android:supportsRtl="true"` is set, and the code uses `start`/`end`, never `left`/`right`.
* Directional icons (back arrow, chevrons) are mirrored automatically. Non-directional icons are not.
* Hadith numbers are displayed with Western digits by default, with Arabic-Indic digits as a possible preference (decided in Phase 4).
* All strings are in `strings.xml` (Arabic default, English `values-en` prepared later), never hard-coded.

## 6. Logo: geometry specification for the SVG implementation master

> **Superseded on 2026-12-16** by the owner-approved identity board — see §11. The text below is kept as the original Phase 0 brief.

There is no vector artwork in the repository yet (see question Q3). If none is supplied, Phase 1 creates `branding/sanad-symbol-master.svg`, marked **"Implementation master — pending owner review"**, following exactly:

* **Book:** a minimalist geometric open book seen from the front. Two symmetric page planes meet at a central spine and are drawn as solid or outlined Forest Green shapes. The outer page edges are slightly raised (a shallow "V"). **No page lines, no text, no ornament.**
* **Isnad nodes:** three to five solid Antique Gold circles **above** the book, connected by straight gold line segments to form an ascending chain. The chain sits above the book, centered on the spine axis. Nodes never overlap or sit inside the book.
* Proportions: the node chain occupies about 35–40% of the symbol height, the book about 55%, with a clear gap between them. The stroke and line weight is large enough to survive 24dp.
* Grid: 108×108 units (matching the Android adaptive icon canvas), with all logo content inside the central 66-unit safe zone for the icon variant.
* Derived variants come from this one master: horizontal (symbol + سند), stacked, English (symbol + SANAD), app icon (symbol only), monochrome (single color, used for the Android 13+ themed icon), light-background, and dark-background (book in Ivory, nodes in Gold, on Forest Green or Charcoal).
* Wordmark: "سند" set in IBM Plex Sans Arabic SemiBold, and "SANAD" in Inter SemiBold with wide letter-spacing. Custom lettering can replace these later if you supply it.

**Android adaptive icon:** background layer solid Forest Green `#153D32`, foreground layer book in Ivory with Gold nodes, and a monochrome layer for themed icons. No tagline and no fine detail.

## 7. Supporting pattern

A sparse lattice of small nodes connected by thin lines, inspired by the isnad chain. It appears at 4–8% opacity, **only** in the splash screen, empty states, and promotional material. **Never behind Hadith text.**

## 8. Iconography

* One minimal line-icon set: **Material Symbols Outlined** (Apache 2.0), weight 300–400, used consistently. Custom icons (e.g. Verification) are drawn at the same stroke weight on a 24dp grid.
* Bottom navigation: Home (الرئيسية), Library (المكتبة), Search (البحث), Verification (التحقق), Bookmarks (المحفوظات). Settings is reached from the Home top bar.
* Every icon button has an Arabic `contentDescription`.

## 9. Implementation rule

All colors, fonts, sizes, and shapes come from `core:designsystem` (`SanadTheme`, `SanadColors`, `SanadTypography`, `SanadSpacing`). **No hex value or font reference may appear outside that module.** This is checked in code review and by a lint/grep test in Phase 1.

## 10. Phase 1 implementation (2026-12-16)

| Item | File(s) | Status |
|---|---|---|
| Symbol master (single source of truth) | `branding/sanad-symbol-master.svg` | Replaced in Phase 2 by the approved identity (§11) |
| Generator (derives every variant) | `branding/tools/generate_brand_assets.py` | Done |
| Logo variants (symbol light/dark/charcoal/mono, horizontal AR light/dark/mono, stacked AR light/dark, horizontal EN light/dark) | `branding/generated/*.svg` | Generated |
| Previews | `branding/previews/logo-variants-board.png` | Regenerated in Phase 2 |
| In-app logo + wordmarks | `core/designsystem/src/main/res/drawable/sanad_*.xml` | Generated |
| Adaptive launcher icon (Forest Green background, Ivory book, Gold nodes, monochrome layer for themed icons) | `app/src/main/res/drawable/ic_launcher_*.xml`, `mipmap-anydpi/ic_launcher*.xml` | Generated |
| Splash symbol (light/dark) | `app/src/main/res/drawable/splash_symbol*.xml` | Generated |
| UI icons | Material Symbols Outlined, weight 300 (Apache 2.0) → `ic_*.xml` | Generated |
| Fonts | `core/designsystem/src/main/res/font/*.ttf` + `licenses/fonts/` (OFL texts, SHA-256 sums) | Bundled |

**Logo geometry chosen for review (option A, "arch of five"):** five Antique Gold nodes joined by straight links in a shallow arch, entirely **above** a two-plane geometric open book (Forest Green on light backgrounds, Ivory on dark ones). There are no page lines, no ornaments, and no tagline. Option B (three nodes) is shown in `node-arrangement-options.png` as an alternative. The wordmarks are outlined from IBM Plex Sans Arabic SemiBold ("سند") and Inter SemiBold ("SANAD").

## 11. Approved identity (owner board, 2026-12-16) — implemented in Phase 2

The owner approved a complete identity board and asked for it to be adopted. It was redrawn as clean vector geometry in
`branding/sanad-symbol-master.svg` (status: **approved identity**) and every asset was regenerated from it.

* **Symbol:** an open book of **three stacked, curved pages** (a deep "V" at the spine, flat outer edges), in Forest Green
  (Ivory on dark backgrounds). Above it, a **golden Isnad network**: a large top node, two side nodes with short outward
  stubs, a central **ring** node, and a small node resting on the spine, joined by straight gold lines.
* **Wordmark:** "سند" in IBM Plex Sans Arabic **Bold** (outlined), with **"SANAD"** below it in Inter SemiBold, widely
  letter-spaced, in Antique Gold. The bold font is used only by the generator (`branding/fonts/`, OFL) and is not shipped.
* **Lockups (as on the board):** horizontal = symbol on the **left**, thin divider, word block on the right; stacked =
  symbol above word block; English = symbol + word block; monochrome and reversed (Ivory on Forest Green) versions.
  The in-app logo keeps the symbol on the left in every layout direction (it is artwork, not text).
* **App icon:** Forest Green tile, Ivory pages, Gold nodes; monochrome layer for Android themed icons.
* **Palette and fonts:** unchanged — exactly the approved five colours (+ #7A5C24 for small gold text on light backgrounds),
  IBM Plex Sans Arabic / Noto Naskh Arabic / Inter.
* **Supporting elements from the board now in the app:** the pointed **mihrab arch** (`ArchMotif`, deep green with gold
  outline, node lattice and symbol) on the record-of-the-day card; the node lattice pattern; shield-with-check icon for
  Verification; Home top bar laid out as on the board (settings, centred logo, bookmarks) with a rounded search field.
* **Not adopted (by rule):** the board's "حديث اليوم" mock-up text placeholders — the card only ever shows a real record
  from an installed dataset, and is hidden otherwise.
* Minimum size: the symbol stays legible at 32px (checked on the preview board).
