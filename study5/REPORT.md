# Studie 5 (Replikation im Kleinen): Senken eingestreute Ablenkungen die Rechengenauigkeit?

**TL;DR:** Bei den aktuellen OpenAI-Modellen Terra (`gpt-6.1-terra`) und Luna (`gpt-5.6-luna`)
nicht, gemessen an der Endantwort. Terra löst alle 30 Aufgaben mit 1 und mit 15 Ablenkungen
richtig, Luna je 29 von 30 (ca. 97 %). Das ältere gpt-4o-mini, eines der Modelle aus dem Paper
zum Benchmark GSM-DC (arXiv 2505.18761, siehe "Anlass"), verliert dagegen die Pfadgenauigkeit,
also ob die Lösung die richtigen Größen verknüpft (alle Maße unter "Begriffe"): 27 von 30 (90 %)
mit 1 Ablenkung, 15 von 30 (50 %) mit 15. Dieser Abfall fällt fast ganz mit einem Formatverlust
zusammen und lässt sich davon bei diesem Modell nicht trennen (Abschnitt "gpt-4o-mini"). Seine Endantwort liegt schon mit 1 Ablenkung auf
Zufallsniveau (6 von 30, 20 %), weil es in der Rechnung modulo 5 (Rest bei Division durch 5)
Fehler macht. Mit 15 Ablenkungen hält Luna das vorgegebene
Antwortformat nur noch in 9 von 30 Antworten (30 %) ein, rechnet aber weiter richtig.

Das ist eine **Replikation im Kleinen** mit eigenem Generator: 30 gepaarte Aufgaben je Modell, ein
Request je Aufgabe und Zahl der Ablenkungen, nicht gegen das Paper kalibriert. Absolute Werte lassen sich mit dem
Paper nicht vergleichen. Die Studie zeigt, ob die Kernaussage des Papers bei unseren Modellen
sichtbar wird, nicht, wie groß der Effekt genau ist.

## Anlass

Studie 4 (Bericht `../study4/REPORT.md`) setzte themenfremden Fülltext vor Java-Code und maß, wie
sicher das Modell beim ersten erzeugten Token ist. Überraschend sank die Sicherheit bis 128 000
Tokens Fülltext nicht. Daraus folgte die Frage: Sind die Modelle besser geworden, oder taugte der
Ansatz von Studie 4 nicht?

Das Paper "How Is LLM Reasoning Distracted by Irrelevant Context? An Analysis Using a Controlled
Benchmark" (Yang et al., arXiv 2505.18761, <https://arxiv.org/abs/2505.18761>) stellt den Benchmark GSM-DC vor: erzeugte
Rechenaufgaben, in die irrelevante Sätze eingestreut sind. Die Genauigkeit aller sechs getesteten
Modelle fällt, je mehr solche Sätze im Text stehen. Studie 5 prüft diese Kernaussage an einem
Punkt des Papers (5 Rechenschritte, 1 gegen 15 Ablenkungen) mit Terra und Luna und mit
gpt-4o-mini als Kontrolle aus dem Paper.

## Begriffe

- **Aufgabe:** eine Textaufgabe über Mengen in Schulen und Räumen, etwa "The number of each
  Birchwood High's Art Room equals 2 more than each Fernhill School's Chemistry Lab". Jede Menge
  ist ein **Knoten**. Gerechnet wird modulo 5, alle Werte liegen also zwischen 0 und 4. Das
  Paper rechnet ebenfalls modulo 5.
- **Pfad:** die 5 Knoten, die für die Antwort nötig sind. Der erste ist eine Konstante, jeder
  folgende hängt vom vorigen ab. Die gefragte Menge ist der letzte Knoten. 5 Pfadknoten heißen im
  Paper 5 Rechenschritte.
- **Ablenkung:** ein Satz über einen Knoten außerhalb des Pfads. Ablenkungs-Knoten wirken nicht auf
  den Pfad zurück, lesen aber zu 60 % Werte von Pfadknoten. Sie sehen also aus wie relevante
  Information.
- **m:** die Zahl der Ablenkungen im Aufgabentext, hier 1 oder 15. "Auf beiden Stufen" heißt im
  Folgenden: mit m=1 und mit m=15.
