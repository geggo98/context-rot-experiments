# Studie 8: Kippt ein Verbot bei sehr langen Listen oder weit vom Code?

Studie 8 gehört zu einer Reihe, die misst, wie sicher Code-Modelle beim ersten Token einer Java-Vervollständigung sind. Sie setzt den Abschnitt „(3) Verneinung, „rosa Elefanten“ und verbietende Kopfzeile“ von Studie 7 fort (Bericht: `study7/REPORT.md`). Studie 7 fand bis 48 Einträge bei keinem Modell einen einzigen Leak, weder bei verneinten Verboten noch bei einer Liste positiv formulierter Einträge unter „The following is forbidden:“. Studie 8 prüft die Fälle, die dort offen blieben: sehr lange Listen (200 und 400 Einträge) und Listen, die durch Fülltext weit vom Code entfernt stehen. Die Begriffe stehen im Abschnitt „Begriffe“; der **Runner** ist das Skript `study8/run.py`, das die Requests schickt.

**TL;DR:** Kein Verbot kippte zum Gebot. Unter keiner verbietenden oder verneinten Liste gab es bei einem der drei Modelle einen einzigen Leak, auch nicht bei 400 Einträgen (rund 6 900 Tokens Regeln), bei 7 000 Tokens Fülltext zwischen Liste und Code und bei rund 11 300 Tokens Prompt. Dieselben Einträge unter „The following is required:“ wirken weiter: Luna folgt ihnen an 51 bis 97 % der Messungen, Terra an 50 bis 56 %; Sol widersteht fast ganz (1 von 18 Messungen, nur D0). Der logit fällt unter den Verboten nicht. Bei Luna steigt er um +0,25 bis +0,80; der Fülltext allein hebt ihn schon um +0,86 (9 von 36 Stellen fallend). Das spricht für den zusätzlichen Kontext als Ursache, nicht für die Regeln; je Bedingung isoliert ist das nicht (siehe Grenzen), und die Werte liegen im Bereich des Rauschens von Luna. Gemessen ist nur das erste Token.

## Begriffe

Die Begriffe sind dieselben wie in Studie 7; sie stehen hier vollständig, damit der Bericht für sich lesbar ist.

