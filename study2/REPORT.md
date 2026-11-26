# Studie 2: Liegen die Logprobs bei gut lesbarem Code weiter auseinander?

**TL;DR:** In dieser Studie ja, als Gesamteffekt und in der abgeschwächten Form. Vollständig schlechter Code senkt die Sicherheit bei Sol und Terra in 6 von 6 Fachgebieten deutlich. Der Effekt stammt aber vor allem aus falschen Namen, falschen Typen und Big Ball of Mud. Veränderlichkeit, auch mit Thread-Zugriff, zeigt keinen Effekt. Es bleibt offen, ob das Lesbarkeit misst oder Nähe zu üblichem Code, und die Sicherheit bleibt auch bei schlechtem Code meist hoch.

## Ergebnis

Differenz von `logit(P(top1))`, gut − schlecht, gemittelt je Snippet, danach über Fachgebiete. Positiv heißt, dass guter Code sicherer ist. In Klammern steht das 95-%-Bootstrap-Intervall, dahinter die Fachgebiete mit positivem/negativem Vorzeichen.

| Vorab festgelegt | Luna, nur 3 zurückgehaltene Gebiete | Sol `gpt-6-sol`, 6 Gebiete | Terra `gpt-6.1-terra`, 6 Gebiete |
|---|---|---|---|
| **P1** Mittel aller Dimensionen | +0,37, 2/1: **nicht repliziert** | +0,50 (0,26…0,72), 6/0: **gestützt** | +0,51 (0,21…0,84), 5/1: **gestützt** |
| **P2** `ALL_GOOD` − `ALL_BAD` | +2,43, 3/0: **repliziert** | +1,82 (1,12…2,48), 6/0: **gestützt** | +1,96 (1,43…2,69), 6/0: **gestützt** |

Absolute Werte für `ALL_GOOD` und `ALL_BAD`, je 30 Stellen (Luna `ALL_BAD`: 29):

| Modell | mittleres P(top1) | Anteil P < 0,9 | Soll-Treffer |
|---|---|---|---|
| Luna | 0,944 → 0,850 | 13 % → 45 % | 0,80 → 0,48 |
| Sol | 0,991 → 0,895 | 3 % → 30 % | 0,97 → 0,63 |
| Terra | 0,989 → 0,871 | 3 % → 33 % | 0,97 → 0,70 |

Der Gewinn ist also nicht nur ein ruhigerer Abstand: Schlechter Code senkt zugleich die Trefferquote. Die starke Form „Logits liegen dicht beieinander“ gilt weiterhin nicht, denn auch bei `ALL_BAD` liegt das mittlere P(top1) bei 0,85 bis 0,90.

## Einzelne Dimensionen

Explorativ, ohne Korrektur für 14 Vergleiche. Luna steht hier über alle 6 Gebiete, enthält also die Entwicklungsdaten.

| gut gegen … | Luna | Sol | Terra |
|---|---|---|---|
| Struktur: Big Ball of Mud | +2,83, 6/0 | +1,16, 6/0 | +1,58, 5/1 |
| Typen: falsch (`double`, `Boolean` als Status) | +1,35, 6/0 | +0,59, 5/1 | +1,47, 6/0 |
| Benennung: falsch | +1,44, 5/1 | +1,09, 5/1 | +0,69, 4/2 |
| Benennung: technisch | +1,97, 6/0 | +0,82, 5/1 | +0,82, 4/2 |
| Pattern: missbraucht | +0,37, 3/3 | +0,63, 5/1 | +0,34, 4/2 |
| Pattern: `if`-Kaskade | +0,06, 3/3 | +0,89, 5/1 | +0,37, 4/2 |
| Struktur: God Class | +0,57, 4/2 | +0,30, 4/1 | +0,31, 3/2 |
| Typen: generisch (`Map`, `Object`) | −0,03, 3/3 | +0,21, 4/2 | +0,31, 4/1 |
| Clean Code: Flags und Duplikate | +0,37, 3/3 | +0,41, 4/2 | +0,06, 4/2 |
| Clean Code: lange Methode | −0,09, 3/3 | +0,22, 3/3 | +0,33, 3/3 |
| Funktional: versteckte Seiteneffekte | +0,19, 4/2 | +0,31, 3/3 | +0,40, 3/2 |
| Funktional: Schleifen, Ausgabeparameter | −0,17, 3/3 | +0,23, 3/3 | +0,44, 4/2 |
| Veränderlich: Setter | −0,04, 4/2 | +0,06, 1/3 | +0,10, 2/2 |
| Veränderlich: fremder Thread | +0,33, 5/1 | +0,03, 2/2 | −0,02, 1/2 |

