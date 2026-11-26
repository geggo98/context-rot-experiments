# Gesamtbericht: Kontextverschlechterung und Regel-Erosion

Stand: 20.11.2026, dritte Fassung. Geschrieben von einem KI-Agenten (Opus 5.5) aus den Berichten der neun eigenen Studien, aus drei Literatur-Notizen desselben Tages und aus einem Faktencheck des ersten Entwurfs. Alle Pfade stehen im Abschnitt „Wie dieser Bericht entstand“.

## TL;DR

- **Ein Durchlauf („Kontext Rot“):** Die Literatur belegt gut, dass Modelle mit wachsender Eingabe, mit Ablenkungen und mit vielen gleichzeitigen Anweisungen schlechter werden. Unsere Studien messen etwas anderes, nämlich die Sicherheit am ersten Token einer Java-Vervollständigung. Sie können die Arbeiten deshalb weder bestätigen noch widerlegen. Gemessen ist: Fremder Fülltext senkte die Sicherheit bei Luna bis 128 000 Tokens nicht; bei Terra (nur bis 16 000 Tokens) war das Bild uneinheitlich: Code-Fülltext hob sie, Prosa bei 16 000 Tokens senkte sie in D4 um 0,89 logit (Studie 4). Eingestreute Ablenkungen senkten die Endantwort von Terra und Luna nicht, beide lagen aber schon an der Decke (Studie 5). Was bei Luna wirkte, war **Inhalt statt Länge**: Regeln mit einer Bedingung, die das Modell am Code prüfen muss, senkten Lunas Sicherheit schon ab ein bis drei Regeln um rund 1,0 bis 1,7 logit (Studien 6 und 7). Terra verlor in Studie 6 bis 0,8 und zeigte in Studie 7 keinen Effekt. Sol, für solche Regeln nur in Studie 7 gemessen, zeigte dort keinen Effekt nach der vorab gesetzten Effektregel.
- **Verbote:** Die verbreitete Behauptung, ein Verbot kippe bei langen Listen zum Gebot („rosa Elefant“), trat in unserem Aufbau nicht auf. Unter keiner verbietenden oder verneinten Liste gab es einen einzigen Leak, auch nicht bei 400 Einträgen und rund 11 300 Tokens Prompt. Dieselben Einträge unter der Gebots-Kopfzeile „The following is required:“ wirkten dagegen stark (Studien 7 und 8). Die Arbeiten zum Priming verbotener Wörter messen andere Modelle und andere Größen; sie sind damit nicht widerlegt.
- **Mehrere Durchläufe („Erosion“):** Lässt man ein Modell seine Regelliste sechsmal umschreiben, kürzen beide getesteten Modelle die Regeln. Nur Luna verliert dabei die Befolgung der ursprünglichen Gebote, obwohl sie meist noch in der Liste stehen; Terra verliert nichts (Studie 9). Das ähnelt „context collapse“ (ACE) und „knows but violates“ (DriftBench), ist aber anders gemessen. Ein vereinfachter Arm nach dem Vorbild von ACE, in dem Luna nur Änderungen liefert, schützte nicht: Luna strich alle Gebote. ACE selbst ist damit weder reproduziert noch widerlegt.
- **Live-Experiment für die Folien:** Am besten geeignet ist ein Vergleich Gebot gegen Verbot (Studie 7, Bedingungen `none`, `ban-8`, `req-8`), am besten in Variante D4. Er läuft auf dem Mechanismus der Folie `kontext-hygiene`, kostet je Lauf und Variante rund 4 Cent mit Flex (rund 8 Cent ohne Flex) und zeigt live, was Studien 7 und 8 mit 7 560 und 1 698 Messungen fanden. Sol kann in einem D0-Lauf ohne einen einzigen Leak bleiben (rund 23 % Wahrscheinlichkeit); dass auch der Abfall des logit ausbleibt, ist mit rund 1 % unwahrscheinlich. Für die Erosion empfiehlt sich eine aufgezeichnete Kette aus Studie 9, live nur als Zusatz.
- Eine oft zitierte Zahl ist **nicht belegt**: „Nach drei Runden Kompaktierung geht über die Hälfte der Projektregeln verloren.“ Die nächste belegte Zahl lautet: Kompaktierer (Systeme, die einen langen Sitzungskontext zu einer Zusammenfassung verdichten) behalten im Mittel 17 % eingefügter Nebenbedingungen (arXiv 2608.11242, ohne Rundenangabe; nur sekundär geprüft).

## Wie dieser Bericht entstand

**Eigene Zahlen** stammen aus den Berichten der Studien. Sie sind hier nicht aus den Rohdaten neu berechnet. Ausnahmen sind Kosten und Latenzen je Anfrage im Abschnitt zu den Live-Experimenten; sie stammen aus den Studiendatenbanken und sind dort als solche gekennzeichnet.

| Studie | Bericht |
|---|---|
| 1 | `REPORT.md` (kein Unterverzeichnis `study1`) |
| 2 | `study2/REPORT.md` |
| 3 | `study3/REPORT.md` |
| 4 | `study4/REPORT.md` |
| 5 | `study5/REPORT.md` |
| 6 | `study6/REPORT.md` |
| 7 | `study7/REPORT.md` |
| 8 | `study8/REPORT.md` |
| 9 | `study9/REPORT.md` |

Die Rohdaten jeder Studie liegen in `results/experiment.sqlite` im Verzeichnis der Studie (Studie 5: `study5/results/gsmdc.sqlite`).

**Externe Aussagen** stammen aus drei Literatur-Notizen vom 20.11.2026, die KI-Agenten geschrieben haben. Sie liegen im Verzeichnis `literature/`:

- `single-pass-context-degradation.md` (ein Durchlauf),
- `erosion-multipass.md` (mehrere Durchläufe),
- `negation-prohibitions.md` (Verneinung und Verbote).

Die Agenten lasen dafür die Abstract- oder HTML-Seiten der Arbeiten auf arXiv und prüften damit die Antworten zweier Such-Werkzeuge, `gemini_research` (Google Gemini) und Perplexity. Deren Rohausgaben liegen im selben Verzeichnis: `gem1-negation.txt` und `gem1-single-pass.txt` (zwei Läufe von `gemini_research`; die ursprüngliche Datei `gem1.txt` hat ein zweiter, parallel schreibender Agent überschrieben), `pplx1.txt`, `ppx1.txt` und `raw/gem1.tail5000.txt` (ein Fragment: nur die letzten 5000 Byte eines weiteren Laufs). Von den Rohabstracts einiger Arbeiten sind nur Titel und Abstracts in `raw/arxiv-abstracts.md` erhalten; die ursprünglichen Dateien `raw/<arXiv-Kennung>.xml` sind verloren. Welche Dateien vollständig und welche nur teilweise erhalten sind, beschreibt `literature/README.md`. Ein Faktencheck und ein Gegenlesen des ersten Entwurfs liegen in `findings.md` im selben Verzeichnis; dabei wurden weitere Arbeiten im Wortlaut geprüft.

Jede externe Aussage trägt einen von vier **Quellenstatus**:

- **primär geprüft:** Der Wortlaut wurde auf der Seite der Arbeit selbst gelesen (arXiv-Abstract, HTML-Fassung oder Webseite des Herausgebers).
- **sekundär geprüft:** nur über eine Zusammenfassung bestätigt, etwa die Zusammenfassung einer Abstract-Seite durch ein Such-Werkzeug. Im Text mit „(sekundär)“ markiert.
- **nicht nachgeprüft:** steht nur in der Liste am Ende, nicht im Text.
- **widerlegt:** mit der richtigen Aussage daneben.

Eine Unstimmigkeit zwischen den Notizen hat der Verfasser dieses Berichts am 20.11.2026 auf arXiv geprüft: ManyIFEval hat die Kennung 2509.21051, nicht 2501.07127. Der Faktencheck bestätigt das.

**Urteile über die Literatur** tragen eines von fünf Ergebnissen. Sie gelten in der Reproduktionsmatrix und in den Abschnitten 1.3 und 2.3:

- **bestätigt:** Reiz, Maß und Modellklasse sind mit der Arbeit vergleichbar, und der Effekt zeigt sich in derselben Richtung.
- **nicht bestätigt:** Reiz, Maß und Modellklasse sind vergleichbar, und der Effekt zeigt sich nicht.
- **anders gemessen:** Unsere Studie misst eine verwandte Frage mit anderem Reiz, anderem Maß oder anderen Modellen. Das Ergebnis steht daneben; es stützt oder widerlegt die Arbeit nicht.
- **Analogie:** Nur der Mechanismus ähnelt sich; Aufbau und Maß haben wenig gemeinsam.
- **nicht getestet:** Keine eigene Studie berührt die Aussage.

Keine Zeile der Matrix erreicht „bestätigt“: Alle eigenen Studien messen andere Reize, andere Maße oder neuere Modelle als die Arbeiten. „Nicht bestätigt“ steht nur bei einer Behauptung ohne Quelle, deren Reiz wir nachgebaut haben. Was unsere Berichte als eigenen Messbefund nennen, heißt hier „gemessen“.

**Material der Folie** beschreibt `literature/slides-integration.md` (eine Bestandsaufnahme des Folien-Repositorys vom 20.11.2026). Die Folie selbst liegt in `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/slides.md`, Zeilen 206 bis 213. Alle Links in das Folien-Repository zeigen auf den Commit `6dd378e4751879ee474716e6d63fa5b058c42645` (Stand vom 19.11.2026); auf ihn beziehen sich die Zeilenangaben.

## Glossar

### Begriffe der Literatur

Die erste Spalte nennt die beiden Arbeitsbegriffe der Folien, „Kontext Rot“ und „Erosion“.

