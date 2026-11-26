/*
 * Gut-Brain Lens — curated knowledge base (prototype)
 *
 * Every reference below was checked against PubMed (PMID verified) on 2026-11-22.
 * Evidence levels are reported SEPARATELY for:
 *   gut   = how well we know the food/compound changes the gut microbiome
 *   brain = how well we know that change matters for the brain via the gut
 * Levels: "strong" (replicated human trials), "moderate" (human trials or large
 * human cohorts), "emerging" (small human studies + animal mechanism),
 * "animal" (animal studies only), "speculative" (plausible, not shown).
 */

const REFS = {
  holscher2017: { cite: "Holscher HD. Gut Microbes 2017", title: "Dietary fiber and prebiotics and the gastrointestinal microbiota", org: "University of Illinois", type: "Review", pmid: "28165863", doi: "10.1080/19490976.2017.1290756" },
  sonnenburg2016: { cite: "Sonnenburg ED et al. Nature 2016", title: "Diet-induced extinctions in the gut microbiota compound over generations", org: "Stanford University", type: "Animal study", pmid: "26762459" },
  dalile2019: { cite: "Dalile B et al. Nat Rev Gastroenterol Hepatol 2019", title: "The role of short-chain fatty acids in microbiota–gut–brain communication", org: "KU Leuven", type: "Review", pmid: "31123355" },
  erny2015: { cite: "Erny D et al. Nat Neurosci 2015", title: "Host microbiota constantly control maturation and function of microglia in the CNS", org: "University of Freiburg", type: "Animal study", pmid: "26030851" },
  cardona2013: { cite: "Cardona F et al. J Nutr Biochem 2013", title: "Benefits of polyphenols on gut microbiota and implications in human health", org: "Hospital Virgen de la Victoria, Málaga", type: "Review", pmid: "23849454", doi: "10.1016/j.jnutbio.2013.05.001" },
  tzounis2011: { cite: "Tzounis X et al. Am J Clin Nutr 2011", title: "Prebiotic evaluation of cocoa-derived flavanols in healthy humans (randomized, double-blind, crossover)", org: "University of Reading", type: "Human RCT", pmid: "21068351", doi: "10.3945/ajcn.110.000075" },
  manghi2024: { cite: "Manghi P et al. Nat Microbiol 2024", title: "Coffee consumption is associated with intestinal Lawsonibacter asaccharolyticus abundance and prevalence across multiple cohorts", org: "University of Trento / Harvard T.H. Chan", type: "Human cohort", pmid: "39558133", doi: "10.1038/s41564-024-01858-9" },
  wastyk2021: { cite: "Wastyk HC et al. Cell 2021", title: "Gut-microbiota-targeted diets modulate human immune status", org: "Stanford University", type: "Human RCT", pmid: "34256014" },
  berding2023: { cite: "Berding K et al. Mol Psychiatry 2023", title: "Feed your microbes to deal with stress: a psychobiotic diet impacts microbial stability and perceived stress", org: "APC Microbiome Ireland, University College Cork", type: "Human RCT", pmid: "36289300", doi: "10.1038/s41380-022-01817-y" },
  bravo2011: { cite: "Bravo JA et al. PNAS 2011", title: "Ingestion of Lactobacillus strain regulates emotional behavior and central GABA receptor expression in a mouse via the vagus nerve", org: "University College Cork / McMaster", type: "Animal study", pmid: "21876150" },
  watson2018: { cite: "Watson H et al. Gut 2018", title: "A randomised trial of the effect of omega-3 PUFA supplements on the human intestinal microbiota", org: "University of Leeds", type: "Human RCT", pmid: "28951525", doi: "10.1136/gutjnl-2017-314968" },
  agus2018: { cite: "Agus A et al. Cell Host Microbe 2018", title: "Gut microbiota regulation of tryptophan metabolism in health and disease", org: "INRA / Sorbonne Université", type: "Review", pmid: "29902437", doi: "10.1016/j.chom.2018.05.003" },
  yano2015: { cite: "Yano JM et al. Cell 2015", title: "Indigenous bacteria from the gut microbiota regulate host serotonin biosynthesis", org: "Caltech", type: "Animal study", pmid: "25860609" },
  david2014: { cite: "David LA et al. Nature 2014", title: "Diet rapidly and reproducibly alters the human gut microbiome", org: "Harvard University", type: "Human trial", pmid: "24336217" },
  cani2007: { cite: "Cani PD et al. Diabetes 2007", title: "Metabolic endotoxemia initiates obesity and insulin resistance", org: "Université catholique de Louvain", type: "Animal study", pmid: "17456850" },
  koeth2013: { cite: "Koeth RA et al. Nat Med 2013", title: "Intestinal microbiota metabolism of L-carnitine, a nutrient in red meat, promotes atherosclerosis", org: "Cleveland Clinic", type: "Human + animal", pmid: "23563705" },
  arnone2022: { cite: "Arnone D et al. Clin Gastroenterol Hepatol 2022", title: "Sugars and gastrointestinal health", org: "Université de Lorraine / INSERM", type: "Review", pmid: "34902573", doi: "10.1016/j.cgh.2021.12.011" },
  chassaing2015: { cite: "Chassaing B et al. Nature 2015", title: "Dietary emulsifiers impact the mouse gut microbiota promoting colitis and metabolic syndrome", org: "Georgia State University", type: "Animal study", pmid: "25731162" },
  suez2014: { cite: "Suez J et al. Nature 2014", title: "Artificial sweeteners induce glucose intolerance by altering the gut microbiota", org: "Weizmann Institute of Science", type: "Animal + human", pmid: "25231862" },
  suez2022: { cite: "Suez J et al. Cell 2022", title: "Personalized microbiome-driven effects of non-nutritive sweeteners on human glucose tolerance", org: "Weizmann Institute of Science", type: "Human RCT", pmid: "35987213", doi: "10.1016/j.cell.2022.07.016" },
  engen2015: { cite: "Engen PA et al. Alcohol Res 2015", title: "The gastrointestinal microbiome: alcohol effects on the composition of intestinal microbiota", org: "Rush University Medical Center", type: "Review", pmid: "26695747", doi: "10.35946/arcr.v37.2.07" },
  leclercq2014: { cite: "Leclercq S et al. PNAS 2014", title: "Intestinal permeability, gut-bacterial dysbiosis, and behavioral markers of alcohol-dependence severity", org: "Université catholique de Louvain", type: "Human cohort", pmid: "25288760", doi: "10.1073/pnas.1415174111" },
  bajaj2019: { cite: "Bajaj JS. Nat Rev Gastroenterol Hepatol 2019", title: "Alcohol, liver disease and the gut microbiota", org: "Virginia Commonwealth University", type: "Review", pmid: "30643227", doi: "10.1038/s41575-018-0099-1" },
  lane2024: { cite: "Lane MM et al. BMJ 2024", title: "Ultra-processed food exposure and adverse health outcomes: umbrella review of epidemiological meta-analyses", org: "Deakin University / Johns Hopkins / INSERM", type: "Umbrella review", pmid: "38418082", doi: "10.1136/bmj-2023-077310" },
  biedermann2013: { cite: "Biedermann L et al. PLoS One 2013", title: "Smoking cessation induces profound changes in the composition of the intestinal microbiota in humans", org: "University Hospital Zurich", type: "Human study", pmid: "23516617", doi: "10.1371/journal.pone.0059260" },
  langat2025: { cite: "Langat R et al. Curr HIV/AIDS Rep 2025", title: "Cannabis use in HIV: impact on inflammation, immunity and the microbiome", org: "University of Minnesota", type: "Review", pmid: "39984806", doi: "10.1007/s11904-025-00729-0" },
  ren2020: { cite: "Ren M, Lotfipour S. Behav Pharmacol 2020", title: "The role of the gut microbiome in opioid use", org: "University of California, Irvine", type: "Review", pmid: "31895059", doi: "10.1097/FBP.0000000000000538" },
  herlihy2022: { cite: "Herlihy B, Roy S. Adv Drug Alcohol Res 2022", title: "Gut-microbiome implications in opioid use disorder and related behaviors", org: "University of Miami", type: "Review", pmid: "38390617", doi: "10.3389/adar.2022.10311" },
  benedict2016: { cite: "Benedict C et al. Mol Metab 2016", title: "Gut microbiota and glucometabolic alterations in response to recurrent partial sleep deprivation", org: "Uppsala University", type: "Human trial", pmid: "27900260", doi: "10.1016/j.molmet.2016.10.003" },
  bailey2011: { cite: "Bailey MT et al. Brain Behav Immun 2011", title: "Exposure to a social stressor alters the structure of the intestinal microbiota", org: "Ohio State University", type: "Animal study", pmid: "21040780" },
  sudo2004: { cite: "Sudo N et al. J Physiol 2004", title: "Postnatal microbial colonization programs the hypothalamic–pituitary–adrenal system for stress response in mice", org: "Kyushu University", type: "Animal study", pmid: "15133062" },
  clarke2014: { cite: "Clarke SF et al. Gut 2014", title: "Exercise and associated dietary extremes impact on gut microbial diversity", org: "University College Cork / Teagasc", type: "Human cohort", pmid: "25021423" },
  palleja2018: { cite: "Palleja A et al. Nat Microbiol 2018", title: "Recovery of gut microbiota of healthy adults following antibiotic exposure", org: "University of Copenhagen", type: "Human study", pmid: "30349083", doi: "10.1038/s41564-018-0257-9" },
  fung2017: { cite: "Fung TC et al. Nat Neurosci 2017", title: "Interactions between the microbiota, immune and nervous systems in health and disease", org: "Caltech", type: "Review", pmid: "28092661" },
  cryan2019: { cite: "Cryan JF et al. Physiol Rev 2019", title: "The microbiota–gut–brain axis", org: "University College Cork", type: "Review", pmid: "31460832" },
  valles2019: { cite: "Valles-Colomer M et al. Nat Microbiol 2019", title: "The neuroactive potential of the human gut microbiota in quality of life and depression", org: "KU Leuven / VIB", type: "Human cohort", pmid: "30718848" },
  kelly2016: { cite: "Kelly JR et al. J Psychiatr Res 2016", title: "Transferring the blues: depression-associated gut microbiota induces neurobehavioural changes in the rat", org: "University College Cork", type: "Human → animal transfer", pmid: "27491067" },
  zheng2016: { cite: "Zheng P et al. Mol Psychiatry 2016", title: "Gut microbiome remodeling induces depressive-like behaviors through a pathway mediated by the host's metabolism", org: "Chongqing Medical University", type: "Human → animal transfer", pmid: "27067014" },
  jacka2017: { cite: "Jacka FN et al. BMC Med 2017", title: "A randomised controlled trial of dietary improvement for adults with major depression (the 'SMILES' trial)", org: "Deakin University", type: "Human RCT", pmid: "28137247" },
  ghosh2020: { cite: "Ghosh TS et al. Gut 2020", title: "Mediterranean diet intervention alters the gut microbiome in older people (NU-AGE)", org: "University College Cork", type: "Human RCT", pmid: "32066625" },
  sampson2016: { cite: "Sampson TR et al. Cell 2016", title: "Gut microbiota regulate motor deficits and neuroinflammation in a model of Parkinson's disease", org: "Caltech", type: "Animal study", pmid: "27912057" }
};

