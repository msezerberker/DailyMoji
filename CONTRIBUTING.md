# Contributing to DailyMoji

Open an issue or submit a pull request. Keep changes small, explain the behavior, and include device screenshots for widget changes. Turkish and English should stay in sync.

For natural examples, add entries to app/src/main/assets/curated_examples.json. Each entry must contain emoji, meaning, example, meaningEn and exampleEn. Write original conversational examples rather than copying external messages. Avoid stereotypes and explain context-dependent meanings. Do not mark generic templates as curated.

Run python3 tools/generate_emojis.py, python3 tools/test_catalog.py and gradle :app:testDebugUnitTest before submitting. Test widget sizes, theme changes and offline operation when possible.

Never submit signing keys, passwords, user backups, or personal data.