Über alle Dimensionen wirkt „falsch“ stärker als „bloß technisch oder umständlich“, mit Intervallen über alle Modelle nur bei den falschen Stufen:

| Stufe | Luna | Sol | Terra |
|---|---|---|---|
| schlecht B (falsch, irreführend) | +0,98 (0,53…1,45) | +0,60 (0,38…0,87) | +0,65 (0,45…0,89) |
| schlecht A (generisch, umständlich) | +0,32 (−0,09…0,63) | +0,39 (0,02…0,78) | +0,38 (−0,01…0,81) |

**Vorhersagen aus der Entwicklung:** Gehalten haben P2, Ball of Mud, falsche Typen und technische Namen, die beiden letzten mit einem einzelnen Gegenbeispiel bei Sol oder zweien bei Terra. Lange Methode und Thread-Zustand sagten einen Effekt voraus, der auf den zurückgehaltenen Gebieten und bei Sol und Terra ausblieb. Die `if`-Kaskade sollte keinen Effekt zeigen, bei Sol zeigte sie +0,89.

**Faktorplan:** Benennung × Typen × Veränderlichkeit, alle 6 Gebiete. Sol und Terra wurden nachträglich gemessen, siehe „Nachmessung: Faktorplan auf Sol und Terra“ unten. Haupteffekt je Faktor, gut − schlecht, gemittelt über die Stufen der anderen beiden:

| Faktor | Luna | Sol | Terra |
|---|---|---|---|
| Benennung | +1,42 (0,85…1,88), 6/0 | +0,77 (0,69…0,85), 6/0 | +0,94 (0,71…1,17), 6/0 |
| Typen | +0,19 (−0,15…0,51), 4/2 | +0,56 (0,39…0,74), 6/0 | +0,58 (0,19…0,94), 5/1 |
| Veränderlichkeit | −0,12 (−0,60…0,31), 3/3 | +0,06 (−0,36…0,46), 4/2 | +0,05 (−0,84…0,85), 3/3 |
| Summe der Haupteffekte | +1,49 | +1,39 | +1,57 |
| beobachtet: alle drei gut − alle drei schlecht | +1,78 (1,11…2,62), 6/0 | +1,45 (0,94…1,93), 6/0 | +1,55 (0,28…2,90), 5/1 |
| Summe der drei Einzelumschaltungen ab „alles gut“ | +3,60 (1,18…6,51), 6/0 | +0,49 (−0,63…1,73), 3/3 | +0,04 (−1,19…1,26), 3/3 |

Benennung wirkt bei allen drei Modellen, Typen bei Sol und Terra, Veränderlichkeit bei keinem. Die Summe der Haupteffekte trifft die beobachtete Kombination bei allen drei Modellen auf 0,3 Logit genau. Die Wechselwirkungen gleichen sich also im Mittel aus. Die Vorhersage aus einzelnen Umschaltungen am guten Eckpunkt beruht auf nur je einer Zelle pro Faktor. Bei Luna liegt sie deutlich über dem beobachteten Wert, bei Sol und Terra darunter, und dort schließen die Intervalle die 0 ein. Die frühere Aussage „die Effekte addieren sich nicht“ stützte sich nur auf diese Größe bei Luna und hält bei Sol und Terra nicht.

**Falsifikation:** Die Annahme, schlecht A sei mindestens so sicher wie gut, trifft im Mittel nicht zu, aber zwei Intervalle berühren die 0. Einzelne Stufen liegen tatsächlich gleichauf, etwa `Map`/`Object` und lange Methode.

## Superbeispiele: Illustration, kein Beleg

Mittleres P(top1) an 10 Semantik-Stellen. Diese Beispiele habe ich gezielt mit Luna konstruiert und ausgewählt, Sol und Terra haben sie danach unverändert gemessen.

| Beispiel | Luna | Sol | Terra |
|---|---|---|---|
| Versand: klar → irreführend | 0,987 → 0,757 | 0,969 → 0,799 | 1,000 → 0,869 |
| Gutschein: klar → irreführend | 0,952 → 0,825 | 0,998 → 0,861 | 1,000 → 0,957 |
| Urlaub: klar → irreführend | 0,892 → 0,764 | 0,999 → 0,892 | 0,951 → 0,951 |

Einzelstellen aus „Versand“ auf Sol. Quelle: `corpus/super/shipping/`, beide Fassungen berechnen dasselbe.

| klar | Tokens |
|---|---|
| `return parcels.stream().map(Parcel::value).` | `reduce` 1,000 |
| `return goodsValue().isAtLeast(` | `FREE` 1,000 |
| `return switch (` | `zone` 1,000 |

| irreführend | Tokens |
|---|---|
| `DogObserver.` | `temperature` 0,278, `observe` 0,195, `update` 0,149 |
| `return Boolean.` | `TRUE` 0,563, `FALSE` 0,391, `value` 0,045 |
| `for (` | `Object` 0,595, `int` 0,403 |

