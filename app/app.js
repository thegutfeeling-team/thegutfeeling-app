/* Gut-Brain Lens — analysis engine + UI (prototype, no build step) */

// ---------- helpers ----------
const $ = (sel, root = document) => root.querySelector(sel);
const esc = (s) => String(s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
const reEsc = (s) => s.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
const pubmedUrl = (pmid) => `https://pubmed.ncbi.nlm.nih.gov/${pmid}/`;

function refLink(id) {
  const r = REFS[id];
  if (!r) return "";
  return `<a class="ref" href="${pubmedUrl(r.pmid)}" target="_blank" rel="noopener" title="${esc(r.title)} — ${esc(r.org)}">${esc(r.cite)}<span class="ref-type">${esc(r.type)}</span></a>`;
}

function evBadge(level, prefix) {
  const e = EVIDENCE_LABELS[level];
  return `<span class="ev ev-${level}" title="${esc(e.desc)}">${prefix ? `<span class="ev-prefix">${prefix}</span>` : ""}${esc(e.label)}</span>`;
}

// ---------- ingredient matching ----------
const ALIAS_INDEX = INGREDIENTS.flatMap(([name, aliases, comp, note]) =>
  aliases.map((a) => ({ alias: a, re: new RegExp(`(^|[^a-z])${reEsc(a)}(e?s)?([^a-z]|$)`, "i"), ing: { name, comp, note } }))
).sort((a, b) => b.alias.length - a.alias.length);

const HABIT_WEIGHT = 8;
const UNIT_RE = /\b\d+([.,/]\d+)?\s*(g|kg|mg|ml|l|oz|lb|lbs|cups?|tbsp|tsp|tablespoons?|teaspoons?|slices?|pieces?|cans?|handfuls?|pinch|cloves?|grams?|servings?|x)?\b/gi;
// dish names containing "and"/"&" must not be split apart
const PROTECTED = INGREDIENTS.flatMap(([, aliases]) => aliases).filter((a) => / and | & /.test(a));

function splitInput(text) {
  for (const p of PROTECTED) text = text.replace(new RegExp(reEsc(p), "gi"), p.replace(/ and | & /g, "_n_"));
  return text
    .split(/[\n,;+]|\band\b|\bwith\b|&/i)
    .map((s) => s.replace(UNIT_RE, " ").replace(/\s+/g, " ").replace(/_n_/g, " and ").trim())
    .filter((s) => s.length > 1);
}

function matchIngredient(raw) {
  const t = " " + raw.toLowerCase().replace(/ & /g, " and ") + " ";
  const hit = ALIAS_INDEX.find((x) => x.re.test(t));
  return hit ? hit.ing : null;
}

// ---------- analysis ----------
function analyze(text, habitLevels) {
  const parts = splitInput(text);
  const items = parts.map((raw) => ({ raw, ing: matchIngredient(raw) }));

  // aggregate compounds
  const comp = {};
  for (const it of items) {
    if (!it.ing) continue;
    for (const [c, lvl] of Object.entries(it.ing.comp)) {
      comp[c] ??= { level: 0, sources: [] };
      comp[c].level += lvl;
      if (!comp[c].sources.includes(it.ing.name)) comp[c].sources.push(it.ing.name);
    }
  }

  // Score = balance of supportive vs straining contributions, shrunk toward 50
  // for small meals (PRIOR), with diminishing returns per compound (cap 6).
  const PRIOR = 4;
  const balance = (P, N) => Math.round((100 * (P + PRIOR)) / (P + N + 2 * PRIOR));
  let P = 0, N = 0;
  for (const [c, v] of Object.entries(comp)) {
    const x = COMPOUNDS[c].impact * Math.min(v.level, 6);
    x > 0 ? (P += x) : (N -= x);
  }
  const mealScore = balance(P, N);

  // habits are ongoing exposures, so they weigh more than a single meal
  const habits = [];
  let HP = 0, HN = 0;
  for (const [id, lvl] of Object.entries(habitLevels)) {
    const h = HABITS[id];
    const w = h.weights[lvl] ?? 0;
    if (lvl > 0) habits.push({ id, h, lvl, w });
    const x = h.impact * w * HABIT_WEIGHT;
    x > 0 ? (HP += x) : (HN -= x);
  }
  const overall = balance(P + HP, N + HN);

  // pathways
  const path = {};
  const addPath = (pid, val, label) => {
    path[pid] ??= { net: 0, plus: [], minus: [] };
    path[pid].net += val;
    (val >= 0 ? path[pid].plus : path[pid].minus).push(label);
  };
  for (const [c, v] of Object.entries(comp)) {
    const C = COMPOUNDS[c];
    for (const p of C.pathways) addPath(p, C.impact * Math.min(v.level, 6), C.name);
  }
  for (const { h, w } of habits) {
    if (w === 0) continue;
    for (const p of h.pathways) addPath(p, h.impact * w * HABIT_WEIGHT, h.name);
  }

  // flags: negative compounds & habits, ranked by severity
  const flags = [];
  for (const [c, v] of Object.entries(comp)) {
    const C = COMPOUNDS[c];
    if (C.impact < 0) flags.push({ kind: "compound", id: c, name: C.name, sev: -C.impact * v.level, sources: v.sources, ev: C.evBrain });
  }
  for (const { id, h, w, lvl } of habits) {
    if (h.impact < 0 && w > 0) flags.push({ kind: "habit", id, name: h.name, sev: w * 3, sources: [h.levels[lvl]], ev: h.evidence });
  }
  flags.sort((a, b) => b.sev - a.sev);

  return { items, comp, mealScore, overall, habits, path, flags, hasHabits: habits.some((x) => x.w !== 0) };
}

function scoreWord(s) {
  if (s >= 75) return ["Strongly supportive", "good"];
  if (s >= 58) return ["Supportive", "good"];
  if (s >= 43) return ["Mixed", "mid"];
  if (s >= 26) return ["Straining", "bad"];
  return ["Strongly straining", "bad"];
}

// ---------- rendering ----------
function renderResults(r) {
  const out = $("#results");
  const matched = r.items.filter((i) => i.ing).length;
  if (!r.items.length) {
    out.innerHTML = `<p class="empty">Add at least one ingredient to analyse.</p>`;
    return;
  }
  const [mealWord, mealTone] = scoreWord(r.mealScore);
  const [allWord, allTone] = scoreWord(r.overall);
  const pathIds = Object.keys(r.path).sort((a, b) => Math.abs(r.path[b].net) - Math.abs(r.path[a].net));
  const supported = pathIds.filter((p) => r.path[p].net > 0).length;
  const strained = pathIds.filter((p) => r.path[p].net < 0).length;
  const citedRefs = new Set();

  const cite = (ids) => ids.map((id) => (citedRefs.add(id), refLink(id))).join("");

  // --- summary
  let html = `
  <section class="summary">
    <div class="stat">
      <div class="stat-label">This meal's gut support</div>
      ${meter(r.mealScore, mealTone)}
      <div class="stat-value tone-${mealTone}">${mealWord}</div>
    </div>
    ${r.hasHabits ? `
    <div class="stat">
      <div class="stat-label">With your habits included</div>
      ${meter(r.overall, allTone)}
      <div class="stat-value tone-${allTone}">${allWord}</div>
    </div>` : ""}
    <div class="stat">
      <div class="stat-label">Gut–brain routes</div>
      <div class="stat-big"><span class="tone-good">${supported}</span> supported · <span class="tone-bad">${strained}</span> strained</div>
      <div class="stat-sub">of ${pathIds.length} routes touched by this meal</div>
    </div>
    <div class="stat">
      <div class="stat-label">Ingredients recognised</div>
      <div class="stat-big">${matched} / ${r.items.length}</div>
      <div class="stat-sub">${r.items.length - matched ? "Unrecognised items can be searched on PubMed below" : "All ingredients matched"}</div>
    </div>
  </section>`;

  // --- flags
  if (r.flags.length) {
    html += `<section class="block"><h2>Things to watch</h2><ul class="flags">` +
      r.flags.slice(0, 6).map((f) => {
        const sevLabel = f.sev >= 6 ? "High" : f.sev >= 3 ? "Moderate" : "Low";
        const target = f.kind === "compound" ? `c-${f.id}` : `h-${f.id}`;
        return `<li class="flag sev-${sevLabel.toLowerCase()}">
          <span class="sev">${sevLabel}</span>
          <div><a href="#${target}" class="flag-name">${esc(f.name)}</a>
          <div class="flag-src">${f.kind === "compound" ? "From: " : "Reported: "}${esc(f.sources.join(", "))}</div></div>
          ${evBadge(f.ev, "Brain link")}
        </li>`;
      }).join("") + `</ul></section>`;
  }

  // --- pathway map
  if (pathIds.length) {
    const maxAbs = Math.max(6, ...pathIds.map((p) => Math.abs(r.path[p].net)));
    html += `<section class="block"><h2>How this meal reaches your brain</h2>
      <p class="lede">Each row is a route between the gut and the brain. Bars show whether your meal and habits mostly <span class="tone-good">support</span> or <span class="tone-bad">strain</span> that route.</p>
      <div class="pmap">` +
      pathIds.map((pid) => {
        const P = PATHWAYS[pid], v = r.path[pid];
        const pct = Math.min(50, (Math.abs(v.net) / maxAbs) * 50);
        const side = v.net >= 0 ? "pos" : "neg";
        return `<div class="prow">
          <div class="pcontrib">
            ${v.plus.map((n) => `<span class="chip chip-good">${esc(n)}</span>`).join("")}
            ${v.minus.map((n) => `<span class="chip chip-bad">${esc(n)}</span>`).join("")}
          </div>
          <div class="pcenter">
            <div class="pname">${esc(P.name)}</div>
            <div class="dbar"><div class="dbar-mid"></div><div class="dbar-fill ${side}" style="${side === "pos" ? "left:50%" : `left:${50 - pct}%`};width:${pct}%"></div></div>
          </div>
          <div class="pbrain">${esc(P.brain)}</div>
        </div>`;
      }).join("") + `</div>
      <details class="explain"><summary>What these routes mean</summary>
        <dl>${pathIds.map((pid) => `<dt>${esc(PATHWAYS[pid].name)}</dt><dd>${esc(PATHWAYS[pid].how)} <span class="refs">${cite(PATHWAYS[pid].refs)}</span></dd>`).join("")}</dl>
      </details></section>`;
  }

  // --- ingredient breakdown
  html += `<section class="block"><h2>Ingredient breakdown</h2><div class="ing-table">` +
    r.items.map((it, idx) => {
      if (!it.ing) {
        return `<div class="ing-row unknown">
          <div class="ing-name">${esc(it.raw)}<span class="ing-match">Not in curated database yet</span></div>
          <div class="ing-comp"><button class="btn-ghost" data-live="${idx}" data-term="${esc(it.raw)}">Search PubMed for “${esc(it.raw)}” + gut microbiome</button>
          <div class="live" id="live-u-${idx}"></div></div>
        </div>`;
      }
      const chips = Object.entries(it.ing.comp).map(([c, l]) => {
        const C = COMPOUNDS[c];
        return `<a href="#c-${c}" class="chip ${C.impact > 0 ? "chip-good" : "chip-bad"}">${esc(C.name)}<span class="dots">${"●".repeat(l)}${"○".repeat(3 - l)}</span></a>`;
      }).join("") || `<span class="muted">No notable gut-active compounds in the database</span>`;
      return `<div class="ing-row">
        <div class="ing-name">${esc(it.raw)}${it.raw.toLowerCase() !== it.ing.name.toLowerCase() ? `<span class="ing-match">matched: ${esc(it.ing.name)}</span>` : ""}</div>
        <div class="ing-comp">${chips}${it.ing.note ? `<div class="note">${esc(it.ing.note)}</div>` : ""}</div>
      </div>`;
    }).join("") + `</div></section>`;

  // --- compound detail cards
  const compIds = Object.keys(r.comp).sort((a, b) => COMPOUNDS[b].impact * r.comp[b].level - COMPOUNDS[a].impact * r.comp[a].level);
  if (compIds.length) {
    html += `<section class="block"><h2>Compounds in your meal</h2><p class="lede">What each component does to gut microbes, and how that may reach the brain. Evidence is graded separately for each step.</p><div class="cards">` +
      compIds.map((c) => {
        const C = COMPOUNDS[c], v = r.comp[c];
        return `<article class="card ${C.impact > 0 ? "card-good" : "card-bad"}" id="c-${c}">
          <header><h3>${esc(C.name)}</h3><span class="from">from ${esc(v.sources.join(", "))}</span></header>
          <div class="examples">${esc(C.examples)}</div>
          <div class="ev-row">${evBadge(C.evGut, "Gut effect")}${evBadge(C.evBrain, "Brain link")}</div>
          <h4>In the gut</h4><p>${esc(C.gut)}</p>
          ${(C.up.length || C.down.length || C.metabolites.length) ? `<div class="taxa">
            ${C.up.length ? `<div><span class="arrow up">▲</span>${C.up.map(esc).join(", ")}</div>` : ""}
            ${C.down.length ? `<div><span class="arrow down">▼</span>${C.down.map(esc).join(", ")}</div>` : ""}
            ${C.metabolites.length ? `<div><span class="arrow mol">⬡</span>${C.metabolites.map(esc).join(", ")}</div>` : ""}
          </div>` : ""}
          <h4>Gut → brain</h4><p>${esc(C.brain)}</p>
          <div class="routes">${C.pathways.map((p) => `<span class="route">${esc(PATHWAYS[p].short)}</span>`).join("")}</div>
          <div class="refs">${cite(C.refs)}</div>
          <button class="btn-ghost" data-query="${esc(C.query)}" data-target="live-c-${c}">Latest research on PubMed</button>
          <div class="live" id="live-c-${c}"></div>
        </article>`;
      }).join("") + `</div></section>`;
  }

  // --- habits
  if (r.habits.length) {
    html += `<section class="block"><h2>Your habits & the gut–brain axis</h2><div class="cards">` +
      r.habits.map(({ id, h, lvl, w }) => `
        <article class="card ${h.impact > 0 ? "card-good" : w ? "card-bad" : ""}" id="h-${id}">
          <header><h3>${h.icon} ${esc(h.name)}</h3><span class="from">${esc(h.levels[lvl])}</span></header>
          <div class="ev-row">${evBadge(h.evidence, "Evidence")}</div>
          <h4>In the gut</h4><p>${esc(h.gut)}</p>
          <h4>Gut → brain</h4><p>${esc(h.brain)}</p>
          <div class="routes">${h.pathways.map((p) => `<span class="route">${esc(PATHWAYS[p].short)}</span>`).join("")}</div>
          <div class="refs">${cite(h.refs)}</div>
          ${h.support && w >= 2 ? `<div class="support">If you'd like support with ${esc(h.name.toLowerCase())}, free and confidential help is available. In the US, call the SAMHSA National Helpline: <strong>1-800-662-4357</strong> (24/7).</div>` : ""}
          <button class="btn-ghost" data-query="${esc(h.query)}" data-target="live-h-${id}">Latest research on PubMed</button>
          <div class="live" id="live-h-${id}"></div>
        </article>`).join("") + `</div></section>`;
  }

  // --- big picture
  html += `<section class="block"><h2>What the science says overall</h2><ul class="big">` +
    BIG_PICTURE.map((b) => `<li>${esc(b.text)} <span class="refs">${cite(b.refs)}</span></li>`).join("") + `</ul></section>`;

  // --- references
  html += `<section class="block"><h2>References (${citedRefs.size})</h2><ol class="reflist">` +
    [...citedRefs].map((id) => {
      const x = REFS[id];
      return `<li><a href="${pubmedUrl(x.pmid)}" target="_blank" rel="noopener">${esc(x.title)}</a>. ${esc(x.cite)}. <span class="muted">${esc(x.org)} · ${esc(x.type)} · PMID ${x.pmid}${x.doi ? ` · <a href="https://doi.org/${x.doi}" target="_blank" rel="noopener">DOI</a>` : ""}</span></li>`;
    }).join("") + `</ol></section>`;

  out.innerHTML = html;
  out.hidden = false;
  out.scrollIntoView({ behavior: "smooth", block: "start" });
}

function meter(score, tone) {
  return `<div class="meter" role="meter" aria-valuemin="0" aria-valuemax="100" aria-valuenow="${score}">
    <div class="meter-fill tone-bg-${tone}" style="width:${score}%"></div></div>
    <div class="meter-num">${score}<span>/100</span></div>`;
}

// ---------- live PubMed (NCBI E-utilities) ----------
const EUTILS = "https://eutils.ncbi.nlm.nih.gov/entrez/eutils/";
async function pubmedSearch(term, n = 5) {
  const p = `db=pubmed&retmode=json&tool=gutbrain-lens-prototype`;
  const s = await fetch(`${EUTILS}esearch.fcgi?${p}&retmax=${n}&sort=relevance&term=${encodeURIComponent(term)}`).then((r) => r.json());
  const ids = s.esearchresult?.idlist ?? [];
  const count = +(s.esearchresult?.count ?? 0);
  if (!ids.length) return { count, items: [] };
  const sum = await fetch(`${EUTILS}esummary.fcgi?${p}&id=${ids.join(",")}`).then((r) => r.json());
  return { count, items: ids.map((id) => ({ id, ...sum.result[id] })) };
}

async function runLive(btn, term, target) {
  const box = document.getElementById(target);
  btn.disabled = true;
  box.innerHTML = `<div class="muted">Searching PubMed…</div>`;
  try {
    const humanOnly = $("#humanOnly").checked;
    const reviewFirst = $("#recentOnly").checked;
    let q = term;
    if (humanOnly) q += " AND humans[MeSH]";
    if (reviewFirst) q += ` AND ("last 5 years"[dp])`;
    const { count, items } = await pubmedSearch(q);
    if (!items.length) {
      box.innerHTML = `<div class="muted">No PubMed results for this query. Try loosening the filters.</div>`;
    } else {
      box.innerHTML = `<div class="live-head">${count.toLocaleString()} PubMed results · top ${items.length} by relevance</div><ul>` +
        items.map((a) => {
          const types = (a.pubtype || []).filter((t) => /review|trial|meta/i.test(t));
          return `<li><a href="${pubmedUrl(a.id)}" target="_blank" rel="noopener">${esc(a.title)}</a>
            <div class="muted">${esc(a.authors?.[0]?.name ?? "")}${a.authors?.length > 1 ? " et al." : ""} · ${esc(a.source)} · ${esc((a.pubdate || "").slice(0, 4))}
            ${types.map((t) => `<span class="ptype">${esc(t)}</span>`).join("")}</div></li>`;
        }).join("") +
        `</ul><a class="live-more" href="https://pubmed.ncbi.nlm.nih.gov/?term=${encodeURIComponent(q)}" target="_blank" rel="noopener">See all on PubMed →</a>
        <div class="muted small">Live results are not yet reviewed or graded. Check study type before relying on them.</div>`;
    }
  } catch (e) {
    box.innerHTML = `<div class="muted">Couldn't reach PubMed (${esc(e.message)}). Check your connection.</div>`;
  } finally {
    btn.disabled = false;
  }
}

// ---------- habits form ----------
function renderHabits() {
  $("#habits").innerHTML = Object.entries(HABITS).map(([id, h]) => `
    <label class="habit">
      <span class="habit-name">${h.icon} ${esc(h.name)}</span>
      <select data-habit="${id}">${h.levels.map((l, i) => `<option value="${i}">${esc(l)}</option>`).join("")}</select>
    </label>`).join("");
}

function readHabits() {
  const o = {};
  document.querySelectorAll("[data-habit]").forEach((s) => (o[s.dataset.habit] = +s.value));
  return o;
}

// ---------- wiring ----------
const EXAMPLES = {
  "Mediterranean bowl": "quinoa, chickpeas, spinach, tomato, extra virgin olive oil, salmon, walnuts, lemon",
  "Fast-food combo": "burger bun, ground beef, american cheese, bacon, french fries, ketchup, cola",
  "Gut-friendly breakfast": "oats, kefir, blueberries, chia seeds, coffee",
  "Night out": "pizza, beer, vodka, ice cream"
};

document.addEventListener("DOMContentLoaded", () => {
  renderHabits();
  $("#examples").innerHTML = Object.keys(EXAMPLES).map((k) => `<button type="button" class="pill" data-ex="${esc(k)}">${esc(k)}</button>`).join("");
  $("#examples").addEventListener("click", (e) => {
    const k = e.target.dataset?.ex;
    if (k) { $("#meal").value = EXAMPLES[k]; run(); }
  });
  $("#form").addEventListener("submit", (e) => { e.preventDefault(); run(); });
  $("#results").addEventListener("click", (e) => {
    const b = e.target.closest("button");
    if (!b) return;
    if (b.dataset.query) runLive(b, b.dataset.query, b.dataset.target);
    if (b.dataset.live !== undefined) runLive(b, `"${b.dataset.term}" AND (gastrointestinal microbiome[MeSH] OR gut microbiota)`, `live-u-${b.dataset.live}`);
  });
  $("#dbStats").textContent = `${INGREDIENTS.length} foods · ${Object.keys(COMPOUNDS).length} compounds · ${Object.keys(PATHWAYS).length} gut–brain routes · ${Object.keys(REFS).length} verified papers`;
});

function run() {
  renderResults(analyze($("#meal").value, readHabits()));
}
