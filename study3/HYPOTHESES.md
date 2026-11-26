# Studie 3: Vorab festgelegte Hypothesen

Festgeschrieben vor dem ersten Request. Budget: neu 1,00 $ (ca. 0,89 € beim Kurs aus Studie 1), eigene Datenbank.

## Frage

Lässt sich die Code-Qualität schrittweise verschlechtern, sodass die Sicherheit des Modells schrittweise sinkt? Studie 2 zeigte nur gut gegen schlecht.

## Leitern

- **Stufenleiter S0 bis S6, kumulativ:** S0 sauber, S1 generische Typen, S2 schlechte Form, S3 Veränderlichkeit mit Thread, S4 Big Ball of Mud, S5 technische Namen, S6 falsche Namen. S0 bis S4 von Hand, S5 und S6 mechanisch aus S4.
- **Dosis-Leiter D0 bis D4, nur Namen, mechanisch aus S0:** D1 Hälfte technisch, D2 alle technisch, D3 Hälfte falsch und Rest technisch, D4 alle falsch. Reihenfolge per Hash. **Dieselben Positionen in allen Stufen**, also streng paarweise.

Die Stufenleiter beantwortet die Frage breit. Ihre Stellen sind in S0 bis S3 je Stufe verschieden, S4 bis S6 teilen dieselben Positionen. Die Dosis-Leiter ist der saubere Test, misst aber nur Namen.

**Stellenauswahl der Stufenleiter:** je Stufe 15 Semantik-Stellen mit fester Zusammensetzung, 8 mit Fachbezeichner und 7 mit JDK-Name oder Schlüsselwort als Gold-Token. Stellen, deren ganze Zeile schon im Präfix steht, werden nicht gemessen. Sonst vergliche M1 ab S1 eine andere Art Stelle als in S0: der Anteil von JDK und Schlüsselwörtern steigt von 20 % auf 67 % der Kandidaten, der Anteil kopierter Zeilen von 2 % auf 25 bis 33 %. Damit misst M1 die Wirkung der Duplikate nur über den Kontext, nicht über das Abschreiben.

Die Rauschschwelle aus wiederholten Requests erfasst den Unterschied zwischen verschiedenen Stellen nicht. Für die Schritte bis S4 enthält ein Einzelschritt deshalb auch Stichprobenrauschen.

## Modelle

`gpt-5.6-luna` zur Entwicklung, `gpt-6.1-terra` und `gpt-6-sol` zur Nachmessung, wie in Studie 2 direkt über OpenAI mit `service_tier: flex`. Der System-Prompt ist unverändert.

## Hypothesen

Größe: mittleres `logit(P(top1))` je Stufe an Semantik-Stellen, je Fachgebiet.

- **M1 (primär), Stufenleiter:** negative Steigung über die Stufen.
- **M2 (primär), Dosis-Leiter:** negative Steigung über die Stufen.
- **Schrittweise:** Anzahl fallender Einzelschritte. Zufällig zu erwarten wäre die Hälfte. Gemessen wird außerdem jeder Einzelschritt.
- **Kontrolle:** keine Steigung an Syntax-Stellen.

Aus Studie 2 ist bekannt, dass Veränderlichkeit und Form kaum wirkten. Die Schritte S1 bis S3 könnten also flach bleiben. Eine fallende Steigung allein belegt deshalb kein schrittweises Verhalten.

**Gestützt** heißt für Terra und Sol je Modell und Leiter: Steigung in mindestens 5 von 6 Fachgebieten negativ, Bootstrap-Intervall ohne 0 und Permutationstest p < 0,05. **Schrittweise gestützt** heißt zusätzlich: im Mittel fallen mindestens 4 von 6 Schritten (Stufenleiter) oder 3 von 4 (Dosis), und kein mittlerer Einzelschritt steigt um mehr als das Rauschen. Luna zählt nur auf `ticketing`, `rental`, `expense`. Bei Sättigung über 90 % lautet das Ergebnis „nicht messbar“.