- **Paar:** dieselbe Grundaufgabe, einmal mit m=1 und einmal mit m=15 gestellt. Ausgewertet wird
  je Paar.
- **Pfadverwechslung:** Die Lösung rechnet einen Pfadschritt mit dem Wert eines
  Ablenkungs-Knotens oder ersetzt einen Pfadknoten durch einen Ablenkungs-Knoten.
- **1→0, 0→1:** Paare, die bei m=1 richtig und bei m=15 falsch sind, und umgekehrt.

Die drei Maße übernimmt die Studie aus Abschnitt 3.4 des Papers. Jedes ist je Antwort 1 oder 0:

- **SAcc** (Schrittgenauigkeit): Jede Gleichung in der Lösung stimmt modulo 5 und verwendet nur
  Symbole, die vorher definiert sind.
- **PAcc** (Pfadgenauigkeit): Jeder Pfadknoten ist definiert und hängt genau von den richtigen
  Knoten ab. Kein Ablenkungs-Knoten fließt in einen Pfadschritt ein. Zusätzliche Schritte sind
  erlaubt.
- **EAcc** (Endantwort): Die Zahl in der Schlusszeile stimmt.

Dazu kommt ein viertes Maß, das das Paper nicht hat (siehe "Abweichungen"):

- **Formattreue:** Jeder der 5 Pfadknoten hat eine Zeile im vorgegebenen Format "Define
  <Name> as <Symbol>; so <Symbol> = ... = <Wert>." mit einer Zahl, und die Schlusszeile "The final
  answer is <<x>>." ist vorhanden. Der **Name** ist die Menge im Wortlaut der Aufgabe, etwa
  "each Fernhill School's Art Room", das **Symbol** ein Kurzname wie `F`, mit dem die folgenden
  Gleichungen rechnen.

SAcc und PAcc kann eine Antwort nur erreichen, wenn der Auswerter ihre Schritte lesen kann. Sie
messen deshalb das Format mit.

Zur Statistik: Der **exakte McNemar-Test** prüft, ob 1→0 und 0→1 gleich häufig sind. Er nutzt
nur Paare, die sich unterscheiden. Das **Bootstrap-Intervall** der Differenz zieht Aufgaben mit
Zurücklegen (10 000 Ziehungen) und dient nur zur Orientierung.

## Aufbau

Der Quellcode liegt in diesem Verzeichnis:

- `gsmdc.py` erzeugt Aufgaben und Prompts und bewertet Antworten (der **Auswerter**, Funktion
  `score()`).
- `run.py` (der **Runner**) sendet die Requests und speichert jede Antwort roh in
  `results/gsmdc.sqlite`. Er hält eine feste Kostengrenze ein (siehe "Kosten").
- `analyze.py` bewertet offline und schreibt `results/analysis.json`.

Planung, Code, Prüfung und dieser Bericht stammen von KI-Agenten (Sprachmodellen mit
Werkzeugzugriff) im Auftrag des Nutzers, der die Studie in Auftrag gab und über Umfang und Budget
entschied. Wo unten von Agenten die Rede ist, sind solche Modell-Läufe gemeint. Ihre Notizen und
Zwischenstände liegen nicht in diesem Verzeichnis. Was davon für die Zahlen zählt, steht in
diesem Bericht.

### Aufgaben

Generator und Wortschatz sind eigen. Code der Autoren lief nicht. Jede Grundaufgabe hat einen
Pfad aus 5 Knoten und 15 Ablenkungs-Knoten. Die Sätze stehen in einer festen, gemischten
Reihenfolge. m=1 nimmt die erste Ablenkung, m=15 alle 15. Die Fassung mit m=1 ist also eine
Teilfolge der Fassung mit m=15, und die Frage ist dieselbe. Es gibt 30 Grundaufgaben, jede
zweimal gestellt. Jede Grundaufgabe entsteht aus einem Startwert für den Zufallsgenerator von
`gsmdc.py` (Seed 1000 bis 1029, Funktion `make_item()`). Derselbe Seed ergibt dieselbe Aufgabe.
Die Aufgaben sind von 0 bis 29 nummeriert, Aufgabe i hat den Seed 1000 + i.