/* Gut → brain communication routes */
const PATHWAYS = {
  scfa: {
    name: "Short-chain fatty acids",
    short: "SCFAs",
    how: "Bacteria ferment fiber into butyrate, propionate and acetate. These feed gut-lining cells, tighten the gut and blood–brain barriers, regulate brain immune cells (microglia) and signal through gut hormones and the vagus nerve.",
    brain: "Barrier integrity, microglia function, mood-related signalling",
    refs: ["dalile2019", "erny2015"]
  },
  barrier: {
    name: "Gut barrier & endotoxin",
    short: "Barrier / LPS",
    how: "When the gut lining or its mucus layer is weakened, bacterial fragments such as lipopolysaccharide (LPS) leak into the blood and trigger body-wide inflammation.",
    brain: "Inflammation reaching the brain; linked to depression, anxiety and craving in human studies",
    refs: ["leclercq2014", "cani2007"]
  },
  immune: {
    name: "Immune signalling & neuroinflammation",
    short: "Inflammation",
    how: "Gut microbes continuously train the immune system. Inflammatory molecules (e.g., IL-6) made in response to gut signals can affect the brain and its resident immune cells.",
    brain: "Neuroinflammation, a factor studied in depression and neurodegeneration",
    refs: ["fung2017", "erny2015", "sampson2016"]
  },
  tryptophan: {
    name: "Tryptophan → serotonin / kynurenine / indoles",
    short: "Tryptophan",
    how: "Microbes influence whether dietary tryptophan becomes serotonin (made by gut cells), kynurenine (favoured during inflammation) or indoles (bacterial products that support the gut barrier).",
    brain: "Serotonin and kynurenine balance; linked to mood and neuroinflammation",
    refs: ["agus2018", "yano2015"]
  },
  vagus: {
    name: "Vagus nerve",
    short: "Vagus",
    how: "The vagus nerve is a direct wire from gut to brainstem. In mice, a probiotic's effects on anxiety-like behaviour disappeared when the vagus was cut.",
    brain: "Stress and anxiety-related behaviour, GABA signalling",
    refs: ["bravo2011"]
  },
  hpa: {
    name: "Stress axis (HPA)",
    short: "Stress axis",
    how: "The microbiome helps set the body's cortisol stress response, and stress in turn reshapes the microbiome — a two-way loop.",
    brain: "Stress reactivity, anxiety",
    refs: ["sudo2004", "bailey2011"]
  },
  vascular: {
    name: "Vascular metabolites (TMAO)",
    short: "TMAO",
    how: "Gut bacteria turn L-carnitine and choline into TMA, which the liver converts to TMAO — a molecule linked to atherosclerosis.",
    brain: "Indirect: blood-vessel health underpins brain health (debated)",
    refs: ["koeth2013"]
  },
  glycemic: {
    name: "Glucose regulation",
    short: "Glucose",
    how: "Some food additives change microbes in ways that alter how the body handles blood sugar, with large person-to-person differences.",
    brain: "Indirect: blood-sugar control is a general brain-health risk factor",
    refs: ["suez2022"]
  }
};

