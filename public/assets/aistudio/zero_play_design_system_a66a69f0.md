---
name: "Zero Play — Material 3 Expressive"
description: "Warm, tactile Material 3 Expressive design system for the Zero Play Android media downloader, converter, and local player."
---

## Overview

Zero Play is a focused, privacy-first Android media app built for fast multi-connection downloads, hardware codec diagnostics, format conversion, and local playback. Its Material 3 Expressive aesthetic pairs warm terracotta-peach tonal surfaces with crisp, high-contrast charcoal ink and sculpted pill-and-squircle geometry. The interface feels calm, tactile, and purposeful—never cluttered or clinical—giving technical media capabilities an approachable, craft-forward mobile presence.

## Colors

The palette is anchored in a warm terracotta-coral primary (`#A63311`) with soft peach tonal containers and warm alabaster-blush surfaces (`#FFF8F6` to `#F5DDD7`) in light mode, shifting to deep espresso-toned neutrals (`#1C110D`) in dark mode. Surface depth is achieved primarily through tonal surface-container steps rather than heavy drop shadows.

- **Primary:** Terracotta-coral for key brand moments, active indicators, and high-emphasis actions.
- **Secondary:** Warm clay and soft peach containers (`secondary-container`) for expressive tonal buttons and active navigation pills.
- **Tertiary:** Deep cerulean (`#006289`) reserved for technical diagnostics and codec status accents.
- **Surfaces:** Warm-tinted tonal layers (`surface-container-lowest` through `surface-container-highest`) that create clear hierarchy between the canvas, quick-action cards, hero container, and floating navigation dock.

```yaml
colors:
  primary-90: "#FFDBD1"
  primary-10: "#3B0900"
  light:
    primary: "#A63311"
    on-primary: "#FFFFFF"
    primary-container: "#C84B28"
    on-primary-container: "#FFFAFF"
    secondary: "#8D4D3B"
    on-secondary: "#FFFFFF"
    secondary-container: "#FCAA93"
    on-secondary-container: "#783C2B"
    tertiary: "#006289"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#007CAC"
    on-tertiary-container: "#FAFBFF"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FFF8F6"
    on-background: "#251915"
    surface: "#FFF8F6"
    surface-dim: "#ECD5CF"
    surface-bright: "#FFF8F6"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#FFF1ED"
    surface-container: "#FFE9E4"
    surface-container-high: "#FBE3DD"
    surface-container-highest: "#F5DDD7"
    on-surface: "#251915"
    surface-variant: "#FDDBD2"
    on-surface-variant: "#58413B"
    outline: "#8C716A"
    outline-variant: "#E0BFB7"
    inverse-surface: "#3B2D29"
    inverse-on-surface: "#FFEDE9"
    inverse-primary: "#FFB5A1"
  dark:
    primary: "#FFB5A1"
    on-primary: "#601400"
    primary-container: "#C84B28"
    on-primary-container: "#FFFAFF"
    secondary: "#FFB5A1"
    on-secondary: "#542012"
    secondary-container: "#733828"
    on-secondary-container: "#F6A48E"
    tertiary: "#82CFFF"
    on-tertiary: "#00344B"
    tertiary-container: "#007CAC"
    on-tertiary-container: "#FAFBFF"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#1C110D"
    on-background: "#F5DDD7"
    surface: "#1C110D"
    surface-dim: "#1C110D"
    surface-bright: "#453632"
    surface-container-lowest: "#160B09"
    surface-container-low: "#251915"
    surface-container: "#291D19"
    surface-container-high: "#342723"
    surface-container-highest: "#40312E"
    on-surface: "#F5DDD7"
    surface-variant: "#58413B"
    on-surface-variant: "#E0BFB7"
    outline: "#A78A83"
    outline-variant: "#58413B"
    inverse-surface: "#F5DDD7"
    inverse-on-surface: "#3B2D29"
    inverse-primary: "#AA3614"
```

## Typography

Expressive geometric warmth meets crisp technical legibility. **Plus Jakarta Sans** drives display titles, brand wordmarks, and card headlines with confident weight and open proportions. **Instrument Sans** handles body copy, action labels, and navigation items for effortless mobile scanning. **Spline Sans Mono** is used sparingly for codec specs, connection multipliers, and technical metadata.

```yaml
typography:
  display-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.5px
  display-md-mobile:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.4px
  headline-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: -0.3px
  title-lg:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 20px
    fontWeight: 700
    lineHeight: 26px
    letterSpacing: -0.2px
  title-md:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: -0.1px
  title-sm:
    fontFamily: "Plus Jakarta Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 15px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Instrument Sans"
    fontSize: 13px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 11px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.2px
  mono-sm:
    fontFamily: "Spline Sans Mono"
    fontSize: 11px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first single-column layout built on a 4px/8px spatial grid with 16px–20px horizontal page margins. Quick-action tiles sit in a balanced 2-column CSS grid with equal-height cards, while the primary hero card occupies generous vertical breathing room above a floating, pill-shaped bottom navigation dock.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 32px
  page-margin: 16px
```

## Elevation & Depth

Depth is expressed through **tonal surface layering** paired with subtle, warm-tinted ambient elevation on floating chrome:

- **Base Canvas:** `surface` (`#FFF8F6`) sets a warm, clean foundation.
- **Quick-Action Cards:** `surface-container-low` (`#FFF1ED`) with a crisp 1px `outline-variant` hairline for tactile separation without heavy shadows.
- **Primary Hero Card:** `surface-container-lowest` (`#FFFFFF`) elevated above the canvas with a soft, wide ambient shadow and subtle `outline-variant` border so it anchors the viewport.
- **Floating Bottom Navigation:** `surface-container-high` (`#FBE3DD`) or `surface-container-lowest` with a soft ambient shadow and `outline-variant` ring, floating `16px` above the bottom safe area.

## Shapes

Material 3 Expressive geometry mixes generous, friendly squircles on cards and icon badges with full-pill (`9999px`) capsules on primary buttons, secondary action pills, and the floating navigation dock.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 16px
  lg: 24px
  xl: 28px
  2xl: 32px
  full: 9999px
```

## Motion & Micro-interaction

Motion is spring-like, responsive, and tactile. Interactive controls compress subtly on press and settle with an expressive decelerating curve; floating surfaces enter with smooth deceleration. All animations respect `prefers-reduced-motion` and animate only `transform`, `opacity`, and color.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-enter:
    duration: 280ms
    delay: 0ms
    timingFunction: cubic-bezier(0.05, 0.7, 0.1, 1)
  surface-exit:
    duration: 160ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Direct, capable, and reassuring. Technical capabilities (codecs, parallel streams) are stated clearly without jargon or hype.
- **Capitalisation:** Title Case for app bar brand, quick-action card titles, primary headlines, and button labels (`Download from URL`, `Scan Media`); sentence case for explanatory body copy.
- **Terminology:** Use "Media" for user files, "Codecs" for hardware/software decoder diagnostics, and "URL" for web links.
- **Empty states:** Frame empty states positively around privacy and readiness (`Clean Slate, Zero Clutter`), pairing a clear explanation with immediate action pills.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Avatar** → `@components/avatar.html` — `avatar-image`, `avatar-editable`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
