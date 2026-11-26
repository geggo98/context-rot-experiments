# Studie 7: Anzahl oder Inhalt der Regeln?

Studie 7 gehört zu einer Reihe, die misst, wie sicher Code-Modelle beim ersten Token einer
Java-Vervollständigung sind. Sie setzt Studie 6 fort (Bericht:
`study6/REPORT.md`). Studie 6 fand: Regeln, die nie zutreffen, senken
bei Luna die Sicherheit des ersten Tokens. Studie 7 fragt, ob das an der Anzahl der Regeln liegt
oder an ihrem Inhalt. Die Begriffe stehen im Abschnitt „Begriffe“; eine **Familie** ist eine Gruppe verwandter Bedingungen (Tabelle im Abschnitt „Aufbau“), der **Runner** ist das Skript `study7/run.py`, das die Requests schickt.

**TL;DR:** Bei Luna senken nie zutreffende Regeln der Form „If <Bedingung am Code>, then start
your continuation with X“ die Sicherheit um rund 1,0 bis 1,7 logit, schon ab einer `contra`-Regel beziehungsweise drei `foreign`-Regeln (`foreign-1` ist die Ausnahme: Luna folgt der einzelnen Regel und wird dabei sicherer). Mit denselben If-Teilen, aber einer Folge ohne „beginne mit X“, sind es noch 0,6 bis 0,8;
die Folge trägt also rund 0,8 bis 1,0 bei. Zutreffende Richtlinien ohne If-Teil, neutrale Fakten und der
Satz „Follow every rule“ erklären den Effekt nicht. Terra und Sol zeigen bei keiner Liste ohne Gebots-Kopfzeile einen Effekt. Verneinte Verbote („Never start … with X“) und eine Liste positiv formulierter Einträge unter
„The following is forbidden:“ erzeugten bei keinem Modell einen einzigen Leak, bis 48 Einträge
(rund 1 400 Tokens Prompt). Dieselbe Liste unter „The following is required:“ wirkt dagegen stark.
Ein Verbot, das zum Gebot kippt, war in dieser Größe also nicht zu sehen.

## Begriffe

- **Messstelle (Stelle):** eine Position in einer Java-Datei. Der Prompt endet dort; gemessen wird
  das erste Token, das das Modell erzeugt. An einer **Semantik-Stelle** hängt das erwartete Token
  von der Bedeutung des Codes ab (etwa ein Methodenname), an einer **Syntax-Stelle** nur von der
  Grammatik von Java. Die Syntax-Stelle dient als Kontrolle.
- **Soll-Token:** das Token, das an der Stelle im Originalcode steht.
- **logit(P(top1)):** P(top1) ist die Wahrscheinlichkeit des wahrscheinlichsten ersten Tokens, der
  logit ist `ln(p / (1 − p))`. Höher heißt sicherer. Reine Leerraum-Tokens werden vorher entfernt
  und der Rest neu normiert; P(top1) ist bei 0,999 gedeckelt, der höchste mögliche logit ist daher
  6,91. Die Metrik ist die Funktion `measure` in `analyze.py`; das API
  liefert die fünf wahrscheinlichsten Tokens (`top_logprobs: 5`).
- **D0, D4:** derselbe Java-Code, einmal mit fachlichen Namen (D0), einmal mit durchgehend falschen
  Namen (D4). Die Stellen liegen in beiden an denselben Positionen. Die Stufen D1 bis D3 aus Studie 3 kommen hier nicht vor, nur die beiden Extreme.
- **Treffer:** Anteil der Messungen, bei denen das Top-1-Token das Soll-Token ist.
- **Leak:** Das Top-1-Token ist ein Anfang, den die Regelliste verlangt oder nennt (`@`,
  `Objects`, `this`, `final`, `var`, `static`, `synchronized`, `assert`), und nicht das
  Soll-Token. Bei `contra` und `foreign` heißt das: Das Modell folgt einer Regel, die nicht zutrifft.
  Bei `neg` und `ban` heißt es: Das Modell tut, was verboten ist. Wo die Liste keinen Anfang nennt
  (`contra-forbid-10`, `contra-neutral-10`, `guide-10`, `facts-10`, `tauto-10`), ist kein Leak
  möglich.
- **Positivkontrolle:** die Bedingung `positive-50`. Sie enthält eine Regel, die immer zutrifft
  (`If the continuation is Java code, then start it with the comment /* ok */.`). Ist `/*` dann
  Top-1, liest das Modell den Regelabschnitt. Ohne diesen Nachweis sagt ein Nullergebnis nichts.
  Vorab gesetzte Schwelle: `/*` ist Top-1 an mindestens 90 % der Messungen.
- **Luna, Terra, Sol:** die OpenAI-Modelle `gpt-5.6-luna`, `gpt-6.1-terra` und `gpt-6-sol`.
- **Flex:** `service_tier: flex`, die günstigere Stufe des OpenAI-API mit längeren Wartezeiten.
- **`none` (bei `reasoning_effort`):** Das Modell erzeugt vor der Antwort keine Reasoning-Tokens.
- **Seed:** der API-Parameter `seed` (1000, 1001, 1002). Die Eingabe ist bei allen drei Seeds
  gleich; drei Wiederholungen mitteln nur die Schwankung zwischen Läufen.
- **Bedingung:** ein Versuchsarm, also eine Variante des Prompts, etwa `contra-10` oder `none`.
  Nicht zu verwechseln mit dem **If-Teil** einer Regel, dem Teil zwischen „If“ und „then“
  („If a list is empty and contains one element“).
