# Befunde zum Entwurf (Faktencheck und Gegenlesen)

## F1 [live-experiment: risk understated]
Stelle: Für die Erosion empfiehlt sich eine aufgezeichnete Kette aus Studie 9 ... | **A. Gebot gegen Verbot** (Studie 7: `none`, `ban-8`, `req-8`) | Dieselben 8 Einträge: unter „forbidden“ kein Leak, unter „required“ Leaks bei allen Modellen | ... | gering; Sol folgt Geboten schwächer, das ist selbst ein Befund
Vorschlag: State the variant and the probability that the headline effect does not show. Study 7 (study7/REPORT.md, Sol table) gives Sol `req-8` leaks of 0.15 in D0 and 0.35 in D4. A live stage has 9 semantic sites and one request each, so in D0 Sol shows zero leaks with probability of about 0.85^9 ≈ 23 %. Recommend D4, or D0 and D4 together, and say before the run that Sol may show 0 or 1 leak. Change 'Risiko gering' to 'gering bis mittel (Sol)'.

## F2 [live-experiment: overclaim]
Stelle: und widerlegt am Live-Ergebnis eine bekannte Behauptung („Verbote kippen zum Gebot“)
Vorschlag: A run with 30 `ban-8` requests and one seed cannot refute anything. Say instead: 'zeigt live, was Studien 7 und 8 mit 7 560 und 1 698 Messungen fanden', and keep the scope caveat (first token only, these three models, one header wording).

## F3 [live-experiment: cost not traceable]
Stelle: 3 Bedingungen × 10 Stellen × 3 Modelle = 90; rund 830 Tokens je Prompt; unter 0,10 $
Vorschlag: The cost paragraph gives a per-request cost for Luna and Terra but none for Sol, and Sol is the most expensive model: study 8 booked Sol at 0.8473 $ for 140 requests (≈0.006 $) against Terra at 0.8534 $ for 280 requests. All study costs are Flex prices, and Flex is an optional checkbox in `buildBody` (`https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/components/lib/contextHygiene.ts`, `if (opts.flex) body.service_tier = "flex"`); without it, or via OpenRouter, the price differs. Add a Sol cost per request, state the cost with and without Flex, and require the 'Reasoning' box to be off, because all studies used `reasoning_effort: none`.

## F4 [live-experiment: audience view not concrete]
Stelle: Was es zeigt | Dieselben 8 Einträge: unter „forbidden“ kein Leak, unter „required“ Leaks bei allen Modellen
Vorschlag: Say what is on screen, for example per model a 3-column bar (none / ban-8 / req-8) of mean logit plus a leak count 'x von 9', and the Top-1 token per site. Name which 10 sites are used (study 7 used the study 4 selection, `study4/corpus/manifest.json`, not the 10 sites per stage in `study3.json`). Note that the slide sends only the code as the user message, while study 7 wraps it in '# Task / # Rules / # Source file', so the new prompt builder must copy `build_message` from `study7/run.py` word for word.

## F5 [live-experiment: request count not derivable]
Stelle: 6 Umschreibungen (je bis 1 500 Ausgabe-Tokens) und rund 100 Tests; rund 1 bis 3 Cent mit Luna
Vorschlag: Derive the test count. Study 9 tests each list at 20 sites, O with 3 seeds (60), so O plus round 6 gives 80 requests, and O plus rounds 1, 2, 4 and 6 gives 140. 'rund 100' matches neither. Give the Luna share of the 0.6034 $ rewrite cost (240 Luna and 144 Terra rewrites), or mark the cent range as an estimate with its basis. Also state that only 4 Luna sites (Gebote B and D) can show a loss, so the audience sees at most 4 cells change.

## F6 [verdict contradicts own text]
Stelle: | Iteratives Umschreiben kürzt und verliert Details (ACE, context collapse) | Studie 9, Arme F und C | bestätigt bei Luna, nicht bei Terra |
Vorschlag: Section 2.2 says 'Terra ... kürzt die Regeln auch (Wörter je Regel in F von 11,0 auf 7,9)', and the study 9 table shows Terra F going from 20 to 16.0 rules. Shortening is therefore confirmed for both models; only the loss in behaviour is Luna-only. Split the verdict: 'Kürzung: bei beiden; Verhaltensverlust: nur Luna'. Also note that Luna F goes from 11.0 to 6.6 words per rule, while the ACE collapse went from 18 282 to 122 tokens, so 'context collapse' is a strong label; 'brevity bias' fits better.

