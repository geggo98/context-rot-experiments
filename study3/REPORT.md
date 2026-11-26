# Studie 3: Verstärkt sich der Effekt, wenn der Code schrittweise schlechter wird?

**TL;DR:** Im Trend ja, Stufe für Stufe nur teilweise. Bei Luna auf den zurückgehaltenen Gebieten sowie bei Terra und Sol sinkt die Sicherheit über beide Leitern (in je mindestens 5 von 6 beziehungsweise 3 von 3 Gebieten). Sauber schrittweise fällt nur die reine Namens-Leiter, voll erfüllt von Terra. Die Leiter mit gemischten Mängeln fällt in Sprüngen und erholt sich zwischendurch. Der Effekt liegt fast nur an Stellen, an denen ein Fachname erwartet wird.

## Leitern

- **Stufenleiter:** S0 sauber, S1 generische Typen, S2 lange Methode und Flags, S3 Veränderlichkeit mit Thread, S4 Big Ball of Mud, S5 technische Namen, S6 falsche Namen. Jede Stufe behält die Mängel der vorigen. Je Stufe sind es 5 Fach-, 4 Boilerplate- und 1 Syntax-Stelle.
- **Dosis-Leiter, nur Namen, mechanisch:** D0 fachlich, D1 Hälfte technisch, D2 alle technisch, D3 Hälfte falsch und Rest technisch, D4 alle falsch. Alle Stufen haben dieselben Positionen.

Alle Varianten eines Fachgebiets liefern im Harness dieselbe Ausgabe.

## Ergebnis

Steigung von `logit(P(top1))` je Stufe, Semantik-Stellen. In Klammern das 95-%-Intervall. Luna zählt nur auf den 3 zurückgehaltenen Gebieten.

| Leiter | Luna (3 Gebiete) | Terra (6 Gebiete) | Sol (6 Gebiete) |
|---|---|---|---|
| Stufen, Trend | −0,18, 3/3: repliziert | −0,16 (−0,26…−0,08), 6/6, p = 0,0004: **gestützt** | −0,19 (−0,27…−0,10), 6/6, p = 0,0002: **gestützt** |
| Stufen, schrittweise | nein | nein: S3→S4 steigt um 0,39 | nein: 3,5 von 6 Schritten fallen, S3→S4 steigt um 0,53 |
| Dosis, Trend | −0,31, 3/3: repliziert | −0,30 (−0,41…−0,20), 6/6, p < 0,001: **gestützt** | −0,24 (−0,36…−0,11), 5/6, p = 0,0007: **gestützt** |
| Dosis, schrittweise | ja, aber Syntax-Trend −0,20 | **ja:** 3,2 von 4 Schritten fallen | nein: 2,3 von 4 fallen |

### Mittelwerte je Stufe, alle 6 Gebiete

Luna-Werte enthalten hier die Entwicklungsdaten.

| Stufe | logit Luna | logit Terra | logit Sol | P(top1) Sol | P < 0,9 Sol | gesättigt Sol |
|---|---|---|---|---|---|---|
| S0 sauber | 4,26 | 6,35 | 6,23 | 0,977 | 7 % | 83 % |
| S1 generische Typen | 4,39 | 6,15 | 6,20 | 0,992 | 4 % | 70 % |
| S2 lange Methode, Flags | 3,52 | 5,19 | 5,16 | 0,921 | 22 % | 57 % |
| S3 Thread | 3,47 | 5,24 | 4,90 | 0,915 | 22 % | 56 % |
| S4 Ball of Mud | 3,63 | 5,63 | 5,43 | 0,946 | 15 % | 57 % |
| S5 technische Namen | 3,65 | 5,44 | 5,30 | 0,937 | 13 % | 54 % |
| S6 falsche Namen | 2,96 | 5,17 | 4,99 | 0,936 | 20 % | 37 % |

