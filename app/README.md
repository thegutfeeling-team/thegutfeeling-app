# Gut-Brain Lens

Type the ingredients of a meal and see:

1. **Which gut-active compounds** it contains (fiber, polyphenols, live cultures, omega-3s, emulsifiers, sweeteners, alcohol and more)
2. **What those compounds do to the gut microbiome**: bacteria that go up or down, and metabolites such as short-chain fatty acids, TMAO and endotoxin
3. **How those changes may reach the brain** through 8 gut-brain routes (SCFAs, gut barrier/LPS, inflammation, tryptophan/serotonin, vagus nerve, stress axis, TMAO, glucose)
4. **Risk flags** for foods and habits, including alcohol, smoking, cannabis, opioids, poor sleep, stress and antibiotics
5. **The research behind every claim**: 41 PubMed-verified papers from universities and research institutes, plus a live PubMed search for anything not curated yet

Evidence is graded **separately** for "does it change the gut?" and "does that gut change matter for the brain?", because the second link is usually much weaker. Keeping them apart stops the app from overstating what the science shows.

## Run it

No install is needed. Start the bundled static server:

```powershell
powershell -ExecutionPolicy Bypass -File serve.ps1
```

Then open http://localhost:8765/. Any static host works too (GitHub Pages, Netlify and so on).

| File | Purpose |
|---|---|
| `data.js` | Knowledge base: references, compounds, gut-brain pathways, ~106 ingredients, habits |
| `app.js` | Ingredient parser and matcher, scoring engine, UI rendering, live PubMed (NCBI E-utilities) |
| `index.html`, `styles.css` | UI (light and dark mode, responsive) |
| `serve.ps1` | Tiny local web server (PowerShell only, no Python or Node needed) |

## How the analysis works

```
"salmon, broccoli, beer"
   │  parse: split, strip quantities, longest-alias match
   ▼
ingredients ──► compounds (with level 1–3 per ingredient)
   │              e.g. salmon → omega-3 ●●●, tryptophan ●●
   ▼
compound effects on microbiome (taxa ▲▼, metabolites)  ── refs + evidence grade
   ▼
gut-brain pathways: net support / strain per route      ── refs
   ▼
brain relevance + risk flags (+ habits, weighted as ongoing exposures)
```

**Score**: the balance of supportive vs. straining contributions, `100·(P+4)/(P+N+8)`. Each compound is capped so one ingredient can't dominate, and a prior pulls small meals toward 50. It's a teaching aid, not a clinical metric.

---

## Plan for the full app

### 1. Data layer: food → compounds

| Need | Source to evaluate |
|---|---|
| Nutrients and fiber per food, with portion sizes | USDA **FoodData Central** API (public domain) |
| Detailed food chemistry (thousands of compounds) | **FooDB** |
| Polyphenol content by food | **Phenol-Explorer** |
| Packaged foods: additives (E-numbers), NOVA processing level, barcode scan | **Open Food Facts** API |

This replaces the hand-assigned "level 1–3" with real amounts (g fiber, mg polyphenols), so analysis can be **dose-aware**: two cloves of garlic shouldn't count the same as a bowl of lentils.

### 2. Evidence layer: compound → microbe → brain

This is the core of the product. Build it as a pipeline, not a static file:

1. **Harvest** papers from PubMed (E-utilities) and Europe PMC (REST API, with open-access full text) on a schedule, filtered by MeSH terms (`Gastrointestinal Microbiome`, `Brain-Gut Axis`, specific foods and compounds).
2. **Extract** structured claims with an LLM, for example `{exposure, microbe/metabolite, direction, outcome, population, design, n, duration, PMID}`. Use Claude with a strict JSON schema, and require every field to quote the abstract sentence it came from.
3. **Human review**: a nutrition scientist or microbiologist approves claims before they appear in the app. LLM extraction is a draft, never the final word.
4. **Grade** each claim (human RCT > cohort > animal > in-vitro; sample size; replication), along GRADE lines.
5. **Store** it as a knowledge graph: `Food —contains→ Compound —alters→ Taxon/Metabolite —acts via→ Pathway —linked to→ Outcome`, each edge carrying its citations and grade. Postgres with edge tables is enough to start; move to Neo4j only if queries need it.
6. Microbe-level reference databases worth evaluating for seeding the graph: **gutMGene** and **gutMDisorder**.

### 3. Explanation layer (LLM, grounded)

Use Claude to write the plain-language explanation for a specific meal, but **only from graph claims retrieved for that meal** (retrieval-augmented). The model must cite claim IDs. Strip any sentence that has no claim behind it, and never let the model invent a citation. The prototype's live PubMed panel is the seed of this feature.

### 4. Personalisation (later)

- Meal history: patterns over weeks matter more than one meal (fiber diversity, fermented-food frequency, drinking pattern)
- Optional upload of a microbiome test report, to adjust which effects are likely for that person (sweetener responses, for example, were strongly person-specific in Suez 2022)
- Mood and sleep journaling to show the user their own correlations, clearly labelled as correlations

### 5. Safety, ethics and compliance

- **Framing**: education and wellness, not diagnosis or treatment. Avoid disease claims ("prevents depression") so the app doesn't become a regulated medical device. Get a regulatory review before launch.
- **Substance-use content**: use a non-judgemental, harm-reduction tone and always surface help resources (the prototype shows the SAMHSA helpline at higher-risk levels). Never advise stopping prescribed medication.
- **Privacy**: diet, mood and substance-use data are sensitive health data. In the US, consumer health apps can fall under the FTC Health Breach Notification Rule and state laws such as Washington's My Health My Data Act. Collect the minimum, encrypt it, never sell it, and make deletion easy.
- **Age gating** for the substance-use features.

### 6. Suggested stack

- **Front end**: Next.js as a PWA first (works on phones without app-store review), then React Native/Expo if you need native features such as barcode scanning
- **Back end**: Python (FastAPI). The data and NLP ecosystem is better for the evidence pipeline.
- **DB**: Postgres (plus pgvector for semantic search over claims)
- **Jobs**: a scheduled worker for paper harvesting and extraction
- **LLM**: Claude (`claude-sonnet-5-5` for bulk extraction, `claude-opus-5-5` for review-quality synthesis)

### 7. Roadmap

| Phase | Deliverable |
|---|---|
| **0 (done)** | This prototype: curated knowledge base, analyzer, live PubMed |
| **1** | Real food database (FoodData Central plus Open Food Facts), dose-aware scoring, ~1,000 foods |
| **2** | Evidence pipeline: harvest → LLM extraction → expert review → graded knowledge graph |
| **3** | Accounts, meal history, weekly gut-brain trends, grounded LLM explanations |
| **4** | Diet-pattern analysis (Mediterranean, MIND, psychobiotic), habit tracking, microbiome-test import |

## Prototype limitations

- About 106 foods and 12 compound groups, with amounts approximate (levels 1–3) rather than measured
- Matching is keyword-based, so unusual dish names may not match; those fall back to a live PubMed search
- Live PubMed results are not graded. They are shown as leads, not conclusions.
- Not reviewed by a clinician or nutrition scientist yet. That review should happen before any public release.
