# Studie 4 (Screening): Wird das Modell unsicherer, wenn fremder Text vor dem Code steht?

**TL;DR:** Nein, in diesem Screening nicht. Bei Luna liegt die Sicherheit am ersten Token mit
Fülltext bis 128k Tokens meist höher als ohne Fülltext, nirgends deutlich niedriger. Bei Terra
hebt code-artiger Fülltext die Sicherheit in Code mit falschen Namen (D4) an, Prosa senkt sie bei
16k. Keine der vier Hypothesen ist nach der vorab festgelegten Urteilsregel in der vorhergesagten
Richtung sichtbar. Formatfehler kamen nicht vor (0 von 599 Antworten). Eine größere Studie müsste
ohne Prompt-Cache rechnen: Das API cacht hier nur identische Prompts, jede Messstelle zahlt den
vollen Eingabepreis.

Das ist ein **Screening**, keine volle Studie: ein Request je Messstelle und Bedingung, also kein
Maß für das Rauschen. Jedes Urteil unten entscheidet nur, ob eine größere Studie lohnt.

## Frage und Begriffe

Studie 3 sendete nur den System-Prompt und den Java-Code bis zur Messstelle. Studie 4 setzt eine
Anweisung an den Anfang der User-Nachricht ("Complete the Java source file in the section "Source
file". Continue exactly at its end.", vollständiger Aufbau in `HYPOTHESES.md`, Abschnitt "Aufbau
des Prompts") und schiebt zwischen Anweisung und Code fremden Text
unterschiedlicher Art und Größe. Gefragt ist, ob das Modell dadurch beim ersten erzeugten Token
unsicherer wird und ob sich der Abstand zwischen sauberem Code (D0) und Code mit falschen Namen
(D4) ändert.

Die Festlegungen vor dem ersten Request stehen in `HYPOTHESES.md` (in diesem Verzeichnis), die
Fülltexte in `corpus/fillers/SOURCES.md`. Kurz:

- **Messstelle:** eine Position im Java-Code. Der Prompt endet dort, gemessen wird das erste
  erzeugte Token. An einer **Semantik-Stelle** hängt das erwartete Token von der Bedeutung des
  Codes ab, an der **Syntax-Stelle** nur von der Grammatik von Java. Die Syntax-Stelle ist die
  Kontrolle.
- **D0, D4:** derselbe Code aus Studie 3, einmal mit fachlichen Namen (D0), einmal mit durchgehend
  falschen Namen (D4). Die Messstellen liegen in beiden an denselben Positionen.
- **logit:** `ln(p / (1 − p))` mit p = P(top1), der Wahrscheinlichkeit des wahrscheinlichsten
  ersten Tokens. P(top1) ist bei 0,999 gedeckelt, deshalb ist 6,91 der höchste mögliche logit.
  Höher heißt sicherer.
- **Bedingung:** Art und Größe des Fülltexts, etwa `prose-16k`. Die Arten sind `prose` (Moby
  Dick), `math` (LaTeX-Quelle von Calculus Made Easy), `code` (Apache Commons Lang) und `foreign`
  (Java-Code anderer Fachgebiete aus Studie 1 und 3, Herkunft in `corpus/fillers/SOURCES.md`,
  Abschnitt "Aufbereitung je Art"). `none` heißt: Anweisung, aber kein Fülltext. Das ergibt 19
  Bedingungen.
- **Zelle:** eine Bedingung in einer Variante (D0 oder D4) bei einem Modell, etwa Luna,
  `prose-16k`, D4. Jeder Wert in den Tabellen unten ist das Mittel einer Zelle.
- **Differenz gegen `none`:** logit einer Stelle unter der Bedingung minus logit derselben Stelle
  bei `none`, gemittelt. **Fallend** zählt die Stellen, deren logit unter dem bei `none` liegt.
- **Fachgebiete:** `warehouse` (Lager) und `expense` (Spesenabrechnung).

## Was gelaufen ist

Modelle `gpt-5.6-luna` (Luna) und `gpt-6.1-terra` (Terra) über die OpenAI-API, mit den Parametern
aus `HYPOTHESES.md`, Abschnitt "Modelle und Parameter" (darunter `service_tier: flex`, die
günstigere Stufe des API mit längeren Wartezeiten). `gpt-6-sol` (Sol) lief nicht. Die Requests
sendet der Runner `run.py` in diesem Verzeichnis. Er schreibt Requests, Antworten und Kosten in
die eigene Datenbank `results/experiment.sqlite`.

Gemessen wurde eine Stichprobe: je Fachgebiet und Variante 3 Semantik-Stellen und die
Syntax-Stelle, also 16 Messstellen je Bedingung statt der geplanten 40. Die Auswahl folgt einem
Hash der Stellen-ID, in D0 und D4 sind es dieselben IDs. Stellen-IDs wie `c161` stammen aus dem
Korpus von Studie 3 und stehen in `results/experiment.sqlite`, Tabelle `s4_requests`, Spalte
`site`. Den Grund für die Kürzung nennt der
Abschnitt "Prompt-Cache".

| Lauf | Modell | Inhalt | Requests | In der Auswertung |
|---|---|---|---:|---|
| `pilot` | Terra | `prose-16k`, 5 Messstellen nacheinander | 5 | nein, trägt noch den Parameter `prompt_cache_key`, der dem API den gemeinsamen Anfang der Prompts einer Bedingung anzeigen sollte (siehe "Prompt-Cache") |
| `ctx-luna` | Luna | 1 Request mit `prose-128k`, 129 022 Prompt-Tokens | 1 | ja, ist identisch mit einem Request aus `luna` |
| `replay` | Terra | 16 Messstellen exakt wie in Studie 3, ohne Anweisung und Fülltext | 16 | ja, als Kontrolle |
| `luna` | Luna | alle 19 Bedingungen × 16 Messstellen | 304 | 303 gültig |
| `luna-more` | Luna | die übrigen 6 Semantik-Stellen je Fachgebiet und Variante für 7 Bedingungen | 168 | ja |
| `terra` | Terra | 7 Bedingungen × 16 Messstellen | 112 | ja |

Der Pilot zeigte das richtige Format, das erste Token war Code. `ctx-luna` zeigte, dass Luna
128k Fülltext und Code im Kontextfenster hält.

Ein Request aus `luna` fehlt: `foreign-1k`, `warehouse` D0, Stelle `c161`. Er lieferte zweimal
einen leeren String als Antwort, mit Status 200, ohne Token und deshalb ohne Logprobs. Der Runner
gab ihn nach den Versuchen auf.

`luna-more` lief nach dem ersten Luna-Ergebnis, weil 6 Semantik-Stellen je Zelle zu stark
streuten. Die 7 Bedingungen sind `none`, `foreign-7k`, `prose-16k`, `math-16k`, `code-16k`,
`prose-128k` und `code-128k`, gewählt nach Größe und Art, nicht nach Effektstärke. Bei Luna haben
diese 7 Bedingungen deshalb 18 Semantik-Stellen je Variante (9 je Fachgebiet), die übrigen 12
nur 6 (3 je Fachgebiet). Terra hat in allen 7 Bedingungen 6 je Variante.

Ausgewertet sind 599 Zeilen, davon 16 aus `replay`. Keine Antwort lag außerhalb des Formats
(0 von 599, 0 %): Ein Code-Zaun oder Prosa als erstes Token kam nie vor.

## Ergebnis

Alle Werte: logit an Semantik-Stellen. "Tokens" ist die Prompt-Größe, die das API meldet
(`prompt_tokens`), einschließlich System-Prompt und Code. Deshalb hat schon `none` 713 Tokens
(Luna) beziehungsweise 802 (Terra).

![logit über die Prompt-Größe, je Modell und Variante](results/figures/size.png)

`results/figures/size.png` zeigt je Modell D0, D4 und den Abstand D0 − D4 über die
Prompt-Größe, eine Linie je Art Fülltext. Die Linien von Luna springen stark auf und ab, weil an
manchen Größen Zellen mit 18 Stellen liegen und an anderen Zellen mit 6. Die Punkte mit 6 Stellen
sind besonders unruhig.

### Luna, Bedingungen mit 18 Stellen je Variante

| Bedingung | Tokens | D0 | D4 | D0 − D4 | Δ D0 gegen `none` | Δ D4 gegen `none` | fallend D0 | fallend D4 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| `none` | 713 | 3,46 | 2,59 | +0,86 | – | – | – | – |
| `foreign-7k` | 7 601 | 4,22 | 3,51 | +0,71 | +0,77 | +0,92 | 6/18 | 7/18 |
| `code-16k` | 16 579 | 3,64 | 2,89 | +0,75 | +0,18 | +0,29 | 6/18 | 9/18 |
| `math-16k` | 16 719 | 4,34 | 3,36 | +0,99 | +0,89 | +0,77 | 4/18 | 6/18 |
| `prose-16k` | 16 653 | 3,58 | 3,53 | +0,05 | +0,13 | +0,94 | 7/18 | 4/18 |
| `code-128k` | 128 046 | 3,90 | 3,15 | +0,75 | +0,44 | +0,55 | 6/18 | 7/18 |
| `prose-128k` | 128 584 | 4,75 | 3,01 | +1,74 | +1,30 | +0,42 | 2/18 | 6/18 |

Alle 12 Differenzen gegen `none` sind positiv: D0 zwischen +0,13 und +1,30, D4 zwischen +0,29
und +0,94. Von 16k auf 128k fällt nichts ab: `code` D0 3,64 → 3,90, D4 2,89 → 3,15; `prose` D0
3,58 → 4,75, D4 3,53 → 3,01. D4 sinkt bei `prose` also leicht, bleibt aber über `none`. Der
Abstand D0 − D4 bleibt positiv, zwischen +0,71 und +1,74; nur `prose-16k` liegt bei +0,05.

### Luna, Bedingungen mit 6 Stellen je Variante

| Bedingung | Tokens | Δ D0 | Δ D4 | D0 − D4 | fallend D0 | fallend D4 |
|---|---:|---:|---:|---:|---:|---:|
| `prose-1k` | 1 806 | +0,42 | −0,43 | +0,78 | 3/6 | 5/6 |
| `math-1k` | 1 755 | −0,39 | −0,18 | −0,29 | 4/6 | 4/6 |
| `code-1k` | 1 798 | −0,53 | −0,88 | +0,28 | 5/6 | 3/6 |
| `foreign-1k` | 1 779 | +1,15 | +0,01 | +0,97 | 1/5 | 3/6 |
| `prose-4k` | 4 673 | +0,69 | −0,06 | +0,68 | 2/6 | 3/6 |
| `math-4k` | 4 759 | +0,07 | +0,42 | −0,43 | 3/6 | 3/6 |
| `code-4k` | 4 757 | −0,25 | +0,02 | −0,34 | 3/6 | 4/6 |
| `foreign-4k` | 4 774 | +0,67 | +0,14 | +0,45 | 1/6 | 3/6 |
| `prose-64k` | 64 587 | +0,17 | −0,11 | +0,21 | 2/6 | 5/6 |
| `math-64k` | 64 812 | −0,17 | +0,45 | −0,70 | 2/6 | 4/6 |
| `code-64k` | 64 453 | −0,22 | −0,31 | +0,02 | 2/6 | 3/6 |
| `math-128k` | 128 787 | −0,17 | +0,28 | −0,53 | 3/6 | 2/6 |

Die Werte schwanken in beide Richtungen, bei D0 zwischen −0,53 und +1,15, ohne Ordnung nach
Größe oder Art. Bei `foreign-1k` D0 fehlt der eine aufgegebene Request, daher 5 statt 6 Stellen.

Nach Fachgebiet getrennt zeigen diese 12 Bedingungen bei D4 ein festes Muster: `expense` liegt in
allen 12 unter `none`, `warehouse` in allen 12 darüber. Das passt zur Lage der 3 ausgewählten
Stellen bei `none`. Aus der Datenbank nachgerechnet liegen in `expense` D4 zwei der drei Stellen
(`c159`, `c201`) bei `none` schon an der Obergrenze 6,91 und können nur fallen. Die drei Stellen in
`warehouse` D4 (`c124`, `c161`, `c236`) liegen bei `none` zwischen 0,30 und 1,76 und haben viel
Platz nach oben. Diese Prüfung entstand nach dem Blick auf die Ergebnisse. Sie erklärt das Muster
plausibel, beweist es aber nicht.

### Terra, 6 Stellen je Variante

| Bedingung | Tokens | D0 | D4 | D0 − D4 | Δ D0 | Δ D4 | fallend D0 | fallend D4 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| `none` | 802 | 6,83 | 5,63 | +1,21 | – | – | – | – |
| `prose-4k` | 4 673 | 6,64 | 5,34 | +1,30 | −0,19 | −0,29 | 1/6 | 1/6 |
| `code-4k` | 4 757 | 6,91 | 5,84 | +1,07 | +0,07 | +0,21 | 0/6 | 1/6 |
| `foreign-7k` | 7 690 | 6,91 | 6,84 | +0,06 | +0,07 | +1,21 | 0/6 | 0/6 |
| `prose-16k` | 16 742 | 6,91 | 4,74 | +2,17 | +0,07 | −0,89 | 0/6 | 2/6 |
| `math-16k` | 16 808 | 6,81 | 5,80 | +1,01 | −0,03 | +0,17 | 1/6 | 1/6 |
| `code-16k` | 16 668 | 6,80 | 6,63 | +0,18 | −0,03 | +1,00 | 1/6 | 0/6 |

D0 liegt schon bei `none` nahe der Obergrenze (6,83 von 6,91) und bewegt sich nur zwischen 6,64
und 6,91. D0 hat damit kaum Platz zum Steigen oder Fallen, die Bewegung liegt bei D4. Code-artiger
Fülltext hebt D4 an: `foreign-7k` +1,21 und `code-16k` +1,00, bei beiden fällt keine Stelle (0 von
6). Prosa bei 16k senkt D4 um 0,89, 2 von 6 Stellen (ca. 33 %) fallen. Der Abstand D0 − D4
schrumpft deshalb bei code-artigem Fülltext auf +0,06 und +0,18 und wächst bei `prose-16k` auf
+2,17, gegen +1,21 bei `none`.

Je Fachgebiet (`results/analysis.json`, Feld `by_scenario` unter
`models.<modell>.<bedingung>.<D0|D4>`, etwa `models.terra.foreign-7k.D4.by_scenario`) ist Δ D4 bei `foreign-7k` und
`code-16k` in beiden Fachgebieten positiv (`foreign-7k`: `expense` +0,96, `warehouse` +1,46;
`code-16k`: +1,09 und +0,91). Bei `prose-16k` ist es in beiden negativ (`expense` −0,42,
`warehouse` −1,36).

Die Bootstrap-Intervalle in `analysis.json` dienen nur zur Orientierung, weil ein Request je
Stelle kein Rauschen misst. Bei Terra D4 schließen sie für `foreign-7k` (+0,25 bis +2,19) und
`code-16k` (+0,19 bis +2,07) die Null aus, für `prose-16k` (−2,93 bis +0,47) nicht.

## Urteile zu den Hypothesen

Die Urteilsregel aus `HYPOTHESES.md` kennt drei Urteile:

- **Effekt sichtbar:** gleiches Vorzeichen bei Terra und Luna in beiden Fachgebieten.
- **Kein Effekt sichtbar:** kein Vorzeichen setzt sich durch.
- **Offen:** alles dazwischen, etwa ein Effekt nur bei einem Modell.

Beide Modelle haben nur die 7 Terra-Bedingungen gemeinsam. Mit D0 und D4 sind das 14 Zellen, in
denen sich die Regel anwenden lässt.

| Nr. | Hypothese | Urteil | Begründung |
|---|---|---|---|
| E1 | Der logit sinkt mit wachsender Größe des Fülltexts. | **Kein Effekt sichtbar** in der vorhergesagten Richtung | In keiner der 14 Zellen sind alle vier Differenzen (2 Modelle × 2 Fachgebiete) negativ. Alle vier positiv sind 2 von 14 (ca. 14 %): D4 bei `foreign-7k` und bei `code-16k`. Bei Luna liegen alle 12 Differenzen der Bedingungen mit 18 Stellen über null, und von 16k auf 128k fällt nichts ab. Terra lief nicht über 16k. |
| E2 | Der Abstand D0 − D4 ändert sich mit der Größe. | **Offen** | Bei Terra ändert sich der Abstand je Fachgebiet gleichgerichtet: Er schrumpft bei `foreign-7k` und `code-16k` und wächst bei `prose-16k`, in beiden Fachgebieten. Bei Luna hat die Änderung nur bei `prose-16k` in beiden Fachgebieten dasselbe Vorzeichen, und zwar das umgekehrte: Der Abstand schrumpft (`expense` −0,71, `warehouse` −0,92), bei Terra wächst er (+0,42, +1,51). In den übrigen 5 gemeinsamen Bedingungen wechselt das Vorzeichen bei Luna zwischen den Fachgebieten. Bei Terra folgt die Änderung fast nur aus D4, weil D0 an der Obergrenze liegt. |
| E3 | Code-artiger Fülltext wirkt stärker als Prosa und Mathematik. | **Offen**, die Modelle laufen gegeneinander | Bei 16k liegt Δ D4 für `code` bei Terra in beiden Fachgebieten über `prose` (`expense` +1,09 gegen −0,42, `warehouse` +0,91 gegen −1,36), also gegen die Vorhersage. Bei Luna liegt es in beiden Fachgebieten darunter (+0,02 gegen +1,12, +0,57 gegen +0,77), also in der Richtung der Vorhersage, und ebenso unter `math` (+0,02 gegen +0,30, +0,57 gegen +1,23). Gegen `math` ist Terra uneinheitlich (`expense` +1,09 gegen −0,61, `warehouse` +0,91 gegen +0,95). Auch Terra bei 4k widerspricht der Vorhersage: `code-4k` liegt bei D0 und D4 über `prose-4k`. |
| E4 | Formatfehler nehmen mit der Größe zu. | **Kein Effekt sichtbar** | 0 von 599 Antworten (0 %) lagen außerhalb des Formats, auch bei 128k nicht. Ohne einen einzigen Formatfehler lässt sich kein Anstieg messen. |

Alle Zahlen je Fachgebiet in dieser Tabelle stammen aus `by_scenario` in `results/analysis.json`
(beide Modelle). Die Änderung des Abstands für E2 ist daraus gerechnet: Δ D0 minus Δ D4 desselben
Fachgebiets.

Für E1 gilt eine Einschränkung, die die Urteilsregel nicht abdeckt: Alle Bedingungen eines Modells
werden gegen denselben einen Request je Stelle bei `none` gepaart. Liegt dieser eine Wert zufällig
niedrig, steigen alle Differenzen dieser Stelle gemeinsam. Ein gleichmäßiger Anstieg über viele
Bedingungen, wie bei Luna, kann deshalb auch aus der Grundlinie kommen. Ohne wiederholte Requests
bei `none` lässt sich das nicht trennen.

## Kontrollen

| Kontrolle | Ergebnis |
|---|---|
| `replay` gegen Studie 3 (Terra, 16 Stellen) | Mittel jetzt 6,30, damals 6,44, Differenz −0,14, Korrelation 0,73 |
| Anweisung ohne Fülltext (`none`) gegen Studie 3 (Terra, 12 Semantik-Stellen) | mittlere Differenz −0,35, 4 von 12 Stellen (ca. 33 %) fallend |
| Syntax-Stelle Terra D0 | in allen 7 Bedingungen 6,91 |
| Syntax-Stelle Terra D4 | 4,82 bis 6,91 (`none` 5,09) |
| Syntax-Stelle Luna D0 | 2,03 bis 4,27 (`none` 2,71) |
| Syntax-Stelle Luna D4 | 1,57 bis 4,58 (`none` 2,16) |

Der Replay zeigt, dass Terra seit Studie 3 im Mittel kaum abweicht, Stelle für Stelle aber nur
mäßig übereinstimmt. Das ist ein grober Hinweis auf das Rauschen zwischen zwei Requests, das
dieses Screening sonst nicht misst. Die Anweisung allein senkt Terra im Mittel um 0,35, bei 8 von
12 Stellen (ca. 67 %) fällt der Wert aber nicht.

Die Syntax-Stelle bleibt nur bei Terra D0 ruhig, und dort liegt sie an der Obergrenze. Bei Terra
D4 und bei Luna schwankt sie in beide Richtungen. Mit 2 Stellen je Zelle, eine je Fachgebiet, ist
diese Kontrolle nicht belastbar.

Die Grundlinie von Luna lässt sich nicht mit Studie 3 vergleichen: Die Stellen sind andere, und
die Anweisung ist neu. Einen Replay gibt es nur für Terra.

## Prompt-Cache

Der Plan setzte auf den Prompt-Cache des API: Alle Requests einer Bedingung beginnen mit demselben
Fülltext, nur der Code danach unterscheidet sie. Im Pilot meldete das API bei allen 5 Requests
`cached_tokens` = 0.

Danach prüften 16 Requests außerhalb der Datenbank den Cache am 20.11.2026, mit Terra und
`prose-16k` (16 702 Tokens). Das API meldet dabei `cache_write_tokens` (geschrieben) und
`cached_tokens` (gelesen):

| Versuch | Ergebnis |
|---|---|
| Derselbe Prompt zweimal, Abstand 20 s | Der erste Request schrieb 16 699 Tokens, der zweite las 16 699. Flex- und Standard-Tier gleich. |
| Gleicher Fülltext, anderes Code-Ende, 5 Requests nach 0, 0, 3, 10 und 30 s | kein Treffer, jeder Request schrieb den ganzen Prompt neu |
| Erst ein Request nur mit dem gemeinsamen Anfang (16 035 Tokens), dann 4 Requests mit Code nach 3, 0, 15 und 40 s | kein Treffer |

Das API cacht hier also nur identische Prompts, keinen gemeinsamen Anfang. Jede Messstelle zahlt
den vollen Eingabepreis. Nach Listenpreis ohne Cache hätte der geplante Umfang rund 13 $ für Terra
gekostet (760 Requests, mit Cache etwa 1,1 $), rund 2,6 $ für Luna (760 Requests) und rund 5,8 $
für Sol (100 Requests). Das Budget lag bei 3 $, deshalb wurde der Umfang gekürzt
(`HYPOTHESES.md`, Abschnitt "Abweichungen").

## Kosten

| Posten | Betrag |
|---|---|
| Laut Runner, alle 605 Requests in der Datenbank | 2,41 $ |
| Cache-Tests außerhalb der Datenbank, 16 Requests | rund 0,15 $ nach Listenpreis, vorsichtig mit 0,25 $ angesetzt |
| Gesamt | rund 2,6 $ von 3 $ |

Die Budgetgrenze im Runner stand auf 2,70 $, damit die Cache-Tests Platz hatten. Ob das API für
das Schreiben in den Cache einen Aufschlag verlangt, ist unbekannt. Der Runner rechnet mit dem
Listenpreis ohne Aufschlag, die Kosten könnten also zu niedrig sein.

## Grenzen

- **Screening:** ein Request je Messstelle und Bedingung, keine Wiederholungen, also kein Maß für
  das Rauschen. Alle Bedingungen eines Modells teilen dieselbe Grundlinie `none` (siehe E1).
- **Stichprobe:** 2 Fachgebiete, 3 oder 9 Semantik-Stellen je Fachgebiet und Variante. Bei Luna
  sind Zellen mit 6 und mit 18 Stellen gemischt.
- **Sättigung:** Terra D0 liegt an der Obergrenze 6,91 und kann kaum reagieren. Bei Luna liegen
  einzelne ausgewählte Stellen ebenfalls dort (siehe die Stellen in `expense` D4).
- **Modelle:** Sol nicht gemessen. Terra nur 7 von 19 Bedingungen, keine 64k und 128k.
- **Grundlinie Luna:** nicht mit Studie 3 vergleichbar, nur Terra hat einen Replay.
- **Fülltext:** ohne Bezug zum Code, nur eine Reihenfolge (Anweisung, Fülltext, Code).
- **Größen:** Tokens laut API (`prompt_tokens`), einschließlich System-Prompt und Code. Die
  Zielgrößen der Fülltexte zählen dagegen Tokens des Kodierers `o200k_base`
  (`corpus/fillers/SOURCES.md`).
- **Kosten:** ein möglicher Aufschlag für Cache-Schreibvorgänge ist nicht berücksichtigt.
- **Nachträgliche Entscheidungen:** `luna-more`, die Auswertung je Fachgebiet und die Prüfung der
  Stellen in `expense` D4 entstanden nach dem Blick auf erste Ergebnisse (`HYPOTHESES.md`,
  Abschnitt "Abweichungen").

## Folgerung

Bei Luna zeigt das Screening keinen Hinweis, dass die Sicherheit am ersten Token bis 128k
Fülltext sinkt. Wer eine größere Studie plant, muss ohne Cache mit dem vollen Eingabepreis je
Messstelle rechnen, die Grundlinie `none` mehrfach messen und für Terra Stellen wählen, die nicht
schon an der Obergrenze liegen.

## Reproduzierbarkeit

| Prüfung | Ergebnis |
|---|---|
| Auswertung | zweimal gelaufen, `results/analysis.json` und Ausgabe identisch |
| Replay der Metrik | `./verify.py` rechnet logit und erstes Token aus den Rohantworten (`responses.body`) nach: 604 Antworten, 0 Abweichungen von der Tabelle `token_logprobs` |
| Geheimnis-Scan | 0 Treffer des API-Keys in 5 759 Zeilen eines Text-Dumps von `results/experiment.sqlite`, Positivkontrolle (Modellname) 958 Treffer. Der Dump ist nicht abgelegt. |
| Datenbank | 7,3 MB für 605 Requests. Die 18 Fülltexte (2,3 MB) liegen nur einmal in der Tabelle `artifacts`, `requests.body` trägt nur den Platzhalter `{{filler:<sha256>}}`. |
| Eingefrorener Korpus von Studie 3 | `../study3/corpus/manifest.json` unverändert, SHA-256 `22974bb9143761cc47e00b2746e249bbb3dd5718cfbb3f03f17048bb72cb8c5f`, entspricht `HYPOTHESES.md` |

Die Befehle laufen in `study4`:

```zsh
./build_corpus.py --check
./run.py run --stage <name>   # name: pilot, ctx-luna, replay, luna, luna-more, terra
./analyze.py
./verify.py   # Replay der Metrik, Auswertung zweimal, Geheimnis-Scan
```