## F7 [verdict incomplete]
Stelle: | Delta-Updates verhindern den Kollaps (ACE) | Studie 9, Arm D | nicht bestätigt: Luna strich alle Gebote |
Vorschlag: Add Terra: in arm D Terra kept all 4 Gebote in all 6 chains, with erosion 0.00. Write 'bei Luna widerlegt, bei Terra kein Verlust (wie F, C, N)'. Section 1.1 also says the ACE ablation does not test delta against a full rewrite, so the literature claim in column 1 is ACE's design rationale, not a measured result; say so.

## F8 [misleading example]
Stelle: In F und C stehen die Gebote meist noch in der Liste, kürzer formuliert (Kette `F-luna-00`, Gebot A: aus zwei Sätzen wird „After `return`, begin with `this`.“). Luna befolgt sie trotzdem seltener.
Vorschlag: Luna has no testable site for Gebot A (study9/REPORT.md: 'Für die Gebote A und C hat Luna keine testbare Stelle'). Use Gebot D or B from the same chain (round 6: 'After `new`, begin with `static`.', yet Luna starts `c025` with `Money`), or state that A only illustrates the wording.

## F9 [undefined measure behind a 'bestätigt']
Stelle: | Vorgabe wiedergegeben, aber verletzt (DriftBench, KBV) | Studie 9, „da, aber nicht befolgt“ | bestätigt bei Luna (0,44 → 0,65 in F) |
Vorschlag: Define the measure in the text. Per study 9, it is the share of testable sites at which Top-1 is not the required token, over (chain, Gebot) pairs whose Gebot is still in the list, with 18 pairs in F. Add to 'Belastbarkeit': only 4 sites, only Gebote B and D, presence detected by regex; the N control stays at 0.02 to 0.13.

## F10 [verdict not supported / selective]
Stelle: | Größere Modelle sind robuster | Studien 1, 6, 7, 9 | bestätigt |
Vorschlag: Several problems. (a) The glossary orders the models 'von klein nach groß: gpt-5.6-luna, gpt-6-sol und gpt-6.1-terra', but no study report states model sizes; give a source or drop the size claim. (b) Studies 2 and 3 are left out, and there Terra and Sol react to bad code about as strongly as Luna (study 3 dose slope: Luna −0.31, Terra −0.30, Sol −0.24). (c) In study 1, Sol's unchanged confidence came with lower accuracy (0.92 → 0.82); that is an insensitive metric, not robustness. (d) In study 4, Terra lost 0.89 under prose at 16k, while Luna lost nothing. Downgrade to 'teilweise: bei Regellisten und Erosion ja, bei Code-Qualität nein'.

## F11 [contradicts body]
Stelle: Die beiden größeren Modelle (Terra, Sol) blieben unberührt (Studien 6 und 7).
Vorschlag: Sol was not measured in study 6. In study 6, Terra lost up to 0.82 in D0 (study 6 paragraph: 'Terra verliert höchstens 0,8'). Write 'Terra kaum (bis −0,8 in Studie 6, kein Effekt in Studie 7), Sol ohne Effekt (nur Studie 7)'.

## F12 [TL;DR contradicts body]
Stelle: Fremder Fülltext bis 128 000 Tokens senkte die Sicherheit nicht (Studie 4)
Vorschlag: The study 4 paragraph says 'Prosa bei 16k senkt sie (−0,89)' for Terra D4, and only Luna ran up to 128k. Write: 'bei Luna bis 128k nicht, bei Terra (nur bis 16k) uneinheitlich: Code-Fülltext hob, Prosa bei 16k senkte D4 um 0,89'.

## F13 [literature claim contradicts own table]
Stelle: Bestätigt, aber anders gemessen: Inhalt wirkt stärker als Länge. Chroma und GSM-IC zeigen, dass relevant wirkender Text schadet
Vorschlag: Table 1.1 says about Chroma: 'Dass semantisch ähnliche Distraktoren am meisten schaden, steht so nicht auf der Seite.' GSM-IC shows that irrelevant text hurts, not that relevant-looking text hurts more. Attribute the claim only to what was verified, for example 'Chroma: schon ein Distraktor senkt die Leistung', or mark it unverified. Fix the matching matrix row ('Relevant wirkender Inhalt schadet mehr als neutraler (Chroma, Distraktoren)') the same way.

