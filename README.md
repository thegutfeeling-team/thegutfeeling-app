# GutBrainScanner

**A free Android app that scores your gut health with a research questionnaire and explains how your food affects both your gut and your brain, with a source for every claim.**

Built in Java for the Conrad Challenge.

> GutBrainScanner is for learning. It is not a medical device and does not diagnose anything. Talk to a doctor about any symptoms that worry you.

---

## What it does

- **Gut health score:** a 37-question survey built on the GDST-25 (a published gut dysbiosis screening tool) gives a score from 0 to 89 and compares it with a real study group of 108 people.
- **Check any food, four ways:** take a photo of your meal, type it, scan a barcode, or photograph the nutrition label.
- **Explain the science:** every food is traced from ingredients to compounds to gut to brain. Each step has an evidence label (strong, moderate or early) and links to the study.
- **Built for teens too:** Under-18 mode, Student Mode, and advice written for younger users.
- **Private by default:** all data stays on the phone unless an adult user chooses to share it anonymously.

## Features

| Area | Features |
| --- | --- |
| Survey and score | GDST-25 based survey with scroll wheels and dropdowns, score ring, cohort comparison, what's helping, what to improve, score history, update answers |
| Food | Meal photo recognition (ML Kit), typed foods (124 foods), label OCR, barcode lookup via Open Food Facts, NOVA processing level, food log |
| Additive Decoder | Flags 11 additives (emulsifiers, sweeteners, dyes, nitrites, titanium dioxide and more) with a concern level, evidence level and source |
| Smart Swap | Better swaps for 33 foods, each with the reason and the swap's own gut verdict |
| Gut-Brain | 11 gut-brain compounds, habits from your survey, an animated "how food reaches your brain" pathway, whole-diet research |
| My Gut | Weekly plant variety (goal: 30), ultra-processed days, DI-GM diet-quality checklist, projected score |
| Student Mode | School lunch checks, exam-week focus foods, sleep and caffeine advice, a breathing break |
| Caffeine tracker | Daily total vs. 100 mg (teens) or 400 mg (adults), late-caffeine warning, 7-day history |
| Doctor/Parent Report | One-tap PDF summary made on the phone and shared by the user |
| Research library | Studies verified by two team members, plus new PubMed studies marked "not yet reviewed" |
| Accounts | Multiple accounts per phone, salted password hashes, per-account storage, Terms of Use and Privacy Policy |
| Design | 5 themes (the app icon changes too), custom icon set, themed popups |
| Languages | English, Spanish, Chinese (Simplified), Hindi, French |

## Research it's built on

The app's claims come from published research. The Sources page in the app links to all of them. Highlights:

- **GDST-25** gut dysbiosis screening questionnaire and its scored dataset
- **DI-GM** Dietary Index for Gut Microbiota (Kase et al., 2024)
- **American Gut Project** (the 30 plants a week goal)
- **Wastyk et al., 2021** fermented foods trial (Cell)
- **Jacka et al., 2017** SMILES diet and depression trial
- **Suez et al., 2022** artificial sweeteners and the microbiome (Cell)
- **Chassaing et al., 2015 and 2022** dietary emulsifiers (Nature; Gastroenterology)
- **Cryan et al., 2019** the microbiota-gut-brain axis (Physiological Reviews)
- **McCann et al., 2007** food dyes and hyperactivity (The Lancet)
- **FDA and American Academy of Pediatrics** caffeine and energy drink guidance

New studies are found daily by our Google Sheet backend and only become "verified" after two team members review them.

## Tech stack

- **Language:** Java (Android, AppCompat). Every screen is built in code; there are no XML layouts.
- **On-device AI:** Google ML Kit for text recognition, image labeling and barcode scanning
- **Data:** JSON files in `assets/` and SharedPreferences, stored per account
- **Food database:** [Open Food Facts](https://world.openfoodfacts.org/), free and open
- **Backend (optional, free):** Google Sheets plus Apps Script for.,