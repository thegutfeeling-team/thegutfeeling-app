# GutBrainScanner: instructions for Claude

Android app (Java) for the Conrad Challenge. It scores gut health with a GDST-25 based survey and explains how food affects the gut and brain, with research sources. Users include teens (13+). Read README.md for the feature list.

## Ground rules
- **Java only.** No Kotlin, no Jetpack Compose, no XML layouts. Every screen is built in code using the helpers in `Ui.java`.
- **Keep it free.** No paid APIs or services. Allowed online services: Open Food Facts, our Google Sheet (server/Code.gs), PubMed.
- **Small, focused changes.** Change only what the task asks. Don't rename or reorganize files unless asked.
- **Explain changes simply.** The team is students; say what changed and how to test it on the phone.
- **Never** commit secrets, touch `local.properties`, or run the Android Gradle Plugin upgrade.

## Where things are
- Code: `app/src/main/java/com/example/gutbrainscanner/` (one `*Activity.java` per screen)
- Data: `app/src/main/assets/*.json` (survey, foods, gutbrain, additives, swaps, sources, terms, config)
- Translations: `app/src/main/assets/i18n/{es,fr,zh,hi}.json`, built from `tools/tr/` by `tools/build_i18n.py`
- Google Sheet backend: `server/Code.gs`
- Data generators (not part of the app): `tools/*.py`

## How the app is built
- Every screen extends `BaseActivity` and calls `setupPage(title, TAB_...)`, then adds views to `page`. After `super.onCreate(...)`, always add `if (isFinishing()) return;`.
- New screens must be added to `AndroidManifest.xml`.
- Design: use `Ui` (text, cards, buttons, chips, colors), `Icons.get(name, color)` (no emojis, ever), and `Dialogs` for every popup. Never use `AlertDialog`, `DatePickerDialog` or `Toast` directly; they ignore our themes.
- Colors come from `Ui.PRIMARY`, `Ui.TEXT`, etc. Never hard-code colors in screens, so all 5 themes keep working.
- Data per account: `GutStore` (uses `Accounts.storageName`). Never store data outside the current account.

## Languages
- All on-screen text goes through `Ui.text(...)` or `L.t(...)`, which translate it. Text set with `setText`/`setHint` directly must be wrapped in `L.t(...)`.
- For text with numbers, use `L.f("Logged {0} foods", n)`.
- When you add new English text, add translations for es, fr, zh and hi to `tools/tr/extra.json`, then run `python3 tools/build_i18n.py`. Never renumber `tools/strings_all.json`.
- Saved answers and shared data stay in English; only translate what's displayed.

## Health content rules (important)
- Every health claim needs a real, verifiable source (PubMed or an official body). Add new sources to `sources` in `assets/gutbrain.json` with a working link. Never invent studies, numbers or quotes.
- Use the evidence levels: `strong`, `moderate`, `early`. Mouse/animal-only findings are `early` and must say so.
- Say "linked to" for associations, not "causes". Never say a food cures or treats anything.
- The app is not a diagnosis; keep the existing disclaimers.

## Privacy and Under-18 mode (do not weaken)
- `Underage.isOn(...)` is true if birthday or survey age is under 18, or no age is given. In that mode: no data sharing, no substance questions, teen-specific advice.
- Anonymous sharing (`DataShare`) is opt-in and must never send: name, password, exact age, birthday, height, location, substance answers, photos or typed food text.
- Passwords are only stored as PBKDF2 hashes.

## Before you finish
- Make sure every Java file still compiles (matching braces, imports, no missing methods).
- Check JSON files are valid (`python3 -m json.tool file.json`).
- Tell the user exactly which files changed and what to test on the phone. We test on a Samsung Galaxy S10+.
- Use a clear commit message, e.g. "Add 10 snack foods to foods.json".