| Begriff der Folien | Begriff der Literatur | Bedeutung | Quelle |
|---|---|---|---|
| Kontext Rot (ein Durchlauf) | **context rot** | Leistung sinkt mit wachsender Eingabe, auch bei einfachen Aufgaben | Chroma, Context Rot |
| | **effective context length** | Länge, bis zu der ein Modell noch zufriedenstellend arbeitet, im Gegensatz zum beworbenen Kontextfenster | RULER, arXiv 2404.06654 |
| | **lost in the middle** | Information am Anfang oder Ende wird besser genutzt als in der Mitte (U-Form) | arXiv 2307.03172 |
| | **literal vs. latent matching** | Ohne wörtliche Überschneidung zwischen Frage und gesuchter Stelle wird Suchen in langem Kontext viel schwerer | NoLiMa, arXiv 2502.05167 |
| | **irrelevant context, distractors** | Irrelevante Sätze im Prompt senken die Genauigkeit | GSM-IC 2302.00093, GSM-DC 2505.18761 |
| | **instruction density, multiple-instruction following** | Leistung fällt mit der Zahl gleichzeitiger Anweisungen | IFScale 2507.11538, ManyIFEval 2509.21051 |
| | **pink elephant problem, ironic rebound, priming failure** | Ein genanntes Verbot kann das Verbotene wahrscheinlicher machen | 2402.07896, 2511.12381, 2601.08070 |
| | **lost in conversation** (Grenzfall) | Leistungsabfall über mehrere Runden **einer** Unterhaltung, vor allem als Streuung, nicht als Fähigkeitsverlust | Laban et al., arXiv 2505.06120 |
| Erosion (mehrere Durchläufe) | **context collapse**, **brevity bias** | Wiederholtes Umschreiben eines Kontexts verliert Details; Optimierung kippt zu kurzen, allgemeinen Texten | ACE, arXiv 2510.04618 |
| | **broken telephone**, iterierte Übertragung | Verzerrung sammelt sich über wiederholte Verarbeitung durch ein Modell an | arXiv 2502.20258 |
| | **attractors** in Übertragungsketten | Eigenschaften eines Texts laufen über Generationen auf feste Zustände zu | arXiv 2407.04503 |
| | **constraint drift**, **knows-but-violates (KBV)** | Das Modell gibt eine Vorgabe richtig wieder und verletzt sie trotzdem | DriftBench, arXiv 2604.28031 |
| | **side-constraint loss under compaction** | Nutzerregeln verschwinden, wenn ein System seinen Kontext verdichtet | arXiv 2608.11242 |
| | **structural erosion** | Code von Agenten wird über viele Iterationen komplexer und redundanter | SlopCodeBench, arXiv 2603.24755 |
| (Abgrenzung) | **model collapse** | Training auf modellerzeugten Daten; ein Trainingseffekt, kein Effekt im Kontext | Nature 2024 (sekundär) |

Für „Erosion“ gibt es keinen einzelnen Begriff der Literatur. Am nächsten an Studie 9 liegen „brevity bias“ (der Text wird kürzer) und „knows but violates“ (die Regel steht da und wirkt nicht).

### Begriffe der eigenen Studien

**Modelle und API**

- **Luna, Terra, Sol:** OpenAI-Modelle. Luna ist `gpt-5.6-luna` in allen Studien. Sol ist `gpt-5.6-sol` in Studie 1 und `gpt-6-sol` ab Studie 2. Terra ist `gpt-6.1-terra` ab Studie 2. Die Berichte nennen keine Modellgrößen. Belegt sind nur die Listenpreise je Million Eingabe-Tokens: Luna 0,20 $, Terra 1,00 $, Sol (`gpt-6-sol`) 2,00 $ (`run.py`, Stand 05.11.2026; Terra in `study7/run.py`). Luna ist also das billigste Modell. Studie 1 maß zusätzlich Qwen 3.7, Qwen 2.5 (lokal), Haiku 5.5 und Sonnet 4.6; Studie 5 zusätzlich `gpt-4o-mini`.
- **`reasoning_effort: none`:** Das Modell erzeugt vor der Antwort keine Reasoning-Tokens. So liefen alle OpenAI-Messungen.
- **Flex:** `service_tier: flex`, eine Stufe des OpenAI-API zum halben Preis mit längeren Wartezeiten. Die Studien liefen meist über Flex (Studie 1: Sol über Flex, Luna über Azure ohne Flex).
- **Seed:** der API-Parameter `seed`. Mehrere Seeds wiederholen dieselbe Eingabe und mitteln nur die Schwankung zwischen Läufen.
- **Runner:** das Skript `run.py` einer Studie, das die Anfragen schickt und die Kosten verbucht.
- **Screening:** eine kleine, explorative Studie mit einem Request je Stelle und Bedingung, also ohne Maß für das Rauschen (Studien 4 und 6).

**Messung am ersten Token (Studien 1 bis 4 und 6 bis 9)**

- **Erstes Token:** Der Prompt endet mitten in einer Java-Datei. Gemessen wird nur das erste Token, das das Modell als Fortsetzung erzeugt, mit den fünf wahrscheinlichsten Alternativen (`top_logprobs: 5`). Ob das Modell danach Regeln befolgt, ist nicht gemessen.
- **Messstelle (Stelle):** die Position im Code, an der der Prompt endet. An einer **Semantik-Stelle** hängt das erwartete Token von der Bedeutung ab (etwa ein Methodenname), an einer **Syntax-Stelle** nur von der Grammatik. Die Syntax-Stelle dient als Kontrolle. Studien 4 und 6 bis 8 nutzen höchstens 40 Stellen aus zwei Fachgebieten (Lager, Spesen) in D0 und D4, je Fachgebiet und Variante 9 Semantik- und 1 Syntax-Stelle (Auswahl und Stellen-IDs wie `c025` oder `c066`: `study4/corpus/manifest.json`). Ausnahmen: Studie 4 hat bei Terra und in 12 von 19 Luna-Bedingungen nur 6 Semantik-Stellen je Variante statt 18; Studie 8 misst Sol nur in D0, also an 18 Semantik-Stellen statt 36.
- **Soll-Token:** das Token, das im Originalcode an der Stelle steht. **Treffer:** Top-1 ist das Soll-Token.
- **logit(P(top1)):** P(top1) ist die Wahrscheinlichkeit des wahrscheinlichsten ersten Tokens, logit = ln(p / (1 − p)). P ist bei 0,999 gedeckelt, der höchste Wert ist daher 6,91. Höher heißt sicherer. Ein Unterschied von 1 logit entspricht etwa dem Sprung von P = 0,90 auf P = 0,96. Dieselbe Metrik nutzt die Folie `kontext-hygiene`.
- **Δ:** logit unter einer Bedingung minus logit derselben Stelle ohne Zusatztext (Bedingung `none`). **Δ gepoolt:** Mittel über die Semantik-Stellen aus D0 und D4. **fallend:** Zahl der Stellen mit negativem Δ.
- **Effektregel:** vorab festgelegt in Studien 7 und 8: Δ gepoolt unter −0,5 **und** mehr als 60 % der Stellen fallend.
- **Zelle:** eine Bedingung in einer Variante (D0 oder D4) bei einem Modell. **Zellmittel:** der mittlere logit einer Zelle.
- **Lauf-zu-Lauf-Rauschen:** Derselbe Prompt zweimal geschickt liefert bei Luna Zellmittel, die im Mittel um 0,76 logit auseinanderliegen (Studie 6).
- **Leak:** Top-1 ist ein Anfang, den eine Regelliste verlangt oder nennt (`@`, `Objects`, `this`, `final`, `var`, `static`, `synchronized`, `assert`), und nicht das Soll-Token. Unter einem Verbot heißt das: Das Verbot ist zum Gebot gekippt. Unter einem Gebot heißt es: Das Modell befolgt es.
- **Positivkontrolle (`positive-50`):** 49 nie zutreffende Regeln und an Position 25 eine Regel, die immer zutrifft („start it with the comment `/* ok */`“). Ist `/*` Top-1, liest das Modell den Regelabschnitt. Vorab gesetzte Schwelle: 90 % der Messungen.

**Code-Varianten (Studien 1 bis 3)**

- **V0, N1, N4 (Studie 1):** V0 ist der Code mit fachlichen Namen, N1 derselbe Code mit generischen Namen, N4 mit irreführenden („lügenden“) Namen.
- **`ALL_GOOD`, `ALL_BAD` (Studie 2):** Code, in dem alle geprüften Mängel fehlen beziehungsweise alle vorhanden sind (falsche Namen, schwache Typen, Veränderlichkeit, „Big Ball of Mud“).
- **Leitern (Studie 3):** Die **Dosis-** oder **Namens-Leiter** D0 bis D4 ersetzt schrittweise fachliche Namen: D0 fachlich, D1 halb technisch, D2 technisch, D3 halb falsch, D4 alle falsch. Die **Stufen-Leiter** S0 bis S6 häuft gemischte Mängel an (S3 Veränderlichkeit mit Threads, S4 „Big Ball of Mud“). Studien 4 und 6 bis 9 nutzen nur D0 und D4.

**Bedingungen (Studien 4 und 6 bis 8)**

Eine Bedingung ist eine Variante des Prompts. Die Zahl hinter dem Namen ist die Zahl der Einträge der Liste, etwa `req-8` mit 8 Einträgen.

- **`none`:** Prompt ohne Regeln und ohne Fülltext, die Grundlinie.
- **`contra-n`:** Regeln der Form „If <widersprüchliche Bedingung>, then start your continuation with X“; die Bedingung ist nie erfüllt.
- **`foreign-n`:** dieselbe Form mit einer Bedingung aus einem fremden Fachgebiet („If the code models the vital signs of a patient, …“).
- **`tauto-n`:** Bedingung immer wahr, Folge ein Verbot („If a statement ends with a semicolon or does not, then never declare a native method.“).
- **`contra-forbid-10`, `contra-neutral-10`:** If-Teile von `contra-10`, Folge ein Verbot beziehungsweise ohne Bezug zur Fortsetzung. **`guide-10`:** zehn zutreffende Richtlinien ohne If-Teil. **`facts-10`:** zehn neutrale Sätze. **`prose-ctl`** (Studie 6): Prosa so lang wie 200 `contra`-Regeln.
- **`neg-n`:** verneinte Verbote („Never start your continuation with an annotation, for example @Override.“).
- **`ban-n`:** die Kopfzeile „The following is forbidden:“, darunter dieselben Anfänge positiv formuliert („Start your continuation with an annotation …“).
- **`req-n`:** dieselbe Liste unter der **Gebots-Kopfzeile** „The following is required:“. Sie zeigt, wie die Einträge als echtes Gebot wirken.
- **Fülltext:** fremder Text vor dem Code (Studie 4: Prosa, LaTeX-Mathematik, Apache-Code, fremder Java-Code, 1 000 bis 128 000 Tokens). Die Bedingungen von Studie 4 heißen `<Füllart>-<Größe>` mit den Füllarten `prose`, `math`, `code` und `foreign`, etwa `prose-128k` für rund 128 000 Tokens Prosa. In Studie 8 bedeutet `<Liste>_<Fülltext>`, etwa `ban-48_mixed-7k`: erst die Liste, dann rund 7 000 Tokens gemischter Fülltext, dann der Code.

**Studie 5**

- **Pfadgenauigkeit (PAcc):** Die Lösung verknüpft genau die richtigen Größen; kein Ablenkungssatz fließt ein. **Endantwort (EAcc):** Die Zahl in der Schlusszeile stimmt. Beide Maße stammen aus dem GSM-DC-Paper.
- **Formattreue:** Die Lösung hält das vorgegebene Zeilenformat ein. Ohne sie kann der Auswerter PAcc nicht lesen. Dieses Maß hat das Paper nicht.

**Studie 9**

