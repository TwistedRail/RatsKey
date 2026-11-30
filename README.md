# RatsKey

Keymonk revival project.

## Build

Open this directory in Android Studio, or use JDK 17 and an Android SDK with platform 35 installed. Run `./gradlew assembleDebug` from this directory. The minimum Android version is 6.0 (API 23).

The debug APK is written to `app/build/outputs/apk/debug/RatsKey-debug.apk`.

## Install the test build

Install the [RatsKey test APK](RatsKey-test.apk). This build installs alongside the earlier test keyboard. Its settings and learned words start fresh. Open **RatsKey**, enable it in Android keyboard settings, and select it as your input method.

---

# Quick overview 


## 1. Current project

| Property | Details |
|---|---|
| Application | RatsKey |
| Version | 2.29.4 |
| Package | com.ratskey.keyboard |
| Language | Java 17 |
| Minimum Android | Android 6.0 |
| Target Android | Android 15 (API 35) |
| Build system | Gradle 8.9 |
| Dependencies | Primarily native Android APIs |
| Source code | Approximately 9,000 lines of keyboard Java code |
| Internet permission | None |
| GitHub profile | TwistedRail |

## 2. Existing features

### Typing engine

- Simultaneous two-finger swipe typing.
- Conventional single-key typing.
- Dictionary-based word recognition and correction.
- Personal dictionaries for individual languages.
- Automatic capitalization, spacing and punctuation.
- Cursor navigation by holding and sliding the spacebar.
- Copy and paste controls.



### Multilingual support

There are keyboard configurations for seven languages:

- Arabic
- English
- French
- German
- Spanish
- Italian
- Hungarian

It also includes QWERTY, QWERTZ, AZERTY and Dvorak layouts.

The Arabic implementation comes with a 48,060-word dictionary, Arabic-Indic digits, diacritics, letter variants and elongation characters. _still a work in progress_

### Unicode and emoji

 it includes:

| Feature | Coverage |
|---|---:|
| Unicode entries | 310,341 |
| Emoji sequences | 3,963 |
| Unicode blocks | 350 |
| LaTeX command mappings | 3,004 |
| IBM CP437 characters | 256 |
| Windows CP1252 characters | 251 |

You can search for symbols by name, hexadecimal code point, decimal value, LaTeX command or Alt code.

There are bundled fonts for mathematical symbols, musical notation, emoji and other special characters, along with custom text emoticons.

### Appearance

- Unified Appearance & Themes manager with built-in presets and independent editable custom profiles.
- Customizable key and background colors.
- Interactive color picker.
- Optional linear and radial gradients with editable color stops, per-key or continuous scope, and live keyboard/picker/search/punctuation previews.
- Configurable keyboard dimensions and layouts.