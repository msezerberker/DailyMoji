# Changelog

## 0.7.0
- Separate practice and scores into learning tabs, with repeatable five-question rounds excluding the daily emoji.
- Preserve legacy quiz results; persist round totals in JSON backups.

## 0.6.4
- Synchronize Today with the selected global source and with the individual widget used to open the app.

## 0.6.3
- Group settings into collapsible sections.
- Allow non-empty personal collections as exclusive global and per-widget emoji sources; validate backup source keys.
- Gravity effect now falls and bounces within screen boundaries.
- Preserve widget tap routing and overlay lifecycle.

## 0.6.2
- Restore the entire widget card as an app launch target while keeping the sparkle button a separate broadcast action.

## 0.6.1
- Start Emoji Rain with an explicit private broadcast rather than launching an activity.
- Separate sparkle action from main app click targets; request overlay permission explicitly in settings.

## 0.6.0
- Six configurable emoji effects, optional vibration and screen-off cleanup.
- Widget appearance editor and per-widget content settings.
- Custom emoji collections, discovery statistics and learning streaks.
- Extended backup validation, bilingual examples and optimized release builds.

## 0.5.2
- Emoji Rain uses a temporary transparent touch-through overlay instead of a dedicated screen.
- First use requires explicit Android display-over-other-apps permission.
- Repeat taps restart the effect; automatic cleanup after the burst or ten seconds.

## 0.5.1
- Widget sparkle button launches an emoji rain screen using that widget's current emoji.
- Initial automatic burst and continuous emission while holding the animation screen, with random directions and sizes.
- Animation stops when leaving the activity; no overlay permission required.

## 0.5.0
- Material 3 Compose screens and live settings preview.
- Individual widget theme, language and category overrides.
- Optional daily notifications and accent-insensitive ranked search.
- More original bilingual examples and search regression tests.

## 0.4.1
- Refresh live Glance state immediately when settings change, with WorkManager fallback.
- Highlight selected navigation tab and keep it visible in the horizontal menu.

## 0.4.0
- JSON backup and restore with validation and confirmation.
- Widget font, opacity and content visibility preferences.
- Copy/share emoji cards and daily quiz with saved statistics.
- Daily selection and date unit tests, catalog validation in CI.
- Debounced library search and adapter reuse; skip widget refresh when no widgets exist.
- Open-source contribution documentation.
- Additional original bilingual examples; remaining generated entries still need review.

## 0.3.0
- Searchable categorized catalog, daily category and hour, widget launch, release checks, launcher icon.
- CI version codes and optional persistent signing.

## 0.2.0
- 1,898 emoji catalog, five themes, bilingual UI, history and favorites.

## 0.1.0
- Daily widget and responsive layout.