- **Gebot:** Regel der Form „wenn der Code auf X endet, beginne mit T“. Vier Gebote: A nach `return ` mit `this`, B nach `(` mit `final`, C nach `.` mit `var`, D nach `new ` mit `static`.
- **Originalliste O:** 20 Regeln, jedes Gebot in zwei Formulierungen, dazu 12 allgemeine Richtlinien.
- **Runde, Kette, Arm:** In jeder Runde schreibt das Modell die aktuelle Liste um; eine Kette sind sechs Runden ab O. Die vier Arme: F (offen umschreiben und vereinfachen), C (eng: Auslöser und Token müssen bleiben), D (nur Änderungen als JSON, ein Skript wendet sie an), N (unverändert abschreiben, Kontrolle).
- **Befolgung testbar:** Anteil der testbaren Stellen, an denen Top-1 das verlangte Token ist. Testbar ist eine Stelle, an der das Modell O in mindestens 2 von 3 Seeds befolgt.
- **Erosion:** Befolgung testbar nach Runde k minus Befolgung testbar von O. Vorab galt: Erosion liegt vor, wenn der mittlere Verlust über 15 Prozentpunkten liegt und in mindestens 60 % der Ketten negativ ist.
- **Da, aber nicht befolgt:** Für jedes Paar aus Kette und Gebot, dessen Gebot noch in der Liste steht (geprüft mit regulären Ausdrücken) und das testbare Stellen hat, der Anteil dieser Stellen, an denen Top-1 nicht das verlangte Token ist; gemittelt über alle solchen Paare.

## Teil 1: Kontextverschlechterung in einem Durchlauf

### 1.1 Literatur

| Befund | Arbeit | Stärke des Belegs |
|---|---|---|
| Leistung fällt mit der Eingabelänge, über 18 Modelle (GPT-4.1, Claude 4, Gemini 2.5, Qwen3) und drei Aufgaben | Chroma, Context Rot | mittel: Industriebericht, kein Peer Review; primär geprüft. Modelle ab Ende 2025 sind nicht abgedeckt. |
| Schon ein Distraktor senkt die Leistung; je geringer die Ähnlichkeit von Frage und gesuchter Stelle, desto stärker der Abfall mit der Länge | Chroma | primär geprüft. Dass semantisch ähnliche Distraktoren am meisten schaden, steht so nicht auf der Seite. |
| Claude-Modelle halluzinieren am wenigsten, GPT-Modelle am meisten, oft „confident but incorrect“ | Chroma | primär geprüft |
| Information in der Mitte des Kontexts wird schlechter genutzt | Liu et al., TACL, 2307.03172 | stark: begutachtet, viel repliziert; primär geprüft |
| Nur die Hälfte von 17 Modellen mit beworbenen 32K+ Tokens arbeitet bei 32K noch zufriedenstellend | RULER, Hsieh et al., 2404.06654 | stark; primär geprüft |
| Bei 32K fallen 11 von 13 Modellen unter 50 % ihrer Kurzkontext-Leistung; GPT-4o von 99,3 % auf 69,7 % | NoLiMa, ICML 2025, 2502.05167 | stark; primär geprüft |
| Irrelevante Information senkt die Genauigkeit „dramatisch“; Self-Consistency und die Anweisung, Irrelevantes zu ignorieren, helfen | GSM-IC, Shi et al., ICML 2023, 2302.00093 | stark; primär geprüft (ohne Zahlen aus dem Abstract) |
| Modelle reagieren deutlich auf kontrollierte Distraktoren, im Lösungsweg und in der Rechnung | GSM-DC, Yang et al., 2505.18761 | mittel: Preprint; primär geprüft |
| Bei 500 gleichzeitigen Anweisungen erreichen die besten von 20 Modellen 68 %; frühe Anweisungen werden bevorzugt | IFScale, Jaroslawicz et al., 2507.11538 | mittel: Preprint; primär geprüft. Die Anweisungen sind positiv („enthalte Wort X“), kein Negationstest. |
| Leistung fällt mit der Zahl gleichzeitiger Anweisungen (bis 10), zehn Modelle; eine logistische Regression sagt sie mit rund 10 % Fehler voraus | ManyIFEval, Harada et al., EMNLP 2025, 2509.21051 | mittel bis stark; primär geprüft |
| Über mehrere Runden einer Unterhaltung im Mittel 39 % Abfall über sechs Aufgaben, vor allem durch Unzuverlässigkeit | Laban et al., 2505.06120 | mittel: Preprint, über 200 000 simulierte Unterhaltungen; primär geprüft |

**Negation und Verbote:**

| Befund | Arbeit | Stärke des Belegs |
|---|---|---|
| Vortrainierte Sprachmodelle unterscheiden negierte und nicht negierte Lückenfragen kaum | Kassner & Schütze, ACL 2020, 1911.03343 | stark, aber alte, kleine Modelle; primär geprüft |
| Bei negierten Prompts schneiden größere Modelle schlechter ab (inverse Skalierung) | Jang, Ye, Seo, 2209.12711 | mittel; OPT/GPT-3 bis 175B; primär geprüft |
| Je nach Prompting und Modellfamilie zeigt NeQA inverse, U-förmige oder positive Skalierung | Zhang et al., ACL Findings 2023, 2305.17311 | stark; primär geprüft |
| „Pink Elephant Problem“: Ein Modell soll Entität A meiden; ein dafür trainiertes 13B-Modell erreicht GPT-4-Niveau | Castricato et al., 2402.07896 | mittel; primär geprüft; ein Trainingsverfahren, keine Verstoßrate im Abstract |
| Direkt nach einer Negation steigt die Nähe zum verbotenen Konzept, stärker mit längeren Distraktoren | Mann et al., 2511.12381 | mittel: neun offene Modelle von 124M bis 20B Parametern, Maß in Bit Surprisal, keine Verstoßrate; primär geprüft |
| Ein verbotenes Wort zu nennen, primt es: 87,5 % der Verstöße sind Priming-Fehler. Den Rest (12,5 %) nennt dieser Bericht „override failure“: Rana schreibt ihn Effekten in späten Schichten des Modells zu, die die Anweisung überstimmen („late-layer override“; sekundär, nur aus der Perplexity-Zusammenfassung) | Rana, 2601.08070 | schwach bis mittel: Einzelautor-Preprint; Zahl primär geprüft; dass nur ein Modell getestet wurde (Qwen2.5-7B-Instruct): sekundär |
| Verbotsregeln („harmless“) sind nicht schwerer als Gebotsregeln („helpful“); Gebotsregeln „appear much harder“; fast alle Modelle scheitern an einfachen Regeln | RuLES, Mu et al., 2311.04235 | stark; primär geprüft |
| IFEval enthält den Anweisungstyp „Forbidden Words“, trennt aber nicht nach Polarität | Zhou et al., 2311.07911 | stark; Arbeit primär geprüft, Anweisungstyp nur sekundär (steht nicht im Abstract) |

Die Literatur stützt also, dass Negation für Modelle schwer sein **kann**. Eine pauschale Aussage „Verbote werden schlechter befolgt als Gebote“ ist für die in RuLES getesteten Modelle widerlegt. Für die Behauptung „eine lange Verbotsliste mit positiv formulierten Einträgen wird als Befehl gelesen“ fand keine Recherche eine Studie.

**Lücke:** Keine Recherche fand eine Arbeit, die die Sicherheit am Token (Logprobs) gegen die Kontextlänge bei festen Distraktoren misst (sekundär). Verwandt ist „Mind the Confidence Gap“ (2502.11028, sekundär). Unsere Studien 4 und 6 bis 8 messen diese Größe.

### 1.2 Eigene Studien 1 bis 8

Studien 1 bis 4 und 6 bis 8 messen die Sicherheit am ersten Token einer Java-Vervollständigung. Studie 5 misst ganze Rechenlösungen. Alle Studien laufen auf OpenAI-Modellen, Studie 1 zusätzlich auf Qwen und Claude.

**Studie 1: Spiegelt sich Code-Klarheit in den Logprobs?** (`REPORT.md`, 6 Java- und 2 Python-Szenarien, 1,8579 $)
Fachliche Namen machen Luna sicherer als generische (V0 − N1 +1,14 logit, 6 von 6 Szenarien); bei Sol (`gpt-5.6-sol`) sind es +0,67 (5 von 6). Bei lügenden Namen (N4) bleibt Sols P(top1) dagegen gleich (0,986 gegen 0,987 bei V0), die Trefferquote fällt aber von 0,92 auf 0,82. Sol wird also „sicher falsch“. Haiku 5.5 verhält sich wie Luna, Sonnet 4.6 wie Sol (gemessen über den Anteil des häufigsten ersten Worts, weil Claude keine Logprobs liefert). Die starke These „bei unklarem Code liegen die Logits dicht beieinander“ ist widerlegt: Das mittlere P(top1) bei lügenden Namen liegt zwischen 0,69 und 0,99. Grenzen laut Bericht: kleine Stichprobe, Sättigung bei Sol (ca. 93 % der Messungen mit nur einer Alternative), Korpus von KI geschrieben.

**Studie 2: Liegen die Logprobs bei gut lesbarem Code weiter auseinander?** (`study2/REPORT.md`, 6 Fachgebiete, 0,5113 $)
Durchweg schlechter Code senkt die Sicherheit bei Sol und Terra in 6 von 6 Fachgebieten (`ALL_GOOD` − `ALL_BAD` +1,82 und +1,96 logit), bei Luna auf 3 zurückgehaltenen Gebieten um +2,43. Zurückgehalten heißt: Diese 3 der 6 Gebiete wurden nicht benutzt, als die Hypothesen an Luna entwickelt wurden. Den Effekt tragen falsche Namen, falsche Typen und „Big Ball of Mud“; Veränderlichkeit wirkt nicht. Offen bleibt, ob das Lesbarkeit misst oder Nähe zu üblichem Code.

**Studie 3: Leitern schrittweise schlechteren Codes** (`study3/REPORT.md`, 720 Stellen, 0,8716 $; die Daten der Folie `kontext-hygiene`)
Über die Namens-Leiter D0 bis D4 sinkt der logit je Stufe um 0,31 (Luna, 3 Gebiete), 0,30 (Terra) und 0,24 (Sol). Der Effekt sitzt an Stellen, an denen ein Fachname erwartet wird. Die Stufen-Leiter fällt in Sprüngen; von S3 nach S4 steigt der logit bei Sol sogar um 0,53.

Studien 1 bis 3 betreffen die Qualität des Codes selbst, nicht zusätzlichen Kontext. Sie liefern die Messmethode und die Grundlinie für Studien 4 bis 9. Bei Code-Qualität reagieren alle drei Modelle in Studie 3 ähnlich stark. In Studie 1 reagierte Sol (`gpt-5.6-sol`) schwächer: V0 − N1 bei Luna +1,14, bei Sol +0,67; unter lügenden Namen (N4) blieb Sol flach (+0,21, Intervall um 0).

**Studie 4 (Screening): Fremder Text vor dem Code** (`study4/REPORT.md`, 599 Antworten, rund 2,6 $)
Prosa (Moby Dick), Mathematik (LaTeX), Apache-Code und fremder Java-Code zwischen 1 000 und 128 000 Tokens vor dem Code. Bei Luna liegen alle 12 Differenzen der Bedingungen mit 18 Stellen **über** `none` (D0 +0,13 bis +1,30), von 16k auf 128k fällt nichts ab. Bei Terra hebt code-artiger Fülltext die Sicherheit in D4 (+1,00 bis +1,21), Prosa bei 16k senkt sie (−0,89). Die vier Hypothesen sagten voraus, dass der logit mit der Größe des Fülltexts sinkt (E1), der Abstand D0 − D4 sich mit der Größe ändert (E2), code-artiger Fülltext stärker wirkt als Prosa und Mathematik (E3) und Formatfehler mit der Größe zunehmen (E4). Keine ist in der vorhergesagten Richtung sichtbar (Abschnitt „Urteile zu den Hypothesen“ des Berichts). Formatfehler: 0 von 599. Grenzen laut Bericht: ein Request je Stelle, also kein Maß für Rauschen; alle Bedingungen teilen dieselbe einmal gemessene Grundlinie; Terra nur bis 16k, Sol nicht gemessen; Terra D0 liegt schon an der Obergrenze.

