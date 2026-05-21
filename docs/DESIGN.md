---
name: CRC Remote Console
description: Design contract for the CRC Android APK UI.
colors:
  primary: "#111827"
  secondary: "#334155"
  tertiary: "#14B8A6"
  neutral: "#F8FAFC"
  surface: "#FFFFFF"
  surface-alt: "#E2E8F0"
  success: "#15803D"
  warning: "#B45309"
  error: "#B91C1C"
typography:
  display:
    fontFamily: Inter
    fontSize: 2rem
    fontWeight: 700
    lineHeight: 1.1
    letterSpacing: -0.02em
  title:
    fontFamily: Inter
    fontSize: 1.25rem
    fontWeight: 600
    lineHeight: 1.3
    letterSpacing: -0.01em
  body:
    fontFamily: Inter
    fontSize: 1rem
    fontWeight: 400
    lineHeight: 1.5
    letterSpacing: 0em
  label:
    fontFamily: JetBrains Mono
    fontSize: 0.875rem
    fontWeight: 500
    lineHeight: 1.4
    letterSpacing: 0em
rounded:
  sm: 8px
  md: 14px
  lg: 20px
spacing:
  xs: 4px
  sm: 8px
  md: 16px
  lg: 24px
  xl: 32px
components:
  screen:
    backgroundColor: "{colors.neutral}"
  card:
    backgroundColor: "{colors.surface}"
    cornerRadius: "{rounded.md}"
  button-primary:
    backgroundColor: "{colors.tertiary}"
    textColor: "{colors.neutral}"
  terminal:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.neutral}"
---

## Overview

CRC should feel like a focused remote-operations tool: calm, dense, reliable, and technical. The UI should not look like starter Compose scaffolding. It should feel closer to a polished terminal client or infrastructure control panel than a generic Android form app.

This file is the canonical visual contract for CRC. Future UI work should follow these tokens before inventing new styling.

Source spec:
- https://github.com/google-labs-code/design.md
- https://github.com/google-labs-code/design.md/blob/main/docs/spec.md

## Implementation Status

Implemented in the Compose app:

- Theme colors use the CRC palette in `app/src/main/java/com/example/crc/ui/theme/Color.kt`.
- Material color scheme is wired in `app/src/main/java/com/example/crc/ui/theme/Theme.kt`.
- Dynamic color is disabled by default.
- Typography roles are defined in `app/src/main/java/com/example/crc/ui/theme/Type.kt`.
- Terminal uses a dark monospace surface distinct from profile, connect, help, and settings screens.
- Terminal chrome keeps only the external key row; connect/disconnect/reconnect and tmux actions are not shown inside Terminal.
- External terminal key row follows the Android soft keyboard while preserving the dark terminal surface.
- Navigation selected state uses the tertiary accent.
- Screen-local composables were split out of `app/src/main/java/com/example/crc/app/CodexRemoteApp.kt` into focused screen files.
- Shared CRC primitives now live in `app/src/main/java/com/example/crc/app/CrcComponents.kt`.

Known remaining design work:

- Inter and JetBrains Mono are represented by platform sans/mono families; bundle exact fonts only if product polish requires it.
- Card spacing, shapes, and form components are theme-aligned but can still be expanded into richer CRC primitives as workflows grow.

## Colors

The palette is neutral-first with one clear action accent.

- **Primary (`#111827`)**: deep slate for app chrome, terminal framing, and strong contrast surfaces.
- **Secondary (`#334155`)**: support tone for dividers, inactive controls, and metadata.
- **Tertiary (`#14B8A6`)**: single accent for primary actions, selected states, and progress.
- **Neutral (`#F8FAFC`)**: base canvas for non-terminal screens.
- **Surface (`#FFFFFF`)**: cards, sheets, and input fields.
- **Surface Alt (`#E2E8F0`)**: borders and muted panel backgrounds.

Avoid starter-template purple. Avoid multiple competing accents. Errors and warnings should use semantic colors only.

## Typography

Typography should separate operational content from UI chrome.

- Use **Inter** for app structure, forms, labels, and headings.
- Use **JetBrains Mono** for terminal text, fingerprints, commands, and machine-like values.
- Titles should be compact and confident, not oversized.
- Terminal-related text should preserve fixed-width rhythm.

## Layout

Spacing should be consistent and slightly dense.

- Default screen padding: `md`
- Card internal padding: `md`
- Section-to-section spacing: `lg`
- Inline control spacing: `sm`

Prefer grouped panels over long unstructured vertical forms.

## Elevation & Depth

Keep depth subtle.

- Main screens: flat neutral canvas
- Cards: light elevation or tonal separation
- Terminal: distinct dark surface with clear border or frame

Do not stack heavy shadows everywhere.

## Shapes

Rounded corners should be soft but not playful.

- Inputs and buttons: `sm` to `md`
- Cards and sheets: `md`
- Avoid pill-heavy styling unless there is a clear status-chip need

## Components

- **Top bar**: compact, clean title, minimal noise.
- **Navigation bar**: visible active state using the tertiary accent, not just default Material colors.
- **Cards**: grouped sections with clear heading and compact supporting text.
- **Primary button**: strong accent fill, high contrast text.
- **Outlined button**: secondary action only.
- **Text fields**: consistent filled or outlined style across the app; no ad hoc mixes.
- **Terminal panel**: full-bleed dark surface, monospace text, preserved density.
- **Error banner**: semantic error color, high readability, brief text.

## Do's and Don'ts

- Do implement these tokens in Compose theme files first.
- Do extract shared components instead of inline styling each screen.
- Do keep terminal surfaces visually separate from form surfaces.
- Do disable dynamic color by default if brand consistency matters.

- Don't leave default purple Material starter colors in place.
- Don't style screens one-off inside `CodexRemoteApp.kt`.
- Don't introduce random accent colors or mixed corner radii.
- Don't let Android dynamic color override the whole brand system unless explicitly enabled.
