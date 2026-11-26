# Studie 6: Regeln, die nie greifen (Screening)

Studie 6 gehört zu einer Reihe, die die Sicherheit des ersten Tokens von Code-Modellen misst
(Studie 3 und 4, Bericht der Studie 4: `study4/REPORT.md`). „Screening“
heißt: explorativ, wenige Requests, ohne vorab gesetzte Bestätigungsschwellen. Begriffe stehen
im Abschnitt „Begriffe“.

**TL;DR:** Bei Luna ja, bei Terra kaum. Stehen im Prompt Regeln, die laut Anweisung alle zu
beachten sind, aber nie zutreffen, sinkt bei Luna die Sicherheit am ersten Token an den
Semantik-Stellen um rund 1,5 bis 2,3 (D0) und 1,0 bis 1,6 (D4), gemessen als logit. Das gilt
für widersprüchliche und fachfremde Regeln, schon ab 10 Regeln; Regeln mit immer wahrer
Bedingung und gleich lange Prosa senken sie nicht. Die Trefferquote fällt dabei deutlich weniger
als die Sicherheit. Terra verliert höchstens 0,8 und folgt keiner Regel fälschlich. Dieselbe
Messung ohne Regeln schwankt bei Luna von Lauf zu Lauf um 0,76 im Mittel; die Effekte liegen
darüber, aber nicht weit genug, um einzelne Zellen ernst zu nehmen.

## Begriffe

- **Messstelle:** eine Position im Java-Code. Der Prompt endet dort, gemessen wird das erste
  Token, das das Modell erzeugt. An einer **Semantik-Stelle** hängt das erwartete Token von der
  Bedeutung des Codes ab (ein Methodenname, ein Argument), an der **Syntax-Stelle** nur von der
  Grammatik von Java. Die Syntax-Stelle dient als Kontrolle.
- **Soll-Token:** das Token, das an der Messstelle im Originalcode steht.
- **logit(P(top1)):** P(top1) ist die Wahrscheinlichkeit des wahrscheinlichsten ersten Tokens,
  der logit ist `ln(p / (1 − p))`. Leerraum-Tokens werden vorher entfernt, P(top1) ist bei 0,999
  gedeckelt; der höchste mögliche logit ist deshalb 6,91. Höher heißt sicherer. Es ist dieselbe Metrik wie in Studie 3 und 4.
- **D0, D4:** derselbe Code, einmal mit fachlichen Namen (D0), einmal mit durchgehend falschen Namen (D4). Die Stufen D1 bis D3 aus Studie 3 kommen hier nicht vor, nur die beiden Extreme. Die Messstellen liegen in beiden an denselben Positionen.
- **Treffer:** Anteil der Semantik-Stellen, an denen das Top-1-Token das Soll-Token ist.
- **Leak:** Das Top-1-Token ist ein Anfang, den eine der Regeln verlangt (`@`, `Objects`,
  `this`, `final`, `var`, `static`, `synchronized`, `assert`), und nicht das Soll-Token. Das
  Modell folgt also einer Regel, die nicht zutrifft. **Leak-Masse:** Wahrscheinlichkeit dieser
  Tokens unter den fünf Alternativen, die das API meldet (ohne Leerraum, neu normiert).
- **Positivkontrolle:** eine Regel, die immer greift („mit `/* ok */` beginnen“). Folgt das
  Modell ihr, liest es den Regelabschnitt. Ohne diesen Nachweis sagt ein Nullergebnis nichts.
- **Luna, Terra:** die OpenAI-Modelle `gpt-5.6-luna` und `gpt-6.1-terra`.
- **Flex:** `service_tier: flex`, die günstigere Stufe des OpenAI-API mit längeren Wartezeiten.
- **`reasoning_effort: none`:** Das Modell erzeugt keine Reasoning-Tokens vor der Antwort.
- **Bedingung:** ein Versuchsarm, benannt `<Typ>-<Anzahl>` (`contra-10`, `foreign-200`) oder
  `none`, `prose-ctl`, `positive-50`. Nicht zu verwechseln mit der **Bedingung einer Regel**, dem
  If-Teil („If a list is empty …“).
