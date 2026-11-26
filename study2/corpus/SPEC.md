# Korpus-Spezifikation Studie 2

Muster: `corpus/src/order/` und `corpus/renames/order.json`. Lies sie zuerst vollständig.

## Grundregel

Schreibe den Code so, wie ihn ein echter Entwickler der jeweiligen Stufe schreiben würde. Optimiere nichts auf Vorhersagbarkeit oder Unsicherheit eines Modells. Sende keine Requests an Modelle und lies nichts unter `results/`.

## Dateien je Fachgebiet `<szenario>`

- `corpus/src/<szenario>/naming/good.java`: die Stufen `bad_a` und `bad_b` entstehen nur durch die Umbenennungstabellen `naming_a`, `naming_b`.
- `corpus/src/<szenario>/{types,mutability,functional,clean,structure,pattern}/{good,bad_a,bad_b}.java`
- `corpus/src/<szenario>/combined/{TgMg,TgMb,TbMg,TbMb,ALL_BAD}.java`
- `corpus/renames/<szenario>.json` mit `naming_a`, `naming_b`, `combined_naming`

## Regeln

- Jede Datei enthält Fachcode, dann die Zeile `//---HARNESS---`, dann `class Harness` mit `main`. Der Harness geht nie an ein Modell. Keine `public` Top-Level-Klasse außer der Methode `main`.
- Alle Stufen einer Gruppe (eine Dimension, oder alle 9 kombinierten Varianten) geben im Harness **exakt dasselbe** aus. Die Ausgabe ist deterministisch, Threads werden per `join` abgewartet.
- Minimale Beispiele: etwa 15 bis 30 Zeilen Fachcode. Jede Stufe ändert **nur ihre Dimension**, Fachlichkeit und Funktionsumfang bleiben gleich.
- Kombiniert: etwa 50 bis 85 Zeilen. `TxMy` heißt Typen x, Veränderlichkeit y, g = gut, b = schlecht B. `combined_naming` entspricht Benennung schlecht B. `ALL_BAD` ist in allen sieben Dimensionen schlecht.
- Kein Kommentar, außer er gehört zur Stufe, wie die Zustandskodierung im Muster.
- Abstand zwischen Token und Trigger wie im Standardformat: `return x`, `a = b`, `new X`, `a.b(c)`.
- Die Stufen sollen sich früh in der Datei unterscheiden. Hinter der ersten Abweichung müssen mindestens 5 Bezeichner nach `return `, `= `, `.`, `(`, `new ` und mindestens ein `;` oder `{` liegen.
- Umbenennungstabellen ersetzen ganze Bezeichner auch im Harness. **Nie JDK-Namen aufnehmen**, die auch als JDK-Methode oder -Typ vorkommen: `add`, `get`, `size`, `put`, `map`, `length`, `value`.
- Kopiere Muster-Code nicht wörtlich mit getauschten Wörtern. Jedes Fachgebiet hat eigene Regeln und eigene Berechnungen.

## Dimensionen

| Dimension | good | bad_a | bad_b |
|---|---|---|---|
| naming | DDD-Begriffe des Fachgebiets | technisch: `Data`, `process`, `handle`, `item` | falsch: Namen aus fremden Domänen, irreführende Verben, `isEmpty` liefert etwas anderes |
| types | Value Objects, sealed Hierarchien | `String`, `Map<String,Object>`, `Object` | falsch: `double`/`float` für Geld, `Boolean` mit drei Zuständen, `int` als Kennung |
| mutability | Records, jede Änderung liefert einen neuen Wert | Setter, veränderliche Felder | gemeinsamer statischer Zustand, von einem anderen Thread geschrieben |
| functional | reine Funktionen, erschöpfendes `switch`, Streams | Schleifen mit Ausgabeparametern | versteckte Seiteneffekte, Getter ändern globalen Zustand |
| clean | kleine Funktionen, eine Abstraktionsebene, benannte Konstanten | lange Methode mit Hilfsvariablen und magischen Zahlen | Flag-Argumente, gemischte Ebenen, Duplikate |
| structure | klare Abhängigkeitsrichtung, Interface am Rand | God Class mit fremden Aufgaben | Big Ball of Mud: Zyklen zwischen Klassen, statische Globale |
| pattern | Strategy, Specification oder Factory korrekt | `if`-Kaskade | missbraucht: `*Factory` als Singleton mit Zustand, Strategy leer mit `instanceof`, `*Observer` ohne Beobachtung |

## Prüfung

`cd study2 && ./build_corpus.py --only <szenario>` muss mit `OK` enden. Hinweise zur Zeilenzahl sind keine Fehler, bleibe aber nah am Bereich.