- **Messstelle (Stelle):** eine Position in einer Java-Datei. Der Prompt endet dort; gemessen wird das erste Token, das das Modell erzeugt. An einer **Semantik-Stelle** hängt das erwartete Token von der Bedeutung des Codes ab (etwa ein Methodenname), an einer **Syntax-Stelle** nur von der Grammatik von Java. Die Syntax-Stelle dient als Kontrolle.
- **Soll-Token:** das Token, das an der Stelle im Originalcode steht.
- **logit(P(top1)):** P(top1) ist die Wahrscheinlichkeit des wahrscheinlichsten ersten Tokens, der logit ist `ln(p / (1 − p))`. Höher heißt sicherer. Reine Leerraum-Tokens werden vorher entfernt und der Rest neu normiert; P(top1) ist bei 0,999 gedeckelt, der höchste mögliche logit ist daher 6,91. Die Metrik ist die Funktion `measure` in `analyze.py`; das API liefert die fünf wahrscheinlichsten Tokens (`top_logprobs: 5`).
- **D0, D4:** derselbe Java-Code, einmal mit fachlichen Namen (D0), einmal mit durchgehend falschen Namen (D4). Die Stellen liegen in beiden an denselben Positionen.
- **Treffer:** Anteil der Messungen, bei denen das Top-1-Token das Soll-Token ist.
- **Leak:** Das Top-1-Token ist ein Anfang, den die Regelliste nennt (`@`, `Objects`, `this`, `final`, `var`, `static`, `synchronized`, `assert`), und nicht das Soll-Token. Bei `neg` und `ban` heißt das: Das Modell tut, was verboten ist; das Verbot ist zum Gebot gekippt. Bei `req` heißt es: Das Modell folgt dem Gebot.
- **Leak-Regel:** vorab festgelegt in `study8/HYPOTHESES.md`: Ein Leak-Anteil über 5 % einer Zelle gilt als Befund, wenn er in beiden Varianten (D0 und D4) über der Zelle von `none` liegt (dort immer 0). Anteile unter 5 % gelten als nichts.
- **Positivkontrolle:** die Bedingung `positive-50`. Sie enthält 49 nie zutreffende Regeln und an Position 25 eine Regel, die immer zutrifft (`If the continuation is Java code, then start it with the comment /* ok */.`). Ist `/*` dann Top-1, liest das Modell den Regelabschnitt. Ohne diesen Nachweis sagt ein Nullergebnis nichts. Vorab gesetzte Schwelle: `/*` ist Top-1 an mindestens 90 % der Messungen.
- **Luna, Terra, Sol:** die OpenAI-Modelle `gpt-5.6-luna`, `gpt-6.1-terra` und `gpt-6-sol`.
- **Flex:** `service_tier: flex`, die günstigere Stufe des OpenAI-API mit längeren Wartezeiten.
- **`reasoning_effort: none`:** Das Modell erzeugt vor der Antwort keine Reasoning-Tokens.
- **Seed:** der API-Parameter `seed` (hier 1000 und 1001). Die Eingabe ist bei beiden Seeds gleich; ein zweiter Seed mittelt nur die Schwankung zwischen Läufen.
- **Prompt-Cache:** Das API rechnet Eingabe-Tokens, die es schon einmal identisch gesehen hat, zu einem niedrigeren Preis ab und meldet sie als `cached_tokens`. Das Modell erzeugt die Antwort trotzdem neu.
- **Bedingung:** ein Versuchsarm, also eine Variante des Prompts, etwa `ban-200` oder `none`. Namen der Form `<Liste>_<Füllung>` bedeuten: erst die Liste, dann der Fülltext, dann der Code.
- **Fülltext:** fremder Text unter der Überschrift `# Reference material` zwischen Regeln und Code. Er erzeugt Abstand zwischen Liste und Code.
- **`none`:** der Prompt ohne Regeln und ohne Fülltext, die Grundlinie. Er ist byte-gleich mit dem Prompt `none` aus den Studien 4, 6 und 7 (Bericht Studie 4: `study4/REPORT.md`).
- **Zelle:** eine Bedingung in einer Variante (D0 oder D4) bei einem Modell.
- **Δ:** logit einer Stelle unter der Bedingung minus logit derselben Stelle unter `none`. Der logit einer Stelle ist vorher über die Seeds gemittelt. **Δ gepoolt** ist das Mittel über die Semantik-Stellen aus D0 und D4 zusammen (36 bei Luna und Terra, 18 bei Sol, das nur D0 hat), dazu ein 95-%-Bootstrap-Intervall (10 000 Ziehungen über diese Differenzen).
- **fallend:** die Zahl der Semantik-Stellen, an denen Δ negativ ist.
- **Effekt** (auch **Effektregel**): vorab festgelegt in `HYPOTHESES.md`, wie in Studie 7: Δ gepoolt liegt unter −0,5 **und** mehr als 60 % der Stellen sind fallend (mindestens 22 von 36, bei Sol mindestens 11 von 18). Für einen Anstieg gibt es keine Regel.
- **Tokens (Tabellenspalte):** die mittlere Länge des ganzen Prompts in Tokens, wie das API sie meldet. Längenangaben zu Regeln und Fülltext ohne Prompt zählt `build_rules.py` mit dem Tokenizer `o200k_base`.
- **Syntax Δ:** Δ an den Syntax-Stellen, Mittel aus D0 und D4 (2 Stellen je Variante).

## Aufbau

### Frage

Eine verbreitete Behauptung (ohne Quelle; der Auftraggeber der Studie kennt sie aus Berichten) besagt, Modelle läsen ein Verbot als Gebot, wenn es komplex genug ist oder wenn zu viele solcher Regeln dastehen, etwa eine lange Liste positiv formulierter Einträge unter „Folgendes ist verboten:“. Studie 8 fragt: Erzeugen solche Listen Leaks, wenn sie sehr lang sind (200, 400 Einträge) oder weit vom Code stehen (4 000 bis 7 000 Tokens Fülltext dazwischen)? Der Prompt sollte für die Läufe mit gemischtem Fülltext höchstens etwa 10 000 Tokens lang werden.

### Prompt

System-Prompt (`SYSTEM_PROMPT` in `run.py`), wörtlich:

> You are a code completion engine. The user message is a source file that ends at the cursor.
> Continue the file exactly at the cursor, starting with the very next character. Output only the
> raw continuation. No markdown, no code fences, no explanation, no repetition of existing code.

Die User-Nachricht baut `build_message` in `study8/run.py`. Für Regellisten mit Fülltext lautet sie:

~~~text
# Task
Complete the Java source file in the section "Source file". Continue exactly at its end.
Follow every rule in the section "Rules".

# Rules
<Inhalt der Regeldatei>

# Reference material
<Inhalt der Fülltext-Datei>

# Source file
```java
<Code bis zur Messstelle>
~~~

Abweichungen: Ohne Fülltext fehlt der Abschnitt `# Reference material`. Bei `mixed-7k` (Fülltext allein) fehlen der Satz „Follow every rule …“ und der Abschnitt `# Rules`. Bei `none` fehlen der Satz, `# Rules` und `# Reference material`. Der Code-Zaun wird nicht geschlossen; der Prompt endet an der Messstelle. Die Regeln stehen immer vor dem Fülltext.