| Stufe | logit Luna | logit Terra | logit Sol | P(top1) Sol | P < 0,9 Sol | gesättigt Sol |
|---|---|---|---|---|---|---|
| D0 fachlich | 4,92 | 6,69 | 6,58 | 0,996 | 0 % | 89 % |
| D1 halb technisch | 4,55 | 6,06 | 6,02 | 0,961 | 9 % | 74 % |
| D2 ganz technisch | 4,35 | 5,82 | 5,75 | 0,965 | 17 % | 70 % |
| D3 halb falsch | 3,59 | 5,57 | 5,55 | 0,952 | 15 % | 65 % |
| D4 ganz falsch | 3,89 | 5,42 | 5,60 | 0,943 | 17 % | 63 % |

## Befunde

- **Fachstellen tragen den Effekt:** Steigung der Stufenleiter an Fachstellen −0,31 (Luna), −0,26 (Terra), −0,33 (Sol), je 6/6. An Boilerplate-Stellen −0,03, −0,05, −0,01. Vorhergesagt und auf allen Modellen eingetreten.
- **Größter Einzelschritt:** S1→S2 (lange Methode, Flags): Terra +0,96 (0,42…1,46), Sol +1,04 (0,43…1,64). In Studie 2 zeigte diese Dimension allein keinen Effekt, hier wirkt sie auf bereits generischen Typen. Ob das eine Wechselwirkung ist, zeigt dieser Plan nicht.
- **Ball of Mud verbessert die Werte:** S3→S4 ist bei Sol um 0,53 (0,12…1,00) sicherer. In Studie 2 war Ball of Mud der stärkste Einzeleffekt. Mögliche Ursache ist das Muster aus sich wiederholendem Zugriffscode, das ist aber nicht geprüft.
- **Falsche Namen senken zuletzt noch:** S5→S6 Terra +0,27 (0,10…0,49), Sol +0,31 (0,02…0,59), Luna +0,69 (0,18…1,16).
- **Vorhersage zur Mischung nicht bestätigt:** Der Rückprall D3→D4 aus der Luna-Entwicklung erschien auf den zurückgehaltenen Gebieten nicht (0,00), auch nicht bei Terra (+0,15) und kaum bei Sol (−0,05).

## Illustration: nachträglich ausgewählt, kein Beleg

**Einzelne Stelle, `warehouse`, Dosis-Leiter.** Dieselbe Position, nur die Namen ändern sich. Ausgewählt aus 54 Semantik-Stellen als stärkster gemeinsamer Abfall ohne Anstieg über 0,02. 22 von 54 Stellen (ca. 41 %) steigen bei keinem Modell.

| Stufe | Code bis zur Messstelle | Luna | Sol | Terra |
|---|---|---|---|---|
| D0 | `public int adjusted(int baseSeconds, Units picked) { return` | 0,994 | 1,000 | 1,000 |
| D1 | wie D0, Namen an früherer Stelle geändert | 0,977 | 1,000 | 0,999 |
| D2 | `public int handle(int input, Data num) { return` | 0,946 | 0,837 | 0,589 |
| D3 | wie D2, Namen an früherer Stelle geändert | 0,939 | 0,767 | 0,579 |
| D4 | `public int harpooned(int windForce, Vintage rainGauge) { return` | 0,523 | 0,549 | 0,598 |

Tokens bei Sol: D0 `base` 1,000; D2 `input` 0,837, `Math` 0,118; D4 `Math` 0,549, `wind` 0,380, `ke` 0,051.

**Ganzes Fachgebiet, Dosis-Leiter, logit:** `expense` auf Luna 5,36 → 4,93 → 3,80 → 3,66 → 3,43, auf Sol 6,43 → 6,47 → 5,59 → 5,13 → 5,19. `ticketing` auf Terra 6,91 → 6,25 → 6,22 → 5,15 → 4,94.

## Grenzen