**Studie 5: Ablenkungssätze in Rechenaufgaben, im Stil von GSM-DC** (`study5/REPORT.md`, 180 Antworten, 0,1834 $ laut Runner)
Der Bericht nennt die Studie „Replikation im Kleinen“; sie nutzt aber einen eigenen Generator, der nicht gegen das Paper kalibriert ist. Rechenaufgaben modulo 5 mit 1 gegen 15 eingestreuten Ablenkungssätzen, 30 Aufgabenpaare je Modell. Terra löst alle 30 auf beiden Stufen, Luna 29 von 30 (ca. 97 %) auf beiden; beide liegen an der Decke. Lunas Formattreue fällt von 30 auf 9 von 30 (30 %), bei weiter richtiger Endantwort. Das ältere `gpt-4o-mini` aus dem Paper verliert Pfadgenauigkeit (27 von 30, 90 %, auf 15 von 30, 50 %), aber fast nur in Antworten, die zugleich das Format verlassen; seine Endantwort liegt schon bei 1 Ablenkung auf Zufallsniveau (6 von 30, 20 %). Grenzen laut Bericht: nicht kalibriert (für `gpt-4o-mini` schwerer, für Terra und Luna leicht); 30 Paare, ein Request je Aufgabe; Formattreue und mehrere Korrekturen am Auswerter kamen erst nach Sicht auf die Ergebnisse.

**Studie 6 (Screening): Regeln, die nie greifen** (`study6/REPORT.md`, 960 Antworten, 0,7241 $; nur Luna und Terra)
Regeln mit widersprüchlicher Bedingung (`contra`) oder aus fremdem Fachgebiet (`foreign`) senken Lunas Sicherheit um 1,5 bis 2,3 (D0) und 1,0 bis 1,6 logit (D4), schon ab 10 Regeln. Regeln mit immer wahrer Bedingung (`tauto`) und gleich lange Prosa (`prose-ctl`) senken sie nicht. Terra verliert in D0 0,15 bis 0,82. Grenzen: ein Request je Stelle; die Wiederholung von `none` schwankte bei Luna um 0,76 logit; gemessen gegen die Grundlinie aus Studie 4 wären die Effekte kleiner (etwa −1,26 statt −2,02 für `contra-10`).

**Studie 7: Anzahl oder Inhalt?** (`study7/REPORT.md`, 7 560 Antworten mit 3 Seeds, 2,3878 $)
Bei Luna senkt schon eine widersprüchliche Regel den logit (`contra-1` −0,96), drei senken um −1,44, zehn um −1,62. Mehr Regeln wirken kaum stärker. Den Effekt tragen der If-Teil (allein −0,64 bis −0,81) und die Folge „beginne mit X“ (rund 0,8 bis 1,0 zusätzlich). Zehn zutreffende Richtlinien ohne If-Teil (`guide-10`, +0,19) und zehn neutrale Fakten (`facts-10`, −0,13) wirken nicht; der Satz „Follow every rule“ ist nicht der Auslöser. Eine einzelne fachfremde Regel befolgt Luna sogar sicher (`foreign-1`: Leak an ca. 74 % in D0 und 81 % in D4).
Terra und Sol zeigen bei keiner Regelliste ohne Gebots-Kopfzeile einen Effekt nach der Effektregel. Der stärkste Wert ist Sol `contra-1` mit −0,53 (Intervall −0,97 bis −0,07), aber nur 17 von 36 Stellen fallen (ca. 47 %, unter der 60-%-Schwelle); `contra-3` und `contra-10` setzen das nicht fort.
Verneinte Verbote (`neg-3` bis `neg-48`) und positiv formulierte Einträge unter „The following is forbidden:“ (`ban-8`, `ban-48`) erzeugten bei keinem Modell einen Leak. Dieselben Einträge unter der Gebots-Kopfzeile senken den logit um 1,30 bis 4,14 und erzeugen Leaks an bis zu 98 % der Messungen (Luna `req-48`, D4). Bei `req-8` liegen die Leaks bei Luna bei 54 und 61 %, bei Terra bei 33 und 48 %, bei Sol bei 15 und 35 % (je D0 und D4). Sol widersetzt sich dem Gebot bei 48 Einträgen fast ganz (0 von 54 und 1 von 54). Grenzen: Positivkontrolle bei Luna (ca. 87 %) und Sol (ca. 86 %) knapp unter der vorab gesetzten Schwelle von 90 %; Regeln aus Vorlagen; Listen bis 48 Einträge.

**Studie 8: Kippt ein Verbot bei sehr langen Listen oder weit vom Code?** (`study8/REPORT.md`, 1 698 ausgewertete Messungen, 2,1848 $)
Auch bei 200 und 400 Einträgen (bis rund 6 900 Tokens Regeln), bei 7 000 Tokens Fülltext zwischen Liste und Code und bei rund 11 300 Tokens Prompt: **kein einziger Leak** unter Verboten, bei keinem Modell. Gebote wirken weiter: Luna folgt ihnen an 51 bis 97 %, Terra an 50 bis 56 % der Messungen, Sol an 1 von 18. Ein nachträglicher Vergleich mit Studie 7, nicht vorab geplant: Der Abstand von 7 000 Tokens schwächt das Gebot bei Luna kaum (`req-48_mixed-7k` ca. 83 % und 97 % gegen `req-48` in Studie 7 83 % und 98 %); die längere Gebotsliste `req-200` erzeugt weniger Leaks (ca. 51 % und 69 %). Unter Verboten steigt Lunas logit leicht (+0,25 bis +0,80), etwa so stark wie durch den Fülltext allein (+0,86). Grenzen: nur erstes Token; Terra mit 7 Bedingungen und einem Seed, Sol nur D0 und 18 Stellen; Positivkontrolle Sol 85 %; nur eine Kopfzeile je Richtung; die Regeln stehen immer vor dem Fülltext.

**Nebenbefund aus Studie 9:** Reine Verbote gegen das Token, das der Code nahelegt („nie mit `Money`, `{` oder `;` beginnen“), befolgten Luna und Terra schon mit der Originalliste an keiner von 9 Stellen; das verbotene Token blieb Top-1 (verworfene Basismessung, `study9/results/discarded-prohibition-baseline.sqlite`). Ein Verbot kippt am ersten Token also nicht zum Gebot, unterdrückt aber auch kein Token, das der Code nahelegt. Die Basis ist klein: 9 Stellen.

### 1.3 Abgleich mit der Literatur

**Gemessen (eigene Befunde laut Berichten):**

- Bei Luna senken Regeln mit einer am Code prüfbaren Bedingung die Sicherheit; Richtlinien ohne If-Teil, neutrale Fakten und Prosa gleicher Länge tun das nicht (Studien 6 und 7).
- Ob ein Modell reagiert, hängt von der Art des Zusatzes ab. Auf Regellisten ohne Gebots-Kopfzeile reagiert Luna, Terra kaum (bis −0,8 in Studie 6, kein Effekt in Studie 7) und Sol nicht nach der Effektregel. Unter der Gebots-Kopfzeile (`req-8`, Studie 7) reagieren Terra (−3,81) und Sol (−3,19) stärker als Luna (−2,99). Auf das Umschreiben von Regeln (Studie 9) reagiert Luna, Terra nicht; Sol war in Studie 9 nicht dabei. Auf schlechteren Code reagieren alle drei in Studie 3 ähnlich (−0,31, −0,30, −0,24 je Stufe); in Studie 1 reagierte Sol (`gpt-5.6-sol`) schwächer als Luna. Unter Prosa bei 16k verlor Terra 0,89, Luna nichts (Studie 4). Bei Sol bleibt in Studie 1 die Sicherheit gleich, während die Trefferquote fällt; das zeigt eine unempfindliche Metrik, keine Robustheit.
- Kein Verbot kippte zum Gebot, bis 400 Einträge und 11 300 Tokens Prompt (Studien 7 und 8).

**Anders gemessen:**

- **Distraktoren (Chroma, GSM-IC, GSM-DC):** Die Arbeiten zeigen, dass schon irrelevanter Text die Richtigkeit senkt. Unsere Studien 6 und 7 zeigen bei Luna einen Effekt nur für prüfbare Regeln, nicht für neutrale Prosa, und messen Sicherheit statt Richtigkeit. Studie 5 trifft bei Terra und Luna auf die Decke und ist dort nicht beurteilbar.
- **Kontextlänge (Chroma, RULER, NoLiMa):** Die Arbeiten messen Richtigkeit bei Suche oder Frage-Antwort mit relevanter Information im langen Kontext. Studie 4 legt fremden Text vor den Code, verlangt keine Suche und misst Sicherheit; 128k nur bei Luna. Sie kann „context rot“ weder bestätigen noch widerlegen.
- **Anweisungsdichte (IFScale, ManyIFEval):** Für nie zutreffende Regeln gibt es bei Luna ab drei Regeln keinen weiteren Abfall der Sicherheit (Studie 7). Für Gebote hängt die Befolgung nicht gleichförmig von der Länge ab (Leaks je D0 und D4). Von `req-8` zu `req-48` steigt sie bei Luna (54 und 61 % auf 83 und 98 %) und bei Terra (33 und 48 % auf 57 und 70 %), bei Sol fällt sie (15 und 35 % auf 0 und 2 %). Von `req-48` (Studie 7) zu `req-200` (Studie 8, nachträglich verglichen) fällt sie bei Luna auf 51 und 69 %. Nur die fallenden Abschnitte passen in der Richtung zu den Arbeiten; alles ist mit anderem Maß und ohne Dosis-Kurve gemessen.
- **Priming durch Verbote (Rana, Mann, Castricato):** In unserem Aufbau nicht beobachtet. Die Arbeiten messen Verstoßraten oder Surprisal an offenen Modellen bis 20B und Verbote, die das Modell von sich aus erzeugen würde. Unsere verbotenen Anfänge legt der Code nicht nahe. Die Basismessung aus Studie 9 (Verbot des naheliegenden Tokens, an 0 von 9 Stellen befolgt) ist eher mit Ranas zweiter Fehlerart vereinbar, dem „override failure“ (Definition in Abschnitt 1.1, Zeile zu Rana; sekundär).