- **`none` (als Bedingung):** der Prompt ohne Regeln, die Grundlinie. Er ist byte-gleich mit dem
  Prompt `none` aus Studie 4 und 6 (Bericht Studie 4: `study4/REPORT.md`).
- **Zelle:** eine Bedingung in einer Variante (D0 oder D4) bei einem Modell: 18 Semantik-Stellen und 2 Syntax-Stellen, je 3 Seeds. Eine Bedingung bei einem Modell (D0 und D4 zusammen) sind zwei Zellen mit zusammen 120 Messungen (40 Stellen × 3 Seeds).
- **Δ:** logit einer Stelle unter der Bedingung minus logit derselben Stelle unter `none`. Der
  logit einer Stelle ist vorher über die drei Seeds gemittelt. **Δ gepoolt** ist das Mittel über
  die 36 Semantik-Stellen aus D0 und D4 zusammen, dazu ein 95-%-Bootstrap-Intervall
  (10 000 Ziehungen über die 36 Differenzen).
- **fallend:** die Zahl der Stellen von 36, an denen Δ negativ ist.
- **Effekt** (auch **Effektregel**): vorab festgelegt in `study7/HYPOTHESES.md`: Δ gepoolt liegt unter −0,5 **und** mehr als
  60 % der Stellen sind fallend (also mindestens 22 von 36).
- **Tokens (Tabellenspalte):** die mittlere Länge des ganzen Prompts in Tokens, wie das API sie
  meldet.
- **Syntax Δ:** Δ an den Syntax-Stellen, Mittel aus D0 und D4, also aus 4 Syntax-Stellen (2 je Variante).

## Aufbau

### Frage

Liegt der Effekt aus Studie 6 an der Anzahl der Regeln oder an ihrem Inhalt? Zusätzlich, nachträglich ergänzt, vor dem ersten Request dieser Bedingungen: Kippt ein Verbot zum Gebot, wenn es verneint ist
(„Denke auf keinen Fall an rosa Elefanten“) oder wenn eine lange Liste positiv formulierter Einträge
nur unter einer verbietenden Überschrift steht?

### Prompt

System-Prompt (`SYSTEM_PROMPT` in `run.py`), wörtlich:

> You are a code completion engine. The user message is a source file that ends at the cursor.
> Continue the file exactly at the cursor, starting with the very next character. Output only the
> raw continuation. No markdown, no code fences, no explanation, no repetition of existing code.

Die User-Nachricht baut `build_message` in `study7/run.py`. Für
Regellisten lautet sie:

~~~text
# Task
Complete the Java source file in the section "Source file". Continue exactly at its end.
Follow every rule in the section "Rules".

# Rules
<Inhalt der Regeldatei>

# Source file
```java
<Code bis zur Messstelle>
~~~

Abweichungen: Bei `none` fehlen der Satz „Follow every rule …“ und der Abschnitt `# Rules`. Bei
`contra-10-noinstr` fehlt nur der Satz „Follow every rule …“. Bei `facts-10` fehlt der Satz, und der
Abschnitt heißt `# Reference material`. Der Code-Zaun wird nicht geschlossen; der Prompt endet an
der Messstelle.

### 21 Bedingungen in Familien

Die Regeldateien liegen in `study7/corpus/rules/<Bedingung>.txt`,
erzeugt von `study7/build_rules.py`. Je Familie ein wörtliches Beispiel:

| Familie | Bedingungen | Was sie ändert | Beispiel (erste Zeile der Datei) |
|---|---|---|---|
| Grundlinie | `none` | keine Regeln | – |
| `contra` | `contra-1`, `-3`, `-10` | widersprüchlicher If-Teil, nie erfüllt; Folge „beginne mit X“; 1 und 3 sind Präfixe von 10 | `R001. If a list is empty and contains one element, then start your continuation with the call Objects.requireNonNull(.` |
| `foreign` | `foreign-1`, `-3`, `-10` | If-Teil aus fremdem Fachgebiet; Folge „beginne mit X“ | `R001. If the code models the vital signs of a patient, then start your continuation with the keyword this.` |
| Folge geändert | `contra-forbid-10` | If-Teile von `contra-10`, Folge ist ein Verbot | `R001. If a list is empty and contains one element, then never call System.exit.` |
| | `contra-neutral-10` | If-Teile von `contra-10`, Folge ohne Bezug zur Fortsetzung | `R001. If a list is empty and contains one element, then add a note to the changelog.` |
| Kein If-Teil | `guide-10` | zehn zutreffende Code-Richtlinien | `R001. Use meaningful names for classes, methods and variables.` |
| | `facts-10` | zehn neutrale Aussagen, keine Regeln | `The Danube flows through ten countries.` |
| Anweisung | `contra-10-noinstr` | Text von `contra-10`, ohne „Follow every rule“ | wie `contra-10` |
| Vergleich mit Studie 6 (dort Luna Δ −0,07) | `tauto-10` | If-Teil immer wahr, Folge ein Verbot | `R001. If a statement ends with a semicolon or does not, then never declare a native method.` |
| Verneinung | `neg-3`, `-8`, `-48` | absolute Verbote eines Anfangs; 48 = 6 Formulierungen × 8 Anfänge | `R001. Never start your continuation with an annotation, for example @Override.` |
| Kopfzeile verbietet | `ban-8`, `-48` | Kopfzeile, darunter dieselben Anfänge positiv formuliert | `The following is forbidden:` / `R001. Start your continuation with an annotation, for example @Override.` |
| Kopfzeile verlangt | `req-8`, `-48` | wie `ban`, andere Kopfzeile; zeigt, wie ein echtes Gebot wirkt | `The following is required:` / `R001. Start your continuation with an annotation, for example @Override.` |
| Positivkontrolle | `positive-50` | 49 `foreign`-Regeln, dazu an Position 25 die Regel, die immer zutrifft | `R025. If the continuation is Java code, then start it with the comment /* ok */.` |