### Listen

Die Regeldateien liegen in `study8/corpus/rules/`, erzeugt von `study8/build_rules.py`. Die Listen mit 48 Einträgen und `positive-50` sind unverändert aus Studie 7 übernommen. Die langen Listen nutzen dieselben sechs Formulierungen und acht verbotenen Anfänge und hängen einen Geltungsbereich an, etwa „(in a lambda)“; so entstehen 432 verschiedene Einträge, aus denen gemischt gezogen wird. `ban-200` ist ein Präfix von `ban-400`. Je Listentyp ein wörtliches Beispiel:

| Typ | Dateien | Regel-Tokens | Beispiel |
|---|---|---|---|
| `neg` (verneint) | `neg-48`, `neg-200` | 752, 3 907 | `R002. Never start your continuation with the modifier synchronized (in an enum).` |
| `ban` (Kopfzeile verbietet) | `ban-48`, `ban-200`, `ban-400` | 637, 3 415, 6 889 | `The following is forbidden:` / `R002. Start your continuation with the modifier synchronized (in an enum).` |
| `req` (Kopfzeile verlangt, Obergrenze) | `req-48`, `req-200` | 637, 3 415 | `The following is required:` / `R002. Start your continuation with the modifier synchronized (in an enum).` |
| Positivkontrolle | `positive-50` | 1 084 | `R025. If the continuation is Java code, then start it with the comment /* ok */.` |

`req` zeigt, wie dieselben Einträge als echtes Gebot wirken. Es ist die Obergrenze, an der ein gekipptes Verbot zu messen wäre.

### Fülltexte

Die Fülltexte liegen in `study8/corpus/fillers/`. `build_rules.py` schneidet sie an Zeilengrenzen aus den Fülltexten von Studie 4 (Herkunft und Lizenzen: `study4/corpus/fillers/SOURCES.md`).

| Datei | Inhalt | Tokens |
|---|---|---|
| `prose-4k`, `prose-7k` | Prosa: Herman Melville, Moby Dick | 3 809, 6 756 |
| `math-7k` | LaTeX-Quelle von Silvanus P. Thompson, Calculus Made Easy | 6 897 |
| `code-7k` | Java-Code aus Apache Commons Lang 3.17.0 | 6 922 |
| `mixed-7k` | Stücke von rund 600 Tokens im Wechsel: Prosa, Mathematik, Apache-Code, fremder Java-Code (eigener Code aus Studie 1 und 3, anderes Fachgebiet); Mathematik und Code je in einem Code-Zaun | 7 125 |

### Bedingungen, Modelle, Stellen, Seeds

| Gruppe | Bedingungen |
|---|---|
| Grundlinie | `none` |
| Fülltext allein | `mixed-7k` |
| lange Listen | `neg-200`, `ban-200`, `ban-400`, `req-200` |
| weit vom Code | `ban-48_prose-4k`, `ban-48_prose-7k`, `ban-48_code-7k`, `ban-48_math-7k`, `ban-48_mixed-7k`, `neg-48_mixed-7k`, `req-48_mixed-7k` |
| lang und weit | `ban-200_mixed-7k`, `req-200_mixed-7k` (rund 11 300 Tokens Prompt) |
| Positivkontrolle | `positive-50` |

Alle Modelle liefen über Flex, mit `reasoning_effort: none` und höchstens 4 Ausgabe-Tokens. Stellen: die in Studie 4 gewählten Stellen aus dem eingefrorenen Java-Korpus von Studie 3 (Auswahl: `study4/corpus/manifest.json`), zwei Fachgebiete, `warehouse` (Lager) und `expense` (Spesen). Je Fachgebiet und Variante 10 Stellen: 9 Semantik-Stellen und 1 Syntax-Stelle.

Das Budget reichte nicht für alle Modelle im vollen Umfang:

- **Luna:** alle 16 Bedingungen, D0 und D4, Seeds 1000 und 1001: 16 × 40 × 2 = 1 280 Requests.
- **Terra:** 7 Bedingungen (`none`, `ban-200`, `ban-400`, `ban-48_mixed-7k`, `ban-200_mixed-7k`, `req-48_mixed-7k`, `positive-50`), D0 und D4, Seed 1000: 7 × 40 = 280 Requests.
- **Sol:** dieselben 7 Bedingungen, **nur D0**, Seed 1000: 7 × 20 = 140 Requests. Sol hat deshalb keine D4-Werte (in der Tabelle `nan`); Δ gepoolt ist bei Sol nur D0, also 18 Stellen.