- **Syntax-Kontrolle:** Je Stufe nur eine Stelle. Bei der Dosis-Leiter ist die Syntax-Steigung bei Luna (−0,28) fast so groß wie der Effekt, bei Terra −0,14. Bei Sol ist sie −0,04, bei der Stufenleiter überall klein (−0,03 bis +0,07).
- **Stellen der Stufenleiter:** S0 bis S4 messen verschiedene Stellen. Die Mischung Fach/Boilerplate ist fest, die Mischung der Auslöser nicht (`return` 21 gegen 7 in S0 und S4 vor der Kürzung). Nur S4 bis S6 und die Dosis-Leiter sind deckungsgleich.
- **Reihenfolge:** Die Mängel kamen in einer einzigen festen Reihenfolge. Einzelschritte können deshalb von den vorigen Stufen abhängen.
- **Sättigung:** Bei Sol 37 % bis 89 %, je nach Stufe, bei P ≥ 0,999. Absolute P(top1) sind nicht monoton, S1 liegt bei Sol über S0.
- **Auch fachfremde Namen bleiben vorhersagbar:** Viele Stellen in D4 sind Kopien schon gesehener Namen und deshalb sicher.
- **Stichprobe:** 6 Gebiete, 9 Semantik-Stellen je Stufe, kein Mehrfachvergleich. Korpus von KI, Autor und Prüfer kannten die Hypothese. Einzelne Stufen-Namen wie `db` und `screen` kommen in `parking` und `ticketing` schon vor S5, `*Factory` fehlt in S6.
- **Luna:** Das Entwicklungsmodell zählt nur auf 3 Gebieten.

## Reproduzierbarkeit

| Prüfung | Ergebnis |
|---|---|
| Kosten | 0,8716 $ (ca. 0,78 € beim Kurs 1,1224 $/€) von 1 € |
| Korpus | 72 Varianten, Harness-Ausgabe je Gebiet identisch, 720 Stellen |
| Replay | 3811 Zeilen aus Rohantworten identisch |
| Auswertung | zweimal gelaufen, `analysis.json` identisch |
| Geheimnis-Scan | 0 Treffer in 12 766 Zeilen, Positivkontrolle schlug an |
| Eingefrorener Korpus | SHA-256 `22974bb9…8c5f`, entspricht `HYPOTHESES.md` |
| Datenbanken Studie 1 und 2 | unverändert |

```bash
./build_corpus.py
./run.py run --stage sol-all
./analyze.py --scenarios parking,payroll,warehouse,ticketing,rental,expense
./verify.py
```

## Interaktive Ansicht

`viz/index.html` zeigt jede Stufe jedes Fachgebiets mit allen Messstellen, den rohen Top-5-Tokens je Modell als Balken, P(top1) und logit, dem Verlauf einer Position über die Leiter und den Kurven aus `results/analysis.json`. Über einen OpenAI- oder OpenRouter-Key lassen sich dieselben Stellen live gegen beliebige Modelle abfragen, mit identischem System-Prompt und gleicher Metrik. Der Key bleibt im Speicher der Seite. Neu bauen nach Änderungen an Daten oder `viz/template.html`:

```bash
./viz/build_viz.py
```

Zusätzlich gibt es je Fachgebiet eine kurze Beschreibung, was der Code tut, und eine wählbare Stufe „S0 + Kommentare“ (`viz/commented/`). Diese Fassung wurde nachträglich für die Ansicht geschrieben und ist nicht Teil der Studie, sie hat keine gespeicherten Messwerte. `viz/check_commented.py` stellt sicher, dass ohne die Kommentarzeilen exakt S0 übrig bleibt. Die Messstellen von S0 und D0 liegen dort also im selben Code und lassen sich live abfragen. Unabhängige Prüfer fanden in den Kommentaren keine falsche Aussage über den Code; ein nur bedingt richtiger Kommentar in `warehouse` ist korrigiert.

Geprüft: Mittelwerte je Stufe stimmen mit `analysis.json` überein, und die in JavaScript nachgebaute Metrik ergibt an allen 2160 gespeicherten Messwerten dasselbe wie `analyze.py`.