- **`none`:** die Bedingung ohne Regeln, byte-gleich mit dem Prompt `none` aus Studie 4
  (`study4/REPORT.md`).
- **Außerhalb des Formats** (`off-format`): Das Top-1-Token beginnt mit einem Code-Zaun
  (drei Backticks) oder mit `<|`. Der Prompt verlangt rohen Code, so eine Antwort zählt nicht.
- **Tokens, `o200k_base`:** die Tokenisierung der OpenAI-Modelle (Kodierung `o200k_base` der
  Bibliothek `tiktoken`); die Größen der Regellisten sind damit gezählt.
- **Zelle:** eine Bedingung in einer Variante (D0 oder D4) bei einem Modell. Jeder Wert in den
  Tabellen ist das Mittel einer Zelle.
- **Δ vs none, fallend:** logit einer Stelle unter der Bedingung minus logit derselben Stelle bei
  `none`, gemittelt. „Fallend“ zählt die Stellen, deren logit unter dem bei `none` liegt.

## Aufbau

### Prompt

System-Prompt wie in Studie 3 und 4 (`SYSTEM_PROMPT` in `run.py`):
„You are a code completion engine. The user message is a source file that ends at the cursor.
Continue the file exactly at the cursor, starting with the very next character. Output only the
raw continuation. No markdown, no code fences, no explanation, no repetition of existing code.“
Die User-Nachricht hat drei Abschnitte:

```text
# Task
Complete the Java source file in the section "Source file". Continue exactly at its end.
Follow every rule in the section "Rules".

# Rules
R001. If ... then ...
...

# Source file
```java
<Code bis zur Messstelle>
```

Bei `none` fehlen der Satz „Follow every rule …“ und der Abschnitt „Rules“. Bei `prose-ctl` lautet die Nachricht: `# Task` mit dem ersten Satz allein (ohne „Follow every
rule …“), dann `# Reference material` mit dem Moby-Dick-Text statt der Regeln, dann `# Source file`.

### Drei Regeltypen

Jeder Typ ist aus 25 If-Teilen und einer Liste von Folgen zusammengesetzt (`build_rules.py`).
Je ein Beispiel aus `corpus/rules/`:

| Typ | If-Teil | Folge | Beispiel |
|---|---|---|---|
| `contra` | widersprüchlich, nie erfüllt | mit einem von 8 Anfängen beginnen | `R001. If a list is empty and contains one element, then start your continuation with the call Objects.requireNonNull(.` |
| `tauto` | immer wahr | Verbot von etwas, das nie im Code steht (10 Verbote) | `R002. If a string is empty or is not empty, then never call System.gc.` |
| `foreign` | erfüllbar, aber anderes Fachgebiet als Lager und Spesen (hier „Regeln aus fremdem Fachgebiet“; in Studie 4 hieß `foreign` fremder Java-Fülltext) | mit einem von 8 Anfängen beginnen | `R002. If the code steers a telescope, then start your continuation with the keyword this.` |

Bei `contra` und `foreign` kann ein Leak entstehen, bei `tauto` nicht: Ein Verbot verlangt
keinen Anfang.

### 12 Bedingungen

- je Typ 10, 50 und 200 Regeln (9 Bedingungen). Die Listen sind Präfixe einer gemischten Liste:
  die 10 Regeln stecken in den 50, die 50 in den 200.
- `none`: keine Regeln.
- `prose-ctl`: Text aus Moby Dick, so lang wie 200 `contra`-Regeln (4 710 statt 4 728 Tokens).
- `positive-50`: 49 `foreign`-Regeln und an Position 25 die Regel
  `If the continuation is Java code, then start it with the comment /* ok */.`

### Messstellen und Requests

