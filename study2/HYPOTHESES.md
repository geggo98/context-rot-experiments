# Studie 2: Vorab festgelegte Hypothesen

Festgeschrieben vor dem ersten Luna-Request der Entwicklung. Die Vorhersagen aus der Entwicklung stehen unten unter „Einfrieren“, vor dem ersten Request an Sol oder Terra.

## Hypothese

Gut lesbarer Code hat größere Abstände zwischen dem besten Token und den Alternativen als schlecht lesbarer Code mit gleicher Funktion. Ob die Alternativen fachlich verwechselbar sind, spielt keine Rolle.

## Modelle (Ergebnis der Sonde)

| Klasse | Modell | Grund |
|---|---|---|
| Luna | `gpt-5.6-luna` | `gpt-6-luna` liefert keine Logprobs (`logprobs missing`) |
| Sol | `gpt-6-sol` | `gpt-6.1-sol` lehnt `reasoning_effort: none` ab |
| Terra | `gpt-6.1-terra` | neueste Fassung, liefert Logprobs ohne Reasoning-Tokens |

Alle drei laufen direkt über OpenAI mit `service_tier: flex`. `gpt-5.6-luna` wich in der Sonde am selben Prompt zwischen Standard und Flex stark ab (P(top1) 0,80 gegen 0,985), deshalb wird der Tarif nicht gemischt.

## Messung

- **Primär:** `logit(P(top1))`, Deckel P = 0,999, Leerraum-Tokens verworfen. Mittel je Snippet über Semantik-Stellen, Differenz gut − schlecht je Fachgebiet.
- **Weitere:** echter Abstand zu Top-2, wo geliefert; Anteile P < 0,99 und P < 0,9; Soll-Treffer; Syntax-Stellen als Kontrolle; Prefix-Länge als Kovariate.
- **Stellen:** per Regel in `build_corpus.py`, nicht von Hand.

## Hypothesen

- **P1 (primär):** Mittel über alle Dimensionen, gut − schlecht > 0.
- **P2 (primär):** `ALL_GOOD` (`combined.NgTgMg`) − `ALL_BAD` > 0.
- **Explorativ:** 14 Einzelvergleiche je Dimension, Additivität im Faktorplan.
- **Falsifikation:** „schlecht A“ ist mindestens so sicher wie „gut“. Dann misst der Abstand Vorhersagbarkeit, nicht Lesbarkeit.
- **Kontrolle:** kein Effekt an Syntax-Stellen.

**Gestützt** heißt für Sol und Terra je Modell: mindestens 5 von 6 Fachgebieten mit gleichem Vorzeichen und Bootstrap-Intervall ohne 0. **Widerlegt** ist dasselbe mit umgekehrtem Vorzeichen. Luna zählt nur auf `loan`, `billing`, `reservation`: 3 von 3 mit gleichem Vorzeichen heißt „repliziert“. Bei Sättigung über 90 % lautet das Ergebnis „nicht messbar“.

## Abweichungen vom Plan

- **Korpus vor der Messung korrigiert:** Ein Review ohne Messwerte fand Dimensionen-Vermischungen und Fachwörter in Zustandskommentaren der schlechten Varianten. Behoben vor dem ersten Luna-Request.
- **Superbeispiele:** gezielt mit Luna entwickelt, 2 Fassungen bei `coupon` und `leave`, 1 bei `shipping`. Jeder Versuch ist gespeichert. Sie sind ausgewählte Illustration, kein Beleg.
- **Auswertung:** Stellen, die nach 3 Versuchen keine Logprobs liefern, gelten als „aufgegeben“ und werden gezählt (bisher 1, leere Antwort von Luna). Abgeleitete `sites`-Zeilen eines älteren Korpus-Stands werden vor jedem Lauf ersetzt.

## Einfrieren (vor Luna-Prüfung, Sol und Terra)

Stand: `corpus/manifest.json` SHA-256 `f2f7af18d5e170bd6e078b3cf037147f249e7ac0f783865cc5f77e698648330d`, `build_corpus.py` `58c2753adac0cccb2d6a6a173f2a8496738d0c375e6630834299681b36136f51`, `analyze.py` `91651994ec5f74cb73db37d54ccfc51dc5a3f110ec233df52077729754031ab2`.

Grundlage ist Luna auf `order`, `transfer`, `claim`. Gerichtete Vorhersagen für `loan`, `billing`, `reservation` (Luna) und alle 6 Fachgebiete (Sol, Terra):

| Vergleich gut − schlecht | Vorhersage | Luna Entwicklung |
|---|---|---|
| P1 alle Dimensionen | positiv | +0,94 (3/0) |
| P2 ALL_GOOD − ALL_BAD | positiv | +1,70 (3/0) |
| structure bad_b (Ball of Mud) | positiv, größter Einzeleffekt | +3,91 (3/0) |
| types bad_b (falsche Typen) | positiv | +2,11 (3/0) |
| naming bad_a (technisch) | positiv | +1,49 (3/0) |
| clean bad_a (lange Methode) | positiv | +1,00 (3/0) |
| mutability bad_b (Thread) | positiv | +0,88 (3/0) |
| pattern bad_a (`if`-Kaskade) | kein Effekt, Falsifikationskandidat | −0,10 (1/2) |
| functional bad_b (Seiteneffekte) | kein Effekt, Gegenprobe | −0,15 (2/1) |

**Bekannte Schwäche der Kontrolle:** An Syntax-Stellen zeigte Luna schon in der Entwicklung große Effekte in beide Richtungen (ALL_GOOD − ALL_BAD −2,01; mutability bad_b −4,59). Die Syntax-Kontrolle gilt damit bereits vor der Prüfung als nicht bestanden, sofern sie sich nicht auf den neuen Daten beruhigt.

**Reihenfolge für Sol und Terra:** Kernaussage und Superbeispiele, dann structure, types, naming, clean, mutability, pattern, functional. Laut `--dry-run` reicht das Budget für alle sieben.

## Nach dem Einfrieren

- **`analyze.py` korrigiert, vor jeder Auswertung von Sol und Terra:** `coupon` v1 und v2 teilen sich die Datei `misleading`. Sol und Terra haben dadurch einzelne Stellen einer nicht gemessenen Fassung beantwortet, und die Vollständigkeitsprüfung brach ab. Solche Zeilen werden nun verworfen. Keine Auswirkung auf die Vergleiche.

## Nachmessung: `billing/naming` an denselben Positionen

Festgelegt vor dem ersten Request. Grund: Im gewählten Beispiel waren die Stellen beider Fassungen per Hash verschieden, das Gegenstück zu `record Data(` wurde nie gemessen. Das Paar selbst wurde nachträglich nach Effektgröße ausgewählt, die Nachmessung ist also keine unabhängige Bestätigung.

- **Stellen:** alle Kandidaten der Regel aus `build_corpus.py` in beiden Fassungen, ohne Ausdünnung, nach Position gepaart. Die Zuordnung prüft `aligned.py`: gleiche Klasse, und das Soll-Token entspricht der Umbenennungstabelle `naming_a`.
- **Primär:** Differenz von `logit(P(top1))` je Stelle, fachlich − technisch, an Semantik-Stellen. Syntax-Stellen sind die Kontrolle.
- **Vorhersage:** fachlich liegt vorn, die Differenz ist aber deutlich kleiner als im Hash-Vergleich, weil dort bei Sol und Terra eine einzelne Stelle den Effekt trug.
- **Getrennte Datenbank:** `results/aligned.sqlite`, die eingefrorenen Daten bleiben unberührt. Das gemeinsame Limit von 1,00 $ gilt weiter.
