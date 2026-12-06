---
name: "PYQora Design System"
description: "Clean, high-precision SaaS design system for PYQora, an AI-powered Previous Year Questions intelligence platform for Indian competitive examinations."
---

## Overview

PYQora is an AI-powered Previous Year Questions (PYQ) intelligence platform built for Indian competitive exam aspirants (GATE, JEE, NEET, UPSC, SSC, Banking, Railway, CAT, CUET, UGC NET). The visual language blends **Linear's** crisp structural clarity, **ChatGPT's** focused conversational ergonomics, **Notion's** structured knowledge hierarchy, and **modern EdTech** progress analytics.

The interface is **Minimalist & Technical-Modern**: pure white (`#FFFFFF`) and cool light-slate (`#F8FAFC`) surfaces, soft hairline borders (`#E2E8F0`), high-trust primary blue (`#155EEF`), and deep navy (`#0F172A`) for selected dark surfaces. Every screen prioritizes scannability, mathematical legibility, and calm focus—avoiding excessive gradients, decorative clutter, or cartoonish elements.

## Colors

The palette anchors on **PYQora Blue** (`#155EEF`) for primary actions, active states, and AI intelligence highlights, paired with **Deep Navy** (`#0F172A`) for high-contrast dark surfaces, selected states, and primary typography. Surfaces stay crisp in white and neutral slate greys so mathematical notation, diagrams, and exam content remain effortless to read during long study sessions.

- **Primary (`#155EEF` / `#0047C1`):** Actionable buttons, active navigation indicators, links, and AI solver triggers.
- **Dark Navy (`#0F172A`):** Selected dark surfaces (such as active dark badges, dark-surface callouts, or selected exam pills) and primary ink.
- **Surfaces:** Pure white (`#FFFFFF`) cards resting on very light grey (`#F8FAFC`) canvas backgrounds, separated by subtle `#E2E8F0` borders.
- **Semantic Status:** Used strictly for answer verification, match confidence, difficulty tags, and accuracy metrics—never decoratively.

```yaml
colors:
  brand-blue: "#155EEF"
  brand-blue-hover: "#0047C1"
  brand-blue-tint: "#EFF4FF"
  dark-navy: "#0F172A"
  on-dark-navy: "#FFFFFF"
  success: "#15803D"
  on-success: "#FFFFFF"
  success-container: "#DCFCE7"
  on-success-container: "#14532D"
  warning: "#B45309"
  on-warning: "#FFFFFF"
  warning-container: "#FEF3C7"
  on-warning-container: "#78350F"
  light:
    primary: "#155EEF"
    on-primary: "#FFFFFF"
    primary-container: "#EFF4FF"
    on-primary-container: "#003DA9"
    secondary: "#475569"
    on-secondary: "#FFFFFF"
    secondary-container: "#F1F5F9"
    on-secondary-container: "#1E293B"
    tertiary: "#0F172A"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#E2E8F0"
    on-tertiary-container: "#0F172A"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FEE2E2"
    on-error-container: "#7F1D1D"
    background: "#F8FAFC"
    on-background: "#0F172A"
    surface: "#FFFFFF"
    surface-dim: "#F1F5F9"
    surface-bright: "#FFFFFF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F8FAFC"
    surface-container: "#F1F5F9"
    surface-container-high: "#E2E8F0"
    surface-container-highest: "#CBD5E1"
    on-surface: "#0F172A"
    surface-variant: "#F1F5F9"
    on-surface-variant: "#475569"
    outline: "#64748B"
    outline-variant: "#E2E8F0"
    inverse-surface: "#0F172A"
    inverse-on-surface: "#F8FAFC"
    inverse-primary: "#8CA8FF"
  dark:
    primary: "#8CA8FF"
    on-primary: "#002979"
    primary-container: "#155EEF"
    on-primary-container: "#FFFFFF"
    secondary: "#94A3B8"
    on-secondary: "#0F172A"
    secondary-container: "#1E293B"
    on-secondary-container: "#E2E8F0"
    tertiary: "#CBD5E1"
    on-tertiary: "#0F172A"
    tertiary-container: "#334155"
    on-tertiary-container: "#F8FAFC"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#0B1120"
    on-background: "#F1F5F9"
    surface: "#0F172A"
    surface-dim: "#0B1120"
    surface-bright: "#1E293B"
    surface-container-lowest: "#090D16"
    surface-container-low: "#131C31"
    surface-container: "#1E293B"
    surface-container-high: "#334155"
    surface-container-highest: "#475569"
    on-surface: "#F1F5F9"
    surface-variant: "#1E293B"
    on-surface-variant: "#94A3B8"
    outline: "#64748B"
    outline-variant: "#334155"
    inverse-surface: "#F8FAFC"
    inverse-on-surface: "#0F172A"
    inverse-primary: "#155EEF"
```

