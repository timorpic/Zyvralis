---
version: beta
name: Air
description: "Content on air, controls in glass. A cool, faintly luminous canvas; near-opaque white cards with large continuous corners, a top-lit rim and one soft shadow; glass reserved for the thin functional layer; ink and titanium type with one jade signal for positive data. Quiet, precise, optical."
colors:
  light:
    air: "#F3F4F6"
    air-ice: "#E4ECF4"
    air-silver: "#F1EEEA"
    air-mint: "#E3F0EA"
    surface: "rgba(255,255,255,0.90)"
    surface-solid: "#FBFBFC"
    tile: "#F4F4F6"
    ink: "#111114"
    titanium: "#63636A"
    titanium-2: "#9C9CA3"
    hairline: "rgba(17,17,20,0.07)"
    jade: "#1A9E6F"
    jade-wash: "rgba(26,158,111,0.11)"
    ember: "#D9480F"
    glass: "rgba(255,255,255,0.62)"
  dark:
    air: "#0B0B0E"
    air-ice: "#10161C"
    air-silver: "#141210"
    air-mint: "#0D1612"
    surface: "rgba(28,28,32,0.94)"
    surface-solid: "#1A1A1E"
    tile: "#26262B"
    ink: "#F5F5F7"
    titanium: "#9C9CA3"
    titanium-2: "#6E6E76"
    hairline: "rgba(255,255,255,0.08)"
    jade: "#45C08F"
    jade-wash: "rgba(69,192,143,0.14)"
    ember: "#FF7A45"
    glass: "rgba(44,44,48,0.60)"
rounded:
  ribbon: 8px
  inner: 12px
  tile: 16px
  panel: 26px
  hero: 28px
spacing:
  page: 16px
  hero-page: 20px
  panel-gap: 12px
  section-gap: 28px
  panel-pad: 16px
  hero-pad: 20px
  row: 54px
  row-two-line: 66px
  toolbar: 44px
  tab-bar: 62px
  button: 50px
---

# Design System: Air

## 1. Visual Theme & Atmosphere

Air is built from **two layers that never mix**:

1. **The content layer** — the user's stuff. Cards, grouped lists, charts, log text. It is near-opaque, calm and legible, and it scrolls. It sits on *air*: a cool, faintly luminous field, never dead white.
2. **The floating glass layer** — the controls. The top-bar circles and pills, the search field, the connect capsule and the floating tab bar. Glass is translucent, catches a thin top-lit rim and a wide faint shadow.

The rule that keeps the style coherent: **glass floats over content; content never becomes glass.** A card is not glass. A list row is not glass. Glass is reserved for the thin functional layer, so every glass element has real content to sit over.

The temperature is quiet, precise, optical: machined titanium under morning light. Almost everything is ink on air. One jade green exists, and it only ever means "positive data". The interface feels expensive because it is restrained, not because it is decorated.

**Density.** Content takes 60–70 % of the screen, air between cards 15–25 %, glass ≤ 15 % and only at the edges. Cards are separated by 12dp; sections by 28dp. The top bar is a title plus two or three 44dp circles. The bottom is a floating capsule.

**Signature moves**

- Content scrolls edge-to-edge underneath the top bar and the floating tab bar; the bar is translucent so content passes visibly beneath it.
- Toolbar actions are 44dp glass circles; the home brand mark is a glass pill.
- The tab bar is a floating glass capsule inset 20dp from the sides, with a tile-coloured pill behind the selected tab.
- The one primary action per screen is an **ink glass capsule** — never a full-width saturated rectangle.
- Geometry is concentric: card 26 → inner tile 16 (10 inset) or 12 (14 inset) → icon well 10.
- Numbers are the hero of data screens: large, semibold, tabular, in ink.

## 2. Color Palette & Roles

### Core tokens (light)

