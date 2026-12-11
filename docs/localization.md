# Localization

Every user-facing string is Kotlin, in `app/src/main/java/com/github/kusl/wifiweakspot/core/i18n`. There
are no `strings.xml` translations apart from the launcher label.

## How it works

- Each area of the app has an interface: `CommonStrings`, `DomainStrings`, `AnalyzeStrings`,
  `SurveyStrings`, `HistoryStrings`, `ToolsStrings`, `SettingsStrings`. `Strings` groups them.
- Each language implements all of them, in its own folder (`en`, `es`, `ptbr`, `fr`, `de`, `it`, `ru`,
  `ja`, `ko`, `zhhans`). A missing translation is a compile error, never an English leak.
- Plain text is a `val`. Anything with a number or a name in it is a `fun`, so each language decides its
  own word order and plurals (Russian has `RuPlural.kt` for one / few / many).
- `AppLanguage` lists the shipped languages. `stringsFor(locale)` picks the catalog, matching the full
  tag before falling back to the language, and never swapping Chinese scripts. Anything else gets English.
- Screens read `strings` (a composition local); non-Compose code uses `appStrings`.

## Adding a string

1. Add the property or function to the right interface, with a one-line comment saying where it appears
   and how long it may be.
2. Add it to all ten language files.
3. Keep units, SSIDs, MAC addresses and protocol names (Wi-Fi, dBm, Mbps, DNS) untranslated unless a
   language writes them differently.

`StringsTest` fails if any string is blank in any language, and checks calendars, plurals and word order.
`TranslationMeaningTest` checks a few translations whose meaning is easy to get wrong.

## Adding a language

1. Copy the `en` folder, rename the package and the objects, and translate everything.
2. Add the language to `AppLanguage` in `Strings.kt`.
3. Add its tag to `app/src/main/res/xml/locales_config.xml`. Only list complete catalogs there; a test
   checks the two lists match.
