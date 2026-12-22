<p align="center">
  <img src="artwork/banner.webp" alt="Curvexo: Launcher motion, tuned by you." width="100%">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-1.1.0-a6ebd5?style=for-the-badge" alt="Version 1.1.0">
  <img src="https://img.shields.io/badge/Android-15-b9c9ff?style=for-the-badge&logo=android&logoColor=white" alt="Android 15">
  <img src="https://img.shields.io/badge/Vector-Xposed-cfb8f7?style=for-the-badge" alt="Vector Xposed">
</p>

<h1 align="center">Curvexo</h1>
<p align="center"><b>Launcher motion, tuned by you.</b><br>
Fine-tune app opening and return-to-home animations with live previews and a Material 3 Expressive interface.</p>

<p align="center">
  <a href="https://github.com/ferrdishx/Curvexo/releases">Download the latest APK</a>
  ·
  <a href="README.pt-BR.md">Leia em português</a>
</p>

## Screenshots

<p align="center">
  <img src="artwork/screenshots/home.png" alt="Curvexo Home screen with the hook confirmed" width="280">
</p>

<table align="center">
  <tr>
    <td align="center"><img src="artwork/screenshots/gestures.gif" alt="Gestures preview comparing the reference and custom animation" width="260"><br><sub>Gestures preview</sub></td>
    <td align="center"><img src="artwork/screenshots/opening-curve.gif" alt="Opening curve editor with Bézier control points" width="260"><br><sub>Opening curve editor</sub></td>
    <td align="center"><img src="artwork/screenshots/wallpaper-motion.gif" alt="Wallpaper motion settings with simulated preview" width="260"><br><sub>Wallpaper motion (simulated preview)</sub></td>
  </tr>
</table>

## Overview

Curvexo gives you control over the timing, curves and spring response of your launcher animations. Start with a preset, compare it against the reference preview, then adjust individual controls to get the response you prefer.

**1.1.0 adds complete style presets** (see below), building on the first stable 1.0.0 release. The supported setup is Android 15 with Trebuchet on LineageOS 22.2 and Vector. Other launcher builds may expose different animation internals.

## Features

### Customizable transitions

| Area | What you can adjust |
| --- | --- |
| Opening | Duration and a visual cubic Bézier editor |
| Return to Home | Horizontal and vertical damping and stiffness |
| Return scale | Scale damping and stiffness |
| Tracking | Automatic, top, center or bottom anchor |
| Window transparency | Fade completion and its own Bézier curve |
| Swipe response | Spring stiffness response to gesture velocity |
| Wallpaper | Zoom intensity, zoom curve, opening background duration override and blur intensity |

### Style presets (new in 1.1.0)

Complete styles inspired by other systems — one tap sets opening duration and curve, return springs, swipe response, window fade, tracking anchor and wallpaper zoom/blur together:

- **One UI 9** — inspired by One UI 9: fast, composed opening and an elegant, high-damping landing, with discreet wallpaper motion.
- **HyperOS 4** — inspired by HyperOS 4: glassy, theatrical expansion, strong wallpaper zoom and blur, and a slight overshoot on return.
- **iOS 27** — inspired by iOS 27: a physical spring with no bounce and a long, soft settle, with subtle wallpaper motion.
- **OriginOS** — inspired by OriginOS: fluid and iOS-like, but springier, with medium-strong wallpaper motion.

These styles reproduce the character of each system within what the Trebuchet hooks can control (timing, curves, springs, fade and wallpaper); native effects such as liquid glass or fingerprint ripples are not recreated. Style names are used descriptively — Curvexo is not affiliated with Samsung, Xiaomi, Apple or vivo.

**Surprise me** generates a random style within safe ranges. Save it as a preset if you like it.

### Profiles and live comparisons

Choose **Classic**, **Elegance**, **Dynamic** or **Sweet** independently for opening and return animations. Use the pace slider for quick changes and Advanced tuning for precise control.

The preview can show opening, return to Home or the full cycle. Reference and custom settings appear side by side. Preview icons stay in place while the animation response is demonstrated.

### Saved presets and backup

Save, apply, rename and duplicate custom presets. Export animation settings as JSON and import them later through **Backup and restore**.

Since 1.1.0, saved presets can also be exported and imported as a shareable **preset pack** from **Saved presets**; importing merges the pack into your collection without overwriting existing presets.