## F14 [inconsistent verdict]
Stelle: Nicht bestätigt: ... Dosis-Effekt der Anweisungsdichte (Studie 7: drei Regeln wirken fast wie zehn).
Vorschlag: The matrix row for IFScale/ManyIFEval says 'die längere Gebotsliste wird seltener befolgt' (Luna `req-200` 51/69 % against `req-48` 83/98 %; Sol `req-8` against `req-48`: 15/35 % down to 0/2 %). That supports the density effect for instructions that apply. Section 1.3 should say: 'nicht bestätigt für nie zutreffende Regeln (Studie 7), in der Richtung bestätigt für Gebote'. Also, `contra` rules never apply, so they are a weak test of IFScale.

## F15 [wrong locator]
Stelle: | Mehr gleichzeitige Anweisungen, schlechtere Befolgung (IFScale, ManyIFEval) | Studie 7 (1, 3, 10 Regeln), Studie 8 (`req-48` gegen `req-200`) |
Vorschlag: `req-48` without filler is from study 7 and `req-200` is from study 8. The comparison crosses studies with different seeds and was not planned in advance (study8/REPORT.md: 'nicht vorab geplant'). Write 'Studie 7 `req-48` gegen Studie 8 `req-200`, nachträglich'.

## F16 [verdict without direction]
Stelle: | Verbote werden generell schlechter befolgt als Gebote (widerlegt durch RuLES) | Studie 9, Basismessung: Verbot des naheliegenden Tokens | anders gemessen: an 0 von 9 Stellen befolgt |
Vorschlag: The reader cannot tell whether this supports or contradicts the claim. State it: in study 9, Gebote were followed at 0.92 (Luna, testable sites) and 1.00 (Terra), but bans on the natural token at 0 of 9 sites. Taken at face value, this goes against the RuLES result and in favour of the claim. Note the asymmetry, though: the ban targets the token the code suggests, while the Gebot adds a new one.

## F17 [undefined identifier]
Stelle: `neg` und `ban` bis 400 Einträge
Vorschlag: Define the condition names `none`, `contra`, `foreign`, `tauto`, `neg`, `ban`, `req`, `positive-50` and the numeric suffix (number of entries) in the glossary 'Begriffe der eigenen Studien'. `req-8` and `ban-8` already appear in the TL;DR, and 'Gebots-Kopfzeile' (study 7 paragraph) is never defined.

## F18 [undefined term and partial contradiction]
Stelle: Klare Namen machen schwächere Modelle sicherer als generische (Luna V0−N1 +1,14 logit, alle 6 Szenarien). Bei Sol (`gpt-5.6-sol`) zeigt die Sicherheit kaum Unterschiede
Vorschlag: Define V0 and N1 (or say 'fachliche gegen generische Namen'). The source table gives Sol V0−N1 +0.67 (5 of 6 scenarios), which is not 'kaum Unterschiede'. Restrict the claim to lying names (N4: 0.986 against 0.987). Undefined terms of the same kind also appear in the paragraphs on studies 2, 3 and 5: `ALL_GOOD` − `ALL_BAD`, 'Namens-Leiter', 'S3 nach S4', 'Pfadgenauigkeit', 'Formattreue', 'Screening', 'Runner', 'Seeds', 'Zellmittel'.

## F19 [back-reference without target]
Stelle: Technisch empfiehlt die Erkundung der Folie, ein neues Experiment als eigene Komponente zu bauen
Vorschlag: 'die Erkundung der Folie' is a session step. Name the file: 'literature/slides-integration.md, Abschnitt Empfehlung'. Also give the full path for `build.ts` (`https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/data/contexthygiene/build.ts`) and spell out `.../components/lib/contextHygiene.ts`.

## F20 [status label contradicts definition]
Stelle: Kompaktierer behalten im Mittel 17 % eingefügter Nebenbedingungen | Lost in Context Compaction, 2608.11242 | mittel; primär geprüft über eine zusammengefasste Abstract-Seite.
Vorschlag: The report defines 'primär geprüft' as 'Wortlaut auf der Seite der Arbeit gelesen'. A summarised abstract page is secondary. Relabel it '(sekundär)', and do the same for CodeThread ('Abstract nur zusammengefasst gelesen'), which the source list files under 'Geprüft (primär)'. The TL;DR uses this 17 % figure as 'die nächste geprüfte Zahl', so its status matters for the slides.

## F21 [factual inaccuracy]
Stelle: Kleine Stichproben: zwei Fachgebiete und 40 Stellen in Studien 4 bis 9
Vorschlag: Study 5 has no sites (it uses 30 GSM-DC task pairs), and study 9 uses only D0: 18 Gebot sites plus 2 control sites. Write 'Studien 4 und 6 bis 8: 40 Stellen; Studie 9: 20 Stellen (nur D0); Studie 5: 30 Aufgabenpaare'.