## Typography

PYQora pairs **Alata** for crisp, geometric display and section headings with **Instrument Sans** for highly legible body copy, question statements, and UI controls. **Source Code Pro** is used for code snippets, algorithmic complexity, exam paper codes, and tabular numeric identifiers. Mathematical equations render cleanly with proper typographic hierarchy and generous line-height.

```yaml
typography:
  display-lg:
    fontFamily: "Alata"
    fontSize: 48px
    fontWeight: 400
    lineHeight: 56px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Alata"
    fontSize: 32px
    fontWeight: 400
    lineHeight: 38px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Alata"
    fontSize: 32px
    fontWeight: 400
    lineHeight: 40px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Alata"
    fontSize: 24px
    fontWeight: 400
    lineHeight: 32px
    letterSpacing: -0.2px
  headline-sm:
    fontFamily: "Alata"
    fontSize: 20px
    fontWeight: 400
    lineHeight: 28px
    letterSpacing: 0px
  title-lg:
    fontFamily: "Instrument Sans"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: -0.1px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  title-sm:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 26px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Instrument Sans"
    fontSize: 13px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 500
    lineHeight: 20px
    letterSpacing: 0px
  label-md:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 11px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.2px
  mono-md:
    fontFamily: "Source Code Pro"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 20px
    letterSpacing: 0px
  mono-sm:
    fontFamily: "Source Code Pro"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

The application is designed primarily for **1440px desktop** viewports with a persistent, collapsible **240px left sidebar** (`64px` when collapsed) and a fluid main content area capped at `1200px` max-width for reading comfort. On tablet (`768px`) and mobile (`390px`), the sidebar collapses behind a clean top drawer trigger, multi-column grids stack to 1–2 columns, and split-screen views (like the AI Question Solver) stack vertically with the input panel above the AI result.

A strict **4px/8px spacing scale** governs all padding, gaps, and section rhythm.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 24px
  gutter-xl: 32px
  section: 48px
  page-margin: 24px
```

## Elevation & Depth

PYQora relies on **low-contrast hairline borders** (`1px solid #E2E8F0`) and subtle tonal surface shifts (`#F8FAFC` background vs `#FFFFFF` cards) rather than heavy drop shadows. Interactive cards, dropdowns, and modals use ultra-subtle ambient shadows (`0 1px 2px rgba(15, 23, 42, 0.04)` for cards, `0 8px 24px rgba(15, 23, 42, 0.08)` for floating overlays) to maintain a flat, Linear-inspired precision.

## Shapes

Corners are softly rounded to feel approachable yet structured. Standard cards and containers use `12px` (`md`), buttons and form inputs use `8px` (`DEFAULT`), small badges and exam chips use `6px` (`sm`), and pill toggles or avatars use `9999px` (`full`).

```yaml
rounded:
  sm: 6px
  DEFAULT: 8px
  md: 12px
  lg: 16px
  xl: 20px
  full: 9999px
```

## Motion & Micro-interaction

Motion is crisp, purposeful, and restrained—never decorative. Interactive state transitions (hover, focus, option selection) complete in `120ms` with `ease-out`. Collapsible sidebar transitions and modal entrances take `200ms` with a smooth decelerating curve. Honors `prefers-reduced-motion` and animates only `opacity`, `transform`, and `color`.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 200ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Clear, academic, encouraging, and precise. Avoids hype, slang, or generic chatbot filler. Speaks like a calm, knowledgeable exam mentor.
- **Capitalisation:** Sentence case for headings, buttons, and labels; title case for proper examination names (e.g., `GATE CSE`, `JEE Advanced`, `UPSC Prelims`) and subject titles.
- **Terminology:** Always use **PYQ** (Previous Year Question), **Match confidence**, **Step-by-step solution**, **Historical frequency**, and **Ask PYQora**.
- **Numbers & dates:** All counts, percentages, years, and timers use `tabular-nums` (`1,420 PYQs`, `78.4%`, `GATE 2024 · Shift 1`).
- **Disclaimers:** Analytics screens always include the clear note: *"Historical patterns are not guaranteed predictions of future examinations."*

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Tabs** → `@components/tabs.html` — `tabs-horizontal`, `tabs-with-icon`