The JSON backup contains animation controls, the transparency toggle and tracking anchor. Appearance preferences remain local to the app.

### Interface

- System, light and dark themes.
- Android dynamic colors or the Curvexo palette.
- Higher text contrast.
- Interface motion intensity and elastic scrolling preferences.
- Automatic previews, tap-to-play or paused playback.
- English, Portuguese and a system-language option.
- Animated About page with the official icon and creator profile.

### Diagnostics

The Home status card reports a confirmed launcher callback and the last confirmed opening or return operation. Diagnostics includes the detected launcher, Android version and current system blur availability. Export a text report when investigating a problem.

## Compatibility

| Requirement | Supported setup |
| --- | --- |
| Android | Android 15, API 35, for launcher hooks. The app itself requires Android 12 (API 31) or higher. |
| Launcher | Trebuchet / Quickstep |
| Hook framework | Vector with legacy Xposed API support |
| Scope | `com.android.launcher3` or `org.lineageos.trebuchet` |
| Root | A working rooted Vector installation |
| Device used for testing | Samsung Galaxy S9 SM-G9600, LineageOS 22.2 |

> **Wallpaper blur depends on your ROM.** SurfaceFlinger must support background blur and the system must currently enable it. A successful hook request does not guarantee that every launcher transition exposes a visible blur layer. The wallpaper preview inside Curvexo is simulated.

## Known issues and limits

- Only tested on one device (Galaxy S9, LineageOS 22.2). Behavior on other devices and ROMs is not guaranteed.
- Launcher hooks are restricted to Android 15 and the supported package names. Other launchers may use different animation internals.
- The wallpaper preview is a simulation, not a real capture of your wallpaper.

## Install

1. Download the APK from the [Releases page](https://github.com/ferrdishx/Curvexo/releases) and install it.
2. Enable Curvexo in Vector and select your Trebuchet launcher as the scope.
3. Restart the launcher so Vector can load the module into its process.
4. Open Curvexo and enable **Apply to launcher**.
5. Open an app from the Home screen and return Home.
6. Check the confirmation on Curvexo's Home screen, then start tuning **Gestures**.

Most settings are read by the hooks during launcher operations. After replacing the module APK, restart the launcher to load the updated module code.

### Updating from a beta

Version 1.1.0 retains the package name `com.motionlab.tuning` and the same signing key as 1.0.0 (in use since Beta 13), so the signed 1.1.0 release APK updates 1.0.0 — and Beta 13, 14 and 15 — directly, with no uninstall needed.

Earlier betas used a different key. Export your animation settings before uninstalling an older build, then install the current version and import your backup.

> **Warning:** Curvexo is a root module that changes launcher behavior. Back up your settings before installing or updating, and use it at your own risk.

## Navigation

- **Home** shows launcher status, active profiles and shortcuts.
- **Gestures** holds previews, profiles and pace controls.
- **Advanced tuning** opens movement, scale, opening curve, transparency and wallpaper pages.
- **Settings** contains appearance, interface motion, language, diagnostics and About.

## Build from source

Use JDK 17, Gradle 8.13, Android SDK Platform 36 and Build Tools 35.0.0. The app targets Android 15.

Use the included wrapper or an installed Gradle 8.13:

```sh
./gradlew assembleDebug -PxposedApiJar=libs/xposed-api-82.jar
```

To build a signed release, supply your own signing properties:

```sh
./gradlew assembleRelease \
  -PxposedApiJar=libs/xposed-api-82.jar \
  -PcurvexoSigningStore=/absolute/path/to/your-key.p12 \
  -PcurvexoSigningAlias=your-alias \
  -PcurvexoSigningPassword=your-password
```

Keep signing passwords in private Gradle properties for regular development. The source archive excludes the private release key. A locally generated key produces a different APK signature.

## Brand assets

- [Official icon, SVG](artwork/curvexo.svg)
- [Official banner](artwork/banner.webp)

The adaptive Android icon also includes a monochrome layer for themed icons.

## Credits

Created by **ferrdishx · feerd**.

Built with AndroidX, Jetpack Compose, Material 3 and the Xposed API. Interface and motion references include Material 3 Expressive, Home Up and Pixel Launcher Enhanced.

Third-party components retain their respective licenses. A license for Curvexo itself has not been selected yet.

<p align="center">
  <a href="https://github.com/ferrdishx">GitHub profile</a>
</p>