| Role | Token | Value | Usage |
| --- | --- | --- | --- |
| Air | `air` | `#F3F4F6` | Base of every screen. Cool, faintly luminous. |
| Air · ice | `air-ice` | `#E4ECF4` | Top wash; gives glass something to tint against. |
| Air · silver | `air-silver` | `#F1EEEA` | Warm side wash; prevents a sterile blue cast. |
| Air · mint | `air-mint` | `#E3F0EA` | Low-corner wash; a breath of the accent at 6 %. |
| Surface | `surface` | white @ 0.90 | Content cards and grouped lists. Never fully opaque over air. |
| Surface solid | `surface-solid` | `#FBFBFC` | Material surfaces, menus, dialogs. |
| Tile | `tile` | `#F4F4F6` | Inner wells: charts, stat blocks, icon wells, chips. |
| Ink | `ink` | `#111114` | Headlines, numbers, primary text, primary glass fill. |
| Titanium | `titanium` | `#63636A` | Secondary text, captions, inactive tab icons. |
| Titanium 2 | `titanium-2` | `#9C9CA3` | Tertiary: timestamps, placeholders, disabled rows. |
| Hairline | `hairline` | ink @ 0.07 | 0.5dp separators inside cards. |
| Rim | `rim` | white 0.90 → 0.20 | 0.5dp top-lit stroke on cards and glass. |
| Jade | `jade` | `#1A9E6F` | Positive data only. |
| Jade wash | `jade-wash` | jade @ 0.11 | Background of a positive badge or check. |
| Ember | `ember` | `#D9480F` | Errors, destructive actions, failed state. |
| Glass | `glass` | white @ 0.62 | Control fill over content. |

### Dark appearance

Air `#0B0B0E`, ice `#10161C`, silver `#141210`, mint `#0D1612`, surface `#1C1C20` @ 0.94, tile `#26262B`, ink `#F5F5F7`, titanium `#9C9CA3`, titanium-2 `#6E6E76`, hairline white @ 0.08, rim white 0.16 → 0.03, jade `#45C08F`, ember `#FF7A45`, glass `#2C2C30` @ 0.60.

### Semantic roles

- **Jade** — connected, latency under 200 ms, live log stream, successful validation. Small text, dots and washes only; never a card fill, never a header.
- **Ember** — failed connection, error text, disconnect / close actions, latency 500 ms and above, log warning and error. The only warm alert hue.
- **Titanium** — neutral state and latency 200–500 ms.
- **Ink + check** — current profile, current node, selected row. Selection is weight and a check, not colour.

Material 3 maps `primary` to ink, so switches, progress indicators and selected controls are ink by default. There is no blue and no amber.

### Proportion and no-go zones

| Layer | Share |
| --- | --- |
| Air mesh | 30–40 % |
| Content surfaces | 35–45 % |
| Ink / titanium type and strokes | 12–18 % |
| Imagery (app icons, group icons) | 5–10 % |
| Jade | ≤ 2 % |

- No saturated fill larger than a 32dp capsule.
- No gradients on controls or cards; the only gradients are the air mesh and the chart area.
- No pure `#000000` text, no pure `#FFFFFF` page.
- Jade never decorates: no green icons, no green headers.

## 3. Typography

The system font only — Roboto with Noto Sans CJK on Android. No bundled fonts, no rounded, mono or serif UI faces. (The YAML editor and log payloads use monospace because they are code, not UI.)

| Role | Size / weight / tracking | Notes |
| --- | --- | --- |
| Hero figure | 56 / SemiBold / −1.5 | Session timer, main metric. Tabular. |
| Hero unit | 24 / Medium / 0 | Same baseline as the figure. |
| Page title | 32 / Bold / 0 | Large title on list screens. |
| Section head | 20 / SemiBold / 0 | Statement under a figure. |
| Card title | 17 / SemiBold / 0 | Card and group name. |
| Row title / body | 16 / Regular / 0 | Settings rows, node names. |
| Row value | 15 / Regular / tabular | Right-aligned values. |
| Label | 15 / SemiBold / 0 | Buttons, eyebrows, card headers. |
| Note | 15 / Regular / 0 | Supporting line. |
| Caption | 13 / Regular / 0 | Timestamps, hints, axis labels. |
| Tab label | 10 / SemiBold / 0 | Under the 24dp glyph. |

- Weight does the hierarchy; colour only separates ink from titanium.
- Chinese never below 12sp, no letter spacing, no italics.
- Half-width space between Han and Latin/digits; full-width punctuation inside Chinese runs.
- Every number in a row, stamp or chart uses tabular digits.

## 4. Depth, Geometry & Concentricity

### Radii

| Element | Radius | Rule |
| --- | --- | --- |
| Content card | 26 | Feed cards, grouped lists, settings groups. |
| Hero card | 28 | The chart or activity card that leads a screen. |
| Inner tile | 16 | Inside a card with 10dp inset. |
| Inner tile | 12 | Inside a card with 14dp inset. |
| Icon well | 10 | Small rounded square behind a glyph. |
| Status pill | 8 | Type badges, log levels, "使用中". |
| Capsule | 50 % | Buttons, chips, search, tab bar, toolbar pills. |
| Circle | 50 % | 44dp toolbar circles, dots. |