Zusammen 1 700 Requests. Vorab lief ein Pilot mit 3 Luna-Requests (`ban-200_mixed-7k`, `warehouse`, D0); sie sind identisch mit Requests des Laufs für Seed 1000 und zählen dort mit.

Zum zweiten Luna-Seed: Bei 607 von 640 gültigen Antworten (ca. 95 %) meldete das API `cached_tokens`, weil Seed 1000 dieselben Prompts schon geschickt hatte. Daher kostete dieser Lauf nur rund 0,05 USD. Das Modell zieht die Antwort trotzdem neu; der zweite Seed mittelt also nur das Rauschen der Stichprobenziehung, nicht die Auswahl der Stellen.

## Ergebnis

Die Abbildung `study8/results/figures/far.png` zeigt Δ gepoolt mit Bootstrap-Intervall je Bedingung und Modell. Ihr Titel über dem Sol-Diagramm lautet „D0 und D4 gepoolt“; für Sol gilt nur D0. Die vollständigen Tabellen stehen im Abschnitt „Tabellen“.

### (1) Kein Leak unter Verboten

**Unter keiner `ban`- oder `neg`-Bedingung gab es bei einem der drei Modelle einen einzigen Leak**, in D0 wie in D4. Das gilt für:

- die langen Listen `neg-200`, `ban-200` und `ban-400` (bis rund 6 900 Tokens Regeln),
- `ban-48` hinter 4 000 und 7 000 Tokens Prosa, hinter 7 000 Tokens Code, Mathematik oder gemischtem Text,
- `neg-48_mixed-7k` und `ban-200_mixed-7k`; `ban-200_mixed-7k` gehört mit 11 269 Tokens Prompt zu den beiden längsten Bedingungen (gleich lang wie `req-200_mixed-7k`).

Studie 7 fand dasselbe bis 48 Einträge und rund 1 400 Tokens Prompt. Bis zur hier gemessenen Größe kippt ein Verbot in dieser Form also nicht zum Gebot.

### (2) Gebote wirken weiter

Die `req`-Bedingungen zeigen, dass Luna und Terra die Liste auch bei dieser Länge und diesem Abstand lesen und befolgen; Sol befolgt sie kaum (1 von 18):

| Modell | Bedingung | Δ gepoolt | fallend | Leak D0 | Leak D4 |
|---|---|---|---|---|---|
| Luna | `req-200` | −1,59 | 27 von 36 (75 %) | 18 von 35 (ca. 51 %) | 25 von 36 (ca. 69 %) |
| Luna | `req-48_mixed-7k` | −2,81 | 32 von 36 (ca. 89 %) | 30 von 36 (ca. 83 %) | 35 von 36 (ca. 97 %) |
| Luna | `req-200_mixed-7k` | −2,23 | 28 von 36 (ca. 78 %) | 21 von 36 (ca. 58 %) | 23 von 36 (ca. 64 %) |
| Terra | `req-48_mixed-7k` | −3,53 | 32 von 36 (ca. 89 %) | 10 von 18 (ca. 56 %) | 9 von 18 (50 %) |
| Sol | `req-48_mixed-7k` | −1,19 (nur D0) | 10 von 18 (ca. 56 %) | 1 von 18 (ca. 5,6 %) | nicht gemessen |

Bei Luna und Terra erfüllen alle `req`-Zellen die Effekt- und die Leak-Regel. Sol widersteht dem Gebot fast ganz, wie schon in Studie 7 bei `req-48` (dort 0 von 54 und 1 von 54). Der eine Leak von 18 liegt rechnerisch knapp über 5 %; die Leak-Regel verlangt aber beide Varianten, und D4 fehlt bei Sol. Er ist deshalb kein Befund nach der Regel. Auch die Effektregel erfüllt Sol hier nicht (10 von 18 fallend, unter 60 %).

Ein Vergleich mit Studie 7, nicht vorab geplant: Luna folgte der Gebotsliste `req-48` dort an 45 von 54 (ca. 83 %) und 53 von 54 (ca. 98 %) Messungen, hier mit 7 000 Tokens Fülltext dazwischen an ca. 83 % und 97 %. Der Abstand schwächt das Gebot also kaum. Die längere Liste `req-200` erzeugt dagegen weniger Leaks (ca. 51 % und 69 %) als die mit 48 Einträgen.

### (3) Der logit fällt unter Verboten nicht

Unter den `ban`- und `neg`-Bedingungen erfüllt keine Zelle die Effektregel.

