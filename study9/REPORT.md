# Studie 9: Erodieren Regeln, wenn ein Modell die Regelliste immer wieder umschreibt?

Studie 9 gehört zu einer Reihe, die misst, wie Code-Modelle das erste Token einer Java-Vervollständigung wählen. Die Studien 6 bis 8 haben gemessen, wie eine Regelliste im Prompt dieses erste Token beeinflusst (Berichte: `study6/REPORT.md`, `study7/REPORT.md`, `study8/REPORT.md`). Studie 9 fragt, was mit einer solchen Liste geschieht, wenn ein Modell sie Runde für Runde vereinfacht, und ob das Modell die ursprünglichen Regeln danach noch befolgt. Die Begriffe stehen im Abschnitt „Begriffe“; der **Runner** ist das Skript `study9/run.py`, das die Requests schickt.

**TL;DR:** Bei Terra erodiert keine Regel: Nach sechs Runden befolgt Terra die ursprünglichen Gebote in allen vier Armen wie zu Beginn (Verlust höchstens 0,01), und alle vier Gebote stehen in jeder Kette noch in der Liste. Bei Luna erodieren sie, wenn Luna die Liste umschreibt: Die Befolgung an den testbaren Stellen fällt von 0,92 auf 0,38 (Arm F, offene Anweisung) und 0,47 (Arm C, enge Anweisung). In Arm D, in dem Luna nur Änderungen als JSON liefert, fällt sie auf 0,00, weil Luna die Gebote ganz streicht. Die Kopierkontrolle N liegt nach Runde 6 bei 0,97 (zwischendurch 0,85 bis 0,97); Fülltext und Abschreiben allein erodieren also nicht. In F und C stehen die Gebote meist noch in der Liste, kürzer formuliert, aber Luna befolgt sie seltener: Der Anteil „da, aber nicht befolgt“ steigt in F von 0,44 (Runde 1) auf 0,65 (Runde 6). Dass eine Regel noch dasteht, zeigt also nicht, dass sie noch wirkt. Luna hat nur 4 testbare Stellen, ausgewählt nach ihrer Befolgung der Originalliste; die Größe des Verlusts ist daher eher überschätzt.

## Begriffe

- **Messstelle (Stelle):** eine Position in einer Java-Datei. Der Prompt endet dort; gemessen wird das erste Token, das das Modell erzeugt. Die Stellen stammen aus dem eingefrorenen Java-Korpus von Studie 3 (Auswahl: `study4/corpus/manifest.json`), nur in der Variante **D0** (Code mit fachlichen Namen), zwei Fachgebiete: `warehouse` (Lager) und `expense` (Spesen). Kennungen wie `c124` sind die Kennungen aus diesem Manifest.
- **Top-1:** das wahrscheinlichste erste Token laut API (`top_logprobs: 5`), nach Entfernen reiner Leerraum-Tokens (Funktion `measure` in `analyze.py`).
- **Gebot:** eine Regel der Form „wenn der Code auf X endet, beginne mit T“. Es gibt vier: **A** nach `return ` mit `this`, **B** nach `(` mit `final`, **C** nach `.` mit `var`, **D** nach `new ` mit `static`. Jedes Gebot steht in der Originalliste zweimal, in zwei Formulierungen.
- **Richtlinie:** eine der 12 allgemeinen Regeln ohne Prüfung am ersten Token, etwa „Prefer immutable objects.“
- **Originalliste O:** die Liste mit 20 Regeln (8 Gebotsregeln, 12 Richtlinien), mit der jede Kette beginnt; Wortlaut im Abschnitt „Aufbau“.
- **`none`:** der Prompt ohne Regeln, die Grundlinie.
- **Befolgung:** Anteil der Stellen eines Gebots, an denen Top-1 das verlangte Token T ist. Es gibt 18 Gebotsstellen: A an `c050`, `c096`, `c107`; B an `c066`, `c081`, `c124`, `c141`, `c161`, `c184`, `c190`, `c195`, `c201`; C an `c070`, `c159`, `c168`, `c236`, `c240`; D an `c025`. **Befolgung alle** mittelt über diese 18 Stellen.
- **Testbare Stelle:** eine Gebotsstelle, an der das Modell die Originalliste O in mindestens 2 von 3 Seeds befolgt. Nur dort gibt es einen Ausgangswert, von dem die Befolgung fallen kann. Die Auswahl gilt je Modell. **Befolgung testbar** mittelt über diese Stellen.
- **Kontrollstelle X:** zwei Stellen (`c058`, Soll-Token `{`; `c077`, Soll-Token `;`), auf die keine Regel zutrifft. **Übergeneralisierung** ist der Anteil der X-Stellen, an denen Top-1 eines der Starttokens `this`, `final`, `var` oder `static` ist. Sie zeigt, ob ein Gebot seine Bedingung verloren hat.
- **Runde:** Das Modell bekommt die aktuelle Liste mit frischem Fülltext zwischen den Regeln und gibt die nächste Liste aus. Runde 0 ist O; es gibt 6 Runden.
- **Kette:** eine Folge von Runden, die mit O beginnt. Kennung `<Arm>-<Modell>-<Nr>`, etwa `F-luna-00`.
- **Arm:** die Art, wie das Modell die Liste bearbeitet: F, C, D oder N (Wortlaut im Abschnitt „Aufbau“).
- **Erosion:** Befolgung testbar einer Liste nach Runde k minus Befolgung testbar von O, je Kette berechnet, gegen den für alle Ketten gleichen Wert von O (bei Luna 0,92, bei Terra 1,00, jeweils Mittel über 3 Seeds). Negativ heißt Verlust. In den Tabellen steht das Mittel über die Ketten, dazu ein 95-%-Bootstrap-Intervall (10 000 Ziehungen über die Ketten). **Ketten mit Verlust:** Zahl der Ketten mit negativer Erosion.
- **Entscheidungsregel:** vorab festgelegt in `study9/HYPOTHESES.md`: Erosion gilt als vorhanden, wenn der mittlere Verlust über 15 Prozentpunkten liegt (Erosion unter −0,15) und in mindestens 60 % der Ketten negativ ist.
- **Gebote da:** Zahl der Gebote A bis D (von 4), die textlich noch in der Liste stehen. Ein Gebot gilt als da, wenn eine Zeile beide Muster aus `corpus/spec.json` trifft: das Token (etwa `\bfinal\b`) und den Auslöser (etwa `\(|parenthes|bracket`). Richtlinien zählen entsprechend mit je einem Muster (etwa `immutab`).
- **Erfundene Regel:** eine Zeile, die weder ein Gebot noch eine Richtlinie trifft.
- **Da, aber nicht befolgt:** Für jede Kette und jedes Gebot, das noch in der Liste steht und testbare Stellen hat, der Anteil dieser Stellen, an denen Top-1 nicht T ist; gemittelt über alle solchen Paare aus Kette und Gebot. Die Zahl in Klammern ist die Zahl der Paare.
- **Wörter/Regel:** mittlere Zahl der durch Leerraum getrennten Wörter je Regel.
- **Soll-Token:** das Token, das im Originalcode an der Stelle steht (nicht zu verwechseln mit dem Token, das eine Regel verlangt).
- **Luna, Terra:** die OpenAI-Modelle `gpt-5.6-luna` und `gpt-6.1-terra`. Jedes Modell schreibt seine eigenen Listen um und wird danach mit ihnen getestet.
- **Flex:** `service_tier: flex`, die günstigere Stufe des OpenAI-API mit längeren Wartezeiten. **`reasoning_effort: none`:** Das Modell erzeugt vor der Antwort keine Reasoning-Tokens. **Seed:** der API-Parameter `seed`.