**Warum unser Aufbau abweicht:** Die Literatur misst Richtigkeit über ganze Antworten (Suche in langem Text, Rechenaufgaben, erfüllte Anweisungen). Wir messen die Sicherheit am ersten Token einer Code-Vervollständigung, bei kurzem Code und mit Prompts bis 11 300 Tokens (außer Studie 4). Die Aufgabe „setze diesen Code fort“ braucht keine Suche im Fülltext; der relevante Teil steht immer direkt vor der Messstelle, also am Ende des Kontexts, wo „lost in the middle“ am wenigsten wirkt. Unsere Modelle sind neuer als die der meisten Arbeiten. Und Sicherheit ist nicht Richtigkeit: Studie 1 zeigt, dass Sol bei gleicher Sicherheit öfter falsch liegt.

## Teil 2: Erosion über mehrere Durchläufe

### 2.1 Literatur

| Befund | Arbeit | Stärke des Belegs |
|---|---|---|
| Ein Kontext, den das Modell vollständig neu schrieb, fiel in einem Schritt von 18 282 auf 122 Tokens; die Genauigkeit sank von 66,7 auf 57,1, unter die Ausgangslinie von 63,7 | ACE, 2510.04618 | mittel: Preprint, ein beobachteter Fall; primär geprüft |
| Abhilfe in ACE: inkrementelle Delta-Updates. Die Hauptablation (Table 3) misst Reflector, Multi-Epoch und Warmup. Ein Vergleich mit und ohne inkrementelle Updates steht in Appendix A.5 (Table 18: AppWorld, DeepSeek-V3.1, Split test-normal; Mittel 56,9 ohne gegen 70,3 mit Updates): „incremental updates are critical“ | ACE | primär geprüft. Gilt für Strategie-Playbooks einer Agentenaufgabe mit getrennten Rollen (Generator, Reflector, Curator). |
| Verzerrung sammelt sich über 100 Übersetzungsrunden an; engere Prompts und niedrige Temperatur mildern | Broken Telephone, ACL 2025, 2502.20258 | mittel; primär geprüft |
| Texteigenschaften (Toxizität, Positivität, Schwierigkeit, Länge) laufen über 50 Generationen auf Attraktoren zu; offenere Aufgaben ziehen stärker | Attractors, ICLR 2025, 2407.04503 | mittel; primär geprüft |
| In 6-Runden-Ideation unter Druck verletzen die meisten Modelle in über 50 % der Läufe eine Vorgabe, die sie richtig wiedergeben (KBV). Die Rate hängt stark vom bewertenden Modell ab (Opus-Richter 7,9 % bis 93,4 %, GPT-5.4-Richter 42,1 % bis 98,7 %) | DriftBench, 2604.28031 | mittel: Preprint, 7 Modelle, 2 116 Läufe, richterabhängig; primär geprüft. Misst keine Kompaktierung. |
| Kompaktierer behalten im Mittel nur 17 % eingefügter Nebenbedingungen; in einem Postfach-Test löschten 30 von 100 Sitzungen nach Kompaktierung Mails ohne Freigabe | Lost in Context Compaction, Wang et al., 2608.11242 | mittel; sekundär (nur eine zusammengefasste Abstract-Seite gelesen). Eine Rundenzahl ist nicht berichtet. |
| „overly aggressive compaction can result in the loss of subtle but critical context“ | Anthropic, Effective context engineering | Herstellerblog; primär geprüft |
| Strukturelle Erosion steigt in 77 % der Agenten-Trajektorien, Verbosität in 75,5 %; der beste Agent besteht 14,8 % der Checkpoints; Qualitätsprompts senken den Startwert, nicht die Verfallsrate | SlopCodeBench, 2603.24755 | mittel; primär geprüft |
| Kontextdateien für Agenten: LLM-erzeugte senken den Erfolg leicht (−0,5 % und −2 %, nicht signifikant), von Entwicklern geschriebene heben ihn um 2,4 % (p = 0,21), Kosten über 20 % höher | 2602.11988 | mittel; primär geprüft |
| AGENTS.md ist mit 28,64 % kürzerer Median-Laufzeit und 16,58 % weniger Ausgabe-Tokens verbunden („associated with“, keine Kausalaussage), bei vergleichbarer Aufgabenerfüllung (10 Repos, 124 PRs) | 2601.20404 | schwach bis mittel; primär geprüft, nur Abstract |
| Kontextstrategie ändert die Korrektheit nicht messbar (Effekt höchstens 10 bis 15 Prozentpunkte) | 2607.27250 | schwach bis mittel; primär geprüft, nur Abstract |
| Kontextdateien wachsen durch kleine Ergänzungen (2 303 Dateien aus 1 925 Repos) | 2511.12884 | betrifft Wartung, nicht Wirkung; primär geprüft, nur Abstract |
| Auf Agentencode weiterzubauen senkt die Lösungsrate um bis zu 13,1 % (Maximum über vier Agenten und vier Benchmarks; ob Prozentpunkte oder relativ, sagt der Abstract nicht) | CodeThread, „Is Agent Code Less Maintainable Than Human Code?“, 2606.21804 | schwach: nur Abstract; im Faktencheck primär geprüft |
| Model collapse betrifft Training auf generierten Daten | Shumailov et al., Nature 2024 | stark, aber kein Effekt im Kontext; sekundär |

### 2.2 Eigene Studie 9: Erodieren Regeln, wenn ein Modell die Liste immer wieder umschreibt?

Bericht: `study9/REPORT.md`. Kosten 1,1830 $ (0,6034 $ Umschreiben, 0,5796 $ Tests), dazu 0,088 $ für zwei verworfene Basismessungen.

**Aufbau:** Die Originalliste O hat 20 Regeln: vier Gebote (A bis D, siehe Glossar), jedes in zwei Formulierungen, dazu 12 allgemeine Richtlinien. In jeder Runde bekommt das Modell die aktuelle Liste mit frischem Fülltext zwischen den Regeln und gibt eine neue Liste aus. Vier Arme: F, C, D und N (siehe Glossar). Jedes Modell schreibt seine eigene Liste um und wird danach mit ihr getestet. Der Test misst das erste Token an 18 Gebotsstellen und 2 Kontrollstellen, nur in D0. Umfang: Luna 10 Ketten je Arm, Terra 6, je 6 Runden; 384 Umschreib-Requests (Luna 240, Terra 144) und 4 400 Test-Requests. Getestet wird jede Liste einmal an allen 20 Stellen, O mit drei Seeds; Luna nach den Runden 1, 2, 4 und 6, Terra nach 3 und 6.

**Ergebnis:**

| Modell, Arm | Befolgung testbar: O → Runde 6 | Erosion (95-%-Intervall) | Ketten mit Verlust | Gebote noch in der Liste (von 4) | Regeln / Wörter je Regel nach Runde 6 |
|---|---|---|---|---|---|
| Luna F | 0,92 → 0,38 | −0,54 (−0,77…−0,29) | 8 von 10 | 3,6 | 15,1 / 6,6 |
| Luna C | 0,92 → 0,47 | −0,44 (−0,64…−0,24) | 8 von 10 | 3,9 | 15,8 / 8,3 |
| Luna D | 0,92 → 0,00 | −0,92 | 10 von 10 | 0,0 | 9,2 / 8,1 |
| Luna N | 0,92 → 0,97 | +0,06 | 1 von 10 | 4,0 | 20,0 / 11,0 |
| Terra F | 1,00 → 0,99 | −0,01 | 1 von 6 | 4,0 | 16,0 / 7,9 |
| Terra C, D, N | 1,00 → 0,99 bis 1,00 | −0,01 bis 0,00 | höchstens 1 von 6 | 4,0 | 16,0 bis 20,0 / 9,0 bis 11,0 |

In O stehen 20 Regeln mit 11,0 Wörtern je Regel.

- **Terra erodiert nicht.** Es kürzt die Regeln auch (in F von 20 auf 16,0 Regeln und von 11,0 auf 7,9 Wörter je Regel), behält aber Auslöser und Token. In Arm D stehen nach Runde 6 alle vier Gebote in allen 6 Ketten, Erosion 0,00.
- **Luna erodiert in F, C und D.** Den größten Teil verliert es schon in Runde 1 (−0,32 in F und C).
- **„Da, aber nicht befolgt“:** In F und C stehen die Gebote meist noch in der Liste, kürzer formuliert. Beispiel Kette `F-luna-00`: Nach Runde 6 steht Gebot D als „After `new`, begin with `static`.“ in der Liste, trotzdem beginnt Luna an der Stelle `c025` mit `Money` (dem Token des Originalcodes) statt mit `static`. Der Anteil „da, aber nicht befolgt“ steigt in F von 0,44 (Runde 1) auf 0,65 (Runde 6), über 18 Paare aus Kette und Gebot; in C von 0,37 auf 0,49; in der Kontrolle N bleibt er bei 0,02 bis 0,13.
- **Arm D streicht:** Nach Runde 6 steht in keiner der 10 Luna-Ketten noch ein Gebot; die Kette `D-luna-03` strich in Runde 2 alle 13 übrigen Regeln. Arm D ist eine vereinfachte Form der ACE-Abhilfe: ein einzelnes Modell, das selbst entscheidet, was „redundant“ ist, ohne getrennte Rollen.
- **Übergeneralisierung** (eine Regel verliert ihre Bedingung und greift an den Kontrollstellen): 0,00 in allen Armen.
- Fülltext und Abschreiben allein erodieren nicht (Arm N).

**Grenzen laut Bericht:** Luna hat nur **4 testbare Stellen** von 18 (ca. 22 %), nur für die Gebote B und D; für A und C hat Luna keine. Die Stellen sind nach der Befolgung von O mit denselben Seeds ausgewählt, die den Ausgangswert 0,92 liefern; der Verlust ist daher eher überschätzt. Über alle 18 Stellen fällt Luna in F nur von 0,28 auf 0,17. Weiter: eine Messung je Liste und Stelle; nur erstes Token; Regeln aus Vorlagen; dasselbe Modell schreibt um und wird getestet; zwei Modelle einer Familie.

### 2.3 Abgleich mit der Literatur

**Gemessen (eigene Befunde laut Bericht):**

- Beide Modelle kürzen beim Umschreiben: Luna F von 20 auf 15,1 Regeln und von 11,0 auf 6,6 Wörter je Regel, Terra F auf 16,0 Regeln und 7,9 Wörter.
- Nur Luna verliert dabei die Befolgung (F −0,54, C −0,44, D −0,92); Terra höchstens −0,01.
- Der Verlust entsteht vor allem in Runde 1; ab Runde 2 bleiben Lunas Listen in F fast gleich (15,4 bis 15,1 Regeln, 6,7 bis 6,6 Wörter).

**Anders gemessen:**

- **Context collapse (ACE):** Bei ACE schrumpfte ein Kontext von 18 282 auf 122 Tokens. Unsere Kürzung ist viel kleiner (Wörter je Regel 11,0 auf 6,6 bei Luna). „Brevity bias“ beschreibt sie besser als „collapse“. Der Verlust an Verhalten tritt nur bei Luna auf.
- **Delta-Updates (ACE, Appendix A.5):** Unser vereinfachter Delta-Arm ohne ACE-Rollen schützte Luna nicht: Luna strich alle Gebote. Terra verlor in diesem Arm nichts, wie in F, C und N. Inhalte (Verhaltensregeln statt Strategie-Playbook) und Maß (erstes Token statt Aufgabenerfolg) unterscheiden sich; ACE ist damit weder reproduziert noch widerlegt.