/* Compounds / food components */
const COMPOUNDS = {
  fiber: {
    name: "Fermentable fiber & prebiotics",
    examples: "inulin, fructo-oligosaccharides, beta-glucan, pectin, resistant starch",
    impact: 3,
    gut: "Feeds fiber-fermenting bacteria that produce short-chain fatty acids. In mice, low-fiber diets depleted microbial diversity, and the losses compounded over generations.",
    up: ["Bifidobacterium", "Faecalibacterium", "Roseburia"],
    down: [],
    metabolites: ["butyrate", "propionate", "acetate"],
    brain: "SCFAs support gut and blood–brain barrier integrity and normal microglia function. Human brain-outcome evidence is still early; most mechanism work is in animals.",
    evGut: "strong", evBrain: "emerging",
    pathways: ["scfa", "barrier"],
    refs: ["holscher2017", "sonnenburg2016", "dalile2019", "erny2015"],
    query: '(dietary fiber[MeSH] OR prebiotics[MeSH] OR inulin) AND gastrointestinal microbiome[MeSH] AND (brain OR depression OR cognition)'
  },
  polyphenols: {
    name: "Polyphenols",
    examples: "flavanols (cocoa, tea), anthocyanins (berries), chlorogenic acid (coffee), hydroxytyrosol (olive oil)",
    impact: 2,
    gut: "Most polyphenols reach the colon unabsorbed, where microbes turn them into smaller bioactive molecules. In a human RCT, cocoa flavanols raised Bifidobacterium and Lactobacillus and lowered C-reactive protein. Coffee drinking is tied to the species Lawsonibacter asaccharolyticus across 20,000+ people.",
    up: ["Bifidobacterium", "Lactobacillus", "Lawsonibacter (coffee)"],
    down: ["some Clostridia groups"],
    metabolites: ["phenolic acids", "quinic acid (coffee)"],
    brain: "Polyphenol metabolites are anti-inflammatory and antioxidant. Links to mood and cognition come mainly from small trials and observational data.",
    evGut: "moderate", evBrain: "emerging",
    pathways: ["immune", "barrier"],
    refs: ["cardona2013", "tzounis2011", "manghi2024"],
    query: 'polyphenols[MeSH] AND gastrointestinal microbiome[MeSH] AND (brain OR cognition OR depression)'
  },
  cultures: {
    name: "Live microbes (fermented foods)",
    examples: "live cultures in yogurt, kefir, kimchi, sauerkraut, kombucha, miso",
    impact: 3,
    gut: "In a 10-week Stanford RCT, a diet high in fermented foods increased microbiome diversity and lowered 19 inflammatory proteins, including IL-6.",
    up: ["overall diversity", "lactic-acid bacteria"],
    down: [],
    metabolites: ["lactate", "bioactive peptides"],
    brain: "A 4-week diet rich in fermented and prebiotic foods reduced perceived stress in healthy adults (the drop was not significant compared with the control group). In mice, a Lactobacillus strain changed anxiety behaviour via the vagus nerve.",
    evGut: "strong", evBrain: "emerging",
    pathways: ["immune", "vagus"],
    refs: ["wastyk2021", "berding2023", "bravo2011"],
    query: '(fermented foods[MeSH] OR probiotics[MeSH]) AND (depression OR anxiety OR stress OR cognition) AND clinical trial[pt]'
  },
  omega3: {
    name: "Omega-3 fatty acids",
    examples: "EPA & DHA (oily fish), ALA (flax, chia, walnuts)",
    impact: 2,
    gut: "In a randomised trial, 4 g/day EPA+DHA reversibly increased SCFA-producing genera (Bifidobacterium, Roseburia, Lactobacillus) without changing overall diversity.",
    up: ["Bifidobacterium", "Roseburia", "Lactobacillus"],
    down: [],
    metabolites: ["more SCFA producers"],
    brain: "Omega-3s are structural brain fats with their own anti-inflammatory effects. The microbiome is one additional, less proven route.",
    evGut: "moderate", evBrain: "emerging",
    pathways: ["scfa", "immune"],
    refs: ["watson2018"],
    query: 'fatty acids, omega-3[MeSH] AND gastrointestinal microbiome[MeSH] AND (brain OR depression)'
  },
  tryptophan: {
    name: "Tryptophan",
    examples: "protein-rich foods: poultry, fish, eggs, dairy, legumes, seeds",
    impact: 1,
    gut: "Gut microbes steer tryptophan toward serotonin (made by gut cells), kynurenine (favoured during inflammation) or indoles (which strengthen the gut barrier).",
    up: [],
    down: [],
    metabolites: ["serotonin (gut)", "indoles", "kynurenine"],
    brain: "Most of the body's serotonin is made in the gut, and spore-forming gut bacteria boost it in mice. Gut serotonin does not cross into the brain, but the overall tryptophan balance is linked to mood and neuroinflammation.",
    evGut: "moderate", evBrain: "emerging",
    pathways: ["tryptophan"],
    refs: ["agus2018", "yano2015"],
    query: 'tryptophan[MeSH] AND gastrointestinal microbiome[MeSH] AND (kynurenine OR serotonin) AND (depression OR brain)'
  },
  satfat: {
    name: "Saturated fat (high intake)",
    examples: "fatty red & processed meat, butter, coconut oil, fried food",
    impact: -2,
    gut: "Switching people to an animal-based diet raised bile-tolerant microbes (Alistipes, Bilophila, Bacteroides) and reduced plant-fiber fermenters within days. In mice, high-fat feeding raised blood endotoxin (LPS).",
    up: ["Bilophila", "Alistipes", "Bacteroides"],
    down: ["Roseburia", "Eubacterium rectale", "Ruminococcus bromii"],
    metabolites: ["secondary bile acids", "LPS leakage (animal data)"],
    brain: "Endotoxin-driven inflammation is one proposed route to neuroinflammation and low mood.",
    evGut: "strong", evBrain: "emerging",
    pathways: ["barrier", "immune"],
    refs: ["david2014", "cani2007"],
    query: '(dietary fats[MeSH] OR high-fat diet[MeSH]) AND gastrointestinal microbiome[MeSH] AND (neuroinflammation OR depression OR cognition)'
  },
  carnitine: {
    name: "L-carnitine (red meat)",
    examples: "beef, lamb, pork",
    impact: -1,
    gut: "Gut bacteria convert carnitine to TMA, which the liver turns into TMAO. Habitual red-meat eaters made more TMAO after a carnitine challenge than vegans or vegetarians did.",
    up: ["TMA-producing bacteria"],
    down: [],
    metabolites: ["TMA → TMAO"],
    brain: "TMAO is studied mainly for cardiovascular risk. Any effect on the brain would come through blood-vessel health, and that link is still debated.",
    evGut: "strong", evBrain: "speculative",
    pathways: ["vascular"],
    refs: ["koeth2013"],
    query: 'trimethylamine N-oxide AND (cognition OR dementia OR stroke) AND gut microbiota'
  },
  sugar: {
    name: "Added sugars & fructose (excess)",
    examples: "table sugar, syrups, sweetened drinks, sweets",
    impact: -2,
    gut: "A review found that excess free sugar and high blood sugar can disrupt the intestinal barrier, increase gut permeability and drive dysbiosis. Most of this evidence comes from animal studies and human associations.",
    up: ["sugar-adapted, pro-inflammatory taxa"],
    down: ["diversity"],
    metabolites: ["increased permeability"],
    brain: "Barrier disruption feeds the inflammation route. Sugar-heavy foods are also central to the ultra-processed pattern associated with depression.",
    evGut: "emerging", evBrain: "emerging",
    pathways: ["barrier", "immune"],
    refs: ["arnone2022"],
    query: '(dietary sugars[MeSH] OR fructose[MeSH]) AND gastrointestinal microbiome[MeSH] AND (brain OR depression OR cognition)'
  },
  emulsifiers: {
    name: "Synthetic emulsifiers",
    examples: "carboxymethylcellulose (cellulose gum), polysorbate 80",
    impact: -2,
    gut: "In mice, low doses thinned the protective mucus layer, let bacteria reach the gut lining and promoted low-grade inflammation and metabolic syndrome.",
    up: ["mucus-degrading, pro-inflammatory bacteria"],
    down: [],
    metabolites: ["more bacterial flagellin and LPS"],
    brain: "There is no direct human evidence on the brain. Any relevance would come through the barrier and inflammation routes.",
    evGut: "animal", evBrain: "speculative",
    pathways: ["barrier", "immune"],
    refs: ["chassaing2015"],
    query: '(emulsifiers OR carboxymethylcellulose OR polysorbate 80) AND gut microbiota'
  },
  sweeteners: {
    name: "Non-nutritive sweeteners",
    examples: "saccharin, sucralose, aspartame, stevia",
    impact: -1,
    gut: "In a 120-person RCT, every sweetener tested changed the gut and oral microbiome. Saccharin and sucralose impaired glucose tolerance, the effect varied by person, and it transferred to mice through the participants' microbes.",
    up: [],
    down: [],
    metabolites: ["altered plasma metabolome"],
    brain: "Gut-mediated effects on the brain have not been shown directly. Blood-sugar control is an indirect brain-health factor.",
    evGut: "strong", evBrain: "speculative",
    pathways: ["glycemic"],
    refs: ["suez2014", "suez2022"],
    query: '(non-nutritive sweeteners[MeSH] OR sucralose OR aspartame OR saccharin) AND gastrointestinal microbiome[MeSH]'
  },
  ethanol: {
    name: "Alcohol (ethanol)",
    examples: "beer, wine, spirits",
    impact: -3,
    gut: "Alcohol shifts the microbiota and makes the gut more permeable, letting bacterial products (endotoxin) into the bloodstream.",
    up: ["Proteobacteria (in heavy use)"],
    down: ["Bifidobacterium", "Lactobacillus", "Faecalibacterium (in alcohol dependence)"],
    metabolites: ["LPS leakage", "altered bile acids"],
    brain: "In people with alcohol dependence, those with a leaky gut had higher depression, anxiety and craving scores after 3 weeks of abstinence, which suggests the gut plays a part in relapse risk.",
    evGut: "strong", evBrain: "moderate",
    pathways: ["barrier", "immune"],
    refs: ["engen2015", "leclercq2014", "bajaj2019"],
    query: '(ethanol[MeSH] OR alcohol drinking[MeSH]) AND gastrointestinal microbiome[MeSH] AND (brain OR depression OR craving)'
  },
  upf: {
    name: "Ultra-processed food pattern",
    examples: "packaged snacks, soft drinks, processed meats, instant meals",
    impact: -2,
    gut: "Ultra-processed foods usually combine several of the factors above at once: little fiber, added sugar, refined fat and additives.",
    up: [],
    down: ["diversity (typical pattern)"],
    metabolites: [],
    brain: "An umbrella review covering about 10 million people found convincing evidence linking higher ultra-processed food intake with anxiety and common mental disorders, and highly suggestive evidence for depression. These studies are observational, so they don't prove cause.",
    evGut: "emerging", evBrain: "moderate",
    pathways: ["immune"],
    refs: ["lane2024"],
    query: '(ultra-processed food OR ultraprocessed) AND (gut microbiota OR depression OR cognition)'
  }
};

