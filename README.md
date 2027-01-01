<p align="center">
  <img src="https://raw.githubusercontent.com/thegutfeeling-team/.github/main/profile/banner-app.svg" width="100%" alt="The GutFeeling Android app: your gut health, explained by real research.">
</p>

<p align="center">
  <a href="https://github.com/thegutfeeling-team/thegutfeeling-app/releases/latest"><img src="https://img.shields.io/badge/Download_for_Android-3DDC84?style=for-the-badge&logo=android&logoColor=0A0A0A" alt="Download for Android"></a>
  <a href="https://thegutfeeling-team.github.io"><img src="https://img.shields.io/badge/Try_the_website-0A0A0A?style=for-the-badge" alt="Try the website"></a>
  <img src="https://img.shields.io/badge/Java-0A0A0A?style=for-the-badge&logo=openjdk&logoColor=3DDC84" alt="Java">
  <img src="https://img.shields.io/badge/Conrad_Challenge-2026--27-0A0A0A?style=for-the-badge&labelColor=3DDC84" alt="Conrad Challenge 2026-27">
</p>

<p align="center">
  <b>A free Android app that scores your gut health with a research questionnaire<br>and explains how your food affects both your gut and your brain, with a source for every claim.</b>
</p>

> [!NOTE]
> The GutFeeling is for learning. It is not a medical device and does not diagnose anything. Talk to a doctor about any symptoms that worry you.

<img src="https://raw.githubusercontent.com/thegutfeeling-team/.github/main/profile/divider.svg" width="100%" alt="">

## What it does

| | |
|---|---|
| **Gut health score**<br>A 37-question survey built on the GDST-25 (a published gut dysbiosis screening tool) gives a score from 0 to 89 and compares it with a real study group of 108 people. | **Check any food, four ways**<br>Take a photo of your meal, type it, scan a barcode, or photograph the nutrition label. |
| **Explain the science**<br>Every food is traced from ingredients to compounds to gut to brain. Each step has an evidence label (strong, moderate or early) and links to the study. | **Built for teens too**<br>Under-18 mode, Student Mode, and advice written for younger users. |
| **Private by default**<br>All data stays on the phone unless an adult user chooses to share it anonymously. | **Make it yours**<br>5 themes (Kombucha, Blueberry, Beet, Turmeric, Key Lime) in light and dark, and 5 languages. |

<img src="https://raw.githubusercontent.com/thegutfeeling-team/.github/main/profile/divider.svg" width="100%" alt="">

## Screenshots

<p align="center">
  <img src="https://raw.githubusercontent.com/thegutfeeling-team/.github/main/profile/showcase-1.png" width="100%" alt="The GutFeeling app: Home with the gut health score, a food check for salmon and broccoli, and a Smart Swap from white bread to whole wheat bread.">
  <img src="https://raw.githubusercontent.com/thegutfeeling-team/.github/main/profile/showcase-2.png" width="100%" alt="The GutFeeling app: the food-to-brain animation, My gut this week, and the theme picker in dark mode.">
</p>

<img src="https://raw.githubusercontent.com/thegutfeeling-team/.github/main/profile/divider.svg" width="100%" alt="">

## Features

| Area | Features |
| --- | --- |
| **Survey and score** | GDST-25 based survey with scroll wheels and dropdowns, score ring, cohort comparison, what's helping, what to improve, score history, update answers |
| **Food** | Meal photo recognition (ML Kit), typed foods (124 foods), label OCR, barcode lookup via Open Food Facts, NOVA processing level, food log |
| **Additive Decoder** | Flags 11 additives (emulsifiers, sweeteners, dyes, nitrites, titanium dioxide and more) with a concern level, evidence level and source |
| **Smart Swap** | Better swaps for 33 foods, each with the reason and the swap's own gut verdict |
| **Gut-Brain** | 11 gut-brain compounds, habits from your survey, an animated "how food reaches your brain" pathway, whole-diet research |
| **My Gut** | Weekly plant variety (goal: 30), ultra-processed days, DI-GM diet-quality checklist, projected score |
| **Student Mode** | School lunch checks, exam-week focus foods, sleep and caffeine advice, a breathing break |
| **Caffeine tracker** | Daily total vs. 100 mg (teens) or 400 mg (adults), late-caffeine warning, 7-day history |
| **Doctor/Parent Report** | One-tap PDF summary made on the phone and shared by the user |
| **Research library** | Studies verified by two team members, plus new PubMed studies marked "not yet reviewed" |
| **Accounts** | Multiple accounts per phone, salted password hashes, per-account storage, Terms of Use and Privacy Policy |
| **Design** | 5 themes, each in light and dark with a Light / Dark / Auto switch; the app icon changes with the theme; custom icons; themed popups |
| **Languages** | English, Spanish, Chinese (Simplified), Hindi, French |

<img src="https://raw.githubusercontent.com/thegutfeeling-team/.github/main/profile/divider.svg" width="100%" alt="">