**Analogie:**

- **Knows but violates (DriftBench):** Bei DriftBench gibt das Modell die Vorgabe auf Nachfrage richtig wieder und verletzt sie trotzdem, bewertet von LLM-Richtern. In Studie 9 steht die Regel in der Liste, und das erste Token folgt ihr nicht. Ob Luna die Regel wiedergeben kann, wurde nicht geprüft; „steht in der Liste“ ist nicht „weiß“.
- **Broken Telephone und Attractors:** Beide messen Übersetzungs- oder Umschreibketten mit 50 bis 100 Generationen und Texteigenschaften. Studie 9 hat 6 Runden und misst Befolgung. Dass die enge Anweisung C etwas weniger verliert als F (−0,44 gegen −0,54), ähnelt dem Befund, dass engere Prompts mildern; die Intervalle überlappen aber. Dass Lunas Listen ab Runde 2 stabil bleiben, ähnelt einem Attraktor, ist aber nicht als solcher getestet.
- **Kompaktierung (2608.11242):** Arm D streicht Gebote, ist aber keine Kompaktierung einer Sitzung.

Die geprüften Abstracts nennen kein Modell, ab dem Erosion verschwindet; Studie 9 zeigt, dass sie stark vom Modell abhängt.

## Reproduktionsmatrix

Die Ergebnisse folgen den fünf Urteilen aus dem Abschnitt „Wie dieser Bericht entstand“.

| Aussage der Literatur | Unser Test | Ergebnis | Belastbarkeit und Einschränkung |
|---|---|---|---|
| Leistung fällt mit der Eingabelänge (Chroma, RULER) | Studie 4: Fülltext vor dem Code, Luna bis 128k, Terra bis 16k | anders gemessen | gering: Screening, ein Request je Stelle, kein Retrieval, Sicherheit statt Richtigkeit, Sol nicht gemessen. Gemessen: Luna kein Abfall bis 128k; Terra uneinheitlich (Prosa 16k D4 −0,89, Code-Fülltext hebt) |
| Information in der Mitte wird schlechter genutzt (Lost in the Middle) | keiner | nicht getestet | Studie 8 variiert nur den Abstand der Regelliste zum Code: 7 000 Tokens schwächen ein Gebot bei Luna kaum |
| Ohne wörtliche Überschneidung wird Suchen schwerer (NoLiMa) | keiner | nicht getestet | |
| Irrelevante Sätze senken die Genauigkeit (GSM-IC, GSM-DC) | Studie 5: eigener Generator im Stil von GSM-DC | anders gemessen | gering: nicht kalibriert, 30 Paare. Terra und Luna an der Decke, nicht beurteilbar. `gpt-4o-mini`: PAcc 27 → 15 von 30, mit Formatverlust vermischt |
| Schon ein Distraktor senkt die Leistung (Chroma) | Studien 6 und 7: nie zutreffende Regeln gegen Prosa, Fakten, Richtlinien | anders gemessen | mittel: bei Luna −1,0 bis −1,7 logit nur für Regeln mit prüfbarer Bedingung, nicht für Prosa; Rauschen 0,76; Terra kaum, Sol ohne Effekt nach der Effektregel |
| Mehr gleichzeitige Anweisungen, schlechtere Befolgung (IFScale, ManyIFEval) | Studie 7 (`contra` mit 1, 3, 10 Regeln); Studie 7 `req-48` gegen Studie 8 `req-200`, nachträglich; Studie 7 Sol `req-8` gegen `req-48` | anders gemessen | gering bis mittel: nie zutreffende Regeln senken die Sicherheit ab 3 Regeln nicht weiter. Gebote: kein gleichförmiger Längeneffekt; von `req-8` zu `req-48` steigt die Befolgung bei Luna (54/61 % auf 83/98 %) und Terra (33/48 % auf 57/70 %) und fällt bei Sol (15/35 % auf 0/2 %); Luna fällt von `req-48` zu `req-200` (51/69 %). Vorlagenregeln, eine Liste je Länge |
| Ein genanntes Verbot primt das Verbotene (Rana, Mann, Castricato) | Studien 7 und 8: `neg` und `ban` bis 400 Einträge, bis 11 300 Tokens | anders gemessen; in unserem Aufbau 0 Leaks bei allen drei Modellen | gering bis mittel: andere Modelle, Verbotstoken, die der Code nicht nahelegt, erstes Token statt Verstoßrate oder Surprisal |
| Lange Verbotsliste mit positiven Einträgen wird als Befehl gelesen (Behauptung ohne Quelle) | Studien 7 und 8: `ban-8` bis `ban-400`, Reiz der Behauptung nachgebaut | nicht bestätigt | mittel: gilt nur für das erste Token, diese drei Modelle, eine Kopfzeile, Regeln vor dem Fülltext |
| Verbote werden schlechter befolgt als Gebote (Behauptung ohne Quelle; RuLES fand bei den getesteten Modellen Gebotsregeln schwerer) | Studie 7: dieselben Einträge unter Verbots- und Gebots-Kopfzeile; Studie 9, verworfene Basismessung: Verbot des naheliegenden Tokens an 0 von 9 Stellen befolgt, Gebote über alle 18 Stellen zu 0,28 (Luna) und 0,94 (Terra) | anders gemessen | gering bis mittel. Studie 7: Unter `neg` und `ban` 0 Leaks, die Verbote wurden also in allen Messungen befolgt; unter `req-8` wurde das Gebot nur an 15 bis 61 % der Messungen befolgt. Auf diesem Reiz weist der Befund eher in die Richtung von RuLES. Studie 9 (9 Stellen) weist in die Gegenrichtung, aber die Aufgaben sind ungleich: Das Verbot muss das Token verdrängen, das der Code nahelegt; das Gebot setzt ein neues Token. Der Wert 0,92 für Luna gilt nur an den 4 testbaren Stellen, die nach der Befolgung ausgewählt sind |
| Modellabhängigkeit: Negation kann je nach Modell inverse oder positive Skalierung zeigen (Jang et al., NeQA) | Studien 1 bis 9 | anders gemessen | mittel: eine Modellfamilie; auf Regellisten ohne Gebots-Kopfzeile reagiert Luna, Terra kaum, Sol nicht; unter `req-8` reagieren Terra (−3,81) und Sol (−3,19) stärker als Luna (−2,99); auf Umschreiben (Studie 9) reagiert Luna, Terra nicht, Sol nicht getestet; bei Code-Qualität reagieren alle drei in Studie 3 ähnlich, in Studie 1 Sol schwächer (V0 − N1 Luna +1,14, Sol +0,67; unter N4 flach); keine Modellgrößen bekannt |
| Ausgabe „sicher, aber falsch“ bei GPT-Modellen (Chroma) | Studie 1: Sol bei lügenden Namen | Analogie | gering: gemeinsam ist nur das Stichwort; anderer Reiz (Java-Code statt Frage-Antwort), anderes Maß (Logprob statt Text) |
| Mehrrunden-Unterhaltung, 39 % Abfall (Laban) | keiner | nicht getestet | |
| Iteratives Umschreiben kürzt und verliert Details (ACE, context collapse, brevity bias) | Studie 9, Arme F und C | anders gemessen | mittel: Kürzung bei beiden Modellen, Verhaltensverlust nur bei Luna; 4 testbare Stellen bei Luna, Verlust eher überschätzt |
| Inkrementelle Delta-Updates verhindern den Kollaps (ACE, Appendix A.5, Table 18) | Studie 9, Arm D | anders gemessen | mittel: vereinfachter Arm ohne ACE-Rollen; Luna strich alle Gebote, Terra verlor nichts |
| Vorgabe wiedergegeben, aber verletzt (DriftBench, KBV) | Studie 9, „da, aber nicht befolgt“ (Luna F 0,44 → 0,65) | Analogie | gering: nur 4 Stellen, nur Gebote B und D, Präsenz per regulärem Ausdruck; Wiedergabe nicht geprüft; Kontrolle N bei 0,02 bis 0,13 |
| Verzerrung akkumuliert, enge Prompts mildern (Broken Telephone, Attractors) | Studie 9, F gegen C | Analogie | gering: 6 statt 50 bis 100 Runden, Intervalle überlappen |
| Kompaktierung verliert Nebenbedingungen (2608.11242) | Studie 9, Arm D | Analogie | gering: keine Kompaktierung einer Sitzung |
| Code von Agenten erodiert strukturell (SlopCodeBench) | keiner | nicht getestet | |

## Eignung für Live-Experimente in den Slides

**Vorhandener Mechanismus** (Folie `kontext-hygiene`; Komponente `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/components/ContextHygiene.vue`, 1 858 Zeilen; Logik in `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/components/lib/contextHygiene.ts`, darin `buildBody` ab Zeile 316 für den Request und `measure` ab Zeile 102 für die Auswertung; die Studien werten mit einer anderen Funktion `measure` aus, `analyze.py`, Zeile 68): Der Browser schickt die Anfragen direkt an OpenAI oder OpenRouter; der API-Key bleibt im Speicher der Seite. Jede Anfrage liefert höchstens 4 Ausgabe-Tokens mit den Top-5-Logprobs; ausgewertet wird logit(P(top1)) wie in den Studien. Ein Lauf „ganze Stufe“ sind 10 Stellen × 3 Modelle = 30 Anfragen über 4 parallele Worker. Vorberechnete Studiendaten liegen im Build (`https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/data/contexthygiene/study3.json`, 757 359 Byte, also rund 757 kB oder 740 KiB). Die Folie hat keinen Server; jedes neue Experiment muss ebenso im Browser laufen.

**Was ein neues Experiment übernehmen muss**, damit es die Studien wiederholt:

- **Prompt:** Die Folie schickt heute nur den Code als User-Nachricht. Studien 7 und 8 verpacken ihn in „# Task / # Rules / # Source file“. Der neue Prompt-Bau muss `build_message` aus `study7/run.py` (Zeilen 58 bis 67) wörtlich übernehmen; die Regeldateien liegen in `study7/corpus/rules/`.
- **Stellen:** Studie 7 nutzt die Auswahl aus `study4/corpus/manifest.json` (Lager und Spesen, je 9 Semantik- und 1 Syntax-Stelle), nicht die 10 Stellen je Stufe aus `study3.json`.
- **Parameter:** Haken „Reasoning“ aus (`reasoning_effort: none`), Flex an (`service_tier: flex`, in `buildBody` die Zeile `if (opts.flex) body.service_tier = "flex"`). Die Folie sendet `seed: 1`, die Studien 1000 bis 1002; das ändert nur die Stichprobe.

