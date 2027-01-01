# Wander Theory (溜达理论)

[简体中文](README_zh.md) | English

> *"No matter how busy life gets, don't forget to step out."*  
> *「生活再忙，也别忘出去走走」*

**Wander Theory** is a minimalist, 100% offline personal travel planning Android app built with Kotlin & Jetpack Compose, styled after the **WanderGlass** luminous glassmorphism design system.

## Features

- **Poetic Splash & Interactive Onboarding**: Launches with curated sample plans and a step-by-step interactive walkthrough.
- **Minimalist Home Screen**:
  - Floating bottom navigation bar (`Plans` · `+` Quick Create · `Settings`).
  - Top-left sorting (`By Date`, `By Name`) and grouping (`Within 1 Day`, `Short 1–3 Days`, `Medium 4–7 Days`, `Long 7+ Days`, `By Place`, or flat list).
  - Customizable filter visibility — hide the entire filter bar or individually hide sort, group, or duration chips.
- **Rich Plan Creation & Editing**:
  - **Multi-photo Reference Gallery**: Upload multiple local photos and reorder them (first image becomes the cover).
  - **Time Allocation & Flexible Dates**: Choose a **Specific Day**, **Date Range**, or **Specific Month**.
  - **4-Part Budget Breakdown**: Transport, Dining, Tickets, and Other with live total calculation.
  - **Dual Itinerary Modes**:
    - **Structured Framework**: Add `Transport`, `Destination`, `Dining`, or custom tags with details and **long-press drag-to-reorder**.
    - **Free Text Mode**: Unconstrained multi-line notepad for freeform planning.
- **Crafted Share Cards & Offline ZIP Sharing (Zero Cloud)**:
  - Render and save/share high-resolution **Wander Theory Trip Cards** (PNG) directly to the gallery or share sheet.
  - Export full local backups (`.zip`) containing structured JSON and all uploaded images, or share a single plan `.zip`.
  - Unpack and preview incoming `.zip` shared packages (JSON preview + image count) before importing.
- **Bilingual & Adaptive Theme**:
  - Instant **Chinese / English** switching.
  - **System / Dark / Light** glassmorphism themes.

## Tech Stack

- Kotlin + Jetpack Compose (Material 3)
- Zero third-party runtime dependencies for persistence (`org.json`, `java.util.zip`, `FileProvider`, `MediaStore`)
- Min SDK 26 (Android 8.0) · Target & Compile SDK 37

## Build

```powershell
.\gradlew.bat assembleDebug
```

## License

[MIT License](LICENSE)