/* Ingredients: [display name, aliases, {compound: level 1-3}, note?]  */
const INGREDIENTS = [
  // grains & legumes
  ["Oats", ["oat", "oats", "oatmeal", "porridge", "rolled oats"], { fiber: 3, polyphenols: 1 }],
  ["Barley", ["barley"], { fiber: 3 }],
  ["Whole-grain bread", ["whole wheat bread", "whole grain bread", "wholemeal bread", "whole-wheat bread", "rye bread", "sourdough"], { fiber: 2 }],
  ["Brown rice", ["brown rice", "wild rice"], { fiber: 1 }],
  ["White rice", ["white rice", "rice", "jasmine rice", "basmati"], {}, "Refined grain with little fiber. Cooked-then-cooled rice forms some resistant starch."],
  ["White bread", ["white bread", "bread", "bun", "burger bun", "bagel", "tortilla", "pita"], { upf: 1 }, "Refined flour; industrial sliced breads often count as ultra-processed."],
  ["Pasta", ["pasta", "spaghetti", "noodles", "macaroni", "penne"], { fiber: 1 }],
  ["Whole-wheat pasta", ["whole wheat pasta", "whole-wheat pasta", "whole grain pasta"], { fiber: 2 }],
  ["Quinoa", ["quinoa"], { fiber: 2, tryptophan: 1 }],
  ["Lentils", ["lentil", "lentils", "dal", "dhal"], { fiber: 3, polyphenols: 1, tryptophan: 1 }],
  ["Chickpeas", ["chickpea", "chickpeas", "garbanzo", "hummus"], { fiber: 3, tryptophan: 1 }],
  ["Beans", ["beans", "black beans", "kidney beans", "pinto beans", "navy beans", "cannellini"], { fiber: 3, polyphenols: 1 }],
  ["Tofu", ["tofu", "soy", "edamame", "soybeans"], { tryptophan: 2, polyphenols: 1 }],
  ["Tempeh", ["tempeh"], { fiber: 2, tryptophan: 2, polyphenols: 1 }],
  ["Peas", ["peas", "green peas", "split peas"], { fiber: 2 }],
  // vegetables
  ["Onion", ["onion", "onions", "shallot", "spring onion", "scallion"], { fiber: 2, polyphenols: 2 }],
  ["Garlic", ["garlic"], { fiber: 2 }],
  ["Leek", ["leek", "leeks"], { fiber: 2 }],
  ["Asparagus", ["asparagus"], { fiber: 2 }],
  ["Artichoke", ["artichoke", "jerusalem artichoke"], { fiber: 3, polyphenols: 2 }],
  ["Cruciferous vegetables", ["broccoli", "cauliflower", "cabbage", "brussels sprouts", "kale", "bok choy", "collard greens"], { fiber: 2, polyphenols: 1 }],
  ["Spinach & leafy greens", ["spinach", "lettuce", "arugula", "rocket", "chard", "greens", "salad"], { fiber: 1, polyphenols: 1 }],
  ["Carrot", ["carrot", "carrots"], { fiber: 1 }],
  ["Sweet potato", ["sweet potato", "sweet potatoes", "yam"], { fiber: 2 }],
  ["Potato", ["potato", "potatoes", "mashed potato"], { fiber: 1 }, "Cooled cooked potatoes contain resistant starch."],
  ["Tomato", ["tomato", "tomatoes", "tomato sauce", "marinara"], { polyphenols: 1, fiber: 1 }],
  ["Mushrooms", ["mushroom", "mushrooms", "shiitake"], { fiber: 2 }],
  ["Avocado", ["avocado", "guacamole"], { fiber: 2 }],
  ["Peppers", ["bell pepper", "peppers", "pepper", "chili", "chilli", "jalapeno"], { polyphenols: 1 }],
  ["Beetroot", ["beet", "beetroot", "beets"], { fiber: 1, polyphenols: 1 }],
  // fruit
  ["Banana", ["banana", "bananas", "plantain"], { fiber: 2 }, "Greener bananas contain more resistant starch."],
  ["Apple", ["apple", "apples", "pear", "pears"], { fiber: 2, polyphenols: 2 }],
  ["Berries", ["berries", "blueberries", "blueberry", "strawberries", "strawberry", "raspberries", "blackberries", "cranberries"], { polyphenols: 3, fiber: 2 }],
  ["Citrus", ["orange", "oranges", "grapefruit", "lemon", "lime", "mandarin"], { polyphenols: 2, fiber: 1 }],
  ["Grapes", ["grape", "grapes"], { polyphenols: 2 }],
  ["Pomegranate", ["pomegranate"], { polyphenols: 3 }],
  ["Kiwi", ["kiwi", "kiwifruit"], { fiber: 2 }],
  ["Mango", ["mango", "pineapple", "papaya"], { fiber: 1, polyphenols: 1 }],
  // nuts & seeds
  ["Almonds", ["almond", "almonds", "cashews", "pistachios", "hazelnuts", "nuts", "mixed nuts"], { fiber: 2, polyphenols: 1 }],
  ["Walnuts", ["walnut", "walnuts"], { omega3: 2, polyphenols: 2, fiber: 1 }],
  ["Flaxseed", ["flax", "flaxseed", "flaxseeds", "linseed"], { omega3: 3, fiber: 3 }],
  ["Chia seeds", ["chia", "chia seeds"], { omega3: 2, fiber: 3 }],
  ["Peanuts", ["peanut", "peanuts", "peanut butter"], { fiber: 1, tryptophan: 1 }],
  ["Pumpkin seeds", ["pumpkin seeds", "sunflower seeds", "seeds"], { tryptophan: 2, fiber: 1 }],
  // fats & oils
  ["Extra-virgin olive oil", ["olive oil", "extra virgin olive oil", "evoo"], { polyphenols: 2 }],
  ["Butter", ["butter", "ghee"], { satfat: 2 }],
  ["Coconut oil", ["coconut oil", "palm oil"], { satfat: 3 }],
  ["Vegetable oil", ["vegetable oil", "canola oil", "sunflower oil", "corn oil", "soybean oil"], {}, "Not curated yet: evidence on seed oils and the microbiome is limited and conflicting."],
  ["Margarine", ["margarine", "shortening"], { upf: 2 }],
  // fermented
  ["Yogurt (live cultures)", ["yogurt", "yoghurt", "greek yogurt", "skyr"], { cultures: 3, tryptophan: 1 }],
  ["Kefir", ["kefir"], { cultures: 3, tryptophan: 1 }],
  ["Kimchi", ["kimchi"], { cultures: 2, fiber: 1 }],
  ["Sauerkraut", ["sauerkraut"], { cultures: 2, fiber: 1 }, "Shelf-stable (pasteurised) sauerkraut has no live cultures. Choose refrigerated kinds."],
  ["Miso", ["miso"], { cultures: 1, polyphenols: 1 }, "Boiling miso kills its live cultures."],
  ["Kombucha", ["kombucha"], { cultures: 2, polyphenols: 1, sugar: 1 }],
  ["Aged cheese", ["cheddar", "parmesan", "gouda", "aged cheese", "feta", "mozzarella", "cheese"], { satfat: 2, cultures: 1, tryptophan: 1 }],
  ["Cottage cheese", ["cottage cheese"], { cultures: 1, tryptophan: 2 }],
  // animal protein
  ["Oily fish", ["salmon", "sardines", "sardine", "mackerel", "herring", "trout", "anchovies"], { omega3: 3, tryptophan: 2 }],
  ["Tuna", ["tuna"], { omega3: 2, tryptophan: 2 }],
  ["Shellfish & white fish", ["shrimp", "prawns", "cod", "tilapia", "fish"], { tryptophan: 2, omega3: 1 }],
  ["Eggs", ["egg", "eggs", "omelette", "omelet"], { tryptophan: 2 }],
  ["Poultry", ["chicken", "chicken breast", "turkey"], { tryptophan: 3 }],
  ["Red meat", ["beef", "steak", "ground beef", "lamb", "pork", "veal", "burger patty"], { carnitine: 3, satfat: 2, tryptophan: 2 }],
  ["Processed meat", ["bacon", "sausage", "ham", "hot dog", "salami", "pepperoni", "deli meat", "chorizo"], { carnitine: 2, satfat: 2, upf: 3 }],
  ["Milk", ["milk", "whole milk"], { satfat: 1, tryptophan: 1 }],
  ["Cream", ["cream", "heavy cream", "sour cream"], { satfat: 2 }],
  // processed / sweet
  ["Sugar & syrups", ["sugar", "brown sugar", "maple syrup", "syrup", "agave"], { sugar: 3 }],
  ["Honey", ["honey"], { sugar: 3, polyphenols: 1 }],
  ["High-fructose corn syrup", ["high fructose corn syrup", "hfcs", "corn syrup"], { sugar: 3, upf: 1 }],
  ["Soft drink", ["soda", "cola", "coke", "soft drink", "pop", "lemonade", "sweet tea"], { sugar: 3, upf: 2 }],
  ["Diet soft drink", ["diet soda", "diet coke", "coke zero", "zero sugar soda", "diet pop", "sugar free soda"], { sweeteners: 3, upf: 2 }],
  ["Energy drink", ["energy drink", "red bull", "monster"], { sugar: 2, upf: 2 }],
  ["Candy", ["candy", "sweets", "gummies", "lollipop"], { sugar: 3, upf: 2 }],
  ["Baked sweets", ["cookie", "cookies", "cake", "donut", "doughnut", "pastry", "pastries", "croissant", "muffin", "brownie", "pie"], { sugar: 2, satfat: 2, upf: 2, emulsifiers: 1 }, "Many packaged baked goods contain emulsifiers. Check the label."],
  ["Ice cream", ["ice cream", "gelato", "frozen dessert"], { sugar: 2, satfat: 2, emulsifiers: 1 }, "Many commercial ice creams contain polysorbate 80 or cellulose gum. Check the label."],
  ["Chips", ["chips", "crisps", "potato chips", "tortilla chips", "doritos"], { satfat: 1, upf: 2 }],
  ["French fries", ["french fries", "fries", "hash browns"], { satfat: 1, upf: 2 }],
  ["Fried chicken", ["fried chicken", "chicken nuggets", "nuggets", "chicken tenders"], { satfat: 2, upf: 2, tryptophan: 2 }],
  ["Instant noodles", ["instant noodles", "instant ramen", "cup noodles"], { upf: 3, satfat: 1 }],
  ["Sugary cereal", ["cereal", "breakfast cereal", "frosted flakes", "cornflakes"], { sugar: 2, upf: 2 }],
  ["Processed cheese", ["american cheese", "processed cheese", "cheese slices", "cheese spread", "nacho cheese"], { satfat: 2, upf: 3 }],
  ["Mayonnaise", ["mayonnaise", "mayo"], { upf: 1 }],
  ["Ketchup & sweet sauces", ["ketchup", "bbq sauce", "barbecue sauce", "sweet chili sauce"], { sugar: 2, upf: 1 }],
  ["Non-dairy creamer", ["creamer", "coffee creamer", "non-dairy creamer", "whipped topping"], { emulsifiers: 2, upf: 3, sugar: 1 }],
  ["Protein bar", ["protein bar", "granola bar", "cereal bar"], { sweeteners: 1, sugar: 1, upf: 2 }],
  ["Pizza", ["pizza"], { satfat: 2, upf: 2 }],
  ["Mac and cheese", ["mac and cheese", "macaroni and cheese", "mac n cheese", "boxed mac"], { satfat: 2, upf: 2 }],
  ["Popcorn", ["popcorn"], { fiber: 2 }, "Plain air-popped popcorn is a whole grain. Microwave and buttered kinds add fat and additives."],
  // additives named directly
  ["Carboxymethylcellulose", ["carboxymethylcellulose", "cellulose gum", "cmc", "e466"], { emulsifiers: 3 }],
  ["Polysorbate 80", ["polysorbate 80", "polysorbate", "e433", "tween 80"], { emulsifiers: 3 }],
  ["Sucralose", ["sucralose", "splenda"], { sweeteners: 3 }],
  ["Aspartame", ["aspartame", "equal", "nutrasweet"], { sweeteners: 3 }],
  ["Saccharin", ["saccharin", "sweet n low", "sweet'n low"], { sweeteners: 3 }],
  ["Stevia", ["stevia"], { sweeteners: 1 }, "In the 2022 human RCT, stevia changed the microbiome but did not significantly impair glucose tolerance."],
  // drinks & flavourings
  ["Coffee", ["coffee", "espresso", "latte", "cappuccino", "americano"], { polyphenols: 2 }],
  ["Green tea", ["green tea", "matcha"], { polyphenols: 3 }],
  ["Black tea", ["black tea", "tea", "chai"], { polyphenols: 2 }],
  ["Dark chocolate / cocoa", ["dark chocolate", "cocoa", "cacao", "cocoa powder"], { polyphenols: 3, fiber: 1, satfat: 1 }],
  ["Milk chocolate", ["milk chocolate", "chocolate", "chocolate bar"], { sugar: 2, satfat: 2, polyphenols: 1 }],
  ["Fruit juice", ["juice", "orange juice", "apple juice", "fruit juice"], { sugar: 2, polyphenols: 1 }],
  ["Beer", ["beer", "lager", "ale", "ipa", "cider"], { ethanol: 2, polyphenols: 1 }],
  ["Wine", ["wine", "red wine", "white wine", "rose", "prosecco", "champagne"], { ethanol: 2, polyphenols: 1 }],
  ["Spirits", ["vodka", "whiskey", "whisky", "rum", "tequila", "gin", "liquor", "spirits", "shot", "shots", "brandy"], { ethanol: 3 }],
  ["Cocktail", ["cocktail", "margarita", "mojito", "mixed drink"], { ethanol: 2, sugar: 2 }],
  ["Turmeric", ["turmeric", "curcumin", "curry powder"], { polyphenols: 1 }],
  ["Herbs & spices", ["black pepper", "cinnamon", "ginger", "oregano", "rosemary", "thyme", "cumin", "basil", "parsley", "cilantro"], { polyphenols: 1 }]
];

