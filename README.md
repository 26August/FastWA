# FastWA

Android app for starting a WhatsApp or WhatsApp Business chat without saving the number to contacts. Written in Kotlin with plain Android views. History is stored on the device only.

The original web prototype and PRD are kept in this repo too:

- `FastWA.html` — single-file web prototype
- `fastwa-product-requirements-document-prd.md` — product spec
- `app/` — native Android source

## Features

- 36 country codes plus manual entry (4 digits max)
- Number cleanup on paste and Start Chat (`+62 812-3456-7890` → `62` + `81234567890`, `0812...` → `812...`)
- Optional message and three quick templates
- WhatsApp / WA Business toggle, opens `com.whatsapp` or `com.whatsapp.w4b` directly
- Local history, max 5 entries, stored in SharedPreferences under `fastwa_history_v1`
- Copy WhatsApp link to clipboard
- Monetag DirectLink card (`https://uplcm.com/4/12606332`) above Start Chat
- In-Page Push is web-only per PRD, so it is not in the APK

No third-party runtime dependencies: Android framework and Kotlin stdlib only. `minSdk` 26, `targetSdk` 35, R8 and resource shrinking enabled.

## Build

Builds run on GitHub Actions. Push to `main` builds version `1.0.0` and uploads `FastWA-1.0.0.apk` in the `FastWA-release-apk` artifact.

Manual release: Actions → Android Release → Run workflow, fill `version_name`, `version_code`, and `release_tag` (empty tag = artifact only). Example for the next update: `1.0.1`, `2`, `v1.0.1`. Pushing a tag like `v1.0.1` also builds and attaches the APK to a GitHub Release.

Workflow file: `.github/workflows/android-release.yml`

Add these secrets in Settings → Secrets and variables → Actions:

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | contents of `fastwa-release.p12.b64` (single line) |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | `fastwa` |
| `KEY_PASSWORD` | key password |

The keystore is not in this repo. Keep a backup of the `.p12` file and its password. Every future update has to be signed with the same key.

Local debug build (needs JDK 17 and Android SDK):

```bash
gradle assembleDebug
```

## Structure

```
app/src/main/java/com/fastwa/app/MainActivity.kt
app/src/main/res/layout/activity_main.xml
app/src/main/res/drawable/          # backgrounds, icons
app/src/main/res/font/inter.ttf
app/src/main/assets/licenses/       # license shipped in the APK
.github/workflows/android-release.yml
```

## Credits and licenses

- Inter font © The Inter Project Authors, SIL Open Font License 1.1. Full text in `licenses/Inter-OFL.txt` and inside the APK at `assets/licenses/Inter-OFL.txt`.
- FastWA is unofficial and not affiliated with WhatsApp or Meta. WhatsApp is a trademark of Meta Platforms, Inc.