Compose exposes circular-arc rounded rectangles, not Apple's continuous curve. Use `RoundedCornerShape` with the radii above; the difference is subtle and recorded in Known Issues.

### Elevation (three levels)

| Level | Recipe | Used for |
| --- | --- | --- |
| 0 · Air | Three low-contrast radial washes over `air` | Background. |
| 1 · Content | `surface` 0.90, 0.5dp rim, shadow black 5 %, blur 18, y 8 | Cards, groups, dialogs. |
| 2 · Glass | `glass` fill, rim, same shadow | Toolbar circles, search, tab bar, primary capsule. |

No shadow is added to the glass beyond the system recipe. Content cards do not stack shadows.

### Spacing

- Page margin 16 (20 on hero screens).
- Card gap 12; section gap 28.
- Card padding 16 (20 on a hero card).
- Row height 54 single-line, 66 two-line.
- Toolbar circle 44; tab bar 62; primary capsule 50.
- Content must scroll clear of the tab bar: 100dp bottom inset.

## 5. Components

### Air background

`air` base, then three radial washes: ice centred near the top at 28 % across, silver near the right at 22 % down, mint low-left at 78 % down. Light alphas 0.90 / 0.55 / 0.50; dark 0.55 / 0.35 / 0.40. The result must read as one field, not three circles.

### Content surface (`ContentSurface`)

Near-opaque `surface`, 0.5dp rim gradient from 0.90 white to 0.20 white, `softShadow(blur 18, y 8, black 5 %)`, radius 26 or 28. Used for every card, grouped list and dialog body. Never translucent enough to read as glass.

### Glass surface (`GlassSurface`)

`glass` fill, same rim and shadow, capsule or circle. Only for chrome: toolbar circles and pills, the search field, the tab bar. Tappable glass scales to 0.97 on press.

### Ink glass (`InkGlassSurface`)

Ink at 0.90, label in `onInk` (white in light, near-black in dark). The one primary action on a screen: home connect, a save action. Never full-width saturated; a capsule of content width or a half-width pair is fine.

### Content card (`ContentCard` / `SectionCard`)

`ContentCard` wraps `ContentSurface`; `SectionCard` adds a 17/600 title and 8dp gap. Use one idea per card. Do not nest cards.

### Rows

54dp single-line, 66dp with a sub-line, 16dp horizontal padding. Leading glyph bare titanium, 8dp gap to text. Title 16/400 ink; sub-line 13–15 titanium. Trailing value 15/400 titanium, tabular, optional 13/600 chevron in titanium-2. Separator 0.5dp hairline inset 60dp. The current row uses ink 600 and a check, not colour.

### Capsule chip (`CapsuleChip`)

28dp tall, 13sp label. Unselected: tile fill, titanium label, 0.5dp hairline. Selected: ink fill, surface label, SemiBold. Long labels truncate.

### Toolbar

44dp glass circle per action, 20dp ink glyph. Pushed screens start with a glass back circle. The home brand mark is a glass pill with the logo tinted ink. No opaque bar, no divider.

### Tab bar

Floating glass capsule, 62dp tall, 20dp inset, tile pill behind the selected tab, ink glyph and label when selected, titanium when not. Content passes underneath; a 72dp soft fade (air 0 → 0.55) protects the labels without hiding the content.

### Buttons

`CapsuleButton` — 50dp tall. `primary = true` renders ink glass; otherwise regular glass with ink label. Destructive text is ember, never a filled red button. Text buttons keep the 15/400 ink or ember label.

### Search

Glass capsule, 44dp tall, 18dp titanium magnifier, 16sp text, titanium placeholder.

### Charts

Bars inside a 16dp tile well. Download ink, upload titanium-2, three 0.5dp hairline grid lines, no vertical grid, no legend. The activity chart is the only chart on the home screen.

### Dialogs and sheets

Material dialog surface uses `surface-solid`, radius 28, ink text, text buttons. The connection detail is a dialog; no glass inside glass.

## 6. Screen Blueprints

**Home.** Top bar: glass brand pill (logo tinted ink), ink-glass "启动" capsule or glass "停止" capsule with a jade dot, glass more circle. Hero on air: 15/600 titanium eyebrow, 56/600 tabular timer, 20/600 status, 15 titanium note. Activity card 28: header with rates, bar chart in a tile well, three stamps. Network and kernel grouped cards 26.

**Proxy.** Large title, glass "全部测速" capsule, glass provider and refresh circles. Glass search. Region chips: ink selected. Group cards 26 with a bare icon, name, type badge (8dp tile), current node line and delay badge (jade / titanium / ember). Nodes: selected ink 600 plus a check. "Test all" never becomes the screen's ink primary; it is a glass capsule.