/* Habits & substance use */
const HABITS = {
  alcohol: {
    name: "Alcohol",
    icon: "🍷",
    levels: ["None", "Occasional (1–2 drinks/week)", "Regular (several days/week)", "Heavy or binge"],
    weights: [0, 1, 2, 4],
    impact: -1,
    gut: "Alcohol shifts gut bacteria and makes the gut more permeable, letting bacterial endotoxin into the blood. These changes can begin before any liver disease.",
    brain: "In alcohol-dependent patients, a leaky gut went with more depression, anxiety and craving after 3 weeks of abstinence. Researchers are studying the gut–brain axis as a target for preventing relapse.",
    evidence: "moderate",
    pathways: ["barrier", "immune"],
    refs: ["leclercq2014", "engen2015", "bajaj2019"],
    query: 'alcohol drinking[MeSH] AND gastrointestinal microbiome[MeSH] AND (depression OR craving OR brain)',
    support: true
  },
  smoking: {
    name: "Smoking / nicotine",
    icon: "🚬",
    levels: ["None", "Occasional", "Daily"],
    weights: [0, 1, 3],
    impact: -1,
    gut: "Quitting smoking produced large shifts in human gut bacteria (more Firmicutes and Actinobacteria, fewer Bacteroidetes and Proteobacteria) and higher diversity.",
    brain: "Nicotine acts directly on the brain's reward system. A gut-mediated effect on the brain is plausible but hasn't been established in humans.",
    evidence: "emerging",
    pathways: ["immune"],
    refs: ["biedermann2013"],
    query: '(smoking[MeSH] OR nicotine[MeSH]) AND gastrointestinal microbiome[MeSH] AND brain',
    support: true
  },
  cannabis: {
    name: "Cannabis",
    icon: "🌿",
    levels: ["None", "Occasional", "Weekly", "Daily"],
    weights: [0, 1, 2, 3],
    impact: -1,
    gut: "Human data are limited and mixed. Cannabinoids act on the gut's own endocannabinoid system, and in people with HIV, cannabis use has been tied to a distinct microbiome and lower inflammatory markers.",
    brain: "Cannabis's best-documented brain effects are direct and don't depend on the gut: on memory, attention and, with heavy adolescent use, psychosis risk. The gut-mediated part is still unclear.",
    evidence: "speculative",
    pathways: ["immune"],
    refs: ["langat2025"],
    query: '(cannabis[MeSH] OR marijuana use[MeSH] OR cannabinoids[MeSH]) AND gastrointestinal microbiome[MeSH]',
    support: true
  },
  opioids: {
    name: "Opioids (non-prescribed or long-term)",
    icon: "💊",
    levels: ["None", "Prescribed, short-term", "Long-term or non-prescribed use"],
    weights: [0, 1, 4],
    impact: -1,
    gut: "Opioids slow gut movement and, mostly in animal studies, cause dysbiosis and a weaker gut barrier.",
    brain: "Animal research links opioid-driven microbiome changes to tolerance, reward and withdrawal behaviour. Human evidence is still limited.",
    evidence: "animal",
    pathways: ["barrier", "immune"],
    refs: ["ren2020", "herlihy2022"],
    query: '(opioid-related disorders[MeSH] OR analgesics, opioid[MeSH]) AND gastrointestinal microbiome[MeSH]',
    support: true
  },
  sleep: {
    name: "Short sleep",
    icon: "🌙",
    levels: ["7+ hours most nights", "Sometimes under 6 hours", "Often under 6 hours"],
    weights: [0, 1, 2],
    impact: -1,
    gut: "Just two nights of partial sleep deprivation shifted the Firmicutes:Bacteroidetes ratio in young men and lowered their insulin sensitivity. The microbiome changes were subtle and short-term.",
    brain: "Sleep loss affects mood and cognition directly. The gut part of that effect is not yet clear.",
    evidence: "emerging",
    pathways: ["glycemic"],
    refs: ["benedict2016"],
    query: 'sleep deprivation[MeSH] AND gastrointestinal microbiome[MeSH]'
  },
  stress: {
    name: "Chronic stress",
    icon: "⚡",
    levels: ["Low", "Moderate", "High / constant"],
    weights: [0, 1, 2],
    impact: -1,
    gut: "In mice, social stress reshapes the gut microbiota, and germ-free mice show an exaggerated cortisol (HPA) stress response, so the link runs both ways.",
    brain: "This feedback loop may amplify anxiety. Human trials of stress-focused diets show modest effects.",
    evidence: "animal",
    pathways: ["hpa"],
    refs: ["bailey2011", "sudo2004", "berding2023"],
    query: 'stress, psychological[MeSH] AND gastrointestinal microbiome[MeSH] AND humans[MeSH]'
  },
  exercise: {
    name: "Regular exercise",
    icon: "🏃",
    levels: ["Rarely", "1–2 times/week", "3+ times/week"],
    weights: [0, 1, 2],
    impact: 1,
    gut: "Professional athletes had greater gut microbial diversity than controls, though their diets also differed.",
    brain: "Exercise has strong direct brain benefits. Improved microbial diversity may add to them.",
    evidence: "emerging",
    pathways: ["scfa", "immune"],
    refs: ["clarke2014"],
    query: 'exercise[MeSH] AND gastrointestinal microbiome[MeSH] AND (brain OR depression OR cognition)'
  },
  antibiotics: {
    name: "Recent antibiotics",
    icon: "💉",
    levels: ["None in last 6 months", "One course in last 6 months", "Multiple courses"],
    weights: [0, 1, 2],
    impact: -1,
    gut: "After 4 days of broad-spectrum antibiotics, healthy men lost Bifidobacterium and butyrate producers. Most of the microbiome recovered within about 6 weeks, but several species were still missing at 6 months.",
    brain: "Short-term loss of SCFA producers weakens the SCFA route. Never stop a prescribed antibiotic because of this. Ask your clinician about supporting recovery with fiber and fermented foods.",
    evidence: "moderate",
    pathways: ["scfa"],
    refs: ["palleja2018"],
    query: 'anti-bacterial agents[MeSH] AND gastrointestinal microbiome[MeSH] AND (brain OR depression OR anxiety)'
  }
};