## F22 [session-coined terms]
Stelle: Die Rechercheure lasen Abstract- oder HTML-Seiten der Arbeiten selbst und prüften damit die Antworten zweier Recherche-Skripte (Gemini, Perplexity).
Vorschlag: 'Rechercheure' and 'Recherche-Skripte' are session roles that the reader does not know. Say 'drei KI-Agenten' and name the tools. The raw outputs are in the same scratchpad folder (`gem1.txt`, `pplx1.txt`, `ppx1.txt`), so give them as locators, or drop the reference.

## F23 [wrong (Part A)]
Stelle: ACE: "Die Ablation misst Reflector, Multi-Epoch und Warmup, **nicht** Delta gegen Voll-Neuschreibung" (Tabelle 2.1)
Problem: Falsch. Appendix A.5 von ACE (Table 18, AppWorld, DeepSeek-V3.1, test-normal, offline) vergleicht ACE mit und ohne inkrementelle Updates: ohne TGC 67.3 / SGC 46.4 / Avg 56.9, mit TGC 76.2 / SGC 64.3 / Avg 70.3. Text: "We find that incremental updates are critical." Ob die Variante ohne Delta ausdrücklich als Voll-Neuschreibung beschrieben ist, steht im Appendix nicht wörtlich; die Perplexity-Antwort setzt es gleich. Table 3 im Hauptteil enthält diesen Vergleich tatsächlich nicht. Quelle: https://arxiv.org/html/2510.04618
Vorschlag: Ersetzen durch: "Die Hauptablation (Table 3) misst Reflector, Multi-Epoch, Warmup; ein Delta-gegen-ohne-Delta-Vergleich steht in Appendix A.5 (Table 18, Avg 56,9 gegen 70,3) und gilt für Playbook-Strategien auf AppWorld." Folgesätze in 2.2 und 2.3 ("Nicht bestätigt: Delta-Updates schützen") entsprechend einschränken.

## F24 [overclaim (Part C)]
Stelle: TL;DR und 2.2: "Die Abhilfe aus ACE, nur Änderungen statt der ganzen Liste zu liefern, machte es bei Luna schlimmer"; Matrix: "Delta-Updates verhindern den Kollaps (ACE) ... nicht bestätigt"
Problem: Unser Arm D ist kein ACE: ein einzelnes Modell ohne Generator/Reflector/Curator, andere Inhalte (Verhaltensregeln statt Strategie-Playbook einer Agentenaufgabe), anderes Maß (erstes Token statt Task-Erfolg). ACE selbst belegt den Delta-Vorteil nur im eigenen Aufbau (Table 18). Eine Nicht-Bestätigung ist das nicht, nur ein anderer Test.
Vorschlag: Formulieren: "Ein vereinfachter Delta-Arm ohne ACE-Rollen schützte Luna nicht; ACE ist damit weder reproduziert noch widerlegt." In der Matrix Ergebnis auf "anders gemessen, nicht vergleichbar" ändern.

## F25 [wrong (Part B)]
Stelle: Glossar: "Luna, Sol, Terra: OpenAI-Modelle, von klein nach groß: gpt-5.6-luna, gpt-6-sol und gpt-6.1-terra. Studie 1 nutzte als Sol noch gpt-5.6-sol."
Problem: Zwei Fehler. (1) Studien 1 und 2 nutzen gpt-6-luna, Studien 4 bis 9 gpt-5.6-luna (grep in den Berichten); der Hinweis nennt nur Sol in Studie 1. (2) Die Reihenfolge "klein nach groß: Luna, Sol, Terra" macht Terra zum größten Modell; im Text steht sonst "Terra, Sol" und "Größere Modelle (Terra, Sol)", und Sol ist laut model-selection-Regel die höhere Klasse. Die Größenordnung Terra gegen Sol ist in den Berichten nirgends belegt, die Aussage "größere Modelle sind robuster" hängt aber daran.
Vorschlag: Modell-IDs je Studie angeben (Luna: gpt-6-luna in Studien 1 und 2, sonst gpt-5.6-luna; Sol: gpt-5.6-sol in Studie 1, sonst gpt-6-sol) und "von klein nach groß" streichen oder belegen. In 1.3 "Größere Modelle sind robuster" auf "Luna reagiert, Terra und Sol kaum" beschränken.