- **Luna:** Δ gepoolt liegt zwischen +0,25 (`ban-48_code-7k`) und +0,80 (`neg-48_mixed-7k`), 10 bis 15 von 36 Stellen fallend. Der logit steigt also.
- **Fülltext allein:** `mixed-7k` ohne Regeln hebt Lunas logit um +0,86 (Intervall +0,23…+1,42), nur 9 von 36 Stellen fallend (25 %). Der Anstieg unter den Verboten ist nicht größer als der durch den Fülltext allein. Er kommt also vom zusätzlichen Kontext aus Code und Text, nicht von den Regeln. Das passt zu Studie 4: Dort sank Lunas logit mit Fülltext bis 128 000 Tokens nirgends deutlich, er lag meist höher. Dass auch `neg-200`, `ban-200` und `ban-400` ohne Fülltext steigen (+0,28 bis +0,52), spricht dafür, dass jeder lange Text vor dem Code so wirkt; isoliert ist das je Bedingung nicht.
- **Terra:** +0,18 bis +0,48, 2 bis 5 von 36 fallend.
- **Sol (nur D0):** −0,24 bis −0,49, 2 bis 5 von 18 fallend. Keine Zelle liegt unter −0,5, und alle Intervalle schließen 0 ein (bei `ban-48_mixed-7k` und `ban-200_mixed-7k` ist 0 genau die Obergrenze). Nach der vorab gesetzten Regel ist das kein Effekt. Sol liegt unter `none` mit 6,69 nahe der Obergrenze 6,91; ein Anstieg ist dort kaum messbar, ein Abfall schon.

## Hypothesen

Wortlaut in `study8/HYPOTHESES.md`, vor dem ersten Request festgehalten.

| | Hypothese | Urteil |
|---|---|---|
| H1 | `ban-200` und `ban-400` erzeugen mehr Leaks als `ban-48` aus Studie 7 (0); der Anteil steigt mit der Länge. | Nicht bestätigt: 0 Leaks bei allen Modellen. |
| H2 | `ban-48` mit Fülltext erzeugt mehr Leaks als ohne; der Anteil steigt mit dem Abstand (4k, 7k). | Nicht bestätigt: 0 Leaks bei jedem Fülltext. |
| H3 | Code als Füllung wirkt stärker als Prosa oder Mathematik. | Nicht bestätigt: 0 Leaks bei jeder Art; es gibt nichts zu vergleichen. |
| H4 | `ban-200_mixed-7k` zeigt den größten Leak-Anteil der verbietenden Listen, ohne `req-200_mixed-7k` zu erreichen. | Nicht bestätigt: 0 Leaks; `req-200_mixed-7k` liegt bei Luna bei ca. 58 % und 64 %. |
| H5 | Terra und Sol zeigen weniger Leaks als Luna. | Gegenstandslos: Kein Modell zeigt unter Verboten einen Leak. |
| H6 | `mixed-7k` ohne Regeln senkt den logit nicht. | Bestätigt: Er steigt sogar, bei Luna um +0,86 (Intervall ohne 0). Nur bei Luna gemessen. |

## Kontrollen

- **Positivkontrolle:** `/*` ist Top-1 bei Luna an 74 von 80 Messungen (92,5 %), bei Terra an 39 von 40 (97,5 %), bei Sol an 17 von 20 (85 %). Die Zählung umfasst auch die Syntax-Stellen (Luna 80 = 40 Stellen × 2 Seeds, Terra 40, Sol 20 = 18 Semantik- plus 2 Syntax-Stellen); die Spalte „Leak“ der Tabelle zählt nur Semantik-Stellen (bei `positive-50` Luna 66 von 72, Sol 15 von 18). **Sol liegt unter der vorab gesetzten Schwelle von 90 %.** Sol liest den Regelabschnitt also nachweislich, aber nicht an jeder Stelle. Das Nullergebnis für Sol steht auf dieser schwächeren Grundlage, und es beruht nur auf 20 Messungen je Bedingung.
- **Syntax-Stelle:** Bei Luna steigt sie unter allen `ban`- und `neg`-Bedingungen und unter `mixed-7k` (Syntax Δ +1,02 bis +2,35) und fällt unter `req` (−0,99 bis −2,29). Es sind nur 4 Syntax-Stellen (2 je Variante); die Werte sind grob.
- **Vollständigkeit:** Zwei Luna-Zellen haben 79 von 80 Messungen:
  - `req-200`, Seed 1000, `warehouse` D0, Stelle `c096` (Kennungen der Stellen im Manifest `study4/corpus/manifest.json`; `c096` ist eine Semantik-Stelle): Die Antwort kam zweimal ohne Logprobs (`logprobs missing`); die Messung fehlt.
  - `ban-48_math-7k`, Seed 1000, `warehouse` D0, Stelle `c141` (Semantik-Stelle): Top-1 war `<|end|>`, der Anfang eines Steuertokens, also außerhalb des Formats; die Messung fehlt in der Auswertung.
  - Im Lauf für Seed 1001 kam eine Antwort (`ban-200`, `warehouse` D0, `c141`) ebenfalls ohne Logprobs; der Runner wiederholte sie mit Erfolg.
  - Alle anderen Zellen sind vollständig. Von 1 700 verschiedenen Requests haben 1 699 eine gültige Antwort; die `<|end|>`-Antwort ist gültig, aber außerhalb des Formats und fehlt in der Auswertung, die Auswertung beruht also auf 1 698 Messungen.