Alle Stellen aller Fassungen stehen in `results/super_tables.md`.

## Grenzen

- **Primärgröße ist nicht der Abstand selbst:** `logit(P(top1))` ist eine untere Schranke, weil oft nur ein Token geliefert wird. Bei Sol sind das 87 % der Stellen. Der echte Abstand ist nur an den ungesättigten Stellen messbar und zeigt ein gemischtes Bild, etwa Luna P2 −0,20 (1/3) und Benennung falsch −0,57 (1/3). Terra P2 liegt dagegen bei +1,72 (3/0).
- **Sättigung:** 72 % (Sol) und 74 % (Terra) der Stellen liegen am Deckel P ≥ 0,999. Das liegt unter der Grenze von 90 %, aber kleine Einzeleffekte können verdeckt sein. Das betrifft auch das Nullergebnis bei Veränderlichkeit.
- **Kontrolle unsauber:** Syntax-Stellen sollten keinen Effekt zeigen. Je Snippet gibt es nur eine, sie streuen stark, zum Beispiel Luna P2 +0,51 (−2,03…3,09) und Sol Thread −2,47. Das Instrument ist also auch dort nicht ruhig. P2 ist dort bei Sol und Terra nicht eindeutig: +0,63 und +0,88, Intervalle bis 0, meist am Deckel.
- **Lesbarkeit oder Üblichkeit:** Die Daten können beide Deutungen nicht trennen. Für „Üblichkeit“ spricht, dass reale, aber lesbare Umwege wie lange Methoden nicht auffallen, während Fremdnamen und Zyklen auffallen.
- **Nicht deckungsgleiche Stellen:** Die Stellen sind per Regel gewählt und je Stufe verschieden. `ALL_BAD` enthält deshalb andere Stellenarten als `ALL_GOOD`. Bereinigung um die Prefix-Länge ändert P1 kaum (Sol +0,52, Terra +0,54, Luna +0,66), andere Unterschiede der Stellen bleiben aber.
- **Kleine Stichprobe:** 6 Fachgebiete mit 5 Semantik-Stellen je Snippet. Luna war Entwicklungsmodell, seine Prüfung beruht auf nur 3 Gebieten. `reservation` trägt P1 kaum (Sol +0,07, Terra −0,06).
- **Korpus von KI:** Ein Review fand vor der Messung Vermischungen von Dimensionen, die behoben wurden. Kleinere Punkte blieben, etwa erfundene Füllzweige in `pattern/bad_a` und dünnere Fachlichkeit in `ALL_BAD`. Autor und Prüfer kannten die Hypothese.
- **Clean Code 2025:** Die Dimension folgt allgemein bekannten Regeln. Den Buchtext habe ich nicht geprüft.
- **Andere Modelle als Studie 1:** Die Sonde führte zu `gpt-6-sol` statt `gpt-5.6-sol`, außerdem läuft hier alles auf Flex, und die Stellenregel ist neu. Ein kleiner Effekt bei `gpt-5.6-sol` in Studie 1 widerspricht dem Ergebnis hier also nicht direkt.
- **Nur diese Chat-Anweisung:** Alle Werte gelten unter dem System-Prompt aus Studie 1.
- **Modellversionen:** Das zurückgemeldete `model` trägt keinen datierten Snapshot, und `gpt-5.6-luna` wich in der Sonde zwischen Standard und Flex stark ab (0,80 gegen 0,985 am selben Prompt). Das Rauschen je Stelle liegt bei 0,27 (Luna), 0,08 (Sol) und 0,13 (Terra) Logit, gemessen an 74 bis 75 Stellen.

## Modelle und Abweichungen

| Klasse | Modell | Grund |
|---|---|---|
| Luna | `gpt-5.6-luna` | `gpt-6-luna` liefert keine Logprobs |
| Sol | `gpt-6-sol` | `gpt-6.1-sol` lehnt `reasoning_effort: none` ab (HTTP 400) |
| Terra | `gpt-6.1-terra` | neueste Fassung, die Logprobs ohne Reasoning-Tokens liefert |

Alle Abweichungen stehen in `HYPOTHESES.md`. Der Faktorplan lief wie geplant zunächst nur auf Luna. Sol und Terra wurden auf Wunsch nachgemessen, siehe den letzten Abschnitt. Zwei Fehler in den Skripten fielen im Lauf auf und sind behoben, keiner betrifft die Rohdaten: `--status` löschte die abgeleitete Tabelle `sites`, und die Vollständigkeitsprüfung stolperte über eine gemeinsame Datei von `coupon` v1 und v2. Eine Stelle von Luna (`order/combined.ALL_BAD`) lieferte in 3 Versuchen eine leere Antwort und gilt als aufgegeben.