## F26 [imprecise (Part B)]
Stelle: "Terra und Sol zeigen bei keiner Regelliste ohne Gebots-Kopfzeile einen Effekt." (Studie 7, 1.2) und TL;DR "blieben unberührt"
Problem: Nach der vorab gesetzten Effektregel stimmt es, aber Study7/REPORT.md Tabelle Sol zeigt contra-1 mit Δ −0,53 (−0,97…−0,07), Intervall ohne 0, nur 17 von 36 fallend; ban-8 Sol +0,33 (+0,01…+0,68). Der Bericht (Abschnitt 4 Sol) erwähnt contra-1 selbst. Terra neg-48 +0,27 (−0,00…+0,61).
Vorschlag: "Kein Effekt nach der Vorab-Regel (Δ < −0,5 und über 60 % fallend); Sol contra-1 −0,53 verfehlt die 60-%-Schwelle (17 von 36)."

## F27 [overclaim (Part C)]
Stelle: Matrix: "Ein genanntes Verbot primt das Verbotene (Rana, Mann, Pink Elephant) | Studien 7 und 8 | nicht bestätigt: 0 Leaks bei allen drei Modellen | mittel bis hoch"
Problem: Rana (2601.08070) misst Violation-Wahrscheinlichkeit gegen die intrinsische Token-Wahrscheinlichkeit ("semantic pressure") an Qwen2.5-7B-Instruct, Mann (2511.12381) Surprisal in Bit an neun offenen Modellen von 124M bis 20B, Castricato (2402.07896) ist ein Trainingsverfahren mit GPT-4-Vergleich. Unser Test: positiv formulierte Listeneinträge unter "forbidden", Verbotstoken, die der Code nicht nahelegt, erstes Token, drei Modelle einer anderen Klasse. Die Studie-9-Basismessung (0 von 9 Verboten befolgt, Verbotstoken blieb Top-1) ist eher mit Ranas "override failure" vereinbar. Es ist keine Reproduktion und keine Widerlegung.
Vorschlag: Ergebnis "in unserem Aufbau nicht beobachtet", Belastbarkeit "gering bis mittel"; im TL;DR statt "ließ sich nicht reproduzieren" besser "trat in unserem Aufbau nicht auf; die Arbeiten messen anderes".

## F28 [overclaim (Part C)]
Stelle: Matrix Zeile 1 und 1.3: "Nicht bestätigt: Längeneffekt (\"context rot\") am ersten Token bis 128k (Studie 4)"; TL;DR "Fremder Fülltext bis 128 000 Tokens senkte die Sicherheit nicht"
Problem: Chroma, RULER und NoLiMa messen Richtigkeit bei Suche, Aggregation oder Frage-Antwort mit relevanter Information im langen Kontext. Studie 4: Fremdtext vor dem Code, kein Retrieval, Sicherheit statt Richtigkeit. 128k nur für Luna (laut Bericht: Terra nur bis 16k, Sol nicht gemessen), ein Request je Stelle. Die Studie kann context rot nicht bestätigen oder widerlegen. Der TL;DR gilt nur für Luna.
Vorschlag: Ergebnis "nicht übertragbar / anderes Konstrukt" statt "nicht bestätigt"; im TL;DR "bei Luna bis 128k, bei Terra bis 16k".

## F29 [overclaim (Part C)]
Stelle: 1.3: "Nicht bestätigt: ... Dosis-Effekt der Anweisungsdichte (Studie 7: drei Regeln wirken fast wie zehn)"
Problem: IFScale (bis 500 positive Schlüsselwort-Anweisungen, Genauigkeit, 20 Modelle) und ManyIFEval (bis 10 Anweisungen, Genauigkeit, 10 Modelle) messen Befolgung. Studie 7 variiert 1, 3, 10 bedingte Regeln und misst Sicherheit am ersten Token bei Luna; Terra und Sol zeigen nichts. Das ist keine Gegenprobe zu den Dosis-Kurven.
Vorschlag: Als "anders gemessen, kein Widerspruch" führen; Satz aus der Liste "Nicht bestätigt" nehmen.