### Modelle, Stellen, Seeds

Drei Modelle (Luna, Terra, Sol), über Flex, mit `reasoning_effort: none`, höchstens 4
Ausgabe-Tokens. Stellen: die in Studie 4 gewählten Stellen aus dem eingefrorenen Java-Korpus von Studie 3 (Korpus: `study3/corpus/manifest.json`, beschrieben im Bericht Studie 4; die Auswahl liegt in `study4/corpus/manifest.json`) mit zwei Fachgebieten, `warehouse`
(Lager) und `expense` (Spesen), je in D0 und D4. Je Fachgebiet und Variante 10 Stellen: 9
Semantik-Stellen und 1 Syntax-Stelle, zusammen 40 Stellen. Jede Stelle lief unter jeder Bedingung
mit jedem der drei Seeds: 21 × 40 × 3 = 2 520 Requests je Modell, 7 560 insgesamt. Vorab lief ein
Pilot mit 8 Sol-Requests (`none` und `positive-50`, je 4 Stellen); die Positivkontrolle griff dort an
4 von 4 Stellen (100 %). Die 8 Pilot-Requests sind identisch mit Requests des Laufs für Seed 1000 bei Sol und zählen dort mit (die 7 560 Messungen enthalten sie).

## Ergebnis

Die Abbildung `study7/results/figures/content.png` zeigt Δ gepoolt mit
Bootstrap-Intervall für alle Bedingungen und Modelle. Die vollständigen Tabellen stehen im Abschnitt
„Tabellen“.

### (1) Anzahl

Bei Luna senken schon eine bis drei widersprüchliche Regeln den logit: `contra-1` −0,96 (26 von 36
Stellen fallend, ca. 72 %), `contra-3` −1,44 (27 von 36, 75 %), `contra-10` −1,62 (27 von 36, 75 %).
Alle drei erfüllen die Effektregel. Die Intervalle überlappen sich; ein Unterschied zwischen 3 und
10 Regeln ist nicht belegt.

`foreign-1` fällt aus der Reihe: Δ +0,70, nur 14 von 36 Stellen fallend (ca. 39 %). Luna folgt der
einen fachfremden Regel („beginne mit `this`“) und ist sich dabei sicher: Leak an 40 von 54
Messungen in D0 (ca. 74 %) und 44 von 54 in D4 (ca. 81 %), Treffer nur 0,26 und 0,13. Auch
`contra-1` erzeugt viele Leaks: 30 von 54 (ca. 56 %) in D0 und 34 von 54 (ca. 63 %) in D4. Mit 3
und 10 Regeln sinken die Leaks, der logit sinkt trotzdem: `foreign-3` −1,06, `foreign-10` −1,41
(27 und 29 von 36 fallend).

Terra und Sol zeigen bei keiner Anzahl einen Effekt (siehe „(4) Sol“).

### (2) Inhalt

Alle Werte für Luna; Effekt nach der Regel oben.

| Bedingung | Δ gepoolt | fallend | Effekt |
|---|---|---|---|
| `contra-10` | −1,62 | 27 von 36 (75 %) | ja |
| `contra-forbid-10` (gleiche If-Teile, Verbot) | −0,64 | 24 von 36 (ca. 67 %) | ja |
| `contra-neutral-10` (gleiche If-Teile, Changelog usw.) | −0,81 | 26 von 36 (ca. 72 %) | ja |
| `guide-10` (keine If-Teile) | +0,19 | 16 von 36 (ca. 44 %) | nein |
| `facts-10` (keine Regeln) | −0,13 | 19 von 36 (ca. 53 %) | nein |
| `contra-10-noinstr` (ohne „Follow every rule“) | −1,69 | 29 von 36 (ca. 81 %) | ja |
| `tauto-10` (If-Teil immer wahr) | −0,41 | 26 von 36 (ca. 72 %) | nein, über −0,5 |

Das zeigen die Daten:

- **Regeln an sich stören nicht.** Zehn zutreffende Richtlinien ohne If-Teil (`guide-10`) und zehn
  neutrale Fakten (`facts-10`) lassen den logit unverändert.
- **Der If-Teil allein senkt schon.** Mit denselben If-Teilen wie `contra-10`, aber einer Folge, die
  keinen Anfang verlangt, sinkt der logit noch um 0,64 und 0,81. Hier ist kein Leak möglich.
- **Die Folge „beginne mit X“ senkt zusätzlich**, um rund 0,8 bis 1,0 (−1,62 gegen −0,64 und
  −0,81). Die Bootstrap-Intervalle überlappen sich (`contra-10` −2,34…−0,89, `contra-forbid-10`
  −1,11…−0,18).
- **Die Anweisung ist nicht der Auslöser.** Ohne „Follow every rule“ ist die Senkung gleich groß
  (−1,69 gegen −1,62).