## Ablauf

1. Luna auf `parking`, `payroll`, `warehouse`.
2. Einfrieren: Korpus, Auswertung, gerichtete Vorhersagen. Die Reihenfolge der Stufen darf bis dahin begründet geändert werden.
3. Luna auf den zurückgehaltenen Gebieten.
4. Terra, dann Sol, unverändert, auf allen 6 Gebieten.
5. Rauschen an einer festen Teilmenge.
6. Illustration: nachträglich die klarste Leiter auswählen und als Auswahl kennzeichnen.

## Abweichungen

- **Vor dem ersten Request: Stellen.** Ein Review ohne Messwerte fand, dass die Stellenart mit der Stufe kippt (Boilerplate-Kandidaten 20 % in S0, 67 % in S4) und S4 bis S6 unnötig verschiedene Stellen zogen. Jede Stufe misst nun feste Anteile (5 Fach-, 4 Boilerplate-, 1 Syntax-Stelle) ohne kopierte Zeilen, S4 bis S6 teilen ihre Positionen. Beide Stellenarten werden auch getrennt berichtet.
- **Vor dem ersten Request: Umfang.** Die Leitern sind länger als geplant, 15 Semantik-Stellen hätten das Budget überschritten. Deshalb 9 Semantik-Stellen je Stufe, 1 Syntax-Stelle.
- **Offene Mischung:** Die Art des Auslösers (`return`, `=`, `.`) bleibt zwischen den Stufen nicht gleich, etwa `return` 21 gegen 7 in S0 und S4.
- **Vor Terra und Sol: Rauschen.** Wegen der Kosten nur noch S0 und S6, statt S0, S6, D0, D4.

## Einfrieren (vor Luna-Prüfung, Terra und Sol)

Stand: `corpus/manifest.json` SHA-256 `22974bb9143761cc47e00b2746e249bbb3dd5718cfbb3f03f17048bb72cb8c5f`, `build_corpus.py` `4f993ad99623ea0a3ce7a5f2d1432e547e5aa3d3d38d66e6d28b11412d2d46bf`, `analyze.py` `bde7cae896b6b3d2600b94eaab3a43beabbe9b51d4d140683296cfdd5e900a7e`.

Grundlage ist Luna auf `parking`, `payroll`, `warehouse` (Stufen unverändert, keine Fassung verworfen). Gerichtete Vorhersagen für die zurückgehaltenen Gebiete (Luna) und alle 6 Gebiete (Terra, Sol):

| Vorhersage | Luna Entwicklung |
|---|---|
| M1 Stufenleiter: Steigung negativ | −0,19 je Stufe, 3/3, p = 0,033 |
| M2 Dosis-Leiter: Steigung negativ | −0,30 je Stufe, 3/3, p = 0,003 |
| Die Stufenleiter fällt an Fachstellen, kaum an Boilerplate-Stellen | Fach −0,32, Boilerplate −0,04 |
| **Mischung am schlechtesten:** D3 (halb falsch) liegt unter D2 und unter D4, D4 steigt also wieder | D2→D3 +1,00 (3/0), D3→D4 −0,61 (0/3) |
| Stufenleiter nicht „schrittweise gestützt“: Einzelschritte schwanken | fallend 3, 2 und 4 von 6 Schritten |

Die Syntax-Steigung der Dosis-Leiter war mit −0,36 schon in der Entwicklung nicht ruhig, bei nur einer Syntax-Stelle je Stufe. Die Kontrolle ist dort also schwach.

## Nach dem Einfrieren

- **`analyze.py` geändert, Datenbank-Zugriff:** Das Öffnen im Nur-Lese-Modus scheiterte an der WAL-Datei. Keine Auswirkung auf Ergebnisse.
- **`terra-all` unterbrochen:** Mein Zeitlimit brach den Lauf ab, der Neustart übersprang das Fertige. Es gab 13 Antworten mit HTTP 429, alle erneut gestellt.
