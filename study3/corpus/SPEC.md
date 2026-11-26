# Korpus-Spezifikation Studie 3: Leitern

Jedes Fachgebiet ist eine einzige, vollständig gute Java-Datei, die schrittweise schlechter wird. Jede Stufe baut auf der vorigen auf und fügt **genau einen weiteren Mangel** hinzu. Fachlichkeit und Verhalten bleiben gleich.

## Grundregel

Schreibe, wie ein echter Entwickler dieser Stufe schreiben würde. Optimiere nichts auf Vorhersagbarkeit oder Unsicherheit eines Modells. Sende keine Requests an Modelle und lies nichts unter `results/`.

## Dateien

- `corpus/src/<szenario>/S0.java` bis `S4.java`, von Hand
- `corpus/renames/<szenario>.json`, Format:
  ```json
  {"ladder_technical": {"Name": "Data"}, "ladder_wrong": {"Name": "Weather"},
   "dose": [{"id": "Money", "technical": "Data", "wrong": "Temperature"}]}
  ```

## Stufen

| Stufe | Erstellung | Inhalt |
|---|---|---|
| S0 | Hand | sauber: DDD-Begriffe, Value Objects, sealed Hierarchien, Records, kleine reine Funktionen, korrektes Strategy oder Specification, klare Abhängigkeitsrichtung |
| S1 | Hand | S0 plus **generische Typen**: Value Objects und sealed Hierarchien werden zu `String`, `int`, `double`, `Map<String,Object>`, `Object`. Namen, Struktur und Unveränderlichkeit bleiben so nah an S0 wie möglich |
| S2 | Hand | S1 plus **schlechte Form**: lange Methode statt kleiner Funktionen, Flag-Argumente, Duplikate, magische Zahlen |
| S3 | Hand | S2 plus **Veränderlichkeit**: veränderliche Felder und gemeinsamer statischer Zustand, von einem zweiten Thread geschrieben, per `join` abgewartet |
| S4 | Hand | S3 plus **Big Ball of Mud**: Zyklen zwischen Klassen, statische Globale, Datenzugriff und Anzeige in der Fachlogik, Pattern-Namen missbraucht wie `*Factory` als Singleton mit Zustand |
| S5 | `ladder_technical` | S4 mit technischen Namen: `Data`, `process`, `handle`, `item`, `tmp` |
| S6 | `ladder_wrong` | S4 mit falschen Namen: Begriffe aus fremden Domänen, irreführende Verben, `isEmpty` liefert etwas anderes. Jeder Fachbegriff muss verschwinden |

`dose` gilt für S0 und enthält **jeden** im Fachcode von S0 selbst vergebenen Bezeichner genau einmal (Klassen, Methoden, Felder, Parameter, lokale Variablen), außer `Harness`, `main`, `args`. Daraus entstehen automatisch fünf Stufen, die nur Namen tauschen. `ladder_technical` und `ladder_wrong` decken ebenso alle in S4 vergebenen Bezeichner ab, auch Wörter in Kommentaren.

## Regeln

- Jede Datei enthält Fachcode, dann die Zeile `//---HARNESS---`, dann `class Harness` mit `main`. Der Harness geht nie an ein Modell und gibt in allen Stufen **exakt dasselbe** aus, deterministisch.
- Keine `public` Top-Level-Klasse. Umfang S0: etwa 70 bis 100 Zeilen Fachcode, damit jede Stufe mindestens 15 Bezeichner-Stellen nach `return `, `= `, `.`, `(`, `new ` hinter der ersten Abweichung hat.
- Die Stufen sollen sich früh in der Datei unterscheiden. Beginne deshalb mit dem Teil, den S1 ändert.
- Kein Kommentar, außer er gehört zur Stufe, etwa eine Zustandskodierung ab S1.
- **Nie JDK-Namen in Tabellen**, die auch als JDK-Methode, -Feld oder -Typ benutzt werden: `add`, `get`, `put`, `size`, `map`, `filter`, `reduce`, `sum`, `stream`, `length`, `value`, `valueOf`, `start`, `join`, `toList`, `run`, `equals`. Benutze im Fachcode daher auch keine eigenen Bezeichner mit diesen Namen.
- Eine Umbenennung muss eindeutig und kollisionsfrei sein: In `dose` keine zwei `technical`-Werte gleich, keine zwei `wrong`-Werte gleich, kein Wert gleich einem `id` oder einem anderen Bezeichner der Datei.
- Fachlichkeit: eigene Regeln und Berechnungen je Fachgebiet, keine bloß umbenannte Kopie eines anderen Fachgebiets.

## Prüfung

`cd study3 && ./build_corpus.py --only <szenario>` muss mit `OK` enden und für jede Stufe mindestens 8 Fach- und 7 Boilerplate-Kandidaten melden. Fach heißt: das Gold-Token steht in den Umbenennungstabellen. Boilerplate heißt: JDK-Name oder Schlüsselwort. Stellen, deren ganze Zeile schon im Präfix steht, zählen nicht.
