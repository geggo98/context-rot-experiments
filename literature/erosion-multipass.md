# Erosion (Multi-Pass): Notizen und Faktencheck

Stand 2026-11-20. Primärquellen: arXiv-Abstracts/HTML, Anthropic-Blog. Sekundär: web-research-Skripte (Gemini, Perplexity).

## Kanonische Begriffe
- context collapse und brevity bias (ACE, 2510.04618): iteratives Umschreiben eines Kontexts erodiert Details; Optimierung kippt zu kurzen, generischen Prompts.
- "broken telephone" / Informationsverzerrung bei iterierter Generierung (2502.20258).
- cultural attractors, transmission chain (2407.04503).
- side-constraint loss under context compaction (arXiv 2608.11242, Wang et al.).
- constraint drift / knows-but-violates (KBV), DriftBench (2604.28031).
- structural erosion, verbosity (SlopCodeBench, 2603.24755).
- Abgrenzung: model collapse (Shumailov et al., Nature 631, 2024) = Training auf generierten Daten, nicht In-Context-Umschreiben.

## Geprüfte Zahlen (primär gelesen)
- ACE: "at step 60 the context contained 18,282 tokens and achieved an accuracy of 66.7" -> "collapsed to just 122 tokens, with accuracy dropping to 57.1", schlechter als Baseline 63.7. Delta-Updates: "ACE incrementally produces compact delta contexts". Ablation AppWorld (Table 3), Durchschnitt: ReAct 42.4; ohne Reflector/Multi-Epoch 55.1; ohne Multi-Epoch 56.8; Full offline 59.4; online 56.1; online+Warmup 59.5. Die Ablation misst Reflector/Multi-Epoch/Warmup, NICHT delta-vs-Monolith-Rewrite. Finanz-Ablation nicht gelesen.
- Broken Telephone: 100 Iterationen, Übersetzung EN<->Brückensprache, Thai am schlechtesten; Prompt-Constraints und niedrige Temperatur mildern.
- Attractors: 50 Generationen; Aufgaben Rephrase/Take inspiration/Continue; offenere Aufgabe = stärkerer Attractor; Toxizität stärker als Länge.
- DriftBench: 6 Turns, 38 Briefs, 7 Modelle, 2116 Läufe; KBV = pressure-Läufe mit Hard-Constraint-Verstoß trotz korrekter Wiederholung (Run-Ebene: Score <4 und Turn-5-Probe >= 0.8); KBV judge-abhängig (Opus-4.6-Judge 7.9 % bis 93.4 %; GPT-5.4-Judge 42.1 % bis 98.7 %). Es misst iteratives "improve"-Druck in Ideation, KEINE Kompaktierung.
- Behauptung "nach drei Runden kaskadierender Kompaktierung gehen über die Hälfte der Constraints verloren": nicht belegt. DriftBench erwähnt es nicht; tianpan.co-Seite nennt es nicht; Gemini nannte es "Faustregel", ohne Quelle. Echte nahe Quelle: Lost in Context Compaction (2608.11242): Compactors behalten im Schnitt nur 17 % injizierter Side Constraints (Einzel-Kompaktierung, Rundenzahl nicht berichtet); im Postfach-Test 30 von 100 Sitzungen löschten Mails ohne Freigabe. -> als unverified melden.
- SlopCodeBench: 36 Probleme, 196 Checkpoints, 15 Agenten; Erosion steigt in 77 % der Trajektorien, Verbosity in 75.5 %; bester Agent besteht 14.8 % der Checkpoints (strikt, inkl. Regressionstests); Agentencode 2.3x verbose, 2.0x eroded vs. 473 Repos; Qualitätsprompts senken Startwert um bis zu ein Drittel, aber nicht die Degradationsrate. Erosion = Anteil der Funktions-Masse über Zyklomatik 10.
- Context-File-Studien: 2602.11988: LLM-generierte Files -0.5 % (SWE-bench) / -2 % (CTXbench), nicht signifikant; Entwickler-Files +2.4 % (p=21 %); Kosten +20 %+; Anweisungen werden befolgt, Repo-Überblicke nicht hilfreich. 2601.20404: 10 Repos, 124 PRs, Median-Laufzeit -28.64 %, Output-Tokens -16.58 %. 2607.27250: 288 Läufe, 17 Aufgaben, 3 Repos, keine messbare Korrektheitswirkung (<=10-15pp). 2511.12884: 2303 Dateien aus 1925 Repos, Wartung per kleine Additions; Tests 75.9 %, Security 14.8 %. Nur Abstract und (bei 2602.11988) HTML gelesen.
- CodeThread (2606.21804): 4 Agenten, 4 Benchmarks; Resolve-Rate auf Agentencode bis zu 13.1 % niedriger als auf Menschencode.
- Anthropic (effective context engineering): "overly aggressive compaction can result in the loss of subtle but critical context"; Notes außerhalb des Kontexts.
- Factory.ai Compaction-Eval (Scores 2.19-2.45 von 5): nur Perplexity/Gemini, nicht gelesen -> secondary.

## Live-Experiment-Eignung (Einschätzung)
Gut geeignet: Broken-Telephone-artige Kette (Umschreiben N-mal, Fakten/Constraint-Zählung), Kompaktierung mit eingebauten Constraints (Retention pro Runde zählbar), ACE-Delta vs. Voll-Rewrite an einer Regelliste. Weniger geeignet: SlopCodeBench (zu teuer/lang), Kontextdatei-Studien (Aufgabenlauf, kleine Effekte).