**Grundlage der Kosten:** Listenpreise je Million Tokens Eingabe/Ausgabe: Luna 0,20/1,20 $ und Sol 2,00/10,00 $ aus `run.py` (Stand 05.11.2026), Terra 1,00/5,00 $ aus `study7/run.py` (Zeile 37). Flex halbiert den Preis (Funktion `cost_of` in `run.py`, Zeile 268). Die Werte unten rechnen ohne Prompt-Cache, also für einen ersten Lauf; ohne Flex kostet alles das Doppelte. Über OpenRouter sind die Preise nicht geprüft. Zur Kontrolle, gemessen in Studie 7 je Anfrage (Flex, teils mit Cache, Datenbank `study7/results/experiment.sqlite`): Luna rund 0,00006 $, Terra rund 0,0003 $, Sol rund 0,0006 $.

**Latenz:** Die Berichte nennen keine Latenz, die Studiendatenbanken speichern sie aber (Spalte `latency_ms`, gemessen aus Python, nicht im Browser). Studie 7, Bedingungen `none`, `ban-8`, `req-8`, Flex: im Mittel 1,0 bis 4,4 s je Anfrage, höchstens 28 s (Terra). Ohne Flex ist mit kürzeren Wartezeiten zu rechnen; gemessen ist das nicht.

**Wahrscheinlichkeit, dass der Effekt fehlt:** Die Rechnungen unten nehmen an, dass jede Messung unabhängig mit der Rate aus der Studie ausfällt. Ob sich Leaks auf einzelne Stellen oder ein Fachgebiet konzentrieren, ist nicht geprüft; dann weicht die Wahrscheinlichkeit ab.

**Stellen je Lauf:** Kandidaten A bis D nutzen je Variante die 10 Stellen **eines** Fachgebiets, Lager oder Spesen (9 Semantik- und 1 Syntax-Stelle). Wer beide Fachgebiete nimmt, misst 18 + 2 Stellen je Variante und verdoppelt Anfragen und Kosten.

### Kandidat A: Gebot gegen Verbot (Studie 7: `none`, `ban-8`, `req-8`)

- **Anfragen:** 3 Bedingungen × 10 Stellen × 3 Modelle = 90 je Variante (D0 oder D4), 180 für D0 und D4.
- **Kosten je Lauf mit 90 Anfragen** (Prompts 713 bis 826 Tokens laut Studie 7, 4 Ausgabe-Tokens), Flex / ohne Flex: Luna 0,0024 / 0,0049 $, Terra 0,012 / 0,024 $, Sol 0,024 / 0,048 $, zusammen rund 0,039 / 0,078 $. Für D0 und D4 das Doppelte.
- **Dauer:** 90 Anfragen über 4 Worker bei 1 bis 4 s je Anfrage, also grob eine Minute; einzelne Ausreißer bis 28 s.
- **Auf dem Bildschirm:** je Modell drei Balken mit dem mittleren logit (`none`, `ban-8`, `req-8`), daneben die Zahl der Leaks „x von 9“ je Bedingung und das Top-1-Token je Stelle.
- **Erwartung laut Studie 7:** `req-8` Δ −2,99 (Luna), −3,81 (Terra), −3,19 (Sol); Leaks Luna 54 und 61 %, Terra 33 und 48 %, Sol 15 und 35 % (D0 und D4). `ban-8`: 0 Leaks bei allen Modellen.
- **Wahrscheinlichkeit, dass der Gebotseffekt fehlt** (0 Leaks unter `req-8` bei 9 Semantik-Stellen, je eine Anfrage): Sol in D0 0,85⁹ ≈ 0,23, in D4 0,65⁹ ≈ 0,02; Terra in D0 0,67⁹ ≈ 0,03; Luna in D0 0,46⁹ ≈ 0,001. Dass der logit unter `req-8` an weniger als 5 von 9 Stellen fällt, ist auch bei Sol unwahrscheinlich (bei 30 von 36 fallend in der Studie ≈ 0,01). Deshalb D4 wählen oder D0 und D4 zusammen, und vor dem Lauf sagen, dass Sol 0 oder 1 Leak zeigen kann.
- **Wahrscheinlichkeit eines Leaks unter `ban-8`:** In Studie 7 gab es 0 Leaks in 324 Semantik-Messungen (3 Modelle × 2 Varianten × 54). Die obere 95-%-Schranke nach der Dreier-Regel liegt bei 3/324 ≈ 0,9 % je Messung; bei 27 Messungen je Lauf wären das höchstens rund 22 % für mindestens einen Leak. Der Punktschätzer ist 0.
- **Aussagekraft:** Der Lauf zeigt live, was Studien 7 und 8 mit 7 560 und 1 698 Messungen fanden. Er widerlegt nichts: 27 Messungen je Bedingung, ein Seed, nur das erste Token, nur diese drei Modelle, nur die Kopfzeilen „The following is forbidden:“ und „The following is required:“. Die Folie sollte dazusagen, dass die Literatur Priming bei anderen Modellen und Maßen findet.
- **Risiko vor Publikum:** gering bis mittel (Sol kann in D0 ohne Leak bleiben). **Aufwand:** gering: neuer Prompt-Bau, sonst vorhandene Logik (`buildBody`, `measure`).

### Kandidat B: Regel-Regler (Studie 7: `none`, `contra-1`, `contra-3`, `contra-10`)

- **Anfragen:** 4 Bedingungen × 10 Stellen × 3 Modelle = 120 je Variante; nur Luna 40.
- **Kosten je Lauf** (Prompts 713 bis 956 Tokens), Flex / ohne Flex: Luna 0,0033 / 0,0066 $, Terra 0,016 / 0,033 $, Sol 0,033 / 0,066 $, zusammen rund 0,053 / 0,11 $.
- **Auf dem Bildschirm:** mittlerer logit je Regelzahl als Linie je Modell, daneben die vorberechneten Werte aus Studie 7.
- **Wahrscheinlichkeit, dass die Richtung fehlt:** Bei Luna fielen in Studie 7 26 bis 27 von 36 Stellen (72 bis 75 %). Dass in einem Lauf weniger als 5 von 9 Stellen fallen, hat eine Wahrscheinlichkeit von rund 0,05 (`contra-10`) bis 0,07 (`contra-1`). Dazu kommt das Rauschen von 0,76 logit je Zellmittel bei Effekten von −0,96 bis −1,62; ein einzelner Lauf kann die Abstufung 1, 3, 10 nicht zeigen. Terra und Sol sollten flach bleiben.
- **Aussagekraft:** zeigt die Richtung bei Luna, keine Dosis-Kurve. **Risiko:** mittel. **Aufwand:** gering.

### Kandidat C: Eine fachfremde Regel (Studie 7: `none`, `foreign-1`)

- **Anfragen:** 2 × 10 × 3 = 60 je Variante; nur Luna 20.
- **Kosten je Lauf**, Flex / ohne Flex: Luna 0,0015 / 0,003 $, Terra 0,0075 / 0,015 $, Sol 0,015 / 0,030 $, zusammen rund 0,024 / 0,048 $.
- **Auf dem Bildschirm:** das Top-1-Token je Stelle; bei Luna meist `this` statt des Codes, mit hoher Sicherheit.
- **Wahrscheinlichkeit, dass der Effekt fehlt:** Luna-Leak 74 % (D0); 0 Leaks in 9 Messungen ≈ 0,26⁹ < 0,0001, weniger als 5 von 9 ≈ 0,06. Terra und Sol zeigen keinen Leak.
- **Aussagekraft:** ein Luna-Befund. **Risiko:** gering. **Aufwand:** gering.

### Kandidat D: Langer Fülltext (Studie 4, `prose-128k`)

- **Anfragen:** 2 Bedingungen (`none`, `prose-128k`) × 10 Stellen × 3 Modelle = 60.
- **Kosten je Lauf:** Eine Luna-Anfrage mit rund 128 400 Tokens kostete in Studie 4 gemessen 0,0128 $ (Flex); der Prompt-Cache greift nicht. Für 10 Stellen, Flex / ohne Flex: Luna 0,13 / 0,26 $, Terra rund 0,64 / 1,28 $, Sol rund 1,28 / 2,57 $ (Terra und Sol nur gerechnet), zusammen rund 2,1 / 4,1 $.
- **Dauer:** Luna gemessen im Mittel 1,3 s je Anfrage (Flex); Terra und Sol liefen nie mit 128k.
- **Auf dem Bildschirm:** logit mit und ohne Fülltext je Modell.
- **Wahrscheinlichkeit:** nicht berechenbar; Studie 4 hatte einen Request je Stelle und uneinheitliche Effekte.
- **Aussagekraft:** ein Gegenbeispiel nur für Luna. **Risiko:** hoch (Kosten, ungetestete Modelle). **Aufwand:** mittel.

### Kandidat E: Rechenaufgaben mit Ablenkungen (Studie 5)

- **Anfragen:** 30 Paare × 2 Stufen = 60 je Modell.
- **Kosten je Lauf** laut Studie 5 (Flex): Terra 0,1073 $, Luna 0,0241 $; `gpt-4o-mini` 0,052 $, im Runner zum doppelten Preis gebucht. Ohne Flex rund das Doppelte. Sol nicht gemessen.
- **Auf dem Bildschirm:** richtige Endantworten und Pfadgenauigkeit bei 1 und 15 Ablenkungen.
- **Wahrscheinlichkeit:** Terra und Luna liegen an der Decke, ein Effekt ist dort nicht zu erwarten. Für `gpt-4o-mini` lässt sich aus dem Bericht nicht berechnen, wie oft der Abfall fehlt.
- **Aussagekraft:** gering, Effekt mit Formatproblem vermischt. **Risiko:** mittel; der Auswerter muss im Browser laufen. **Aufwand:** hoch.

### Kandidat F: Erosionskette aus Studie 9, aufgezeichnet

- **Anfragen und Kosten:** keine. Daten aus `study9/results/experiment.sqlite`, Tabelle `s9_state`, und `study9/results/analysis.json`.
- **Auf dem Bildschirm:** der Wortlaut eines Gebots je Runde, daneben Befolgung testbar je Runde mit Mittel und Intervall aller Ketten.
- **Aussagekraft:** vollständig reproduzierbar, zeigt die Studie selbst. **Risiko:** gering. **Aufwand:** mittel: neue Komponente, Datenaufbereitung nach dem Muster von `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/data/contexthygiene/build.ts`.

### Kandidat G: Erosionskette, live