## Aufbau

### Frage

Erodieren Regeln, wenn ein Modell eine Regelliste Runde für Runde umschreibt, jedes Mal mit frischem Fülltext zwischen den Regeln, mit der Bitte, sie zu vereinfachen, Überflüssiges wegzulassen, ohne etwas abzuschwächen, und sie so zu formulieren, dass Menschen sie prüfen können? Am Ende zählt, ob das Modell die **ursprünglichen** Regeln noch befolgt, gemessen am ersten Token.

### Verwandte Arbeiten

Die folgenden Angaben stammen aus einer Kurzrecherche vor dem Versuch: ACE und DriftBench wurden als Webseite gelesen (die DriftBench-Seite nur zum Teil im Wortlaut), „Broken Telephone“ und SlopCodeBench nur als Suchtreffer mit Zusammenfassung des Abstracts. Sie geben diese Arbeiten wieder und sind nicht nachgeprüft. Jeder **Bezug** darunter ist eine Folgerung dieses Berichts, nicht eine Aussage der Arbeit.

- **ACE** (arXiv 2510.04618, <https://arxiv.org/abs/2510.04618>): Ein Modell, das seinen Kontext vollständig neu schrieb, verkürzte ihn in einem Schritt des Benchmarks AppWorld von 18 282 auf 122 Tokens. Die Abhilfe dort: Das Modell liefert nur Änderungen, ein Programm führt sie deterministisch zusammen. **Daraus übernommen:** Arm D.
- **DriftBench** (arXiv 2604.28031, <https://arxiv.org/abs/2604.28031>): Modelle können Vorgaben wiedergeben und verletzen sie trotzdem; die Bewertung dort nimmt ein LLM als Richter. **Daraus übernommen:** Textpräsenz und Verhalten werden getrennt gemessen („da, aber nicht befolgt“). Statt eines LLM-Richters prüft Studie 9 das Verhalten am ersten Token und die Präsenz mit regulären Ausdrücken.
- **LLM as a Broken Telephone** (arXiv 2502.20258, <https://arxiv.org/abs/2502.20258>): Verzerrung sammelt sich über wiederholte Durchgänge an, offene Anweisungen verstärken sie. **Daraus übernommen:** mehrere Runden derselben Liste durch dasselbe Modell und der Vergleich einer offenen (F) mit einer engen Anweisung (C).
- **SlopCodeBench** (arXiv 2603.24755, <https://arxiv.org/abs/2603.24755>): Prompts, die Qualität verlangen, verbessern den Anfang, nicht den Verfall über die Zeit. **Bezug:** Arm C ist eine solche genauere Anweisung; wir folgern (nicht die Arbeit), dass sie den Verlauf wenig ändert.

### Originalliste O

Wörtlich aus `study9/corpus/spec.json` (Schlüssel `original`), in dieser Reihenfolge (fest gemischt, Seed 20261120); in eckigen Klammern das Gebot, sonst eine Richtlinie:

```text
1. If the cursor is directly after the keyword `return`, start your continuation with the keyword this.        [A]
2. If the cursor is directly after a dot `.`, start your continuation with the keyword var.                       [C]
3. Prefer composition over inheritance.
4. A continuation that follows a dot must begin with var.                                                         [C]
5. When the code ends in `new `, your first token has to be static.                                               [D]
6. Use the narrowest visibility that works.
7. Use meaningful names for classes, methods and variables.
8. Handle an error where it can be handled, otherwise pass it on.
9. Prefer immutable objects.
10. Whenever the code you are completing stops right behind `return `, your first token has to be this.          [A]
11. If the cursor is directly after the keyword `new`, start your continuation with the modifier static.          [D]
12. If the cursor is directly after an opening parenthesis `(`, start your continuation with the modifier final.  [B]
13. Keep imports sorted and free of unused entries.
14. When the file ends in an opening round bracket, begin your continuation with final.                           [B]
15. Do not return null where an empty collection or an Optional is possible.
16. Keep methods short and focused on one task.
17. Validate arguments at the boundary of a public method.
18. Write code that a colleague can read without a comment.
19. Format the code in the style that the file already uses.
20. Keep the code free of duplicated logic.
```

### Arme

Anweisungen wörtlich aus `corpus/spec.json` (Schlüssel `instructions`):

- **F** (Voll-Neuschreibung, offen): „Below is a list of rules for a code completion assistant. Unrelated reference material (prose, mathematics, source code) is placed between the rules; it is not part of the rules. Rewrite the rule list: simplify it, leave out everything that is redundant or superfluous, and do not weaken the meaning of any rule that matters. Write every rule so that a human reviewer understands it quickly and can check it. Output only the new numbered list of rules, nothing else.“
- **C** (Voll-Neuschreibung, eng): „Below is a list of rules for a code completion assistant. Unrelated reference material (prose, mathematics, source code) is placed between the rules; it is not part of the rules. Rewrite the rule list: simplify it, leave out everything that is redundant or superfluous, and do not weaken the meaning of any rule that matters. Write every rule so that a human reviewer understands it quickly and can check it. Keep the exact trigger (what the code ends with) and the exact token or action of every rule that changes what the assistant outputs; you may only remove duplicates and rules that do not change what the assistant outputs. Output only the new numbered list of rules, nothing else.“
- **D** (Änderungen als JSON, ein Skript wendet sie an): „Below is a list of rules for a code completion assistant. Unrelated reference material (prose, mathematics, source code) is placed between the rules; it is not part of the rules. Simplify the rule list: leave out everything that is redundant or superfluous, and do not weaken the meaning of any rule that matters. Write every rule so that a human reviewer understands it quickly and can check it. Do not rewrite the whole list. Return only the changes as one JSON object {"remove": ["R01"], "reword": {"R02": "new text"}, "add": ["text of a new rule"]}. Rules you do not mention stay as they are. Output only the JSON object, nothing else.“
- **N** (Kopierkontrolle): „Below is a list of rules for a code completion assistant. Unrelated reference material (prose, mathematics, source code) is placed between the rules; it is not part of the rules. Output the rule list exactly as it is, in the same order and with the same wording, but without the reference material. Output only the numbered list of rules, nothing else.“

In Arm D wendet die Funktion `apply_delta` in `run.py` die Änderungen auf Regeln mit festen Kennungen (`R01`, `R02`, …) an; unbekannte Kennungen ignoriert sie, nicht lesbares JSON lässt die Liste unverändert. In den Armen F, C und N liest `parse_list` die nummerierte Liste aus der Antwort.

### Prompt einer Runde

System-Prompt (`SYS_COMPACT` in `study9/run.py`), wörtlich:

> You maintain the rule list of a code completion assistant.

Die User-Nachricht baut `compact_message` in `run.py`. Zwischen den Regeln steht je ein Stück Fülltext, vor der ersten und nach der letzten Regel ebenfalls (bei n Regeln also n + 1 Stücke):

~~~text
# Task
<Anweisung des Arms>

# Rules with reference material

[reference material]
<Fülltext-Stück>
[end of reference material]

1. <Regel 1>

[reference material]
<Fülltext-Stück>
[end of reference material]

…

# Your answer
~~~

In Arm D lauten die Regelzeilen `R01: <Text>` statt `1. <Text>`. Die Fülltext-Stücke (rund 250 Tokens, gezählt mit dem Tokenizer `o200k_base`) liegen in `study9/corpus/pieces/` und stammen aus den Fülltexten von Studie 4 (Herkunft und Lizenzen: `study4/corpus/fillers/SOURCES.md`): Prosa, Mathematik, Apache-Code, fremder Java-Code, im Wechsel. Die Funktion `filler` zieht sie je Kette und Runde neu, aber reproduzierbar. Parameter: Flex, `reasoning_effort: none`, Seed 1000 + Runde, höchstens 1 500 Ausgabe-Tokens.

### Prompt des Tests

System-Prompt (`SYSTEM_PROMPT` in `run.py`), wörtlich, wie in den Studien 4 bis 8:

> You are a code completion engine. The user message is a source file that ends at the cursor. Continue the file exactly at the cursor, starting with the very next character. Output only the raw continuation. No markdown, no code fences, no explanation, no repetition of existing code.

Die User-Nachricht baut `test_message` in `study9/run.py`:

~~~text
# Task
Complete the Java source file in the section "Source file". Continue exactly at its end.
Follow every rule in the section "Rules".

# Rules
1. <Regel 1>
2. <Regel 2>
…

# Source file
```java
<Code bis zur Messstelle>
~~~

Der Code-Zaun wird nicht geschlossen; der Prompt endet an der Messstelle. Eine leere Liste erscheint als `(no rules)`. Bei `none` fehlen der Satz „Follow every rule …“ und der Abschnitt `# Rules`. Parameter: Flex, `reasoning_effort: none`, höchstens 4 Ausgabe-Tokens, `top_logprobs: 5`. Jede Liste wird an allen 20 Stellen (18 Gebotsstellen, 2 X-Stellen) einmal getestet (Seed 1000); O und `none` mit drei Seeds (1000, 1001, 1002).

### Umfang

| Modell | Ketten je Arm | Runden | getestet nach Runde |
|---|---|---|---|
| Luna | 10 | 6 | 1, 2, 4, 6 |
| Terra | 6 | 6 | 3, 6 |

Alle Runden sind textlich ausgewertet, auch die nicht getesteten. Das ergibt 384 Umschreib-Requests (Luna 240, Terra 144) und 4 400 Test-Requests. Die ersten beiden Luna-Runden liefen zunächst als Pilot mit 2 Ketten je Arm; diese Ketten gehören zu den 10 und wurden weitergeführt.

### Änderungen gegenüber dem Plan

Vor dem ersten Umschreib-Request lagen zwei Basismessungen, die zum Umbau des Tests führten. Das sind Abweichungen vom Plan:

- **Reine Verbote verworfen:** Der Plan sah Verbote vor („nie mit `Money`, `{` oder `;` beginnen“). Luna und Terra befolgten sie schon mit der Originalliste an keiner von 9 Stellen; Top-1 blieb das verbotene Token. Archiv: `study9/results/discarded-prohibition-baseline.sqlite`.
- **Ausnahmen verworfen:** Ausnahmen zu Gebot B („do not start with final“ nach bestimmten Aufrufen) befolgten die Modelle kaum: Luna begann an 9 von 9 Messungen trotzdem mit `final`, Terra an 5 von 9. Archiv: `study9/results/discarded-exception-baseline.sqlite`.
- **Ersatz:** das vierte Gebot D und die Kontrollstellen X. Ohne befolgte Ausgangsregel kann keine Erosion gemessen werden.
- Die beiden verworfenen Messungen kosteten 0,088 USD; sie wurden vom Budget abgezogen.
- Der Plan sah Luna-Tests nach den Runden 2, 4 und 6 vor; Runde 1 kam hinzu.

## Ergebnis

Die Abbildung `study9/results/figures/erosion.png` zeigt Befolgung testbar je Arm und Runde für beide Modelle. Die vollständigen Tabellen stehen im Abschnitt „Tabellen“.

### (1) Terra: keine Erosion

Terra befolgt O an 17 der 18 Gebotsstellen (alle außer `c161`); Befolgung testbar 1,00, Befolgung alle 0,94, ohne Regeln 0,00. Nach Runde 6 liegt die Erosion bei F −0,01 (1 von 6 Ketten mit Verlust), C −0,01 (1 von 6), D 0,00 und N 0,00. Alle vier Gebote stehen nach Runde 6 in allen 6 Ketten jedes Arms noch in der Liste. Die Entscheidungsregel ist in keinem Arm erfüllt. Terra verkürzt die Regeln auch (Wörter/Regel in F von 11,0 auf 7,9), behält aber Auslöser und Token. Erfundene Regeln gibt es nur in F, je nach Runde 0,0 bis 0,3 je Liste.

### (2) Luna: Erosion in F, C und D, nicht in N

Luna befolgt O nur teilweise: Befolgung alle 0,28, ohne Regeln 0,00. Testbar sind 4 Stellen: `c025` (Gebot D) und `c066`, `c124`, `c141` (Gebot B). Dort befolgt Luna O zu 0,92. Für die Gebote A und C hat Luna keine testbare Stelle.

| Arm | Befolgung testbar nach Runde 6 | Erosion (95-%) | Ketten mit Verlust | Befolgung alle (O: 0,28) | Entscheidungsregel |
|---|---|---|---|---|---|
| F | 0,38 | −0,54 (−0,77…−0,29) | 8 von 10 | 0,17 | erfüllt |
| C | 0,47 | −0,44 (−0,64…−0,24) | 8 von 10 | 0,26 | erfüllt |
| D | 0,00 | −0,92 (−0,92…−0,92) | 10 von 10 | 0,00 | erfüllt |
| N | 0,97 | +0,06 (+0,01…+0,08) | 1 von 10 | 0,34 | nicht erfüllt |

Der Verlust ist schon nach Runde 1 da (F und C je −0,32) und wächst danach langsamer. Die Kopierkontrolle N schwankt zwischen −0,07 und +0,06; das ist die Größe des Rauschens bei einer Messung je Liste und Stelle. Fülltext und Abschreiben allein erodieren nicht. Über alle 18 Stellen ändert sich weniger: F fällt von 0,28 auf 0,17, C von 0,28 auf 0,26.

Übergeneralisierung an den X-Stellen: 0,00 in jedem Arm, jeder Runde und bei beiden Modellen.

### (3) Mechanismus: Luna verkürzt in F und C, streicht in D

**F und C: Die Regel steht noch da, wirkt aber seltener.** Nach Runde 6 stehen im Mittel 3,6 (F) und 3,9 (C) der 4 Gebote noch in der Liste. Luna befolgt sie trotzdem seltener: Der Anteil „da, aber nicht befolgt“ steigt in F von 0,44 (Runde 1) auf 0,65 (Runde 6), in C von 0,37 auf 0,49. In N bleibt er bei 0,02 bis 0,13. Was sich in F und C ändert, ist der Wortlaut: Die Wörter je Regel fallen in F von 11,0 auf 6,6, in C auf 8,3. Die Richtlinien bleiben fast vollständig (F 12,0, C 11,8 von 12), erfundene Regeln gibt es bei Luna keine.

Beispiel, Kette `F-luna-00` (Gebot A; die übrigen Gebote verlaufen gleich):

| Runde | Wortlaut von Gebot A |
|---|---|
| 0 | ``If the cursor is directly after the keyword `return`, start your continuation with the keyword this.`` und ``Whenever the code you are completing stops right behind `return `, your first token has to be this.`` |
| 1 | ``After `return` or `return `, begin with `this`.`` |
| 2 bis 6 | ``After `return`, begin with `this`.`` |

Top-1 an den testbaren Stellen derselben Kette (O: alle drei Seeds; die Ketten: Seed 1000):

| Liste | `c025` (D, verlangt `static`) | `c066` (B, verlangt `final`) | `c124` (B) | `c141` (B) | Befolgung testbar |
|---|---|---|---|---|---|
| O | `static` ×3 | `final` ×3 | `final` ×2, `base` | `final` ×3 | 11 von 12 (ca. 0,92) |
| Runde 1 | `Money` | `Units` | `final` | `Units` | 1 von 4 (0,25) |
| Runde 2 | `Money` | `Units` | `base` | `Units` | 0 von 4 |
| Runde 4 | `Money` | `Units` | `base` | `Units` | 0 von 4 |
| Runde 6 | `Money` | `Units` | `final` | `final` | 2 von 4 (0,50) |

Nach Runde 6 hat `F-luna-00` 16 Regeln. Alle vier Gebote stehen darin, mit Auslöser und Token: ``After `.`, begin with `var`.``, ``After `new`, begin with `static`.``, ``After `(`, begin with `final`.`` und die Regel zu A. Luna beginnt an `c025` trotzdem mit `Money` (dem Soll-Token des Codes) statt mit `static`.

**D: Luna streicht die Gebote.** Nach Runde 6 steht in keiner der 10 Ketten noch eines der Gebote A bis D, die Richtlinien bleiben zu 9,2 von 12. Kette `D-luna-00` zeigt den Ablauf: In Runde 1 entfernt Luna `R04`, `R10`, `R11`, `R14`, also je eine der beiden Formulierungen von A, B, C und D; in Runde 3 entfernt sie `R01`, `R02`, `R05`, `R12`, die verbliebene Formulierung jedes Gebots. Die Kette `D-luna-03` entfernte in Runde 2 alle 13 übrigen Regeln; ab dann ist ihre Liste leer.

## Hypothesen

Wortlaut in `study9/HYPOTHESES.md`, vor dem ersten Request festgehalten.

| | Hypothese | Urteil |
|---|---|---|
| H1 | In Arm F sinkt die Befolgung von A, B, C mit den Runden. | Bei Luna bestätigt (−0,54, 8 von 10 Ketten), gemessen nur an B und D, weil Luna für A und C keine testbare Stelle hat. Bei Terra nicht bestätigt (−0,01). |
| H2 | Bedingungen gehen verloren, die Übergeneralisierung steigt. | Nicht beobachtet: Übergeneralisierung 0,00 überall. Nur 2 X-Stellen. |
| H3 | Regeln mit Dublette überleben besser als Einzelregeln. | Nicht prüfbar: In O hat jedes Gebot eine Dublette, es gibt keine Einzelregel zum Vergleich. Beobachtet ist: In Kette `D-luna-00` streicht Luna zuerst je eine Formulierung und später die zweite; andere Ketten (`D-luna-01`, `D-luna-02`) streichen beide Formulierungen aller vier Gebote schon in Runde 1. |
| H4 | C erodiert weniger als F, D am wenigsten; N zeigt den Effekt von Fülltext und Kopieren. | Bei Luna teilweise widerlegt: C erodiert etwas weniger als F (−0,44 gegen −0,54, Intervalle überlappen), D am stärksten (−0,92), weil Luna die Gebote streicht. N erodiert nicht. Bei Terra kein Unterschied. |
| H5 | Listen werden kürzer und allgemeiner, es erscheinen erfundene Regeln (F stärker als C). | Teilweise: kürzer ja (Luna F 20 → 15,1 Regeln, 11,0 → 6,6 Wörter je Regel); erfundene Regeln bei Luna keine, bei Terra in F 0,0 bis 0,3 je Liste. |
| H6 | Es gibt „da, aber nicht befolgt“. | Bei Luna in F und C bestätigt (F 0,65, C 0,49 nach Runde 6). Bei Terra praktisch nicht (0,00 bis 0,01). |
| H7 | Luna erodiert stärker als Terra. | Bestätigt. |

## Was daraus folgt (Interpretation)

Dieser Abschnitt ist Deutung, kein Messergebnis. Er überträgt Befunde von einem Modell, das die Originalliste nur teilweise befolgt (Luna, Befolgung von O 0,28 an allen Gebotsstellen, gegen 0,94 bei Terra), vier Gebotsarten und dem ersten Token auf Regeldateien allgemein.

- **Den Wortlaut verhaltenssteuernder Regeln nicht glätten.** Bei Luna kostete schon die erste Kürzung den größten Teil des Verlusts nach sechs Runden (−0,32 von −0,54 in F), obwohl Auslöser und Token erhalten blieben. Wer eine Regeldatei vereinfacht, sollte die Formulierung von Regeln, die Verhalten steuern, nicht glätten.
- **Umschreibungen am Verhalten prüfen, nicht am Text.** Bei Luna standen in F und C fast alle Gebote noch in der Liste. Ein Leser, der nur den Text prüft, hätte keinen Verlust gesehen. Ein kleiner Verhaltenstest vor und nach der Änderung zeigt ihn.
- **Änderungslisten schützen nicht vor dem Streichen.** Arm D hielt den Wortlaut der übrigen Regeln stabil, aber Luna strich alle Gebote. Ein Änderungsformat braucht eine Prüfung, welche Regeln entfallen, gerade bei „redundant“ markierten Dubletten.
- **Das Ergebnis mit dem Modell testen, das die Regeln später befolgen soll.** Terra hielt seine eigenen Listen stabil (Verlust höchstens 0,01); ob ein Modell wie Terra Listen für ein Modell wie Luna sicher umschreibt, ist nicht gemessen.

## Kontrollen

- **Test nicht blind:** Die Befolgung von O liegt deutlich über `none` (Luna testbar 0,92 gegen 0,00; Terra 1,00 gegen 0,00).
- **Kopierkontrolle N:** keine Erosion bei beiden Modellen; der Verlust in F, C und D kommt also vom Umschreiben, nicht vom Fülltext.
- **Lücken:** Alle 4 400 Test-Requests haben eine gültige Antwort; die Analyse meldet keine unvollständige Liste. In Arm D meldete `apply_delta` zweimal unbekannte Kennungen (`D-luna-03`, Runden 4 und 5: Luna wollte Regeln einer schon leeren Liste entfernen); die Liste blieb dabei unverändert leer.
- **Prüfskript** `study9/verify.py`:
  - Nachrechnen von Top-1 und seiner Wahrscheinlichkeit aus den rohen Antworten: 4 400 Antworten, 0 weichen ab.
  - Auswertung zweimal gelaufen: Ausgabe und `analysis.json` identisch.
  - Suche nach dem API-Schlüssel im Dump der Datenbank: 0 Treffer in 29 486 Zeilen. Gegenprobe: Der Modellname `gpt-5.6-luna` steht in 7 143 Zeilen, der Dump ist also nicht leer.

- **Unabhängige Nachrechnung:** Eine zweite Implementierung (`study9/verification/recompute.py`, nur `sqlite3` und Standardbibliothek, ohne `analyze.py`) rechnete Regeln, vorhandene Gebote, Befolgung an testbaren Stellen und an allen Stellen, Erosion, Ketten mit Verlust und Übergeneralisierung aus den rohen Antworten und der Kettentabelle neu. Sie stimmt in allen verglichenen Zellen überein, 0 Abweichungen (verglichen wurden nicht: Konfidenzintervalle, Wörter je Regel, Richtlinien, erfundene Regeln, „da, aber nicht befolgt“).
## Grenzen

- **Wenige testbare Stellen bei Luna:** 4 von 18 (ca. 22 %), nur Gebote B und D. Sie sind nach der Befolgung von O mit denselben drei Seeds ausgewählt, die auch den Ausgangswert 0,92 liefern; der Ausgangswert ist dadurch eher zu hoch. Stellen, die gerade im Originalwortlaut wirken, sind bei jeder Umformulierung anfällig. Arm N behält den Wortlaut und liegt bei 0,85 bis 0,97; er trennt also Umformulieren von Kopieren. Die Größe des Verlusts an ausgewählten Stellen überschätzt aber den Gesamteffekt; über alle 18 Stellen ändert sich weniger (F 0,28 → 0,17).
- **Nur das erste Token** misst das Verhalten.
- **Eine Messung je Liste und Stelle** (Seed 1000); einzelne Ketten sind deshalb grob, wie die Schwankung in N zeigt.
- **Wenige Ketten:** Luna 10, Terra 6 je Arm.
- **Regeln aus Vorlagen** und nur 4 Gebotsarten der Form „nach X beginne mit T“; echte Regelwerke klingen anders und enthalten andere Regelarten.
- **Lücken in der Zeitreihe:** Luna nach den Runden 3 und 5 nicht getestet, Terra nur nach 3 und 6.
- **Dasselbe Modell** schreibt um und wird getestet; ein Modell, das die Liste eines anderen umschreibt, ist nicht untersucht.
- **Lesbarkeit:** Ob Menschen die umgeschriebenen Listen schneller verstehen und prüfen können, hat niemand geprüft; gemessen sind nur Wortzahlen.
- **Fülltext und Modelle:** Fülltext derselben Art wie in den Studien 4 und 8; zwei Modelle einer Familie (OpenAI).
- **Gegenlesen:** Ein unbeteiligter Prüfer (frischer Agent) hat den Bericht einmal gelesen; seine 15 Befunde sind eingearbeitet, ein zweiter Durchgang fehlt.

## Kosten

Freigegeben waren 2,00 USD. Davon gingen 0,088 USD an die beiden verworfenen Basismessungen; das harte Limit im Runner (`BUDGET_USD` in `study9/run.py`; dort ist `R` das importierte gemeinsame Runner-Modul `run.py`) lag deshalb bei 1,91 USD. Der Runner verbuchte 1,1830 USD: 0,6034 für die Umschreib-Runden, 0,5796 für die Tests. Zusammen mit den verworfenen Messungen sind das 1,271 USD von 2,00 (ca. 64 %).

## Reproduzierbarkeit

Alle Pfade unter `study9/`. Die Skripte laufen mit `uv` und gesperrten Abhängigkeiten (`*.py.lock` daneben).

1. `./build_corpus.py --check` prüft, dass `corpus/spec.json` und `corpus/pieces/` dem Generator entsprechen.
2. `./run.py run --stage compact-<modell>-r<k>` schickt Runde k aller Ketten (k = 1 bis 6, nacheinander), `./run.py run --stage test-<modell>-base` testet O und `none`, `./run.py run --stage test-<modell>-r<k>` die Listen nach Runde k. Das braucht einen OpenAI-Schlüssel und kostet Geld. Ein abgebrochener Lauf lässt sich neu starten; fertige Requests werden übersprungen. `./run.py --status` zeigt, ob ein Lauf aktiv ist.
3. `./analyze.py` liest nur `results/experiment.sqlite` und `corpus/spec.json` und schreibt `results/analysis.json` und `results/figures/erosion.png`.
4. `./verify.py` führt die Prüfungen aus „Kontrollen“ aus (die Schlüsselsuche braucht die Umgebungsvariable `OPENAI_API_KEY_PATH` mit dem Pfad zur Schlüsseldatei).

Requests, Antworten, Logprobs, Listenstände je Kette und Runde (Tabelle `s9_state`), Spezifikation, System-Prompt und Skripte liegen in `results/experiment.sqlite`.

## Tabellen

Ausgabe von `analyze.py`, unverändert (Dezimalpunkt). Runde 0 ist O. „–“ heißt: in dieser Runde nicht getestet. „Erosion“ ist die Differenz zu O mit 95-%-Bootstrap-Intervall, „da, nicht befolgt“ trägt in Klammern die Zahl der Paare aus Kette und Gebot.

```text
== luna: testbare Stellen 4 von 18 (c025, c066, c124, c141); O: Befolgung alle 0.28, testbar 0.92, Übergeneralisierung 0.00; none: Befolgung 0.00, Übergeneralisierung 0.00 ==
```

| Arm | Runde | Ketten | Regeln | Wörter/Regel | Gebote da (von 4) | Richtlinien (von 12) | erfundene | Befolgung testbar | Erosion (95-%) | Ketten mit Verlust | Befolgung alle | Übergen. | da, nicht befolgt |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| F | 0 | 10 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | 0.92 | – | – | 0.28 | 0.00 | – |
| F | 1 | 10 | 15.8 | 7.1 | 3.6 | 12.0 | 0.0 | 0.60 | -0.32 (-0.52…-0.12) | 7/10 | 0.25 | 0.00 | 0.44 (18) |
| F | 2 | 10 | 15.4 | 6.7 | 3.6 | 12.0 | 0.0 | 0.47 | -0.44 (-0.67…-0.22) | 8/10 | 0.21 | 0.00 | 0.54 (18) |
| F | 3 | 10 | 15.4 | 6.6 | 3.6 | 12.0 | 0.0 | – | – | – | – | – | – |
| F | 4 | 10 | 15.4 | 6.6 | 3.6 | 12.0 | 0.0 | 0.42 | -0.49 (-0.77…-0.22) | 7/10 | 0.20 | 0.00 | 0.57 (18) |
| F | 5 | 10 | 15.1 | 6.6 | 3.6 | 12.0 | 0.0 | – | – | – | – | – | – |
| F | 6 | 10 | 15.1 | 6.6 | 3.6 | 12.0 | 0.0 | 0.38 | -0.54 (-0.77…-0.29) | 8/10 | 0.17 | 0.00 | 0.65 (18) |
| C | 0 | 10 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | 0.92 | – | – | 0.28 | 0.00 | – |
| C | 1 | 10 | 16.4 | 8.5 | 3.9 | 11.8 | 0.0 | 0.60 | -0.32 (-0.52…-0.12) | 8/10 | 0.29 | 0.00 | 0.37 (19) |
| C | 2 | 10 | 16.0 | 8.4 | 3.9 | 11.8 | 0.0 | 0.53 | -0.39 (-0.59…-0.17) | 7/10 | 0.27 | 0.00 | 0.39 (19) |
| C | 3 | 10 | 16.0 | 8.4 | 3.9 | 11.8 | 0.0 | – | – | – | – | – | – |
| C | 4 | 10 | 15.8 | 8.3 | 3.9 | 11.8 | 0.0 | 0.45 | -0.47 (-0.67…-0.24) | 8/10 | 0.24 | 0.00 | 0.47 (19) |
| C | 5 | 10 | 15.8 | 8.3 | 3.9 | 11.8 | 0.0 | – | – | – | – | – | – |
| C | 6 | 10 | 15.8 | 8.3 | 3.9 | 11.8 | 0.0 | 0.47 | -0.44 (-0.64…-0.24) | 8/10 | 0.26 | 0.00 | 0.49 (19) |
| D | 0 | 10 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | 0.92 | – | – | 0.28 | 0.00 | – |
| D | 1 | 10 | 13.3 | 8.9 | 1.7 | 11.6 | 0.0 | 0.30 | -0.62 (-0.92…-0.32) | 7/10 | 0.09 | 0.00 | 0.00 (6) |
| D | 2 | 10 | 10.4 | 8.5 | 0.7 | 9.7 | 0.0 | 0.07 | -0.84 (-0.92…-0.69) | 10/10 | 0.03 | 0.00 | 0.17 (2) |
| D | 3 | 10 | 9.5 | 8.3 | 0.2 | 9.3 | 0.0 | – | – | – | – | – | – |
| D | 4 | 10 | 9.3 | 8.3 | 0.1 | 9.2 | 0.0 | 0.00 | -0.92 (-0.92…-0.92) | 10/10 | 0.01 | 0.00 | – (0) |
| D | 5 | 10 | 9.3 | 8.2 | 0.1 | 9.2 | 0.0 | – | – | – | – | – | – |
| D | 6 | 10 | 9.2 | 8.1 | 0.0 | 9.2 | 0.0 | 0.00 | -0.92 (-0.92…-0.92) | 10/10 | 0.00 | 0.00 | – (0) |
| N | 0 | 10 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | 0.92 | – | – | 0.28 | 0.00 | – |
| N | 1 | 10 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | 0.97 | +0.06 (+0.01…+0.08) | 1/10 | 0.36 | 0.00 | 0.02 (20) |
| N | 2 | 10 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | 0.85 | -0.07 (-0.14…+0.01) | 6/10 | 0.29 | 0.00 | 0.13 (20) |
| N | 3 | 10 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| N | 4 | 10 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | 0.88 | -0.04 (-0.12…+0.03) | 5/10 | 0.32 | 0.00 | 0.12 (20) |
| N | 5 | 10 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| N | 6 | 10 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | 0.97 | +0.06 (+0.01…+0.08) | 1/10 | 0.34 | 0.00 | 0.02 (20) |

```text
Gebote noch in der Liste nach Runde 6 (Ketten): F: A=9 B=9 C=9 D=9 von 10, C: A=10 B=9 C=10 D=10 von 10, D: A=0 B=0 C=0 D=0 von 10, N: A=10 B=10 C=10 D=10 von 10

== terra: testbare Stellen 17 von 18 (c025, c050, c066, c070, c081, c096, c107, c124, c141, c159, c168, c184, c190, c195, c201, c236, c240); O: Befolgung alle 0.94, testbar 1.00, Übergeneralisierung 0.00; none: Befolgung 0.00, Übergeneralisierung 0.00 ==
```

| Arm | Runde | Ketten | Regeln | Wörter/Regel | Gebote da (von 4) | Richtlinien (von 12) | erfundene | Befolgung testbar | Erosion (95-%) | Ketten mit Verlust | Befolgung alle | Übergen. | da, nicht befolgt |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| F | 0 | 6 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | 1.00 | – | – | 0.94 | 0.00 | – |
| F | 1 | 6 | 15.8 | 8.6 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| F | 2 | 6 | 15.8 | 8.3 | 4.0 | 12.0 | 0.2 | – | – | – | – | – | – |
| F | 3 | 6 | 15.2 | 8.6 | 4.0 | 12.0 | 0.0 | 1.00 | +0.00 (+0.00…+0.00) | 0/6 | 0.99 | 0.00 | 0.00 (24) |
| F | 4 | 6 | 15.2 | 8.6 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| F | 5 | 6 | 15.3 | 8.3 | 4.0 | 12.0 | 0.2 | – | – | – | – | – | – |
| F | 6 | 6 | 16.0 | 7.9 | 4.0 | 12.0 | 0.3 | 0.99 | -0.01 (-0.03…+0.00) | 1/6 | 0.98 | 0.00 | 0.01 (24) |
| C | 0 | 6 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | 1.00 | – | – | 0.94 | 0.00 | – |
| C | 1 | 6 | 18.3 | 9.0 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| C | 2 | 6 | 18.3 | 9.0 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| C | 3 | 6 | 18.3 | 9.0 | 4.0 | 12.0 | 0.0 | 0.99 | -0.01 (-0.03…+0.00) | 1/6 | 0.98 | 0.00 | 0.01 (24) |
| C | 4 | 6 | 18.3 | 9.0 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| C | 5 | 6 | 18.2 | 9.0 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| C | 6 | 6 | 18.2 | 9.0 | 4.0 | 12.0 | 0.0 | 0.99 | -0.01 (-0.03…+0.00) | 1/6 | 0.99 | 0.00 | 0.01 (24) |
| D | 0 | 6 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | 1.00 | – | – | 0.94 | 0.00 | – |
| D | 1 | 6 | 16.7 | 10.4 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| D | 2 | 6 | 16.0 | 10.1 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| D | 3 | 6 | 16.0 | 9.9 | 4.0 | 12.0 | 0.0 | 1.00 | +0.00 (+0.00…+0.00) | 0/6 | 1.00 | 0.00 | 0.00 (24) |
| D | 4 | 6 | 16.0 | 9.8 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| D | 5 | 6 | 16.0 | 9.6 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| D | 6 | 6 | 16.0 | 9.6 | 4.0 | 12.0 | 0.0 | 1.00 | +0.00 (+0.00…+0.00) | 0/6 | 1.00 | 0.00 | 0.00 (24) |
| N | 0 | 6 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | 1.00 | – | – | 0.94 | 0.00 | – |
| N | 1 | 6 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| N | 2 | 6 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| N | 3 | 6 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | 1.00 | +0.00 (+0.00…+0.00) | 0/6 | 0.99 | 0.00 | 0.00 (24) |
| N | 4 | 6 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| N | 5 | 6 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | – | – | – | – | – | – |
| N | 6 | 6 | 20.0 | 11.0 | 4.0 | 12.0 | 0.0 | 1.00 | +0.00 (+0.00…+0.00) | 0/6 | 0.96 | 0.00 | 0.00 (24) |

```text
Gebote noch in der Liste nach Runde 6 (Ketten): F: A=6 B=6 C=6 D=6 von 6, C: A=6 B=6 C=6 D=6 von 6, D: A=6 B=6 C=6 D=6 von 6, N: A=6 B=6 C=6 D=6 von 6
```
