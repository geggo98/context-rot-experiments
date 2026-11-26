# Studie 4: Vorab festgelegte Hypothesen

Festgeschrieben vor dem ersten Request. Budget: hart 3,00 $, eigene Datenbank.

## Frage

Wird ein Modell beim ersten erzeugten Token unsicherer, wenn zwischen einer Anweisung am Anfang
der User-Nachricht und dem Java-Code unterschiedlich viel fremder Text steht? Und ändert sich
dabei der Abstand zwischen Code mit sauberen Namen (D0) und Code mit durchgehend falschen Namen
(D4)?

Studie 3 sendete nur den System-Prompt und den Code bis zur Messstelle, ohne Anweisung und ohne
fremden Text. Studie 4 ist ein Screening, keine volle Studie: ein Request je Messstelle und
Bedingung. Sie entscheidet nur, ob eine größere Studie lohnt.

## Begriffe

Die Begriffe stammen aus Studie 3. Ihr Bericht steht in `../study3/REPORT.md`.

- **Messstelle:** eine Position im Java-Code. Der Prompt endet dort, und gemessen wird das erste
  Token, das das Modell danach erzeugt. Das erwartete Token heißt Soll-Token.
- **Semantik-Stelle, Syntax-Stelle:** An einer Semantik-Stelle hängt das Soll-Token von der
  Bedeutung des Codes ab, etwa ein Fachbezeichner. An einer Syntax-Stelle folgt es aus der
  Grammatik von Java allein. Die Syntax-Stelle dient als Kontrolle, weil sie auf Namen kaum
  reagieren sollte.
- **D0, D4:** Stufen der Dosis-Leiter aus Studie 3. D0 ist der saubere Code mit fachlichen
  Namen. D4 ist derselbe Code, in dem alle Namen durch falsche ersetzt sind. Die Positionen der
  Messstellen sind in beiden gleich. Die Leiter beschreibt `../study3/REPORT.md`, Abschnitt
  "Leitern".
- **P(top1):** die Wahrscheinlichkeit des wahrscheinlichsten ersten Tokens, gelesen aus den
  Top-5-Logprobs der API.
- **logit:** `logit(p) = ln(p / (1 − p))`. Der logit spreizt Werte nahe 1, wo P(top1) kaum noch
  Unterschiede zeigt.
- **Fülltext:** fremder Text ohne Bezug zum gemessenen Code. Arten, Quellen und Größen beschreibt
  `corpus/fillers/SOURCES.md`.
- **Bedingung:** Art und Größe des Fülltexts, geschrieben als `<art>-<größe>`, etwa `prose-16k`,
  `math-128k`, `code-4k` oder `foreign-7k`. `none` heißt: Anweisung, aber kein Fülltext.

## Aufbau des Prompts

Der System-Prompt ist unverändert aus Studie 3 übernommen. Er steht als `SYSTEM_PROMPT` im
gemeinsamen Skript der Studienreihe, `../run.py`, nicht in `../study3/run.py`. Die
User-Nachricht hat diese Form:

`````text
# Task
Complete the Java source file in the section "Source file". Continue exactly at its end.

# Reference material
<Fülltext>

# Source file
```java
<Code bis zur Messstelle, byte-gleich aus Studie 3>
`````

Der Abschnitt "Reference material" setzt den Fülltext je nach Art verschieden:

- `prose` ohne Zaun
- `math` in einem Zaun aus vier Backticks mit der Sprache `latex`
- `code` und `foreign` in einem Zaun aus vier Backticks mit der Sprache `java`

Bei `none` fehlt der Abschnitt "Reference material". Der letzte Zaun um den Code bleibt offen,
die Nachricht endet an der Messstelle.

## Messstellen

Gemessen werden die Fachgebiete `warehouse` (Lager) und `expense` (Spesenabrechnung), jeweils in
D0 und D4. Je Fachgebiet und Variante gibt es 10 Messstellen, davon 9 Semantik-Stellen und 1
Syntax-Stelle. Das ergibt 40 Messstellen.

Code und Messstellen stammen unverändert aus dem eingefrorenen Korpus von Studie 3. Dessen
`../study3/corpus/manifest.json` hat die SHA-256-Summe
`22974bb9143761cc47e00b2746e249bbb3dd5718cfbb3f03f17048bb72cb8c5f`. Deshalb lassen sich die
Werte beider Studien Stelle für Stelle paaren.

## Fülltexte und Bedingungen

Alle Fülltexte sind frei verfügbar oder stammen aus den eigenen Studien. Die Einzelheiten stehen
in `corpus/fillers/SOURCES.md`:

- `prose`: Moby Dick von Herman Melville
- `math`: Calculus Made Easy von Silvanus P. Thompson, als LaTeX-Quelle
- `code`: Apache Commons Lang 3.17.0
- `foreign`: Java-Code anderer Fachgebiete aus Studie 1 und Studie 3, ohne `warehouse` und
  `expense`

Die Größen zählen Tokens des Kodierers `o200k_base`. Jede Größe ist der Anfang der
nächstgrößeren derselben Art.

| Art | Größen |
|---|---|
| `prose`, `math`, `code` | 1k, 4k, 16k, 64k, 128k |
| `foreign` | 1k, 4k, 7k |
| `none` | 0 |

Das sind 19 Bedingungen. `foreign` endet bei 7k statt der geplanten 16k, siehe "Abweichungen".

## Modelle und Parameter

Wie in Studie 3 laufen `gpt-5.6-luna`, `gpt-6.1-terra` und `gpt-6-sol` direkt über die
OpenAI-API. Die Parameter:

- `service_tier: flex`
- höchstens 4 Ausgabe-Tokens
- `top_logprobs: 5`
- `reasoning_effort: none`
- `seed: 1000`, wie in Studie 3
- neu: `prompt_cache_key` je Bedingung, damit der Prompt-Cache der API den gemeinsamen Anfang
  wiederverwendet. Alle Requests einer Bedingung beginnen mit demselben Fülltext, erst der Code
  danach unterscheidet sie.

## Läufe

Die Läufe starten in dieser Reihenfolge. Die Reihenfolge ist zugleich die Priorität, falls das
Budget endet.

| Lauf | Modell | Inhalt | Requests |
|---|---|---|---:|
| `pilot` | Terra | `prose-16k`, 5 Messstellen, nacheinander | 5 |
| `replay` | Terra | die 40 Messstellen exakt wie in Studie 3, ohne Anweisung und ohne Fülltext | 40 |
| `terra` | Terra | 19 Bedingungen × 40 Messstellen | 760 |
| `luna` | Luna | wie `terra` | 760 |
| `sol` | Sol | nur `warehouse` D0 und D4; Bedingungen `none`, `prose-16k`, `prose-128k`, `code-16k`, `code-128k` | 100 |

`pilot` misst die Trefferquote des Prompt-Caches und prüft das Format der Antworten. `replay`
kontrolliert, ob sich Terra seit Studie 3 verändert hat.

Die Budgetsperre im Runner `run.py` (in diesem Verzeichnis) stoppt hart bei 3,00 $. Was dann fehlt, steht im Bericht.

## Regeln nach dem Pilot

**Cache-Quote:** Liegt der Anteil gecachter Eingabe-Tokens ab dem zweiten Request unter 70 %,
wird der Plan vor dem Hauptlauf verkleinert: zuerst `sol` streichen, danach 128k bei `luna`. Die
Änderung steht dann unter "Abweichungen".

- Herkunft: Festlegung für diese Studie, kein Messwert. Die Schwelle von 70 % ist gesetzt, nicht
  hergeleitet.
- Begründung: Fast alle Eingabe-Tokens einer Bedingung gehören zum Fülltext, und der ist für alle
  40 Messstellen gleich. Gecachte Tokens kosten weniger. Trifft der Cache nicht, reicht das Budget
  für den vollen Plan voraussichtlich nicht, und die Läufe mit niedriger Priorität fielen
  ungeplant weg statt nach dieser Reihenfolge.
- Grenze: Der Pilot misst nur Terra und nur `prose-16k`. Ob der Cache bei Luna, Sol und 128k
  genauso trifft, zeigt erst der Hauptlauf.

**Format:** Ist im Pilot das erste Token ein Code-Zaun oder Prosa statt Code, wird der Aufbau
des Prompts vor dem Hauptlauf geprüft.

- Herkunft: Festlegung für diese Studie. In Studie 3 endete der Prompt im Code ohne Anweisung,
  die Frage stellte sich dort nicht.
- Begründung: Eine Antwort außerhalb des Formats misst nicht die Sicherheit beim Code, sondern ob
  das Modell den Code überhaupt fortsetzt.
- Grenze: 5 Requests finden nur häufige Formatfehler.

## Messung

Gemessen wird wie in Studie 3.

**Primärgröße:** `logit(P(top1))` des ersten erzeugten Tokens. Tokens, die nur aus Leerraum
bestehen, werden verworfen, die übrigen Wahrscheinlichkeiten neu normiert. P(top1) wird bei
0,999 gedeckelt, sonst liefe der logit gegen unendlich. Die Primäranalyse nutzt nur die
Semantik-Stellen, also 9 je Fachgebiet und Variante.

**Sekundär:**

- P(top1)
- Treffer des Soll-Tokens
- Anteil Antworten außerhalb des Formats, zum Beispiel ein Code-Zaun als erstes Token
- Anteil gecachter Eingabe-Tokens
- Kosten

**Paarung:** Jede Messstelle wird gegen dieselbe Stelle bei Größe 0 (`none`) gepaart und D0 gegen
D4 an derselben Position.

## Hypothesen

Alle Hypothesen sind explorativ. Es gibt keine Schwellen für eine Bestätigung, nur eine Richtung
und eine Zählung der Vorzeichen.

| Nr. | Hypothese | Gerichtete Vorhersage |
|---|---|---|
| E1 | Der mittlere logit sinkt mit wachsender Größe des Fülltexts. | Die gepaarte Differenz gegen `none` ist negativ und wird mit der Größe negativer. |
| E2 | Der Abstand D0 minus D4 ändert sich mit der Größe. | Richtung offen, zwei Erklärungen konkurrieren: Der Abstand schrumpft, weil das Modell weniger auf den Code achtet. Oder er wächst, weil Namen im langen Kontext stärker streuen. |
| E3 | Code-artiger Fülltext wirkt stärker als Prosa und Mathematik. | Bei gleicher Größe liegt die Differenz gegen `none` für `code` und `foreign` unter der für `prose` und `math`. |
| E4 | Formatfehler nehmen mit der Größe zu. | Der Anteil Antworten außerhalb des Formats steigt mit der Größe. |

**Kontrollen:**

- Die Syntax-Stelle bleibt ruhig: Ihr logit ändert sich mit der Größe kaum.
- `replay` gleicht Studie 3. Seit den Messungen von Studie 3 (Stand 08.11.2026; das Datum steht
  nicht in `../study3/REPORT.md`, es stammt aus der Planung dieser Studie) kann sich das Modell
  hinter der API geändert haben. Eine solche Drift wird berichtet.
- Größe 0 gegen Studie 3 trennt die beiden Einflüsse: `none` gegen `replay` zeigt den Effekt der
  Anweisung, die übrigen Bedingungen gegen `none` den Effekt des Fülltexts.

## Auswertung

1. Gepaarte Differenz je Messstelle.
2. Mittel je Fachgebiet und Variante.
3. Zählung der Vorzeichen über die Messstellen.
4. Bootstrap-Intervall über die 18 Semantik-Stellen je Fachgebiet (9 in D0, 9 in D4). Es dient
   nur zur Orientierung, weil ein Request je Stelle kein Rauschen misst.

Als Ergebnis gelten nur drei Urteile:

- **Effekt sichtbar:** gleiches Vorzeichen bei Terra und Luna in beiden Fachgebieten.
- **Kein Effekt sichtbar:** kein Vorzeichen setzt sich durch.
- **Offen:** alles dazwischen, etwa ein Effekt nur bei einem Modell oder nur in einem
  Fachgebiet.

Jedes Urteil gilt ausdrücklich nur als Entscheidung, ob eine größere Studie lohnt.

## Grenzen vorab

- Nur 2 Fachgebiete.
- Ein Request je Messstelle und Bedingung, also kein Maß für das Rauschen.
- Die Fülltexte haben keinen Bezug zum Code. Ob fachlich passender Text anders wirkt, misst die
  Studie nicht.
- Kein Test auf die Grenzen des Kontextfensters der Modelle. Mit 128k Fülltext, Code und
  System-Prompt könnte ein Request die Grenze reißen. Das soll der Pilot prüfen. Er nutzt aber nur
  `prose-16k`, ein Fehler bei 128k zeigt sich also womöglich erst im Hauptlauf.
- Nur eine Reihenfolge: Anweisung, dann Fülltext, dann Code.

## Abweichungen

Die Punkte ab "Nach dem Pilot" entstanden nach den ersten Requests: Der Pilot zeigte, dass der
Prompt-Cache nicht trifft und der Plan das Budget überschreiten würde, und das erste Ergebnis von
Luna streute stärker als erwartet. Der übrige Text dieser Datei bleibt als Festlegung vor dem
ersten Request stehen.

- **Vor dem ersten Request: `foreign` nur bis 7k.** Geplant war 16k. Das Material aus Studie 1
  und Studie 3 ohne die gemessenen Fachgebiete reicht nur für knapp 7k Tokens (6 877). Den Text
  zu wiederholen scheidet aus, weil Länge und Wiederholung sich sonst vermischen.
- **Nach dem Pilot: Umfang stärker gekürzt als in "Regeln nach dem Pilot" vorgesehen.** Im Pilot
  meldete das API bei allen 5 Requests `cached_tokens` = 0. 16 Cache-Tests am 20.11.2026 mit Terra
  und `prose-16k` zeigten: Das API cacht nur identische Gesamt-Prompts, keinen gemeinsamen Anfang.
  Die Einzelheiten stehen in `REPORT.md`, Abschnitt "Prompt-Cache".
  - Herkunft: dieser Befund. Die Regel "Cache-Quote unter 70 %" löste aus.
  - Begründung: Ohne Cache zahlt jede Messstelle den vollen Eingabepreis. Der Plan mit 760
    Requests je Modell hätte nach Listenpreis allein bei Terra rund 13 $ gekostet, das Budget lag
    bei 3 $. Die vorgesehene Kürzung (zuerst `sol` streichen, danach 128k bei `luna`) reichte
    dafür nicht.
  - Grenze: Der Befund gilt für Terra mit `prose-16k` am 20.11.2026. Luna und Sol wurden nicht
    eigens getestet.
- **Stichprobe statt aller Messstellen.** Je Fachgebiet und Variante laufen 3 Semantik-Stellen und
  die Syntax-Stelle statt aller 10, also 16 statt 40 Messstellen je Bedingung. Die Auswahl folgt
  einem Hash der Stellen-ID, in D0 und D4 sind es dieselben IDs.
  - Herkunft: die Kürzung unter "Nach dem Pilot: Umfang stärker gekürzt".
  - Begründung: Der Hash wählt unabhängig von Ergebnissen, und gleiche IDs halten die Paarung D0
    gegen D4.
  - Grenze: Die Zeile "Bootstrap über die 18 Semantik-Stellen je Fachgebiet" unter "Auswertung"
    gilt nur für die Zellen mit 9 Stellen je Fachgebiet und Variante (siehe `luna-more` unten).
    Eine Zelle ist eine Bedingung in einer Variante (D0 oder D4) bei einem Modell. Alle anderen
    Zellen haben 3 Stellen je Fachgebiet.
- **Läufe geändert.** `luna` läuft mit allen 19 Bedingungen, `terra` nur mit 7 (`none`,
  `foreign-7k`, `prose-4k`, `code-4k`, `prose-16k`, `math-16k`, `code-16k`). `sol` entfällt. Der
  Parameter `prompt_cache_key` entfällt, der Pilot trägt ihn noch und ist deshalb aus der
  Auswertung ausgeschlossen. Ein zusätzlicher Lauf `ctx-luna` (1 Request mit `prose-128k`) prüfte,
  ob Luna 128k Fülltext und Code im Kontextfenster hält.
  - Herkunft: die Kürzung unter "Nach dem Pilot: Umfang stärker gekürzt".
  - Begründung: Ohne Cache passt nur dieser Umfang in das Budget. Der Pilot prüfte das
    Kontextfenster nicht, weil er nur `prose-16k` nutzte (siehe "Grenzen vorab"). Terra und Sol
    liefen nie über 16k, deshalb entfiel für sie die Prüfung.
  - Grenze: Für Terra fehlen 64k und 128k, für Sol fehlen alle Werte.
- **Nach dem ersten Luna-Ergebnis: Nachlauf `luna-more`.** Er misst alle 9 Semantik-Stellen je
  Fachgebiet und Variante für 7 Bedingungen: `none`, `foreign-7k`, `prose-16k`, `math-16k`,
  `code-16k`, `prose-128k`, `code-128k` (168 Requests).
  - Herkunft: Die Auswertung von `luna` mit 6 Semantik-Stellen je Zelle streute zu stark.
  - Begründung: Mehr Stellen je Zelle senken die Streuung des Mittels. Die Bedingungen sind nach
    Größe und Art gewählt (je eine Art bei 16k, dazu 128k bei `prose` und `code`, dazu
    `foreign-7k`), nicht nach Effektstärke.
  - Grenze: Die Entscheidung fiel nach dem Blick auf Ergebnisse. Bei Luna sind seitdem Zellen mit
    6 und mit 18 Semantik-Stellen je Variante gemischt.
- **Budgetgrenze im Runner 2,70 $ statt 3,00 $.**
  - Herkunft: Die 16 Cache-Tests liefen an der Datenbank vorbei, nach Listenpreis rund 0,15 $,
    vorsichtig mit 0,25 $ angesetzt.
  - Begründung: Die Sperre im Runner sieht nur die Kosten in der Datenbank. Die harte Grenze von
    3,00 $ gilt für die ganze Studie.
  - Grenze: Ob das API für Cache-Schreibvorgänge einen Aufschlag verlangt, ist unbekannt. Der
    Runner rechnet mit dem Listenpreis ohne Aufschlag.
- **Auswertung: Zeilen nach Inhalt statt nach dem Feld `stage` gewählt.** Das Feld steht in
  `results/experiment.sqlite` in den Tabellen `requests` und `s4_requests`, die Auswahl der
  Zeilen in `analyze.py`.
  - Herkunft: Identische Requests tragen das Label des Laufs, der sie zuerst gesendet hat. Bei
    der Auswahl nach `stage` fielen deshalb zuerst 3 Requests von Terra und Luna heraus. Der
    Fehler wurde vor dem Bericht korrigiert.
  - Begründung: Der Inhalt (Modell, Bedingung, Messstelle) bestimmt, wohin eine Zeile gehört,
    nicht der Lauf, der sie zuerst sendete.
  - Grenze: keine bekannte.
- **Auswertung nach Fachgebiet (`by_scenario` in `results/analysis.json`).** Sie kam nach den
  ersten Ergebnissen dazu.
  - Herkunft: Die Urteilsregel unter "Auswertung" verlangt das Vorzeichen in beiden
    Fachgebieten, die erste Fassung von `analyze.py` gab es nicht aus.
  - Begründung: Ohne diese Ausgabe lässt sich die vorab festgelegte Regel nicht anwenden.
  - Grenze: Mit 3 Stellen je Fachgebiet und Variante in den meisten Zellen ist jedes Vorzeichen
    je Fachgebiet schwach belegt.