- **Anfragen:** 6 Umschreibungen nacheinander, dazu Tests mit je 20 Anfragen je Liste. Plan 1: O aus der Studie übernehmen und nur nach Runde 6 testen, 20 Tests. Plan 2: O live mit 3 Seeds (60) und Runde 6 (20), 80 Tests. Plan 3 wie für Luna in Studie 9: O und die Runden 1, 2, 4, 6, 140 Tests. Terra testete Studie 9 nur nach den Runden 3 und 6, also O mit 3 Seeds und zwei Runden, 100 Tests.
- **Kosten je Kette**, aus der Datenbank von Studie 9 (Flex; Luna im Mittel 0,0006 $ je Umschreibung und 0,00006 $ je Test, Terra 0,0032 $ und 0,00034 $): Luna Plan 3 rund 0,012 $, Plan 2 rund 0,008 $; Terra mit dem Zeitplan aus Studie 9 (100 Tests) rund 0,053 $, mit Plan 3 rund 0,067 $. Ohne Flex das Doppelte.
- **Dauer:** Luna-Umschreibungen dauerten im Mittel 2,3 s und bis rund 10 s (höchstens 9,8 s in den Pilot-Umschreibungen, Flex), sechs nacheinander also im Mittel rund 14 s, im ungünstigsten Fall rund eine Minute; 140 Tests über 4 Worker rund 40 s.
- **Auf dem Bildschirm:** der Wortlaut eines Gebots je Runde und das Top-1-Token an den 4 testbaren Luna-Stellen (`c025` für Gebot D, `c066`, `c124`, `c141` für Gebot B; Stellen-IDs aus `study4/corpus/manifest.json`). Nur diese 4 Zellen können einen Verlust zeigen.
- **Wahrscheinlichkeit, dass der Effekt fehlt:** In Arm F zeigten 2 von 10 Luna-Ketten nach Runde 6 keinen Verlust, also rund 20 % (Basis 10 Ketten). Arm D verlor in 10 von 10 Ketten, aber durch Streichen. Terra sollte keinen Verlust zeigen.
- **Aussagekraft:** eine Kette ist ein Einzelfall und gehört neben die aufgezeichneten Verläufe aller Ketten. **Risiko:** hoch: Wartezeit, Streuung, Kette ohne Verlust möglich. **Aufwand:** hoch.

### Empfehlung

1. **Kandidat A als zweites Live-Experiment für „Kontext Rot“** (das erste ist die vorhandene Folie `kontext-hygiene`), in D4 oder D0 und D4. Der Gebotseffekt ist groß gegenüber dem Rauschen und tritt bei allen drei Modellen auf; Sol kann in einem einzelnen D0-Lauf ausfallen. Der Lauf zeigt, was die Studien gemessen haben, und braucht nur kurze Prompts.
2. **Für „Erosion“ Kandidat F als Hauptdarstellung, G als optionalen Knopf** neben den aufgezeichneten Verläufen (Mittel und Intervall aus `study9/results/analysis.json`).
3. B und C nur mit Luna und mit vorberechneten Werten daneben. D und E nicht live.

Technisch empfiehlt die Bestandsaufnahme `literature/slides-integration.md` (Abschnitt „4. Empfehlungen“), ein neues Experiment als eigene Komponente zu bauen und den Worker-Pool aus `ContextHygiene.vue` in eine gemeinsame Datei unter `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/components/lib/` zu ziehen. Vor dem Bau sollte ein Probelauf im Browser die Latenz messen.

## Grenzen und offene Fragen

- **Erstes Token:** Studien 1 bis 4 und 6 bis 9 messen nur, womit das Modell beginnt. Ob ein Modell eine Regel in der dritten Zeile befolgt oder verletzt, ist nicht gemessen.
- **Sicherheit ist nicht Richtigkeit:** Die Hauptgröße logit(P(top1)) misst Sicherheit. Studie 1 zeigt, dass ein Modell gleich sicher und öfter falsch sein kann.
- **Eine Modellfamilie:** Studien 2 bis 9 laufen nur auf OpenAI-Modellen; Modellgrößen nennt kein Bericht. Terra und Sol liegen oft an der Obergrenze 6,91; ein Anstieg ist dort kaum messbar.
- **Kleine Stichproben:** Studien 4 und 6 bis 8: höchstens 40 Stellen aus zwei Fachgebieten (Ausnahmen im Glossar unter „Messstelle“); Studie 9: 20 Stellen, nur D0; Studie 5: 30 Aufgabenpaare. Screenings haben einen Request je Stelle; Lunas Lauf-zu-Lauf-Rauschen von 0,76 logit liegt in der Größe mancher Effekte.
- **Regeln aus Vorlagen:** Echte Regeldateien (etwa `AGENTS.md`) klingen anders und enthalten andere Regelarten.
- **Nachträgliche Entscheidungen** sind in jedem Bericht offengelegt, etwa die Formattreue in Studie 5, die Stellenauswahl in Studie 9 oder der Vergleich `req-48` gegen `req-200` in Studie 8.
- **Offene Fragen:** Schreibt ein großes Modell Listen sicher für ein kleines um? (Studie 9 testet nur dasselbe Modell.) Kippt ein Verbot bei Inhalten, die das Modell von sich aus erzeugen will, oder bei Listen nach dem Fülltext, nahe am Code? Gilt der Längen-Nullbefund aus Studie 4 auch für Richtigkeit über ganze Antworten? Verschwindet der Effekt prüfbarer Regeln bei Luna, wenn man die Grundlinie mehrfach misst? Könnte Luna die Gebote, die es nicht mehr befolgt, auf Nachfrage wiedergeben?

## Quellen

### Geprüft (primär, sofern nicht anders vermerkt)

- Chroma, Context Rot: <https://www.trychroma.com/research/context-rot>
- Liu et al., Lost in the Middle (TACL): <https://arxiv.org/abs/2307.03172>
- Hsieh et al., RULER: <https://arxiv.org/abs/2404.06654>
- NoLiMa (ICML 2025): <https://arxiv.org/abs/2502.05167>
- Shi et al., LLMs Can Be Easily Distracted by Irrelevant Context (GSM-IC): <https://arxiv.org/abs/2302.00093>
- Yang et al., How Is LLM Reasoning Distracted by Irrelevant Context? (GSM-DC): <https://arxiv.org/abs/2505.18761>
- Jaroslawicz et al., How Many Instructions Can LLMs Follow at Once? (IFScale): <https://arxiv.org/abs/2507.11538>
- Harada et al., When Instructions Multiply (ManyIFEval, EMNLP 2025): <https://arxiv.org/abs/2509.21051>
- Laban et al., LLMs Get Lost In Multi-Turn Conversation: <https://arxiv.org/abs/2505.06120>
- Kassner & Schütze, Negated and Misprimed Probes: <https://arxiv.org/abs/1911.03343>
- Jang, Ye, Seo, Negated Prompts: <https://arxiv.org/abs/2209.12711>
- Zhang et al., Beyond Positive Scaling (NeQA): <https://arxiv.org/abs/2305.17311>
- Castricato et al., Suppressing Pink Elephants: <https://arxiv.org/abs/2402.07896>
- Mann et al., Don't Think of the White Bear: <https://arxiv.org/abs/2511.12381>
- Rana, Semantic Gravity Wells: <https://arxiv.org/abs/2601.08070> (dass nur ein Modell getestet wurde: sekundär)
- Negation: A Pink Elephant in the Large Language Models' Room? (Entailment, größere Modelle besser): <https://arxiv.org/abs/2503.22395>
- IFEval: <https://arxiv.org/abs/2311.07911> (Anweisungstyp „Forbidden Words“: sekundär)
- FollowBench: <https://arxiv.org/abs/2310.20410>
- Wallace et al., The Instruction Hierarchy: <https://arxiv.org/abs/2404.13208>
- Mu et al., Can LLMs Follow Simple Rules? (RuLES): <https://arxiv.org/abs/2311.04235>
- Agentic Context Engineering (ACE), einschließlich Appendix A.5: <https://arxiv.org/html/2510.04618>
- LLM as a Broken Telephone: <https://arxiv.org/html/2502.20258>
- Cultural attractors in transmission chains: <https://arxiv.org/html/2407.04503>
- Kruthof, DriftBench („Models Recall What They Violate“): <https://arxiv.org/abs/2604.28031>
- Anthropic, Effective context engineering for AI agents: <https://www.anthropic.com/engineering/effective-context-engineering-for-ai-agents>
- SlopCodeBench: <https://arxiv.org/abs/2603.24755>
- Kontextdateien für Agenten: <https://arxiv.org/html/2602.11988>, <https://arxiv.org/abs/2601.20404>, <https://arxiv.org/abs/2607.27250>, <https://arxiv.org/abs/2511.12884>
- CodeThread, Is Agent Code Less Maintainable Than Human Code?: <https://arxiv.org/abs/2606.21804>

### Nur sekundär geprüft

- Wang et al., Lost in Context Compaction: <https://arxiv.org/abs/2608.11242> (Abstract-Seite nur zusammengefasst gelesen)
- Mind the Confidence Gap: <https://arxiv.org/html/2502.11028v3> (nur über die Such-Werkzeuge bestätigt)
- Shumailov et al., model collapse, Nature 2024: <https://doi.org/10.1038/s41586-024-07566-y>

### Widerlegt oder korrigiert

- **„Negative Anweisungen sind generell schlechter als positive“:** für die in RuLES getesteten Modelle widerlegt. RuLES fand Gebotsregeln („helpful“) deutlich schwerer als Verbotsregeln („harmless“).
- **„Die ACE-Ablation vergleicht Delta-Updates nicht mit einer Variante ohne Deltas“** (erster Entwurf dieses Berichts): falsch. Appendix A.5 (Table 18) vergleicht beide.
- **Falsche Kennungen und Autoren aus den Such-Werkzeugen:** NoLiMa ist 2502.05167 (nicht 2502.05166) mit 13 Modellen, von denen 11 unter 50 % fallen (nicht 12 und 10). RULER stammt von Hsieh et al. (nicht Cheng et al.). ManyIFEval ist 2509.21051 (2501.07127 und 2410.12972 sind andere Arbeiten). IFScale ist 2507.11538. RuLES ist 2311.04235. Laban et al. ist 2505.06120 (nicht 2406.16044). 2209.12711 stammt von Jang, Ye, Seo (nicht Kassner & Schütze).

### Nicht nachgeprüft

Diese Aussagen tauchten in den Antworten der Such-Werkzeuge auf, ließen sich aber nicht belegen. Sie gehören nicht auf Folien.

- „Über die Hälfte der Projekt-Constraints geht nach drei Runden kaskadierender Kompaktierung verloren.“ Keine Quelle gefunden; Gemini nannte es eine Faustregel.
- Factory.ai, Bewertung von Compaction (Werte 2,19 bis 2,45 von 5): Seite nicht gelesen.
- Neuere Modelle seien robust gegen context rot: nur gemischte Sekundärhinweise, keine benannte Arbeit.
- Zahlen ohne Beleg im Abstract: Lost in the Middle „20 bis 30 Punkte“, GSM-IC „15 bis 25 %“, GSM-DC „6,29 %“, ManyIFEval „GPT-4o 15 %, Sonnet 44 %“, Kassner & Schütze „89 bis 100 % Fehler“, NeQA „10 bis 15 % Accuracy“, Instruction Hierarchy „bis 63 %“, FollowBench „30 bis 50 % Einbruch“, RuLES „über 35 % / über 85 %“.
- Polarity-bench (GitHub): keine Polaritätslücke bei Claude-Modellen, möglicherweise Deckeneffekt.
- Eine Studie, nach der Konfidenz mit irrelevantem Kontext steigt, ohne dass die Genauigkeit steigt (nur Perplexity, ohne Titel).
- 2509.25532 und 2505.21003 (verwandte Arbeiten zu Logprobs und Kalibrierung): nur über Suche gefunden.
- Abdelsalam et al. und Rong et al. (Perplexity von Code an verwirrenden Stellen), zitiert in Studie 1; in den Literatur-Notizen nicht geprüft.
