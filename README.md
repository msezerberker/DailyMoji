# DailyMoji

One day. One emoji. One meaning.

An open-source Android home-screen widget and offline bilingual emoji library. Kotlin, Jetpack Glance and WorkManager. Android 8+.

## Install on your phone

- [GitHub Releases](https://github.com/msezerberker/DailyMoji/releases): signed APKs when signing is configured.
- [GitHub Actions](https://github.com/msezerberker/DailyMoji/actions): debug APK artifacts from successful builds. Debug signatures may differ between builds; export your JSON backup before switching signatures.

## Features
Daily emoji, responsive widgets, five themes, font size/opacity/content controls, Turkish and English, searchable categorized catalog, favorites, history, sharing, daily quiz, JSON backup and restore. The catalog is generated during CI from pinned Unicode CLDR 46 and Emoji 15.1 data. Curated examples are original; unreviewed examples are generated and labeled as such. Internet is used for GitHub release checks only at runtime. No backend or analytics.

## Build
JDK 17, Android SDK 35, Gradle 8.9, Python 3.
```sh
python3 tools/generate_emojis.py
python3 tools/test_catalog.py
gradle :app:testDebugUnitTest :app:assembleDebug
```
Daily refresh is approximate due to Android background scheduling.

## Signing
Keep the keystore outside the repository. CI uses DAILYMOJI_KEYSTORE_B64, DAILYMOJI_STORE_PASSWORD, DAILYMOJI_KEY_PASSWORD secrets and alias dailemoji. See GitHub Actions settings. Back up the key securely; never commit secrets. A first switch from debug to release signing may require uninstalling.

## License
Project code and original examples: MIT (LICENSE). Unicode data: separate Unicode license bundled as UNICODE-LICENSE.txt in generated assets. See https://www.unicode.org/license.txt.