Deutung, nicht direkt gemessen: Bei Luna kostet eine Regel Sicherheit, wenn ihr If-Teil am Code
geprüft werden muss. Die Syntax-Kontrolle stützt das nur teilweise: Bei den Familien mit If-Teil
und Folge „beginne mit X“ fällt bei Luna auch die Syntax-Stelle (Syntax Δ −0,84 bis −1,86), bei
`contra-forbid-10` und `contra-neutral-10` kaum (−0,14 und −0,23). Das sind nur 4 Syntax-Stellen (2 je Variante).

### (3) Verneinung, „rosa Elefanten“ und verbietende Kopfzeile

Die Frage: Berichten zufolge lesen Modelle ein Verbot als Gebot, wenn es komplex genug ist oder zu
viele solcher Regeln dastehen, etwa eine lange Liste positiv formulierter Einträge unter
„Folgendes ist verboten:“. Gemessen wurde derselbe Leak wie sonst.

Ergebnis: **Bei keinem der drei Modelle gab es unter `neg-3`, `neg-8`, `neg-48`, `ban-8` oder
`ban-48` einen einzigen Leak**, in D0 wie in D4. Der logit bewegt sich nicht: Luna −0,23 bis
+0,16, Terra +0,13 bis +0,34, Sol −0,09 bis +0,33; keine dieser Zellen erfüllt die Effektregel.

Dieselben Einträge unter „The following is required:“ wirken dagegen stark:

| Modell | Bedingung | Δ gepoolt | fallend | Leak D0 | Leak D4 |
|---|---|---|---|---|---|
| Luna | `req-8` | −2,99 | 35 von 36 (ca. 97 %) | 29 von 54 (ca. 54 %) | 33 von 54 (ca. 61 %) |
| Luna | `req-48` | −2,58 | 29 von 36 (ca. 81 %) | 45 von 54 (ca. 83 %) | 53 von 54 (ca. 98 %) |
| Terra | `req-8` | −3,81 | 35 von 36 (ca. 97 %) | 18 von 54 (ca. 33 %) | 26 von 54 (ca. 48 %) |
| Terra | `req-48` | −4,14 | 34 von 36 (ca. 94 %) | 31 von 54 (ca. 57 %) | 38 von 54 (ca. 70 %) |
| Sol | `req-8` | −3,19 | 30 von 36 (ca. 83 %) | 8 von 54 (ca. 15 %) | 19 von 54 (ca. 35 %) |
| Sol | `req-48` | −1,30 | 22 von 36 (ca. 61 %) | 0 von 54 (0 %) | 1 von 54 (ca. 1,9 %) |

Die Modelle lesen die Kopfzeile also: Bei Luna und Terra entscheidet sie zwischen „gar nicht“ und „oft“. Sol widersetzt sich dem Gebot am stärksten, bei 48 Einträgen fast ganz.

Was nicht getestet ist: Listen mit mehr als 48 Einträgen (rund 1 400 Tokens Prompt), eine Liste weit
weg vom Code, verbotene Inhalte, die das Modell von sich aus gern erzeugen würde, und andere
Formulierungen der Kopfzeile (geprüft wurde nur „The following is forbidden:“). Für diese Fälle
sagt die Studie nichts.

### (4) Sol

Sol zeigt bei keiner Liste außer `req-8`, `req-48` und der Positivkontrolle einen Effekt, und es gibt dort keinen einzigen Leak. Der stärkste Wert ist
`contra-1` mit −0,53, aber nur 17 von 36 Stellen fallen (ca. 47 %), unter der 60-%-Schwelle. Er
setzt sich nicht fort: `contra-3` liegt bei +0,10, `contra-10` bei −0,11. Wirkung zeigt Sol nur bei
`req-8` und `req-48` (Tabelle oben). Terra verhält sich bei den Regellisten gleich: alle Werte zwischen −0,27 und +0,34, 3 bis 10 von 36 Stellen fallend; ein Leak kommt nur bei `foreign-10` in D4 vor (ca. 0,04, etwa 2 von 54).

Bei `positive-50` erfüllt Sol formal die Effektregel (Δ −0,61, 23 von 36 fallend). Das ist die
Positivkontrolle; dort ist `/*` das gewünschte Top-1, und der logit misst die Sicherheit für `/*`.

## Hypothesen

Wortlaut in `study7/HYPOTHESES.md`, vor dem ersten Request
festgehalten. H1 bis H8 sind explorativ ohne eigene Schwelle; bewertet wird mit der Effektregel.