**Profiles.** Large title, two 50dp capsules (URL import is ink, file import is glass). Profile cards 26; the current profile gets an ink "使用中" pill and a 600 title. Actions live in an overflow menu; delete is ember.

**Connections.** Large title with the count, glass "全部断开" capsule with ember label. Glass search, four filter chips (selected ink), sort chip. Each connection is a 26dp card with app icon, target, chain/rule and traffic. The detail dialog is 28dp with rows; close is ember.

**Settings hub and sections.** Large title; grouped content cards 26; 54dp rows with bare titanium glyphs; switches ink. Section screens start with a glass back circle and a 32dp title. Save actions are glass capsules; the primary save is ink.

**Logs.** Glass back circle, title, live dot (jade when streaming), three glass action circles. Level chips, glass search. The log list sits in a 16dp tile well, monospace 13sp, 8dp level pills: debug titanium-2, info ink, warning ember, error ember.

**Rules.** Glass back and refresh circles, glass search, type chips. Each rule is a 26dp card: 8dp type pill on tile, monospace payload, proxy arrow, hit count, enable switch. Disabled rows use titanium-2, not ember.

**YAML editor.** Glass back and three action circles, glass search with match counter. The editor is a 16dp tile well, monospace 13sp, line numbers in titanium-2. Syntax is monochrome: keys ink 600, strings titanium, literals ink, comments titanium-2, errors ember. Search match is ink at 12 %.

**Split tunnel.** Glass back circle, title with selected count, mode chips, glass search, app cards 26 with an ink checkbox.

**Providers.** Glass back circle and refresh, grouped cards 26, row actions as bare ink glyphs, ink progress.

## 7. Do's and Don'ts

### Do

- Keep the air field cool and luminous; paint all three washes.
- Put content on near-opaque white cards with a top-lit rim and one soft shadow.
- Reserve glass for the functional layer; let content scroll beneath it.
- Lead with one semibold tabular figure and a small grey unit.
- Use ink for selection and weight; use jade only for positive data.
- Use 26 / 28 cards, 16 / 12 inner tiles, 8 pills, capsules for controls.
- Keep one ink-glass primary action per screen, or none.

### Don't

- Don't make cards, rows or lists glass.
- Don't use amber, system blue, or multi-colour charts.
- Don't fill a large rectangle with a saturated colour.
- Don't add borders or shadows beyond the rim and the one soft shadow.
- Don't put icons in coloured circles or tiles.
- Don't dock an opaque top bar or tab bar with a hard hairline.
- Don't use pure white pages, pure black text or decorative gradients.

## 8. Implementation Notes

- `AirTokens` in `:design` is the single source for colour, type, radius and spacing; `app` must not contain colour literals (`ArchitectureTest` enforces this).
- `AirBackground` is painted once in `ZyvralisNavHost` behind every screen.
- `ContentSurface` / `ContentCard` are content; `GlassSurface` / `InkGlassSurface` are controls. Do not cross the boundary.
- Material 3's `primary` is ink, `secondary` is jade, `error` is ember; this is what makes switches, checkboxes and progress indicators follow the system.
- Material `outline` (input borders) is ink at 18 %; `hairline` stays ink at 7 % for separators and chip rings.
- Compose has no backdrop refraction or live blur for glass. The material is approximated with the documented fill, rim and shadow; content still passes visibly under the tab bar.

## 9. Known Issues / Limitations

- **No continuous corners.** Compose's `RoundedCornerShape` draws circular arcs; Apple's continuous curve is not available in the pinned Compose BOM. Radii and concentricity are preserved; the corner curve is slightly less soft.
- **No true glass refraction.** The glass is a translucent fill with a lit rim; it does not sample or bend the content behind it. On a busy list the 0.62 fill carries legibility.
- **System font metrics.** Roboto / Noto Sans CJK replace SF Pro / PingFang; sizes are tuned for Android and may differ by a point from the reference.
- **Warning shares ember.** The palette has one alert hue; log warnings and high latency use ember, with weight and wash carrying the difference from errors.
- **Connection filter chips announce as checkboxes.** The filter and sort triggers reuse `CapsuleChip` (Material `FilterChip`) inside a dropdown, so their semantics read as checkbox-like rather than button-like. Visuals and behaviour are correct; exact screen-reader semantics would need a dedicated menu chip.
- **Small jade text is below 4.5:1 on white.** `#1A9E6F` at 13sp is about 3.5:1; jade is a data signal (dots, badges, short values), never body copy. Dark appearance passes comfortably.