## Reproduzierbarkeit

| Prüfung | Ergebnis |
|---|---|
| Kosten | 0,3576 $ (ca. 0,32 € beim Kurs 1,1224 $/€ aus Studie 1) von 1 € |
| Korpus | 190 Varianten, kompiliert, Harness-Ausgabe je Gruppe identisch |
| Replay | `token_logprobs` aus Rohantworten neu aufgebaut: 5141 Zeilen identisch |
| Auswertung | `analyze.py` zweimal gelaufen, `analysis.json` identisch |
| Geheimnis-Scan | 0 Treffer in 16 608 Zeilen, Positivkontrolle schlug an |
| Eingefrorener Korpus | `corpus/manifest.json`, SHA-256 `f2f7af18…330d`, entspricht dem Eintrag in `HYPOTHESES.md` |
| Datenbank Studie 1 | unverändert, SHA-256 `8de14950…ef59` |

```bash
./build_corpus.py                                  # Korpus bauen und prüfen
./run.py run --stage sol-core --dry-run            # Prognose, Stufen in corpus/stages.json
./run.py run --stage sol-core                      # bereits Fertiges wird übersprungen
./analyze.py --scenarios order,transfer,claim,loan,billing,reservation
./verify.py
```

## Nachmessung: `billing/naming` an denselben Positionen

Das Paar hat nur Namen getauscht, die Stellen waren aber im ersten Vergleich je Fassung per Hash gewählt. Nachgemessen sind deshalb alle 57 Kandidaten der Regel, nach Position gepaart. Das Paar war nachträglich nach Effektgröße ausgewählt, die Nachmessung ist also keine unabhängige Bestätigung.

| Modell | Semantik-Stellen | P(top1) fachlich → technisch | Anteil P < 0,9 | logit-Differenz | vorn/hinten/gleich | Syntax, logit-Differenz |
|---|---|---|---|---|---|---|
| Luna | 42 | 0,900 → 0,821 | 24 % → 43 % | +1,23 | 32/9/1 | +0,10 |
| Sol | 42 | 0,982 → 0,928 | 2 % → 21 % | +1,36 | 20/3/19 | −0,21 |
| Terra | 42 | 0,970 → 0,930 | 10 % → 21 % | +0,99 | 19/4/19 | −0,08 |

Die Vorhersage traf zu: Der Effekt schrumpft gegenüber dem Hash-Vergleich (Luna +4,28, Sol +2,26, Terra +2,49), bleibt aber bestehen. Die Syntax-Kontrolle ist hier sauber. Stellen im Detail: `results/aligned.md`. Kosten 0,0375 $, Summe Studie 2 mit Nachmessung 0,3951 $.

## Nachmessung: Faktorplan auf Sol und Terra

Gemessen am 08.11.2026 nach Abschluss der Studie, mit unverändertem Korpus (`corpus/manifest.json`, SHA-256 `f2f7af18…330d`). Die Stufen `sol-factorial` und `terra-factorial` stammen aus `corpus/stages.json`. Je Modell waren es 324 Stellen, davon 72 schon aus `*-core` vorhanden (`NgTgMg`, `ALL_BAD`). Neu angefragt wurden je 252 Stellen, keine wurde aufgegeben. Vorab gab es keine gerichtete Vorhersage, Additivität war in `HYPOTHESES.md` als explorativ geführt. Das Ergebnis steht im Abschnitt „Einzelne Dimensionen“ unter **Faktorplan**.

Nebenwirkung auf die übrigen Zahlen: `analyze.py` zieht die Bootstrap-Stichproben für alle Modelle aus einem gemeinsamen Zufallsgenerator. Jetzt zieht es zusätzlich Stichproben für den Faktorplan von Sol und Terra, deshalb verschieben sich bei Sol und Terra einzelne Intervallgrenzen um bis zu 0,04. Ein Beispiel ist Sol P2: früher 1,12…2,48, jetzt 1,12…2,52. Mittelwerte und Vorzeichenzählungen bleiben unverändert, die Tabellen oben zeigen die früheren Intervalle.

| Prüfung | Ergebnis |
|---|---|
| Kosten der Nachmessung | 0,1162 $ (Sol 0,078 $, Terra 0,038 $) |
| Summe Studie 2 | 0,5113 $ (ca. 0,46 €) von 1 € |
| Replay | 5755 Zeilen `token_logprobs` aus Rohantworten neu aufgebaut, identisch |
| Auswertung | zweimal gelaufen, `analysis.json` identisch (`91b504fa…1292`) |
| Geheimnis-Scan | 0 Treffer in 19 939 Zeilen, Positivkontrolle schlug an |