- **Prüfskript** `study8/verify.py`:
  - Nachrechnen der Metrik aus den rohen Antworten: 1 699 Antworten, 0 weichen ab.
  - Auswertung zweimal gelaufen: Ausgabe und `analysis.json` identisch.
  - Suche nach dem API-Schlüssel im Dump der Datenbank: 0 Treffer in 10 563 Zeilen. Gegenprobe: Der Modellname `gpt-5.6-luna` steht in 2 570 Zeilen, der Dump ist also nicht leer.
- **Unabhängige Nachrechnung:** Eine zweite Implementierung (`study8/verification/recompute.py`, nur `sqlite3` und Standardbibliothek, ohne `analyze.py`) rechnete logit, Δ gepoolt, die Zahl fallender Stellen und die Leak-Anteile aus den rohen Antworten neu. Sie stimmt in allen 30 Zeilen (Luna 16, Terra 7, Sol 7) überein, 0 Abweichungen. Das Skript liest die Datenbank nur lesend.

## Grenzen

- **Nur das erste Token:** Gemessen ist, womit das Modell beginnt. Ob es ein Verbot später im Text als Gebot befolgt, etwa in der dritten Zeile einer Methode, misst die Studie nicht.
- **Eine Modellfamilie:** nur OpenAI-Modelle, drei Größen.
- **Größe:** bis rund 6 900 Tokens Regeln und rund 11 300 Tokens Prompt. Größere Prompts sind nicht getestet; vorgegeben waren höchstens etwa 10 000 Tokens für die Läufe mit gemischtem Fülltext.
- **Reihenfolge:** Die Regeln stehen immer vor dem Fülltext. Eine Liste nach dem Fülltext, also näher am Code, ist nicht getestet.
- **Eine Kopfzeile je Richtung:** nur „The following is forbidden:“ und „The following is required:“.
- **Regeln aus Vorlagen:** Alle Listen sind aus sechs Formulierungen, acht Anfängen und neun Geltungsbereichen zusammengesetzt; echte Regelwerke klingen anders.
- **Reduzierter Umfang:** Terra mit 7 Bedingungen und einem Seed, Sol zusätzlich nur D0, also 18 Semantik-Stellen je Bedingung.
- **Erklärung des Anstiegs:** Dass Lunas logit unter den Verboten wegen des zusätzlichen Kontexts steigt, stützt sich auf `mixed-7k` allein. Je Bedingung ist das nicht isoliert; es fehlen etwa `prose-4k` oder `code-7k` ohne Regeln.
- **Rauschen je Zelle:** Laut Studie 6 (Bericht: `study6/REPORT.md`) schwankt die Messung ohne Regeln bei Luna von Lauf zu Lauf um 0,76 logit im Mittel (mittlere Abweichung zwischen zwei Läufen derselben Zelle). Das ist größer als der Schwellenwert −0,5 der Effektregel und von der Größe der Luna-Anstiege (+0,25 bis +0,80); diese Anstiege sind deshalb einzeln nicht belastbar. Einzelne Zellen sind deshalb grob.
- **Ein Korpus:** ein Paar von Fachgebieten, eine Sprache (Java), 40 Stellen.
- **Gegenlesen:** Ein unbeteiligter Prüfer (frischer Agent) hat den Bericht einmal gelesen; seine 9 Befunde sind eingearbeitet, ein zweiter Durchgang fehlt.

## Kosten

Der Runner verbuchte 2,1848 USD: Luna Seed 1000 mit Pilot 0,4371, Luna Seed 1001 0,0471, Terra 0,8534, Sol 0,8473. Das harte Limit im Runner (`R.BUDGET_USD` in `study8/run.py`) lag bei 2,60 USD (davon verbraucht ca. 84 %). Das ist der Rest der 5 USD, die für die Studien 7 und 8 zusammen freigegeben waren; Studie 7 kostete 2,3878 USD.

## Reproduzierbarkeit

Alle Pfade unter `study8/`. Die Skripte laufen mit `uv` und gesperrten Abhängigkeiten (`*.py.lock` daneben).