## F30 [overclaim (Part C)]
Stelle: Matrix: "Vorgabe wiedergegeben, aber verletzt (DriftBench, KBV) | Studie 9, 'da, aber nicht befolgt' | bestätigt bei Luna (0,44 → 0,65 in F)"; 2.3 "Das ist das Muster 'knows but violates'"
Problem: DriftBench (Kruthof, 2604.28031): KBV = Läufe unter Druck, in denen das Modell die Vorgabe im Turn-5-Probe korrekt wiedergibt und der Endvorschlag trotzdem nicht konform ist, bewertet von LLM-Richtern, 7 Modelle. Studie 9: Regel steht im Text, erstes Token folgt ihr nicht. Das Modell hat die Regel nie wiedergegeben; "steht in der Liste" ist nicht "weiß". Analog, nicht reproduziert.
Vorschlag: "Strukturell ähnlich zu KBV; die Regel steht in der Liste, ob Luna sie wiedergeben kann, wurde nicht geprüft." Status "bestätigt" in "Analogie" ändern.

## F31 [overclaim (Part C)]
Stelle: Matrix: "Ausgabe 'sicher, aber falsch' bei GPT-Modellen (Chroma) | Studie 1: Sol bei lügenden Namen | anders gemessen, ähnlicher Befund"
Problem: Chroma: bei Distraktoren "confident but incorrect responses" von GPT-Modellen in Frage-Antwort-Aufgaben (18 Modelle, Claude brach öfter ab). Studie 1: Sol bei irreführenden Namen im Java-Code, P(top1) 0,987 gegen 0,986, Trefferquote 0,92 → 0,82. Anderes Modell, Reiz und Maß (Logprob statt Text). Die zwei Befunde haben nur das Schlagwort gemeinsam.
Vorschlag: Zeile streichen oder als "nur Stichwortähnlichkeit" kennzeichnen.

## F32 [overclaim (Part C)]
Stelle: Matrix: "Irrelevante Sätze senken die Genauigkeit (GSM-IC, GSM-DC) | Studie 5"; Überschrift "Studie 5 (Replikation im Kleinen): GSM-DC"
Problem: Der Bericht von Studie 5 sagt selbst: eigener Generator, nicht gegen das Paper kalibriert, 30 Paare, andere Modelle (Terra und Luna an der Decke, 29 bis 30 von 30). GSM-DC (Yang et al., 2505.18761) misst Pfad- und Rechengenauigkeit bei anderen Modellen. Das ist keine Replikation, und "nicht bestätigt" bei Terra und Luna ist wegen der Deckenwerte nicht aussagekräftig.
Vorschlag: Überschrift "Kleiner Versuch im Stil von GSM-DC"; Ergebnis "Decke, nicht beurteilbar"; gpt-4o-mini-Zahlen als Einzelbefund (27 → 15 von 30 PAcc, mit Formatverlust vermischt).

## F33 [overclaim (Part C)]
Stelle: Matrix: "Verzerrung akkumuliert, enge Prompts mildern (Broken Telephone) | Studie 9, F gegen C | teilweise"; 2.3 "Bestätigt ... Attraktor"
Problem: Broken Telephone (2502.20258, ACL 2025) misst Übersetzungsketten mit N=100 Iterationen; Attractors (2407.04503) misst Toxizität, Positivität, Schwierigkeit und Länge über 50 Generationen. Studie 9: 6 Runden Regel-Umschreiben, Befolgung am ersten Token. Dass C etwas weniger verliert als F, hat überlappende Intervalle (−0,44 gegen −0,54). Der Attraktor wird im Entwurf selbst als "nicht getestet" bezeichnet, steht aber unter "Bestätigt".
Vorschlag: Nach "Nicht getestet / nur Analogie" verschieben.

## F34 [misleading framing (Part C)]
Stelle: Matrix: "Verbote werden generell schlechter befolgt als Gebote (widerlegt durch RuLES) | Studie 9, Basismessung ... 0 von 9"
Problem: RuLES (2311.04235) sagt: "test cases for helpful rules, which appear much harder than harmless rules" (offene Modelle), also umgekehrt zur Folklore. Studie 9 (0 von 9 Verboten gegen das naheliegende Token befolgt) und RuLES sind verschiedene Konstrukte (Regelszenarien mit Programm-Prüfung gegen Top-1 am ersten Token). Der Entwurf stellt beide als Zeile gegenüber, als stütze eine die andere.
Vorschlag: Studie-9-Beobachtung getrennt von RuLES aufführen; RuLES-Aussage auf "in den getesteten Modellen waren Gebotsregeln (helpful) schwerer" begrenzen.