### Prompt

Der Prompt folgt Anhang A.2 des Papers:

1. Eine System-Anweisung. Der Text stammt aus `format/format.py` im Repository der Autoren
   (<https://github.com/yminglai/GSM-DC>), nur als Text gelesen. Das Repository hat keine
   LICENSE-Datei. Das Paper druckt dieselbe Anweisung ab.
2. Fünf gelöste Beispiele als Chat-Runden, fest (Aufgaben aus den Generator-Seeds 42000 bis
   42004), alle mit m=1. Das Paper
   erzeugt die Beispiele für jede Aufgabe neu.
3. Die Aufgabe mit einem Abschnitt "Background". Er nennt die Arten von Schulen und Räumen und
   in Sätzen wie "Each X can have Y and Z." die Abhängigkeiten, aber nur die der Pfadknoten. So
   zeigt es das Beispiel im Paper.

Verlangt ist eine Zeile je Schritt im Format "Define <Name> as <Symbol>; so <Symbol> =
<symbolisch> = <numerisch> = <Wert>." und zum Schluss "The final answer is <<x>>.".

### Modelle und Läufe

Die Requests liefen in drei Läufen, je einem Wert von `run.py run --stage <name>`:

| Lauf | Modell | Requests | Bemerkung |
|---|---|---:|---|
| `pilot` | Terra | 4 | Aufgaben 0 und 1, zählen als Daten |
| `main` | Terra, Luna | 56 + 60 | übrige Aufgaben für Terra, alle für Luna |
| `mini` | gpt-4o-mini | 60 | nachträglich ergänzt, siehe "Abweichungen" |

- **Terra:** `gpt-6.1-terra`, **Luna:** `gpt-5.6-luna`, beide über die OpenAI-API mit
  `service_tier: flex` (günstigerer Tarif mit längeren Wartezeiten) und `reasoning_effort: none`
  (das Modell denkt nicht in verborgenen Zwischenschritten nach, bevor es antwortet).
- **gpt-4o-mini:** `gpt-4o-mini-2024-07-18`, Standard-Tarif, eines der sechs Modelle des Papers.
  Es kennt weder den Flex-Tarif noch `reasoning_effort`.
- Für alle: API-Parameter `seed` 1000 (ein Wunsch an das API nach wiederholbarer Ausgabe,
  unabhängig von den Generator-Seeds), Temperatur auf dem Standardwert, höchstens 1 500
  Ausgabe-Tokens.

Alle 180 Antworten sind gültig, 60 je Modell. Das API meldete in jeder Antwort das angefragte
Modell zurück. Keine Antwort wurde abgeschnitten. Die mittlere Prompt-Größe liegt bei rund 2 940
Tokens mit m=1 und rund 3 360 mit m=15. Die mittlere Ausgabe liegt bei 145 Tokens (Terra, Luna) und
195 Tokens (gpt-4o-mini).

## Ergebnis

Alle Zahlen zählen Aufgaben von 30. Differenz in Prozentpunkten, Intervall aus dem Bootstrap.

| Modell | Maß | m=1 | m=15 | Differenz (95-%-Intervall) | 1→0 | 0→1 | McNemar p |
|---|---|---:|---:|---|---:|---:|---:|
| Terra | SAcc, PAcc, EAcc, Formattreue | je 30 (100 %) | je 30 (100 %) | 0 (0 bis 0) | 0 | 0 | 1,0 |
| Luna | SAcc | 29 (ca. 97 %) | 8 (ca. 27 %) | −70 (−87 bis −53) | 21 | 0 | < 0,000 01 |
| Luna | PAcc | 30 (100 %) | 9 (30 %) | −70 (−87 bis −53) | 21 | 0 | < 0,000 01 |
| Luna | EAcc | 29 (ca. 97 %) | 29 (ca. 97 %) | 0 (−10 bis +10) | 1 | 1 | 1,0 |
| Luna | Formattreue | 30 (100 %) | 9 (30 %) | −70 (−87 bis −53) | 21 | 0 | < 0,000 01 |
| gpt-4o-mini | SAcc | 3 (10 %) | 2 (ca. 6,7 %) | −3 (−17 bis +7) | 2 | 1 | 1,0 |
| gpt-4o-mini | PAcc | 27 (90 %) | 15 (50 %) | −40 (−57 bis −23) | 12 | 0 | ca. 0,000 49 |
| gpt-4o-mini | EAcc | 6 (20 %) | 6 (20 %) | 0 (−20 bis +20) | 5 | 5 | 1,0 |
| gpt-4o-mini | Formattreue | 28 (ca. 93 %) | 18 (60 %) | −33 (−53 bis −13) | 11 | 1 | ca. 0,006 3 |

Der exakte p-Wert bei Luna ist 2 / 2²¹, rund 0,000 000 95.

### Terra: an der Decke

Terra löst jede Aufgabe auf beiden Stufen in allen vier Maßen. Bei 0 Fehlern in 30 Aufgaben liegt
die einseitige obere 95-%-Grenze der Fehlerrate bei rund 9,5 %. Das heißt nicht, dass Terra
Ablenkungen widersteht. Es heißt, dass diese Aufgaben Terra nicht an seine Grenze bringen.

### Luna: Endantwort stabil, Format bricht ein

Die Endantwort bleibt bei 29 von 30 (ca. 97 %), aber nicht bei denselben Aufgaben: Aufgabe 8
geht mit m=15 verloren, Aufgabe 11 kommt dazu.

SAcc und PAcc fallen um 70 Punkte, weil Luna mit m=15 in 21 von 30 Antworten (70 %) das
Define-Format verlässt. Diese Antworten schreiben die Rechnung als LaTeX-Formeln mit Prosa
dazwischen, etwa so (Aufgabe 0, gekürzt):

```text
Let Cedar Quay Academy's Language Lab be \(L=2\).

Fernhill School's Art Room:
\[
F=2L=2\cdot2=4
\]
...
The final answer is <<2>>.
```

Alle 21 dieser Antworten haben die richtige Endantwort. Unter den 9 formatgerechten Antworten mit
m=15 erreichen 7 SAcc (ca. 78 %), 9 PAcc (100 %) und 8 EAcc (ca. 89 %). Der Einbruch in SAcc und
PAcc misst also vor allem den Formatwechsel, nicht falsches Rechnen. Eine Lesart, die vom Format
absieht (siehe "Prüfung des Auswerters"), fand mit m=15 in 23 von 30 Antworten (ca. 77 %) alle
fünf Pfadwerte richtig, in 6 waren sie nicht erkennbar, in 1 war ein Wert falsch. Mit m=1 waren es
29 von 30 (ca. 97 %).

Warum Luna das Format wechselt, ist ungeklärt. Eine mögliche Rolle spielt, dass alle fünf
Beispiele im Prompt nur 1 Ablenkung haben und die Aufgabe mit 15 Ablenkungen anders aussieht als
die Beispiele. Geprüft ist das nicht.

### gpt-4o-mini: rechnet am Boden, verliert den Pfad

Schon mit m=1 trifft gpt-4o-mini die Endantwort nur in 6 von 30 Aufgaben (20 %). Das ist
Zufallsniveau: Gleichverteiltes Raten über die Werte 0 bis 4 trifft im Mittel 20 %, und wer
immer die häufigste richtige Antwort (3) nennt, trifft 9 von 30 (30 %). Die Ursache ist das
Rechnen modulo 5 (SAcc 3 von 30, 10 %), nicht das Finden des Pfads (PAcc 27 von 30, 90 %).

Mit m=15 fällt PAcc auf 15 von 30 (50 %). 12 Paare gehen von 1 nach 0, keines von 0 nach 1. Damit
erscheint der Effekt des Papers bei diesem Modell, aber nur in PAcc. Die Endantwort kann vom Boden
aus nicht weiter fallen (6 und 6, je 5 Paare in jede Richtung). Alle 24 falschen Endantworten mit
m=15 haben SAcc 0. `analyze.py` ordnet sie deshalb der Fehlerart "arithmetic" zu, das heißt:
mindestens eine Gleichung ist falsch oder nicht lesbar.

Der Fall in PAcc und der Verlust an Formattreue fallen zusammen. Von den 12 Paaren, die in PAcc
von 1 nach 0 gehen, ist die Antwort mit m=15 in 11 (ca. 92 %) nicht formatgerecht. In den 17
Paaren, die auf beiden Stufen formatgerecht sind, sinkt PAcc nur von 16 auf 15 (1 Paar 1→0, keines
0→1). Bei gpt-4o-mini lässt sich Format aber nicht von Pfadverwechslung trennen. Die
Formattreue verlangt eine Define-Zeile für jeden Pfadknoten, und gpt-4o-mini schreibt mit m=15
oft Define-Zeilen für Ablenkungs-Knoten statt für Pfadknoten. In Aufgabe 11 etwa definiert es
zehn Größen, darunter Räume aus dem Ablenkungsteil, und rechnet mit ihnen weiter. Eine solche
Antwort ist inhaltlich eine Pfadverwechslung und formal eine Formatverletzung. Diese Zahlen sind
aus der Datenbank nachgerechnet und stehen nicht in `results/analysis.json`.

Von den 14 nicht formatgerechten Antworten von gpt-4o-mini (2 mit m=1, 12 mit m=15) haben 3 die
richtige Endantwort (ca. 21 %).

### Formattreue als Nebenbefund

Mit 15 Ablenkungen sinkt die Formattreue bei Luna von 30 auf 9 von 30 und bei gpt-4o-mini von 28
auf 18 von 30, bei Terra bleibt sie bei 30 von 30. Das Paper erwähnt, dass sein Auswerter ein
strenges Format verlangt und die Modelle es aus den Beispielen lernen. Eine Angabe, wie oft die
Modelle das Format einhalten, haben wir im Paper nicht gefunden.

### Vergleich mit dem Paper

Im Paper (Abschnitt 4.1) fällt bei 5 Rechenschritten die SAcc von GPT-4.1 von 26 % mit 1
Ablenkung auf 2 % mit 15, die von Grok-3-Beta von 43 % auf 19 %. Terra und Luna liegen mit m=1
bei SAcc 30 und 29 von 30, also weit darüber. Laut Abbildung 4 des Papers liegt die EAcc von
gpt-4o-mini dort deutlich über unseren 20 %: Die Achse der Abbildung reicht von 50 bis 80 %.
Unser Generator ist also nicht gleich schwer wie der des Papers, und absolute Werte lassen sich
nicht vergleichen. Vergleichbar ist nur die Richtung innerhalb eines Modells.

## Prüfung des Auswerters

Die Bewertung entscheidet über jede Zahl oben. Sie wurde deshalb dreifach geprüft.

**Selbsttest.** `./gsmdc.py --selftest` erzeugt 60 Aufgaben. Eine Musterlösung im Format der
Autoren, von `gsmdc.py` selbst erzeugt, erreicht SAcc, PAcc und EAcc je 1, in drei
Schreibweisen: wie erzeugt, in einer einzigen Zeile und ohne Leerzeichen um "=" (Funktion
`selftest()`).
Absichtlich falsche Fassungen erreichen die erwarteten Nullen. Ergebnis: 0 Fehler.

**Absturz vor der ersten Ausgabe.** Der erste Lauf von `analyze.py` brach an zwei echten
Luna-Antworten mit einem `SyntaxError` ab, weil sie einen Namen statt eines Symbols in eine
Gleichung schrieben. Der Fehler wurde behoben, bevor ein Ergebnis ausgegeben wurde. Drei solche
Fälle stehen seitdem im Selbsttest.

**Unabhängiger Gegen-Auswerter.** Ein zweiter Agent schrieb allein aus der Definition im Paper
einen eigenen Auswerter, ohne die Funktion `score()` in `gsmdc.py` zu lesen. Ein dritter Agent
verglich beide Auswerter an allen 180 Antworten in vier Maßen. Sie stimmen in 707 von 720 Zellen
überein (ca. 98 %). In SAcc, PAcc und EAcc sind es 536 von 540 (ca. 99 %), in EAcc allein 180
von 180. Jede der 13 Abweichungen wurde am Antworttext entschieden:

| Entscheidung | Fälle |
|---|---:|
| `gsmdc.py` hatte recht (PAcc) | 2 |
| Gegen-Auswerter hatte recht (PAcc und SAcc, zwei gpt-4o-mini-Antworten) | 2 |
| Gegen-Auswerter hatte recht (Formattreue) | 7 |
| beide Lesarten vertretbar | 2 |

Daraus folgten zwei Korrekturen an `gsmdc.py` und `analyze.py`. Beide sind eingebaut, und alle
Zahlen in diesem Bericht stammen aus der neuen Auswertung:

1. **Ein Schritt endet am Zeilenumbruch.** Eine Gleichung in der Prosa nach einem Schritt zählt
   als nicht ausführbar und senkt SAcc. Vorher waren zwei Antworten von gpt-4o-mini zu streng
   bewertet.
2. **Formattreue verlangt die Pfadknoten.** Die erste Fassung zählte jede Antwort mit mindestens
   fünf Define-Zeilen als formatgerecht, auch wenn die Zeilen Ablenkungs-Knoten betrafen. Das
   überschätzte die Formattreue um 7 Antworten. Jetzt gilt die Definition aus "Begriffe".

Bei Terra und Luna änderte sich dadurch keine Zahl in SAcc, PAcc und EAcc. Bei gpt-4o-mini stieg PAcc mit m=15 von
14 auf 15 und SAcc mit m=15 von 1 auf 2. Die Formattreue von gpt-4o-mini sank mit m=1 von 30 auf
28 und mit m=15 von 24 auf 18. Bei Luna mit m=15 zählt der Gegen-Auswerter 10 statt 9
formatgerechte Antworten, eine kleine Auslegungsfrage.

Der Gegen-Auswerter hat zusätzlich eine Lesart, die vom Format absieht: Sie sucht die fünf
Pfadwerte im Text, egal in welcher Schreibweise. Aus ihr stammen die Zahlen 23 von 30 und 29 von 30
im Abschnitt zu Luna.

Beide Auswerter lehnen implizite Multiplikation wie "2(A - L)" ab. Das betrifft 1 Luna-Antwort.
Mit einer milderen Regel stiege SAcc bei Luna mit m=15 von 8 auf 9.

Der Gegen-Auswerter (`verification/score_indep.py`, Selbsttest `selftest_indep.py`), seine
Ergebnisse (`scores.json`) und der Vergleich mit `gsmdc.py` (`cmp.py`, `dump.py`, `table.py`,
`ours.json`) liegen in `verification/`. Es sind Arbeitskopien der Agenten: Einige Skripte verweisen
noch auf Pfade im Scratchpad der Sitzung und müssten für einen Neulauf angepasst werden. Die Zahl
23 von 30 steht in `scores.json` (Feld `lenient_path_values_correct`). Die Zahlen 707 von 720 und 536 von
540 stammen aus dem Vergleich vor den zwei Korrekturen. Nach den Korrekturen wurde der Vergleich nicht
neu gerechnet, die Übereinstimmung ist seitdem eher höher als niedriger, weil die Korrekturen zwei
Abweichungen im Sinne des Gegen-Auswerters beseitigen (nicht nachgeprüft).

## Was das für Studie 4 heißt

Studie 5 beantwortet nicht, ob der Ansatz von Studie 4 taugte. Sie zeigt zweierlei:

- Kein Modell verliert durch die Ablenkungen Genauigkeit in der Endantwort: Terra 30 und 30 von
  30, Luna 29 und 29, gpt-4o-mini 6 und 6. Bei gpt-4o-mini liegt der Wert am Boden und sagt
  deshalb nichts.
- Die Modelle unterscheiden sich vor allem in der Grundleistung beim Rechnen modulo 5: Terra und
  Luna lösen 29 bis 30 von 30 (97 bis 100 %), gpt-4o-mini 6 von 30 (20 %). Terra zeigt keine
  Pfadverwechslung (PAcc 30 und 30). Bei gpt-4o-mini fällt PAcc von 27 auf 15, aber fast nur in
  Antworten, die auch das Format verlassen, sodass Pfadverwechslung und Formatverlust sich nicht
  trennen lassen.

Das passt zur Lesart "die Modelle sind für diese Aufgabe besser geworden", beweist sie aber nicht.
Ob Terra und Luna robuster gegen Ablenkung sind oder schlicht besser rechnen, trennt dieser Test
nicht, weil gpt-4o-mini schon ohne viele Ablenkungen am Boden rechnet. Dazu kommt, dass der
Generator nicht gegen das Paper kalibriert ist.

Studie 4 testete außerdem einen anderen Reiz: themenfremden Fülltext vor dem Code, keine
Ablenkungen, die nach relevanter Information aussehen. Die Brücke zwischen beiden Studien wäre ein
zusätzlicher Versuchsteil, der statt der Ablenkungen themenfremden Fülltext in dieselben Aufgaben
setzt. Nach den hier gemessenen
Preisen kostete das für Terra und Luna bei 30 Paaren rund 0,07 $. Dieser Versuchsteil ist nicht gelaufen
und nicht freigegeben.

## Abweichungen vom Paper und nachträgliche Entscheidungen

Vom Paper weicht der Aufbau so ab:

- Fachgebiet, Wortschatz und Generator sind eigen.
- Die fünf Beispiele im Prompt sind fest, das Paper erzeugt sie für jede Aufgabe neu.
- Der Abschnitt "Background" nennt nur die Abhängigkeiten der Pfadknoten.
- 30 Paare und ein Request je Aufgabe und Stufe statt 100 Aufgaben je Bedingung im Paper.

Ein Agent entwarf die Replikation in mehreren Varianten, drei weitere Agenten prüften den Entwurf
vorher kritisch. Der Nutzer wählte die kleinste Variante: Terra und Luna, 5 Schritte, m=1 gegen
m=15, 30 Paare, Kosten geschätzt auf rund 0,22 $. Der Entwurf liegt als
`verification/replication-design.json`. Die Angaben, die dieser Bericht aus ihm übernimmt, stehen
auch hier vollständig.

Nach dem Blick auf die ersten Ergebnisse kam Folgendes hinzu. Nichts davon war vorab festgelegt:

- **gpt-4o-mini als Kalibrierung.** Terra lag an der Decke, und es war unklar, ob die Aufgaben so
  schwer sind wie die des Papers. gpt-4o-mini gehörte nicht zur gewählten Variante, kostete aber
  nur Cent-Beträge und blieb im Rest-Budget.
- **Formattreue.** Sie kam dazu, als SAcc und PAcc bei Luna einbrachen, die Endantwort aber
  nicht.
- **Die zwei Korrekturen am Auswerter** aus "Prüfung des Auswerters".
- **Die Aufteilung von PAcc nach Formattreue bei gpt-4o-mini** entstand beim Schreiben dieses
  Berichts.

## Kosten

| Posten | Betrag |
|---|---|
| Terra, 60 Requests | 0,107 3 $ |
| Luna, 60 Requests | 0,024 1 $ |
| gpt-4o-mini, 60 Requests, zum doppelten Preis gebucht | 0,052 0 $ |
| Laut Runner gesamt | 0,183 4 $ von 0,30 $ Grenze (ca. 61 %) |
| Gesamt mit gpt-4o-mini zum vermuteten Preis | rund 0,16 $ |

Der Runner rechnet die Kosten aus den Token-Zahlen, die das API meldet, und startet keinen Request
mehr, der die Grenze von 0,30 $ überschreiten würde (`BUDGET_USD` in `run.py`). Die Grenze liegt
etwas unter dem Rest von rund 0,35 $, der vor Studie 5 vom Budget für Studie 4 übrig war (siehe
den letzten Absatz dieses Abschnitts).

Für gpt-4o-mini setzt `run.py` 0,30 $ je Million Eingabe-Tokens und 1,20 $ je Million
Ausgabe-Tokens an. Das ist das Doppelte des Preises, der beim Bau des Runners aus dem Gedächtnis
angesetzt wurde (0,15 und 0,60 $); die Verdopplung ist eine Reserve, damit die Grenze sicher hält.
Der tatsächliche Betrag liegt deshalb vermutlich bei der Hälfte der gebuchten 0,052 $.

Das API meldet einen Teil der Prompts als gecacht: bei Terra 18 862 von 189 124 Prompt-Tokens
(ca. 10 %), vor allem in den Requests zu Aufgabe 0, vermutlich durch einen Wiederholungsversuch;
bei gpt-4o-mini 124 160 von 188 584 (ca. 66 %); bei Luna keines. Der Cache ändert die Antworten
nicht, nur den Preis.

Das Budget von 3 $ an API-Kosten, das der Nutzer für Studie 4 freigab, deckt auch Studie 5. Studie 4
kostete laut
ihrem Runner 2,41 $, dazu rund 0,15 bis 0,25 $ für Tests des Prompt-Caches außerhalb ihrer
Datenbank (beschrieben in `../study4/REPORT.md`, Abschnitte "Prompt-Cache" und "Kosten"). Vor
Studie 5 waren also rund 0,35 $ übrig. Mit Studie 5 sind es zusammen rund 2,7 bis 2,8 $.

## Grenzen

- **Kleine Stichprobe:** 30 Paare, ein Request je Aufgabe und Stufe, kein Maß für das Rauschen
  zwischen Wiederholungen. Der McNemar-Test erkennt damit nach einer Schätzung im Entwurf der
  Replikation (`verification/replication-design.json`) nur Einbrüche ab etwa 20 bis
  25 Punkten sicher. Annahmen und Rechenweg dieser Schätzung sind nicht festgehalten, und
  nachgerechnet ist sie hier nicht.
- **Nicht kalibriert:** Unsere Aufgaben sind für gpt-4o-mini schwerer als die des Papers (EAcc 20 %
  gegen eine Achse von 50 bis 80 % in Abbildung 4) und für Terra und Luna leicht.
- **Ein Punkt des Papers:** nur 5 Rechenschritte, nur m=1 und m=15, keine Kurve über m.
- **Decke und Boden:** Terra liegt überall an der Decke, gpt-4o-mini in SAcc und EAcc am Boden. In
  beiden Lagen kann ein Effekt nicht sichtbar werden.
- **Format und Inhalt vermischt:** SAcc und PAcc setzen das Define-Format voraus. Bei Luna erklärt
  das den Einbruch, bei gpt-4o-mini lässt sich Formatverlust nicht von Pfadverwechslung trennen.
- **Feste Beispiele mit m=1:** Die Beispiele im Prompt haben keine Aufgabe mit vielen
  Ablenkungen. Das kann den Formatwechsel bei m=15 begünstigen.
- **Nachträgliche Entscheidungen:** gpt-4o-mini, Formattreue und die Korrekturen am Auswerter
  kamen nach dem Blick auf Ergebnisse (siehe "Abweichungen").
- **Preis von gpt-4o-mini aus dem Gedächtnis**, nicht aus einer Preisliste geprüft.

## Reproduzierbarkeit

| Prüfung | Ergebnis |
|---|---|
| Auswertung | `./analyze.py` zweimal gelaufen, `results/analysis.json` und Ausgabe identisch, SHA-256 von `analysis.json` beginnt mit `4293f3b57286` |
| Selbsttest | `./gsmdc.py --selftest`: 60 Aufgaben, 0 Fehler; `analyze.py` bricht ab, wenn er scheitert |
| Datenbank | `results/gsmdc.sqlite`, 180 gültige Antworten, 60 je Modell, keine ungültige; die Spalte `returned_model` (vom API gemeldeter Modellname) passt in allen 180 |
| Geheimnis-Scan | 0 Treffer des API-Keys in 368 Zeilen eines Text-Dumps der Datenbank, Positivkontrolle (Modellname) 120 Treffer; der Dump ist nicht abgelegt |

Die Antworten stehen roh in der Datenbank, die Bewertung läuft offline und braucht kein API. Die
Befehle laufen in diesem Verzeichnis (`study5`). Nur `run.py` sendet
Requests und braucht einen API-Key:

```zsh
./gsmdc.py --selftest
./run.py run --stage pilot   # ebenso main und mini; fertige Requests überspringt der Runner
./analyze.py
```