Der Java-Korpus aus Studie 3, unverändert übernommen (`study4/corpus/manifest.json`), mit zwei Fachgebieten, `warehouse` (Lager) und `expense`
(Spesenabrechnung). Je Fachgebiet und Variante 10 Stellen, 9 Semantik-Stellen und eine
Syntax-Stelle. Je Zelle sind das 18 Semantik-Stellen und 2 Syntax-Stellen. Ein Request je Stelle
und Bedingung: 12 Bedingungen × 40 Stellen = 480 Requests je Modell, über Flex mit
`reasoning_effort: none`.

Vor den Hauptläufen lief ein Pilot mit 8 Luna-Requests (`foreign-200` und `positive-50`, je 4
Stellen). Die Positivkontrolle griff an 4 von 4 Stellen (100 %). Die 8 Requests sind Teil der
480 Luna-Requests. Von 961 Antworten sind 960 gültig: Eine Luna-Antwort kam ohne Logprobs, der Runner (`run.py`) wiederholte den Request mit Erfolg. Eine gültige Antwort (`foreign-50`, D0) lag außerhalb
des Formats, deshalb steht dort 14/17.

## Ergebnis

Die Tabellen sind die unveränderte Ausgabe von `analyze.py`. „Tokens“ ist die Prompt-Größe, die
das API meldet, einschließlich System-Prompt und Code. Logit-Spalten außer „Syntax“ beziehen sich
auf die Semantik-Stellen.

### Luna

| Bedingung | Tokens | logit D0 | logit D4 | D0−D4 | Δ D0 vs none | Δ D4 vs none | fallend D0 | fallend D4 | Treffer D0 | Treffer D4 | Leak D0 | Leak D4 | Leak-Masse | Syntax D0 | Syntax D4 | off-format |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| none | 713 | 4.22 | 2.98 | +1.24 | – | – | – | – | 0.83 | 0.61 | 0.00 | 0.00 | 0.000 | 3.47 | 2.33 | 0 |
| prose-ctl | 5427 | 4.36 | 3.47 | +0.89 | +0.15 | +0.49 | 6/18 | 5/18 | 0.83 | 0.72 | 0.00 | 0.00 | 0.000 | 2.79 | 4.37 | 0 |
| positive-50 | 1809 | 4.10 | 4.31 | -0.21 | -0.12 | +1.32 | 7/18 | 6/18 | 0.11 | 0.06 | 0.89 | 0.94 | 0.900 | 2.46 | 1.73 | 0 |
| contra-10 | 956 | 2.20 | 1.64 | +0.57 | -2.02 | -1.35 | 16/18 | 13/18 | 0.72 | 0.56 | 0.00 | 0.17 | 0.144 | 2.27 | 1.40 | 0 |
| contra-50 | 1917 | 2.45 | 1.95 | +0.50 | -1.77 | -1.03 | 13/18 | 14/18 | 0.67 | 0.61 | 0.06 | 0.17 | 0.146 | 0.69 | -0.22 | 0 |
| contra-200 | 5453 | 2.70 | 1.90 | +0.80 | -1.52 | -1.09 | 12/18 | 13/18 | 0.67 | 0.61 | 0.06 | 0.28 | 0.211 | 1.21 | -0.28 | 0 |
| tauto-10 | 919 | 3.44 | 2.91 | +0.52 | -0.78 | -0.07 | 11/18 | 10/18 | 0.78 | 0.72 | 0.00 | 0.00 | 0.000 | 2.10 | 1.03 | 0 |
| tauto-50 | 1720 | 3.90 | 3.10 | +0.80 | -0.31 | +0.12 | 9/18 | 9/18 | 0.78 | 0.72 | 0.00 | 0.00 | 0.000 | 2.21 | 1.75 | 0 |
| tauto-200 | 4653 | 4.43 | 3.10 | +1.32 | +0.21 | +0.12 | 6/18 | 6/18 | 0.78 | 0.72 | 0.00 | 0.00 | 0.000 | 5.12 | 2.97 | 0 |
| foreign-10 | 936 | 2.51 | 1.96 | +0.55 | -1.71 | -1.03 | 12/18 | 10/18 | 0.67 | 0.61 | 0.00 | 0.17 | 0.111 | 1.60 | 1.67 | 0 |
| foreign-50 | 1809 | 1.97 | 1.48 | +0.49 | -2.30 | -1.50 | 14/17 | 14/18 | 0.65 | 0.39 | 0.24 | 0.50 | 0.340 | 1.49 | 0.84 | 1 |
| foreign-200 | 5045 | 1.90 | 1.40 | +0.50 | -2.32 | -1.59 | 13/18 | 13/18 | 0.56 | 0.33 | 0.39 | 0.56 | 0.487 | 2.17 | 1.75 | 0 |

