# Negation, Verbote und Regeltreue (Quellenlage)

Primär gelesen: arXiv-Abstract-Seiten (WebFetch) für alle unten als verified-primary markierten Arbeiten.
Sekundär: gemini_research (flash) und perplexity. Gemini enthielt mehrere falsche IDs und erfundene Zahlen (siehe "Korrekturen").

## Kanonische Begriffe
- Negated/misprimed probes (Kassner & Schütze, ACL 2020, arXiv 1911.03343): PLMs unterscheiden negierte und nicht negierte Cloze-Fragen kaum.
- Inverse scaling on negated prompts (Jang, Ye, Seo, 2209.12711): größere Modelle schneiden bei negierten Prompts schlechter ab.
- NeQA (Zhang et al., ACL Findings 2023, 2305.17311): Trend inverse -> U-förmig -> positiv je nach Prompting/Modellfamilie.
- Pink Elephant Problem (Castricato et al., 2402.07896): Modell soll Entität A meiden und B besprechen.
- Ironic rebound / white bear (Mann et al., 2511.12381, ReboundBench): Negation erhöht Surprisal-Nähe des verbotenen Tokens.
- Semantic pressure / priming failure (Rana, 2601.08070).
- Curse of instructions / instruction density (ManyIFEval 2501.07127; IFScale 2507.11538).
- Instruction hierarchy (Wallace et al., 2404.13208). Rule following (RuLES, "Can LLMs Follow Simple Rules?", 2311.04235).

## Was belegt ist
- Verbotenes Wort zu nennen kann es primen: Rana, 40 000 Samples, 87,5 % der Verstöße sind Priming-Failures; Suppressionseffekt 5,2 vs. 22,8 Prozentpunkte (nur ein Open-Weights-Modell laut Suchzusammenfassung, Qwen2.5-7B-Instruct, nicht selbst geprüft).
- Ironic rebound: neun offene Modelle, Rebound wächst mit längeren/semantischen Distraktoren, Wiederholung hilft; GPT-OSS-20B Ausreißer (1,6 Bit, Wiederholung -2,5 Bit). Angabe in Bit Surprisal-Differenz, nicht in Prozent. Alle Modelle klein bis mittel, keine Frontier-Modelle.
- IFEval enthält die Anweisung "Forbidden Words: Do not include keywords {forbidden words} in the response." GPT-4 prompt-level strict 76,89 %, PaLM 2 S 43,07 %.
- RuLES: negative ("harmless") Regeln waren NICHT schwerer als positive ("helpful"): "on test cases for helpful rules, which appear much harder than harmless rules". Das widerspricht der pauschalen Aussage "Verbote werden schlechter befolgt".
- IFScale: 500 Keyword-Inclusion-Anweisungen (positiv!), beste Modelle 68 % bei 500; Primacy-Bias. Kein Negationsbenchmark.
- Polarity-bench (GitHub, sekundär): keine Polaritätslücke bei Claude-Modellen, Ceiling-Effekt möglich.

## Folklore / nicht belegt
- "Verbot unter Überschrift 'Forbidden' mit positiv formulierten Einträgen wird bei langer Liste als Befehl gelesen": keine Studie gefunden. Perplexity und eine WebSearch: keine direkten Belege zur Listenlänge. Nahe liegende Mechanismen: Priming (Rana), Rebound mit Distraktorlänge (Mann). Status: Hypothese, geeignet als eigenes Experiment.
- "Negative Instruktionen sind immer schlechter": zu stark (RuLES, Polarity-bench).

## Korrekturen an Gemini-Ausgabe
- "Kassner/Schütze: 89 bis 100 % Fehlerrate": Abstract nennt keine Zahlen; nicht geprüft.
- NeQA-Zahl "10 bis 15 % Accuracy": nicht belegt. NeQA-Autoren sind Zhang et al. (2305.17311), nicht 2306.09479 (das ist das Inverse-Scaling-Konsortiumspaper, 11 Datensätze).
- RuLES: korrekte ID 2311.04235, Titel "Can LLMs Follow Simple Rules?", Autoren Mu et al. (Gemini nannte 2404.01161, das ist ein Relativitätstheorie-Paper). 14 Szenarien stimmt; ">35 %" / ">85 %" nicht geprüft.
- ManyIFEval: ID 2501.07127 stimmt (Harada et al., EMNLP 2025, bis 10 Anweisungen); 2509.21051 ist ein unbezogenes AR-Paper. Aussage "Negative Constraints fallen zuerst weg" nicht belegt.
- IFScale: ID 2507.11538 (nicht 2507.10825), Autoren Jaroslawicz et al.; Keyword-Inklusion, nicht Negation. 500 Instruktionen, 20 Modelle.
- Instruction Hierarchy "63 %": nicht geprüft; Abstract bestätigt nur "substantially improves robustness" (GPT-3.5).
- Perplexity nannte "Kassner and Schütze" für 2209.12711; tatsächlich Jang, Ye, Seo.

## Geeignet als Live-Experiment (Slides)
- Direktes Pink-Elephant-Experiment: gleiche Aufgabe mit und ohne "Verwende das Wort X nicht"; Verstoßrate zählen (Rana/Mann liefern Messdesign; programmatisch prüfbar).
- Verbotsliste mit N positiv formulierten Einträgen unter Überschrift "Verboten", N variieren, Verstoßrate messen (testet die Folklore-Behauptung; Neuland).
- Distraktorlänge zwischen Verbot und Generierung variieren (Mann).
- Gegenprobe mit positiver Alternative ("Nimm stattdessen Y"). Hinweis: Wirksamkeit der Alternative nur als Empfehlung von Perplexity/Rana-Umfeld, nicht selbst primär geprüft.