/* Big-picture evidence shown in the "What the science says" section */
const BIG_PICTURE = [
  { text: "People with depression consistently show lower levels of certain bacteria (Coprococcus, Dialister) in a large Belgian population cohort.", refs: ["valles2019"] },
  { text: "Transferring gut microbes from people with depression into rodents produced depression-like behaviour, which suggests the microbiome can play a causal role.", refs: ["kelly2016", "zheng2016"] },
  { text: "In the SMILES randomised trial, improving diet quality improved symptoms in adults with major depression.", refs: ["jacka2017"] },
  { text: "A 1-year Mediterranean diet intervention shifted the gut microbiome in older adults toward taxa linked to better cognition and less frailty.", refs: ["ghosh2020"] },
  { text: "Gut microbes are needed for healthy brain immune cells (microglia) and influence neuroinflammation in models of Parkinson's disease.", refs: ["erny2015", "sampson2016"] },
  { text: "Overview of the whole microbiota–gut–brain axis: nerves, immune signals, microbial metabolites and hormones.", refs: ["cryan2019"] }
];

const EVIDENCE_LABELS = {
  strong: { label: "Strong", desc: "Replicated human trials" },
  moderate: { label: "Moderate", desc: "Human trials or large human cohorts" },
  emerging: { label: "Emerging", desc: "Small human studies plus animal mechanism" },
  animal: { label: "Animal data", desc: "Shown mainly in animals" },
  speculative: { label: "Speculative", desc: "Plausible but not yet shown" }
};