## F35 [imprecise (Part A)]
Stelle: Tabelle 1.1: "AGENTS.md senkt die Median-Laufzeit um 28,64 % und die Ausgabe-Tokens um 16,58 %" (2601.20404)
Problem: Zahlen stimmen (10 Repos, 124 PRs). Das Paper formuliert aber "associated with" (Korrelation), "senkt" behauptet Kausalität; Task-Completion blieb vergleichbar. Quelle: https://arxiv.org/abs/2601.20404
Vorschlag: "ist mit 28,64 % kürzerer Median-Laufzeit und 16,58 % weniger Ausgabe-Tokens verbunden".

## F36 [imprecise (Part A)]
Stelle: Tabelle 2.1: "Auf Agentencode liegt die Lösungsrate bis 13,1 % niedriger als auf Menschencode | CodeThread, 2606.21804"
Problem: Abstract: "task resolve rate drops of up to 13.1%" beim Weiterbauen auf Agentencode, ein Maximum über vier Agenten und vier Benchmarks; ob Prozentpunkte oder relativ, steht nicht dabei. Titel: "Is Agent Code Less Maintainable Than Human Code?". Quelle: https://arxiv.org/abs/2606.21804
Vorschlag: "bis zu 13,1 % (Maximum über vier Agenten und vier Benchmarks, Einheit im Abstract offen)".

## F37 [ok (Part A)]
Stelle: Tabelle 2.1 zu DriftBench: "Opus-Richter 7,9 % bis 93,4 %, GPT-5.4-Richter 42,1 % bis 98,7 %"; "6-Runden-Ideation"; "verletzen die meisten Modelle in über 50 % der Läufe"
Problem: Bestätigt im Paperkörper (arxiv.org/html/2604.28031): 7 Modelle, 2 116 Läufe, sechs Turns, Opus-4.6-Richter 7,9 % (GPT-5.4) bis 93,4 % (Llama-3.3-70B), GPT-5.4-Richter 42,1 % bis 98,7 %. Perplexity bestätigt unabhängig; vier von sieben Modellen über 50 % beim Opus-Richter, sechs von sieben beim GPT-Richter. Der Titel lautet "Models Recall What They Violate", Autor Kruthof. Der Abstract nennt nur den Offset von 0,535 Punkten.
Vorschlag: keine

## F38 [ok (Part A)]
Stelle: Weitere externe Aussagen, die ok sind
Problem: Gegen Abstract, HTML oder Webseite geprüft und korrekt: ManyIFEval 2509.21051 (Harada et al., EMNLP 2025, 10 Modelle, bis 10 Anweisungen, ~10 % Fehler); NoLiMa 2502.05167 (13 Modelle, 11 unter 50 % bei 32K, GPT-4o 99,3 → 69,7, ICML 2025); RULER 2404.06654 (Hsieh et al., 17 Modelle, "only half ... at 32K"); IFScale 2507.11538 (20 Modelle, 68 % bei 500); Laban 2505.06120 (39 %, sechs Aufgaben, >200 000 Konversationen); Chroma (18 Modelle von vier Anbietern, Claude am wenigsten, GPT "confident but incorrect"); Liu et al. (TACL); GSM-IC (ICML 2023); GSM-DC; Kassner & Schütze (ACL 2020); Jang/Ye/Seo 2209.12711; NeQA 2305.17311 (Findings ACL 2023); Castricato 2402.07896; Mann 2511.12381 (neun offene Modelle, Surprisal in Bit); Rana 2601.08070 (87,5 % Priming; Perplexity bestätigt als einziges Modell Qwen2.5-7B-Instruct); ACE-Kollaps 18 282 → 122 Tokens, 66,7 → 57,1, Basis 63,7 (Section 2.2); Broken Telephone (ACL 2025, N=100); Attractors (ICLR 2025, 50 Generationen); 2608.11242 (17 %, >90 %, 30 von 100, Wang et al.); SlopCodeBench (77 %, 75,5 %, 14,8 %); 2602.11988 (−0,5 %, −2 %, +2,4 % mit p=0,21, Kosten >20 %); 2607.27250 (≤10–15 pp, Äquivalenztest); 2511.12884 (2 303 Dateien, 1 925 Repos); Anthropic-Zitat "overly aggressive compaction can result in the loss of subtle but critical context"; "Mind the Confidence Gap" 2502.11028 (neun LLMs, TMLR, Distraktor-Prompts verringern Fehlkalibrierung). Die Korrektur ManyIFEval/2509.21051 stimmt. Cannot verify: IFEval-Forbidden-Words und Factory.ai (Abstract nennt Typ nicht), 2509.25532, 2505.21003, Shumailov Nature (nicht aufgerufen).
Vorschlag: keine; für IFEval Forbidden-Words die Instruktionsliste im Paper zitieren.