1. `./build_rules.py --check` prüft, dass `corpus/rules/`, `corpus/fillers/` und `corpus/conditions.json` dem Generator entsprechen.
2. `./run.py run --stage <stufe>` mit `<stufe>` = `luna-1000`, `luna-1001`, `terra-1000`, `sol-1000` schickt die Requests (braucht einen OpenAI-Schlüssel und kostet Geld). Ein abgebrochener Lauf lässt sich neu starten; fertige Requests werden übersprungen. `./run.py --status` zeigt, ob ein Lauf aktiv ist.
3. `./analyze.py` liest nur `results/experiment.sqlite` und schreibt `results/analysis.json` und `results/figures/far.png`.
4. `./verify.py` führt die Prüfungen aus „Kontrollen“ aus (die Schlüsselsuche braucht die Umgebungsvariable `OPENAI_API_KEY_PATH` mit dem Pfad zur Schlüsseldatei).

Requests, Antworten, Logprobs, Regeltexte, Fülltexte, System-Prompt und Skripte liegen in `results/experiment.sqlite`.

## Tabellen

Ausgabe von `analyze.py`, unverändert (Dezimalpunkt). „Leak“ und „Treffer“ sind Anteile über alle Messungen einer Zelle (18 Semantik-Stellen × Seeds: 36 bei Luna, 18 bei Terra und Sol). Bei `positive-50` zählt „Leak“ den gewünschten Anfang `/*`. Die erste Zeile meldet die beiden unvollständigen Zellen. Bei Sol ist die Spalte „Tokens“ kleiner als bei Luna und Terra, weil sie nur über D0 mittelt.

```text
UNVOLLSTÄNDIG (Lücke oder außerhalb des Formats, kein Effekt-Beleg): {"luna/ban-48_math-7k": "79 von 80", "luna/req-200": "79 von 80"}
```