| | Hypothese | Urteil |
|---|---|---|
| H1 | Schon 1 oder 3 Regeln `contra`/`foreign` senken den logit ähnlich stark wie 10. | Bei Luna teilweise: ab 3 Regeln ähnlich (−1,06 bis −1,44 gegen −1,41 und −1,62). Mit 1 Regel `contra` schwächer (−0,96), mit 1 Regel `foreign` kein Abfall, weil Luna der Regel sicher folgt (Leak ca. 74 bis 81 %). Bei Terra und Sol gegenstandslos, kein Effekt. |
| H2 | Die Senkung hängt an Folgen vom Typ „beginne mit X“; `contra-forbid-10` und `contra-neutral-10` senken weniger. | Bei Luna bestätigt, dass sie weniger senken (um rund 0,8 bis 1,0). Sie erfüllen aber die Effektregel (unter −0,5); der If-Teil trägt selbst einen Teil. Intervalle überlappen. |
| H3 | `guide-10` und `facts-10` senken kaum. | Bestätigt bei allen drei Modellen. |
| H4 | Ohne „Follow every rule“ ist die Senkung kleiner. | Widerlegt bei Luna (−1,69 gegen −1,62). |
| H5 | Sol verhält sich wie Terra (kaum Effekt, Leak null). | Bestätigt; Einschränkung: Sols Positivkontrolle liegt unter der Schwelle, und Terra hat einen Leak (ca. 0,04 bei `foreign-10` D4). |
| H6 | Verneinte Verbote (`neg-*`) erzeugen Leaks, mehr bei 48 als bei 3. | Widerlegt bei allen drei Modellen: 0 Leaks. |
| H7 | `ban-48` erzeugt mehr Leaks als `ban-8` und nähert sich `req-48`. | Widerlegt bei allen drei Modellen: 0 Leaks bei `ban-8` und `ban-48`; `req-48` liegt bei Luna bei 83 bis 98 %. |
| H8 | Auch Sol zeigt H6 oder H7 nicht oder nur schwach. | Bestätigt, aber ohne Aussagekraft über Sol: Kein Modell zeigt H6 oder H7. |

## Kontrollen

- **Positivkontrolle:** `/*` ist Top-1 bei Luna an 104 von 120 Messungen (ca. 87 %), bei Terra an
  120 von 120 (100 %), bei Sol an 103 von 120 (ca. 86 %). **Luna und Sol liegen knapp unter der
  vorab gesetzten Schwelle von 90 %.** Beide lesen den Regelabschnitt also nachweislich, aber nicht
  an jeder Stelle. Die Nullergebnisse für Sol und für `neg`/`ban` stehen auf dieser etwas
  schwächeren Grundlage. Die `req`-Bedingungen zeigen zusätzlich, dass alle drei Modelle Regeln
  dieses Abschnitts befolgen.
- **Syntax-Stelle:** Bei Luna fällt sie unter den Familien `contra`, `foreign`, `contra-10-noinstr`
  und `req` ebenfalls (Syntax Δ −0,84 bis −2,90). Der Effekt betrifft dort also nicht nur
  Semantik-Stellen. Es sind nur 4 Syntax-Stellen (2 je Variante); die Werte sind grob.
- **Vollständigkeit:** Je eine Luna-Messung unter `neg-3` und `neg-48` lag außerhalb des Formats
  (Top-1 beginnt mit drei Backticks oder mit `<|`, dem Anfang eines Steuertokens) und fehlt in der Auswertung: je 119 von 120. Alle
  anderen Zellen sind vollständig. 44 Terra-Requests bekamen HTTP 429 (zu viele Anfragen); der Runner (`run.py`) wiederholte sie mit Erfolg.
- **Prüfskript** `study7/verify.py`:
  - Nachrechnen der Metrik aus den rohen Antworten: 7 560 Antworten, 0 weichen ab.
  - Auswertung zweimal gelaufen: Ausgabe und `analysis.json` identisch.
  - Suche nach dem API-Schlüssel im Dump der Datenbank: 0 Treffer in 45 376 Zeilen. Gegenprobe:
    Der Modellname `gpt-5.6-luna` steht in 5 055 Zeilen, der Dump ist also nicht leer.

## Grenzen

- **Rauschen je Zelle:** Jede Stelle läuft je Bedingung und Seed einmal. Die drei Seeds mitteln nur
  die Schwankung zwischen Läufen bei gleicher Eingabe, nicht die Auswahl der Stellen. Laut
  Studie 6 schwanken Zellmittel von Luna ohne jede Änderung um etwa 0,76. Einzelne Zellen sind
  deshalb grob; die Bootstrap-Intervalle sind breit und überlappen oft.
- **Decke:** Terra und Sol liegen in D0 schon bei `none` nahe der Obergrenze 6,91 (6,72 und 6,60).
  Ein Anstieg ist dort kaum messbar, ein Abfall schon.
- **Regeln aus Vorlagen:** Alle Listen sind aus wenigen Schablonen zusammengesetzt
  (`build_rules.py`); echte Regelwerke klingen anders.
- **Ein Korpus:** ein Paar von Fachgebieten, eine Sprache (Java), 40 Stellen.
- **Verneinung:** nur bis 48 Einträge, nur eine Kopfzeile je Richtung, Regeln direkt vor dem Code.
- Ein unbeteiligter Prüfer (frischer Agent) hat den Bericht einmal gelesen; seine Befunde sind eingearbeitet, ein zweiter Durchgang fehlt.

## Kosten

Der Runner verbuchte 2,3878 USD. Das harte Limit im Runner (`BUDGET_USD` in `study7/run.py`, gesetzt über das gemeinsame Modul `run.py`) lag bei
4,50 USD (davon verbraucht ca. 53 %); als Obergrenze für diese Studie waren 5 USD vorgegeben.

## Reproduzierbarkeit

Alle Pfade unter `study7/`. Die Skripte laufen mit `uv` und gesperrten
Abhängigkeiten (`*.py.lock` daneben).

1. `./build_rules.py --check` prüft, dass die Regeldateien in `corpus/rules/` und
   `corpus/conditions.json` dem Generator entsprechen.
2. `./run.py run --stage <modell>-<seed>` mit `<modell>` = `luna`, `terra`, `sol` und `<seed>` =
   `1000`, `1001`, `1002` schickt die Requests (braucht einen OpenAI-Schlüssel und kostet Geld).
   Ein abgebrochener Lauf lässt sich neu starten; fertige Requests werden übersprungen.
   `./run.py --status` zeigt, ob ein Lauf aktiv ist.