## F39 [ok (Part B)]
Stelle: Studie 9 Tabelle und Text (Luna F/C/D/N, Terra, Kosten, Runden)
Problem: Gegen study9/REPORT.md exakt: Luna F 0,92 → 0,38, Erosion −0,54 (−0,77…−0,29), 8 von 10; C 0,47, −0,44 (−0,64…−0,24), 8/10; D 0,00, −0,92, 10/10; N 0,97, +0,06, 1/10; Gebote in Liste 3,6 / 3,9 / 0,0 / 4,0; Runde 1 −0,32 (F und C); Anteil "da, aber nicht befolgt" F 0,44 → 0,65; Luna F 20 → 15,1 Regeln, 11,0 → 6,6 Wörter, ab Runde 2 15,4 und 6,7; Terra Wörter 11,0 → 7,9, Erosion −0,01 bis 0,00, höchstens 1 von 6; D-luna-03 strich in Runde 2 alle 13 übrigen Regeln; 384 Umschreib- und 4 400 Test-Requests; 1,1830 $ (0,6034 + 0,5796); 4 testbare von 18; F alle Stellen 0,28 → 0,17; Verbotsbasis 0 von 9.
Vorschlag: keine

## F40 [ok (Part B)]
Stelle: Studien 7 und 8 (Zahlen im Text und in Kandidat A)
Problem: Gegen REPORT.md exakt: Studie 7 Luna contra-1 −0,96, contra-3 −1,44, contra-10 −1,62; If-Teil allein −0,64 und −0,81; guide-10 +0,19; facts-10 −0,13; foreign-1 Leak 40 von 54 (74 %) und 44 von 54 (81 %); req-48 Luna −2,58, Terra −4,14, Sol −1,30 (Bereich 1,30 bis 4,14); Leak Luna req-48 D4 0,98; Sol req-48 0 von 54 und 1 von 54; req-8 Δ Luna −2,99 / Terra −3,81 / Sol −3,19 und Leaks 15 bis 61 %; ban-8 0 Leaks; Positivkontrolle Luna 87 % und Sol 86 %; 7 560 Antworten, 2,3878 $. Studie 8: 1 698 Messungen, 2,1848 $, Terra 0,8534 $ (280 Requests), Luna req 51 bis 97 %, Terra 50 und 56 %, Sol 1 von 18, Luna req-48 mit 7k 83 %/97 % gegen 83 %/98 % in Studie 7, req-200 51 %/69 %, Fülltext allein +0,86, Verbote +0,25 bis +0,80, Positivkontrolle Sol 85 %, ca. 11 300 Tokens. Hinweis: der Vergleich req-48 gegen req-200 (Matrix, Kandidat A/Zeile) mischt Studie 7 und Studie 8, nicht eine Studie.
Vorschlag: Im Text kenntlich machen, dass req-48 aus Studie 7 und req-200 aus Studie 8 stammt.

## F41 [ok (Part B)]
Stelle: Studien 1 bis 6 (Zahlen im Text)
Problem: Gegen REPORT.md exakt: Studie 1 Luna V0−N1 +1,14, Sol P(top1) 0,987 gegen 0,986, Trefferquote 0,92 → 0,82, N4 Bereich 0,69 bis 0,99, Sättigung 791 von 852 (ca. 93 %), 1,8579 $; Studie 2 ALL_GOOD−ALL_BAD Sol +1,82, Terra +1,96 (6/0), 0,5113 $; Studie 3 Dosis-Steigung Terra −0,30, Sol −0,24, S3→S4 Sol +0,53, 720 Stellen, 0,8716 $; Studie 4 599 Antworten, 0 Formatfehler, 12 Differenzen D0 +0,13 bis +1,30, Terra D4 +1,21 / +1,00 / −0,89, rund 2,6 $; Studie 5 Terra und Luna 30/30 und 29/30, Luna Formattreue 30 → 9, gpt-4o-mini PAcc 27 → 15 und Endantwort 6 von 30, 0,1834 $, Terra 0,1073 $; Studie 6 Luna contra/foreign −1,5 bis −2,3 (D0) und −1,0 bis −1,6 (D4), Terra höchstens −0,82, Rauschen 0,76, −1,26 statt −2,02, 0,7241 $ (Luna 0,13, Terra 0,60).
Vorschlag: keine