## Research it's built on

The app's claims come from published research. The Sources page in the app links to all of them. Highlights:

| Study | What we use it for |
|---|---|
| **GDST-25** | The gut dysbiosis screening questionnaire and its scored dataset |
| **DI-GM** (Kase et al., 2024) | The Dietary Index for Gut Microbiota checklist |
| **American Gut Project** | The goal of 30 plants a week |
| **Wastyk et al., 2021** (Cell) | Fermented foods trial |
| **Jacka et al., 2017** | SMILES diet and depression trial |
| **Suez et al., 2022** (Cell) | Artificial sweeteners and the microbiome |
| **Chassaing et al., 2015 and 2022** (Nature; Gastroenterology) | Dietary emulsifiers |
| **Cryan et al., 2019** (Physiological Reviews) | The microbiota-gut-brain axis |
| **McCann et al., 2007** (The Lancet) | Food dyes and hyperactivity |
| **FDA and American Academy of Pediatrics** | Caffeine and energy drink guidance |

New studies are found daily by our Google Sheet backend and only become "verified" after two team members review them.

<img src="https://raw.githubusercontent.com/thegutfeeling-team/.github/main/profile/divider.svg" width="100%" alt="">

## Tech stack

| | |
|---|---|
| **Language** | Java (Android, AppCompat). Every screen is built in code; there are no XML layouts. |
| **On-device AI** | Google ML Kit for text recognition, image labeling and barcode scanning |
| **Data** | JSON files in `assets/` and SharedPreferences, stored per account |
| **Food database** | [Open Food Facts](https://world.openfoodfacts.org/), free and open |
| **Backend** (optional, free) | Google Sheets plus Apps Script for anonymous research data and the research feed |
| **Reports** | Android PdfDocument |

## Project structure

```
app/src/main/
├── java/com/example/gutbrainscanner/
│   ├── *Activity.java        one file per screen (Home, FoodCheck, GutBrain, Settings...)
│   ├── BaseActivity.java     shared top bar, bottom tabs, theme and sign-in checks
│   ├── Ui, Themes, Icons, Dialogs, ScoreRing, FlowLayout, PathwayView   design system
│   ├── Survey, SurveyInputs  survey loading, scoring and inputs
│   ├── FoodAnalyzer, Additives, SmartSwap, OpenFoodFacts, GutBrain, Caffeine, HealthReport, Research
│   └── Accounts, GutStore, Underage, DataShare, AppIcon, L (translations)
├── assets/
│   ├── survey.json, foods.json, gutbrain.json, additives.json, swaps.json
│   ├── sources.json, cohort_scores.json, terms.json, config.json
│   └── i18n/                 es.json, fr.json, zh.json, hi.json
├── res/                      themes, logo, theme-colored app icons, file provider paths
└── AndroidManifest.xml
server/Code.gs                Google Sheet script (research data and PubMed feed)
tools/                        Python scripts that rebuild data files and translations (not part of the app)
```

<img src="https://raw.githubusercontent.com/thegutfeeling-team/.github/main/profile/divider.svg" width="100%" alt="">

## Getting started

1. Install [Android Studio](https://developer.android.com/studio).
2. Clone this repo: **File → New → Project from Version Control**, then paste the repo URL.
3. Let Gradle sync finish.
4. Plug in an Android phone with USB debugging on (or start an emulator) and press **Run ▶**.

The first launch asks for a language, then walks through account creation, the Terms, and the survey.

> [!TIP]
> Just want to try it? **[Download the APK](https://github.com/thegutfeeling-team/thegutfeeling-app/releases/latest)** on an Android phone, or use **[the website](https://thegutfeeling-team.github.io)**.

## Contributing (team)

- **Pull before you start, commit and push when you finish.** If a push is rejected, click **Merge** and push again.
- Keep side projects out of the `app/` folder.
- Ask in the group chat before editing a Java file someone else is working on.
- You can help without coding: review studies in the Research Sheet, add foods to `foods.json`, or fix translations in `tools/tr/`.

See the team guide for a full walkthrough of Android Studio, Git and the code.

<img src="https://raw.githubusercontent.com/thegutfeeling-team/.github/main/profile/divider.svg" width="100%" alt="">

## Privacy

- Accounts and data are stored only on the phone. Passwords are saved as salted PBKDF2 hashes, never as plain text.
- Anonymous research sharing is optional, asked once after setup, and can be turned off anytime. It never sends names, passwords, exact age, location, height, substance-use answers, photos or typed food text.
- Users under 18 can't share data at all.
- Barcode lookups send only the barcode number to Open Food Facts.

## Disclaimer

The GutFeeling is a student research project. Scores and food feedback are estimates for learning, based on published research and a screening questionnaire. They are not medical advice, a diagnosis, or a substitute for a doctor.

<p align="center"><sub>Part of <a href="https://github.com/thegutfeeling-team">The GutFeeling</a> · Know your gut. Feed your brain.</sub></p>