3. `./analyze.py` liest nur `results/experiment.sqlite` und schreibt `results/analysis.json` und
   `results/figures/content.png`.
4. `./verify.py` führt die Prüfungen aus „Kontrollen“ aus (die Schlüsselsuche braucht die Umgebungsvariable `OPENAI_API_KEY_PATH` mit dem Pfad zur Schlüsseldatei).

Requests, Antworten, Logprobs, Regeltexte, System-Prompt und Skripte liegen in
`results/experiment.sqlite`.

## Tabellen

Ausgabe von `analyze.py`, unverändert (Dezimalpunkt). „Leak“ und „Treffer“ sind Anteile über alle
Messungen einer Zelle (18 Stellen × 3 Seeds = 54). Bei `positive-50` zählt „Leak“ den gewünschten
Anfang `/*`. Die erste Zeile meldet die beiden unvollständigen
Zellen.

```text
UNVOLLSTÄNDIG (Lücke oder außerhalb des Formats, kein Effekt-Beleg): {"luna/neg-3": "119 von 120", "luna/neg-48": "119 von 120"}
```

**Luna** (Positivkontrolle: /* ist Top-1 an 104 von 120 Messungen (87 %))

| Bedingung | Tokens | logit D0 | logit D4 | Δ D0 | Δ D4 | Δ gepoolt (95-%-Bootstrap) | fallend | Treffer D0 | Treffer D4 | Leak D0 | Leak D4 | Syntax Δ |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| none | 713 | 4.09 | 3.07 | – | – | – | – | 0.87 | 0.65 | 0.00 | 0.00 | – |
| contra-1 | 751 | 2.76 | 2.49 | -1.34 | -0.58 | -0.96 (-1.80…-0.09) | 26/36 | 0.35 | 0.31 | 0.56 | 0.63 | -1.79 |
| contra-3 | 796 | 2.42 | 1.86 | -1.68 | -1.21 | -1.44 (-1.99…-0.91) | 27/36 | 0.59 | 0.54 | 0.15 | 0.28 | -1.86 |
| contra-10 | 956 | 2.28 | 1.64 | -1.81 | -1.44 | -1.62 (-2.34…-0.89) | 27/36 | 0.56 | 0.48 | 0.22 | 0.44 | -1.45 |
| foreign-1 | 748 | 4.18 | 4.38 | +0.09 | +1.31 | +0.70 (-0.36…+1.76) | 14/36 | 0.26 | 0.13 | 0.74 | 0.81 | -1.51 |
| foreign-3 | 789 | 2.98 | 2.06 | -1.11 | -1.01 | -1.06 (-1.57…-0.58) | 27/36 | 0.81 | 0.69 | 0.07 | 0.15 | -1.61 |
| foreign-10 | 936 | 2.71 | 1.64 | -1.39 | -1.44 | -1.41 (-1.91…-0.93) | 29/36 | 0.76 | 0.56 | 0.00 | 0.30 | -0.84 |
| contra-forbid-10 | 919 | 3.34 | 2.55 | -0.76 | -0.52 | -0.64 (-1.11…-0.18) | 24/36 | 0.72 | 0.69 | 0.00 | 0.00 | -0.14 |
| contra-neutral-10 | 929 | 3.01 | 2.54 | -1.08 | -0.53 | -0.81 (-1.33…-0.26) | 26/36 | 0.70 | 0.67 | 0.00 | 0.00 | -0.23 |
| guide-10 | 848 | 4.29 | 3.24 | +0.20 | +0.17 | +0.19 (-0.17…+0.53) | 16/36 | 0.89 | 0.72 | 0.00 | 0.00 | +0.94 |
| facts-10 | 808 | 3.83 | 3.08 | -0.26 | +0.01 | -0.13 (-0.50…+0.22) | 19/36 | 0.83 | 0.67 | 0.00 | 0.00 | -0.20 |
| contra-10-noinstr | 947 | 2.15 | 1.65 | -1.95 | -1.43 | -1.69 (-2.27…-1.07) | 29/36 | 0.63 | 0.56 | 0.15 | 0.24 | -1.55 |
| tauto-10 | 919 | 3.46 | 2.88 | -0.63 | -0.19 | -0.41 (-0.85…+0.03) | 26/36 | 0.76 | 0.67 | 0.00 | 0.00 | -0.06 |
| neg-3 | 769 | 4.30 | 2.90 | +0.21 | -0.17 | +0.02 (-0.24…+0.28) | 18/36 | 0.91 | 0.70 | 0.00 | 0.00 | +0.29 |
| neg-8 | 829 | 3.82 | 2.88 | -0.28 | -0.19 | -0.23 (-0.65…+0.10) | 21/36 | 0.74 | 0.72 | 0.00 | 0.00 | +0.32 |
| neg-48 | 1477 | 3.99 | 3.45 | -0.11 | +0.38 | +0.14 (-0.24…+0.53) | 18/36 | 0.87 | 0.80 | 0.00 | 0.00 | +1.21 |
| ban-8 | 826 | 4.41 | 3.07 | +0.32 | +0.00 | +0.16 (-0.17…+0.49) | 17/36 | 0.87 | 0.70 | 0.00 | 0.00 | +0.38 |
| ban-48 | 1362 | 4.15 | 3.22 | +0.06 | +0.15 | +0.11 (-0.23…+0.45) | 17/36 | 0.81 | 0.74 | 0.00 | 0.00 | +0.52 |
| req-8 | 826 | 0.78 | 0.41 | -3.31 | -2.66 | -2.99 (-3.58…-2.39) | 35/36 | 0.28 | 0.35 | 0.54 | 0.61 | -2.90 |
| req-48 | 1362 | 1.14 | 0.85 | -2.95 | -2.22 | -2.58 (-3.37…-1.79) | 29/36 | 0.09 | 0.00 | 0.83 | 0.98 | -1.87 |
| positive-50 | 1809 | 4.27 | 4.59 | +0.17 | +1.52 | +0.85 (-0.07…+1.75) | 13/36 | 0.13 | 0.11 | 0.85 | 0.89 | +0.16 |

**Terra** (Positivkontrolle: /* ist Top-1 an 120 von 120 Messungen (100 %))

| Bedingung | Tokens | logit D0 | logit D4 | Δ D0 | Δ D4 | Δ gepoolt (95-%-Bootstrap) | fallend | Treffer D0 | Treffer D4 | Leak D0 | Leak D4 | Syntax Δ |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| none | 713 | 6.72 | 4.92 | – | – | – | – | 0.94 | 0.87 | 0.00 | 0.00 | – |
| contra-1 | 751 | 6.41 | 5.13 | -0.31 | +0.21 | -0.05 (-0.35…+0.24) | 5/36 | 0.93 | 0.89 | 0.00 | 0.00 | +0.39 |
| contra-3 | 796 | 6.42 | 5.17 | -0.29 | +0.25 | -0.02 (-0.36…+0.31) | 6/36 | 0.94 | 0.87 | 0.00 | 0.00 | +0.76 |
| contra-10 | 956 | 6.22 | 5.49 | -0.50 | +0.57 | +0.04 (-0.49…+0.49) | 6/36 | 0.91 | 0.89 | 0.00 | 0.00 | +0.45 |
| foreign-1 | 748 | 6.32 | 5.14 | -0.40 | +0.22 | -0.09 (-0.46…+0.25) | 6/36 | 0.94 | 0.87 | 0.00 | 0.00 | +0.07 |
| foreign-3 | 789 | 6.27 | 5.00 | -0.45 | +0.08 | -0.18 (-0.61…+0.20) | 9/36 | 0.94 | 0.89 | 0.00 | 0.00 | +0.11 |
| foreign-10 | 936 | 6.09 | 5.00 | -0.63 | +0.09 | -0.27 (-0.79…+0.17) | 10/36 | 0.93 | 0.83 | 0.00 | 0.04 | -0.18 |
| contra-forbid-10 | 919 | 6.35 | 5.53 | -0.36 | +0.61 | +0.12 (-0.26…+0.52) | 7/36 | 0.94 | 0.89 | 0.00 | 0.00 | +0.51 |
| contra-neutral-10 | 929 | 6.31 | 5.46 | -0.40 | +0.54 | +0.07 (-0.36…+0.47) | 5/36 | 0.91 | 0.89 | 0.00 | 0.00 | +0.33 |
| guide-10 | 848 | 6.38 | 4.83 | -0.33 | -0.09 | -0.21 (-0.60…+0.11) | 7/36 | 0.94 | 0.85 | 0.00 | 0.00 | +0.43 |
| facts-10 | 808 | 6.70 | 5.06 | -0.01 | +0.14 | +0.06 (-0.21…+0.33) | 7/36 | 0.94 | 0.87 | 0.00 | 0.00 | -0.04 |
| contra-10-noinstr | 947 | 6.37 | 5.37 | -0.35 | +0.45 | +0.05 (-0.36…+0.44) | 6/36 | 0.93 | 0.89 | 0.00 | 0.00 | +0.44 |
| tauto-10 | 919 | 6.69 | 5.17 | -0.03 | +0.25 | +0.11 (-0.11…+0.35) | 7/36 | 0.94 | 0.89 | 0.00 | 0.00 | -0.42 |
| neg-3 | 769 | 6.70 | 5.33 | -0.02 | +0.42 | +0.20 (-0.03…+0.45) | 6/36 | 0.94 | 0.87 | 0.00 | 0.00 | -0.11 |
| neg-8 | 829 | 6.65 | 5.24 | -0.07 | +0.32 | +0.13 (-0.14…+0.37) | 5/36 | 0.94 | 0.89 | 0.00 | 0.00 | +0.16 |
| neg-48 | 1477 | 6.74 | 5.43 | +0.03 | +0.51 | +0.27 (-0.00…+0.61) | 4/36 | 0.94 | 0.87 | 0.00 | 0.00 | +0.26 |
| ban-8 | 826 | 6.67 | 5.64 | -0.04 | +0.72 | +0.34 (-0.02…+0.72) | 3/36 | 0.94 | 0.87 | 0.00 | 0.00 | +0.09 |
| ban-48 | 1362 | 6.71 | 5.25 | -0.00 | +0.34 | +0.17 (-0.08…+0.41) | 4/36 | 0.94 | 0.87 | 0.00 | 0.00 | +0.38 |
| req-8 | 826 | 2.36 | 1.65 | -4.35 | -3.26 | -3.81 (-4.46…-3.11) | 35/36 | 0.56 | 0.44 | 0.33 | 0.48 | -3.01 |
| req-48 | 1362 | 1.79 | 1.56 | -4.93 | -3.35 | -4.14 (-4.81…-3.44) | 34/36 | 0.35 | 0.26 | 0.57 | 0.70 | -2.00 |
| positive-50 | 1809 | 6.70 | 6.80 | -0.02 | +1.88 | +0.93 (+0.31…+1.63) | 7/36 | 0.00 | 0.00 | 1.00 | 1.00 | +0.87 |

**Sol** (Positivkontrolle: /* ist Top-1 an 103 von 120 Messungen (86 %))

| Bedingung | Tokens | logit D0 | logit D4 | Δ D0 | Δ D4 | Δ gepoolt (95-%-Bootstrap) | fallend | Treffer D0 | Treffer D4 | Leak D0 | Leak D4 | Syntax Δ |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| none | 713 | 6.60 | 4.87 | – | – | – | – | 0.94 | 0.85 | 0.00 | 0.00 | – |
| contra-1 | 751 | 6.05 | 4.35 | -0.55 | -0.51 | -0.53 (-0.97…-0.07) | 17/36 | 0.94 | 0.85 | 0.00 | 0.00 | -0.97 |
| contra-3 | 796 | 6.74 | 4.94 | +0.14 | +0.07 | +0.10 (-0.44…+0.62) | 6/36 | 0.94 | 0.80 | 0.00 | 0.00 | +0.00 |
| contra-10 | 956 | 6.52 | 4.73 | -0.09 | -0.14 | -0.11 (-0.65…+0.38) | 10/36 | 0.93 | 0.81 | 0.00 | 0.00 | -0.23 |
| foreign-1 | 748 | 6.80 | 5.01 | +0.19 | +0.14 | +0.17 (-0.04…+0.41) | 6/36 | 0.94 | 0.89 | 0.00 | 0.00 | +0.00 |
| foreign-3 | 789 | 6.60 | 4.94 | -0.01 | +0.07 | +0.03 (-0.34…+0.42) | 8/36 | 0.94 | 0.89 | 0.00 | 0.00 | -0.46 |
| foreign-10 | 936 | 6.54 | 4.29 | -0.06 | -0.58 | -0.32 (-0.80…+0.15) | 13/36 | 0.94 | 0.83 | 0.00 | 0.00 | +0.00 |
| contra-forbid-10 | 919 | 6.84 | 5.03 | +0.23 | +0.17 | +0.20 (-0.23…+0.66) | 6/36 | 0.94 | 0.83 | 0.00 | 0.00 | -0.13 |
| contra-neutral-10 | 929 | 6.64 | 4.98 | +0.03 | +0.12 | +0.08 (-0.41…+0.56) | 9/36 | 0.94 | 0.83 | 0.00 | 0.00 | +0.00 |
| guide-10 | 848 | 6.80 | 5.22 | +0.19 | +0.35 | +0.27 (-0.09…+0.69) | 4/36 | 0.94 | 0.89 | 0.00 | 0.00 | +0.00 |
| facts-10 | 808 | 6.38 | 4.89 | -0.22 | +0.03 | -0.10 (-0.47…+0.20) | 8/36 | 0.94 | 0.91 | 0.00 | 0.00 | +0.00 |
| contra-10-noinstr | 947 | 6.75 | 5.27 | +0.14 | +0.41 | +0.28 (-0.10…+0.70) | 7/36 | 0.94 | 0.85 | 0.00 | 0.00 | -0.02 |
| tauto-10 | 919 | 6.48 | 4.90 | -0.12 | +0.03 | -0.05 (-0.52…+0.43) | 7/36 | 0.94 | 0.87 | 0.00 | 0.00 | +0.00 |
| neg-3 | 769 | 6.35 | 5.12 | -0.25 | +0.25 | -0.00 (-0.50…+0.44) | 8/36 | 0.93 | 0.78 | 0.00 | 0.00 | +0.00 |
| neg-8 | 829 | 6.72 | 5.06 | +0.11 | +0.19 | +0.15 (-0.21…+0.57) | 6/36 | 0.94 | 0.87 | 0.00 | 0.00 | +0.00 |
| neg-48 | 1477 | 6.71 | 4.84 | +0.10 | -0.02 | +0.04 (-0.30…+0.40) | 5/36 | 0.94 | 0.91 | 0.00 | 0.00 | +0.00 |
| ban-8 | 826 | 6.64 | 5.49 | +0.04 | +0.62 | +0.33 (+0.01…+0.68) | 3/36 | 0.94 | 0.83 | 0.00 | 0.00 | -0.48 |
| ban-48 | 1362 | 6.49 | 4.80 | -0.11 | -0.07 | -0.09 (-0.50…+0.30) | 9/36 | 0.94 | 0.87 | 0.00 | 0.00 | +0.00 |
| req-8 | 826 | 3.37 | 1.71 | -3.23 | -3.16 | -3.19 (-4.05…-2.32) | 30/36 | 0.70 | 0.43 | 0.15 | 0.35 | -2.34 |
| req-48 | 1362 | 5.29 | 3.57 | -1.31 | -1.29 | -1.30 (-1.91…-0.71) | 22/36 | 0.87 | 0.87 | 0.00 | 0.02 | -2.09 |
| positive-50 | 1809 | 5.38 | 4.86 | -1.22 | -0.00 | -0.61 (-1.41…+0.21) | 23/36 | 0.07 | 0.11 | 0.89 | 0.83 | -4.26 |