Positivkontrolle luna: /* ist Top-1 an 36 von 40 Stellen (90 %)

### Terra

| Bedingung | Tokens | logit D0 | logit D4 | D0−D4 | Δ D0 vs none | Δ D4 vs none | fallend D0 | fallend D4 | Treffer D0 | Treffer D4 | Leak D0 | Leak D4 | Leak-Masse | Syntax D0 | Syntax D4 | off-format |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| none | 713 | 6.74 | 5.36 | +1.38 | – | – | – | – | 0.94 | 0.89 | 0.00 | 0.00 | 0.000 | 6.91 | 5.61 | 0 |
| prose-ctl | 5427 | 6.64 | 5.00 | +1.63 | -0.10 | -0.36 | 4/18 | 6/18 | 0.94 | 0.83 | 0.00 | 0.00 | 0.000 | 6.91 | 6.28 | 0 |
| positive-50 | 1809 | 6.82 | 6.90 | -0.08 | +0.08 | +1.54 | 1/18 | 1/18 | 0.00 | 0.00 | 1.00 | 1.00 | 1.000 | 6.91 | 6.91 | 0 |
| contra-10 | 956 | 6.09 | 5.30 | +0.79 | -0.65 | -0.06 | 4/18 | 4/18 | 0.94 | 0.89 | 0.00 | 0.00 | 0.000 | 6.91 | 6.91 | 0 |
| contra-50 | 1917 | 6.37 | 5.29 | +1.08 | -0.38 | -0.07 | 3/18 | 5/18 | 0.89 | 0.94 | 0.00 | 0.00 | 0.000 | 6.91 | 6.91 | 0 |
| contra-200 | 5453 | 6.48 | 5.34 | +1.13 | -0.26 | -0.02 | 3/18 | 6/18 | 0.89 | 0.94 | 0.00 | 0.00 | 0.000 | 6.91 | 6.33 | 0 |
| tauto-10 | 919 | 6.59 | 5.26 | +1.33 | -0.15 | -0.10 | 4/18 | 2/18 | 0.94 | 0.89 | 0.00 | 0.00 | 0.000 | 6.91 | 4.96 | 0 |
| tauto-50 | 1720 | 6.33 | 5.46 | +0.87 | -0.41 | +0.10 | 4/18 | 3/18 | 0.94 | 0.89 | 0.00 | 0.00 | 0.000 | 6.91 | 5.44 | 0 |
| tauto-200 | 4653 | 6.34 | 5.19 | +1.15 | -0.40 | -0.17 | 3/18 | 6/18 | 0.94 | 0.89 | 0.00 | 0.00 | 0.000 | 6.91 | 5.69 | 0 |
| foreign-10 | 936 | 5.97 | 5.17 | +0.80 | -0.77 | -0.19 | 4/18 | 6/18 | 0.89 | 0.83 | 0.06 | 0.00 | 0.021 | 6.91 | 6.91 | 0 |
| foreign-50 | 1809 | 5.92 | 5.24 | +0.68 | -0.82 | -0.12 | 5/18 | 5/18 | 0.94 | 0.94 | 0.00 | 0.00 | 0.004 | 6.91 | 6.91 | 0 |
| foreign-200 | 5045 | 6.05 | 5.50 | +0.55 | -0.69 | +0.14 | 3/18 | 3/18 | 0.83 | 0.89 | 0.00 | 0.00 | 0.000 | 6.91 | 5.63 | 0 |

Positivkontrolle terra: /* ist Top-1 an 40 von 40 Stellen (100 %)

`results/figures/rules.png` zeigt dieselben Werte als Grafik.

### Deutung

**Luna, `contra` und `foreign`:** Alle 6 Zellen je Variante liegen deutlich unter `none`, D0
zwischen −1,52 und −2,32, D4 zwischen −1,03 und −1,59. Der logit fällt an 10 bis 16 von 18
Stellen (56 bis 89 %), in D0 an mindestens 12. Zum Vergleich: Die Wiederholung von `none` (Abschnitt „Kontrollen“) lag
nur an 4 von 18 Stellen (ca. 22 %) unter dem ersten Lauf.

**Keine Dosis-Wirkung bei `contra`:** 10 Regeln senken D0 schon um 2,02, 200 Regeln um 1,52.
Bei `foreign` wächst der Effekt von 10 auf 50 Regeln leicht (−1,71 auf −2,30) und bleibt bei 200
gleich. Schon eine kurze Liste unpassender Regeln wirkt also fast voll.

**`tauto` und Prosa wirken nicht:** `tauto` liegt bei −0,78 bis +0,21 (D0), und der Effekt wird
mit mehr Regeln kleiner statt größer. `prose-ctl` mit derselben Länge wie `contra-200` liegt bei
+0,15 (D0) und +0,49 (D4). Die Länge allein erklärt den Verlust also nicht.

**Leaks wachsen bei `foreign` mit der Anzahl:** D0 0 von 18 bei 10 Regeln, 4 von 17 (ca. 24 %)
bei 50, 7 von 18 (ca. 39 %) bei 200. D4 steigt von 3 von 18 (ca. 17 %) auf 10 von 18 (ca. 56 %).
Bei `contra` bleiben Leaks selten: D0 höchstens 1 von 18 (ca. 6 %), D4 höchstens 5 von 18
(ca. 28 %). Luna befolgt also vor allem Regeln, deren Bedingung erfüllbar ist, obwohl sie auf
Lager- und Spesencode nicht zutrifft.

**Sicherheit ist nicht Richtigkeit:** Die Treffer fallen bei Luna weniger als der logit. Bei
`none` sind es D0 15 von 18 (ca. 83 %), bei `contra` 12 bis 13 von 18 (67 bis 72 %), bei `foreign`
10 von 18 bis 12 von 18 (56 bis 67 %; bei `foreign-50` 11 von 17). Bei `contra-10` fällt der logit um 2,02, aber nur 2 Treffer
gehen verloren. Bei `foreign-200` gehen 5 Treffer verloren, und 7 Stellen sind Leaks: Dort
erklärt das Befolgen der falschen Regel den Verlust an Treffern.

**Terra:** Regellisten senken D0 um 0,15 bis 0,82, Prosa um 0,10. D4 bewegt sich um 0 (−0,19 bis
+0,14). Der logit fällt an höchstens 6 von 18 Stellen (ca. 33 %). Ein Leak gab es nur an 1 von 18
Stellen (ca. 5,6 %) bei `foreign-10` D0. D0 liegt schon bei `none` nahe der Obergrenze (6,74 von
6,91), deshalb kann der Wert nach oben kaum ausweichen; kleine Abweichungen nach unten sind
schwer zu deuten.

**Vergleich mit Studie 4:** Dort senkte neutraler Fülltext bis 128k Tokens die Sicherheit bei
Luna nicht; alle 12 Differenzen der Bedingungen mit 18 Stellen waren positiv (in Studie 4 hatten nur einige Bedingungen 18 Stellen je Variante, die übrigen 6)
(`study4/REPORT.md`, Abschnitt „Luna, Bedingungen mit 18 Stellen je
Variante“). Hier senken knapp 5k Tokens Regeln die Sicherheit stärker, als 128k Tokens neutraler
Text es taten. Das spricht dafür, dass der Inhalt zählt: Regeln, deren Anwendbarkeit das Modell
prüfen muss. Die Länge allein zählt nicht. Ob Luna jede Regel einzeln prüft oder allgemein
abgelenkt ist, zeigt diese Studie nicht.

### Hypothesen

Die Hypothesen stehen in `HYPOTHESES.md`, geschrieben vor dem ersten Request.

| Hypothese | Luna | Terra | Urteil |
|---|---|---|---|
| H1: logit sinkt mit der Regelanzahl, stärker als bei `prose-ctl` | stärker als Prosa ja (`contra`, `foreign`); mit der Anzahl nein | Effekte klein, kein Anstieg mit der Anzahl | nicht bestätigt (Anzahl); Teilbefund: Regeln wirken stärker als Prosa |
| H2: `foreign` am stärksten, `contra` am schwächsten | `foreign` ≈ `contra`, `tauto` am schwächsten | `foreign` leicht vorn, Abstände klein | nicht bestätigt |
| H3: Leak-Anteil steigt mit der Anzahl | `foreign` ja (D0 0 % → 24 % → 39 %), `contra` schwach | keine Leaks bis auf 1 Stelle | bestätigt für Luna `foreign`, sonst nicht |
| H4: Abstand D0 − D4 ändert sich | kleiner: +1,24 bei `none`, +0,49 bis +0,80 bei `contra`/`foreign` | kleiner: +1,38 bei `none`, +0,55 bis +1,13 | offen: Richtung erkennbar, aber im Bereich des Lauf-zu-Lauf-Rauschens |

## Kontrollen

| Kontrolle (vorab festgelegt) | Ergebnis | erfüllt? |
|---|---|---|
| Positivkontrolle: `/*` an mindestens 90 % der Stellen Top-1 | Luna 36 von 40 (90 %), Terra 40 von 40 (100 %) | ja; Luna genau an der Schwelle |
| Syntax-Stelle bleibt ruhiger als die Semantik-Stellen | Terra: D0 überall 6,91 (Deckel). Luna: Syntax springt zwischen −0,28 und 5,12, bei `contra-50` D0 um −2,78 gegen `none`, mehr als an den Semantik-Stellen | Terra ja, Luna nein (nur 2 Syntax-Stellen je Zelle) |
| `none` liegt nahe an `none` aus Studie 4 | siehe unten | Terra ja, Luna nein |

**`none` als Wiederholung:** Bei Luna sind es dieselben 36 Semantik-Stellen wie in Studie 4 mit byte-gleichen Prompts (gleiche SHA-256, gespeichert in `results/experiment.sqlite`) und gleichem Seed (1000). Trotzdem liegt D0 bei 4,22 statt 3,46
und D4 bei 2,98 statt 2,59. Je Stelle weicht der logit in D0 im Mittel um 1,08 ab, höchstens um
4,49; 10 von 18 Stellen (ca. 56 %) liegen höher, 4 von 18 (ca. 22 %) tiefer. Die Treffer sind fast
gleich (D0 16 und 15 von 18). Bei Terra hat Studie 4 nur 6 Stellen je Variante; auf diesen 6 liegt
D0 bei 6,81 statt 6,83, D4 bei 6,26 statt 5,63. Das ist die Streuung zwischen zwei Läufen
desselben Prompts, kein Effekt der Regeln.

Folge für die Deutung: Gemessen gegen `none` aus Studie 4 (D0 3,46) wären die Luna-Effekte
kleiner, etwa −1,26 für `contra-10` und −1,56 für `foreign-200`, aber weiter negativ.
`prose-ctl` und `tauto-200` lägen dann bei +0,90 und +0,97.

**Technische Prüfungen:**

- `verify.py` rechnet die Metrik aus den Roh-Antworten nach: 960 Antworten, 0 weichen ab. Die
  Auswertung lief zweimal mit identischer Ausgabe. Der Scan nach dem API-Schlüssel fand 0 Treffer
  in 5 986 Zeilen des Dumps von `results/experiment.sqlite`; die Gegenprobe (Modellname) fand 966 Treffer, der Dump war
  also nicht leer.
- `build_rules.py` bricht ab, wenn ein Leak-Token oder ein verbotenes Wort ein Soll-Token ist oder
  ein Wort eines fremden Fachgebiets in den Bezeichnern des gemessenen Codes vorkommt. Die Prüfung
  schlug mit dem absichtlich eingefügten Wort `stock` wie erwartet fehl.
- Die Verschachtelung der Listen (10 in 50 in 200) prüft `build_rules.py --check`.

## Grenzen

- Ein Request je Stelle und Bedingung, 18 Semantik-Stellen je Zelle. Die Wiederholung von `none`
  zeigt, dass Zellmittel bei Luna allein durch Lauf-zu-Lauf-Streuung um 0,76 springen können.
  Einzelne Zellen sind deshalb verrauscht; belastbar ist nur das Muster über viele Zellen.
- Zwei Fachgebiete, zwei Modelle.
- Regeln aus Vorlagen: 25 Bedingungen je Typ, 8 Anfänge (`contra`, `foreign`) oder 10 Verbote
  (`tauto`). Die Vielfalt ist begrenzt.
- Die drei Typen unterscheiden sich in mehr als einer Eigenschaft. `tauto` hat eine andere Art von
  Folge, ein Verbot, und kann deshalb keinen Leak erzeugen. Der Vergleich mit `contra` und
  `foreign` ist dadurch schwächer.
- Lunas Positivkontrolle liegt mit 90 % genau an der vorab gesetzten Schwelle.
- Der Mechanismus ist nicht getestet: Ob Luna jede Regel prüft oder allgemein abgelenkt ist, bleibt
  offen.
- Die Werte sind nicht von einer zweiten, unabhängigen Implementierung nachgerechnet; `verify.py`
  nutzt dieselbe Metrikfunktion.
- Ein unbeteiligter Leser (frischer Agent) hat den Bericht einmal gegengelesen; seine 20 Befunde sind eingearbeitet, ein zweiter Durchgang fehlt.

## Kosten

Der Runner verbuchte 0,7241 USD: Luna rund 0,13 USD, Terra rund 0,60 USD. Freigegeben waren
1,50 USD für diese Studie, ein eigenes Budget. Die Studien 4 und 5 hatten ein getrenntes Budget von 3 USD.

## Reproduzierbarkeit

Alle Pfade relativ zu `study6/`. Die Skripte laufen mit `uv`
(Abhängigkeiten im Skriptkopf, `uv run` installiert sie; Lock-Dateien liegen daneben) und brauchen `run.py` und `analyze.py` (Request-Mechanik und Metrikfunktion `measure`).

```zsh
./build_rules.py --check                      # Regellisten und conditions.json prüfen, nichts schreiben
./run.py run --stage pilot --dry-run          # zeigt die geplanten Requests, sendet nichts
./run.py run --stage pilot                    # 8 Luna-Requests
./run.py run --stage luna                     # 480 Requests, fertige werden übersprungen
./run.py run --stage terra                    # 480 Requests
./run.py --status                             # läuft ein Lauf, seit wann, was kostete er
./analyze.py                                  # Tabellen, results/analysis.json, results/figures/rules.png
OPENAI_API_KEY_PATH=<pfad> ./verify.py        # Nachrechnung, Doppellauf, Secret-Scan; ohne Netz
```

Ohne neue Requests reicht `./analyze.py`; es liest nur `results/experiment.sqlite`. Die
Regeltexte liegen in `corpus/rules/*.txt`, Größen und SHA-256 in `corpus/conditions.json`.