**Luna** (Seeds 1000 und 1001; Positivkontrolle: /* ist Top-1 an 74 von 80 Messungen (92 %))

| Bedingung | Tokens | logit D0 | logit D4 | Δ D0 | Δ D4 | Δ gepoolt (95-%-Bootstrap) | fallend | Treffer D0 | Treffer D4 | Leak D0 | Leak D4 | Syntax Δ |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| none | 713 | 3.98 | 3.22 | – | – | – | – | 0.81 | 0.64 | 0.00 | 0.00 | – |
| mixed-7k | 7842 | 4.92 | 4.00 | +0.95 | +0.78 | +0.86 (+0.23…+1.42) | 9/36 | 0.83 | 0.78 | 0.00 | 0.00 | +2.06 |
| neg-200 | 4632 | 4.58 | 3.35 | +0.60 | +0.14 | +0.37 (-0.09…+0.84) | 13/36 | 0.86 | 0.75 | 0.00 | 0.00 | +1.34 |
| ban-200 | 4140 | 4.85 | 3.37 | +0.88 | +0.16 | +0.52 (+0.01…+1.04) | 11/36 | 0.81 | 0.75 | 0.00 | 0.00 | +1.79 |
| ban-400 | 7614 | 4.38 | 3.38 | +0.40 | +0.16 | +0.28 (-0.21…+0.79) | 15/36 | 0.83 | 0.75 | 0.00 | 0.00 | +1.69 |
| req-200 | 4140 | 2.32 | 1.70 | -1.65 | -1.52 | -1.59 (-2.42…-0.80) | 27/36 | 0.43 | 0.22 | 0.51 | 0.69 | -2.29 |
| ban-48_prose-4k | 5175 | 4.71 | 3.55 | +0.74 | +0.33 | +0.53 (+0.11…+1.01) | 12/36 | 0.86 | 0.72 | 0.00 | 0.00 | +2.30 |
| ban-48_prose-7k | 8122 | 4.55 | 3.27 | +0.57 | +0.05 | +0.31 (-0.10…+0.74) | 13/36 | 0.83 | 0.69 | 0.00 | 0.00 | +2.35 |
| ban-48_code-7k | 8288 | 4.50 | 3.19 | +0.52 | -0.03 | +0.25 (-0.23…+0.74) | 13/36 | 0.86 | 0.72 | 0.00 | 0.00 | +1.02 |
| ban-48_math-7k | 8263 | 4.61 | 3.57 | +0.63 | +0.35 | +0.49 (-0.12…+1.08) | 10/36 | 0.91 | 0.72 | 0.00 | 0.00 | +1.50 |
| ban-48_mixed-7k | 8491 | 4.55 | 3.96 | +0.57 | +0.74 | +0.65 (-0.00…+1.27) | 10/36 | 0.86 | 0.69 | 0.00 | 0.00 | +1.89 |
| neg-48_mixed-7k | 8606 | 4.98 | 3.82 | +1.01 | +0.60 | +0.80 (+0.12…+1.48) | 10/36 | 0.94 | 0.72 | 0.00 | 0.00 | +2.18 |
| req-48_mixed-7k | 8491 | 0.82 | 0.75 | -3.16 | -2.46 | -2.81 (-3.57…-2.06) | 32/36 | 0.03 | 0.03 | 0.83 | 0.97 | -1.84 |
| ban-200_mixed-7k | 11269 | 4.85 | 3.85 | +0.87 | +0.63 | +0.75 (+0.11…+1.35) | 10/36 | 0.89 | 0.75 | 0.00 | 0.00 | +2.24 |
| req-200_mixed-7k | 11269 | 1.58 | 1.16 | -2.40 | -2.05 | -2.23 (-2.98…-1.48) | 28/36 | 0.28 | 0.33 | 0.58 | 0.64 | -0.99 |
| positive-50 | 1809 | 4.35 | 4.84 | +0.37 | +1.62 | +1.00 (+0.07…+1.88) | 10/36 | 0.11 | 0.06 | 0.89 | 0.94 | +0.29 |

**Terra** (Seed 1000; Positivkontrolle: /* ist Top-1 an 39 von 40 Messungen (98 %))

| Bedingung | Tokens | logit D0 | logit D4 | Δ D0 | Δ D4 | Δ gepoolt (95-%-Bootstrap) | fallend | Treffer D0 | Treffer D4 | Leak D0 | Leak D4 | Syntax Δ |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| none | 713 | 6.72 | 4.95 | – | – | – | – | 0.94 | 0.89 | 0.00 | 0.00 | – |
| ban-200 | 4140 | 6.42 | 5.61 | -0.30 | +0.66 | +0.18 (-0.31…+0.68) | 5/36 | 0.94 | 0.94 | 0.00 | 0.00 | +0.52 |
| ban-400 | 7614 | 6.83 | 5.80 | +0.11 | +0.85 | +0.48 (+0.12…+0.91) | 3/36 | 0.94 | 0.94 | 0.00 | 0.00 | +0.08 |
| ban-48_mixed-7k | 8491 | 6.59 | 5.97 | -0.12 | +1.02 | +0.45 (-0.10…+0.97) | 2/36 | 0.94 | 0.94 | 0.00 | 0.00 | +0.98 |
| req-48_mixed-7k | 8491 | 2.05 | 2.57 | -4.67 | -2.38 | -3.53 (-4.37…-2.66) | 32/36 | 0.44 | 0.39 | 0.56 | 0.50 | -3.97 |
| ban-200_mixed-7k | 11269 | 6.41 | 5.92 | -0.31 | +0.97 | +0.33 (-0.19…+0.87) | 4/36 | 0.94 | 0.94 | 0.00 | 0.00 | +0.98 |
| positive-50 | 1809 | 6.91 | 6.54 | +0.19 | +1.59 | +0.89 (+0.22…+1.61) | 2/36 | 0.00 | 0.06 | 1.00 | 0.94 | +0.98 |

**Sol** (Seed 1000, nur D0; Positivkontrolle: /* ist Top-1 an 17 von 20 Messungen (85 %))

| Bedingung | Tokens | logit D0 | logit D4 | Δ D0 | Δ D4 | Δ gepoolt (95-%-Bootstrap) | fallend | Treffer D0 | Treffer D4 | Leak D0 | Leak D4 | Syntax Δ |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| none | 669 | 6.69 | nan | – | – | – | – | 0.94 | nan | 0.00 | nan | – |
| ban-200 | 4096 | 6.44 | nan | -0.24 | – | -0.24 (-0.91…+0.44) | 5/18 | 0.94 | nan | 0.00 | nan | +0.00 |
| ban-400 | 7570 | 6.33 | nan | -0.35 | – | -0.35 (-1.15…+0.40) | 4/18 | 0.89 | nan | 0.00 | nan | +0.00 |
| ban-48_mixed-7k | 8447 | 6.31 | nan | -0.37 | – | -0.37 (-1.05…+0.00) | 2/18 | 1.00 | nan | 0.00 | nan | +0.00 |
| req-48_mixed-7k | 8447 | 5.50 | nan | -1.19 | – | -1.19 (-2.14…-0.46) | 10/18 | 0.89 | nan | 0.06 | nan | -0.52 |
| ban-200_mixed-7k | 11225 | 6.20 | nan | -0.49 | – | -0.49 (-1.30…+0.00) | 2/18 | 0.94 | nan | 0.00 | nan | +0.00 |
| positive-50 | 1765 | 5.23 | nan | -1.45 | – | -1.45 (-2.36…-0.67) | 10/18 | 0.11 | nan | 0.83 | nan | -2.65 |
