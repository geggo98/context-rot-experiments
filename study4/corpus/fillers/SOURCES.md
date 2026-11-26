# Fülltexte von Studie 4: Herkunft, Lizenz, Aufbereitung

Studie 4 schiebt fremden Text zwischen die Anweisung und den Java-Code (siehe
`../../HYPOTHESES.md`). Diese Datei beschreibt die vier Arten Fülltext: woher sie stammen, unter
welcher Lizenz sie stehen, wie das Skript `../../build_corpus.py` sie aufbereitet und welche
Prüfsummen die fertigen Dateien haben.

## Arten und Quellen

| Art | Werk | Lizenz | Quelle |
|---|---|---|---|
| `prose` | Herman Melville, Moby Dick, Project Gutenberg #2701 | gemeinfrei | <https://gutenberg.pglaf.org/2/7/0/2701/2701-0.txt> |
| `math` | Silvanus P. Thompson, Calculus Made Easy, Project Gutenberg #33283, LaTeX-Quelle | gemeinfrei | <https://gutenberg.pglaf.org/3/3/2/8/33283/33283-t/33283-t.tex> |
| `code` | Apache Commons Lang 3.17.0, Tag `rel/commons-lang-3.17.0` | Apache-2.0 | <https://codeload.github.com/apache/commons-lang/tar.gz/refs/tags/rel/commons-lang-3.17.0> |
| `foreign` | eigener Java-Code aus Studie 1 und Studie 3 | selbst erstellt, keine fremde Lizenz | Studie 3: `../../../study3/corpus/src/`; Studie 1: `../../../corpus/manifest.json` |

Beide Gutenberg-Texte kommen vom Mirror `gutenberg.pglaf.org`. gutenberg.org selbst war am
20.11.2026 wegen Wartung nicht erreichbar. Project Gutenberg führt pglaf.org selbst als Mirror.

Die heruntergeladenen Rohdateien liegen unverändert in `raw/`:

| Datei | SHA-256 |
|---|---|
| `raw/moby.txt` | `f12eb530502755ef2b8f535e2ecef3e95802eab584e60ac7992ccf856256fdbe` |
| `raw/calculus.tex` | `fb6a9195621aeba3302d2359af4ff7cd74b285d9fb57c16431c21c0b85ed5776` |
| `raw/lang3.tar.gz` | `ed10ddc68d04ec24eeb76a93b2f03b152d855a9ff65e8ce48967180ba3d597f4` |

Ist eine Rohdatei vorhanden, lädt `build_corpus.py` sie nicht erneut.

## Aufbereitung je Art

**prose.** Das Skript entfernt Kopf und Fuß von Project Gutenberg, also alles vor der Zeile
`*** START OF THE PROJECT GUTENBERG EBOOK …` und ab der Zeile `*** END OF …`. Übrig bleibt der
Buchtext. Er wird an Leerzeilen in Absätze geteilt.

**math.** Der Text beginnt bei `\documentclass` und endet vor der Zeile `*** END OF THE PROJECT
GUTENBERG EBOOK`. Damit fallen der Gutenberg-Kopf und der Lizenzteil am Ende weg. Die Zeile
`*** START OF …` entfernt das Skript zusätzlich. Der LaTeX-Vorspann mit den Makros und der
Buchtext bleiben. Auch dieser Text wird an Leerzeilen in Absätze geteilt.

**code.** Aus dem Archiv nimmt das Skript alle 45 `.java`-Dateien, die direkt in
`src/main/java/org/apache/commons/lang3/` liegen, ohne Unterverzeichnisse. Es sortiert sie nach
Dateinamen und trennt sie durch eine Leerzeile. Die Lizenzköpfe der Apache-2.0-Lizenz bleiben
unverändert in jeder Datei stehen. Die `NOTICE`-Datei des Projekts liegt nicht bei. Geschnitten
wird an Zeilengrenzen.

**foreign.** Das ist Java-Code aus derselben Studienreihe, aber aus anderen Fachgebieten als den
gemessenen. Ein Fachgebiet ist das Thema einer Code-Datei, etwa ein Lager (`warehouse`) oder eine
Spesenabrechnung (`expense`). Der Fülltext setzt sich so zusammen:

- die sauberen Dateien der Stufe S0 aus Studie 3 für `parking`, `payroll`, `rental` und
  `ticketing`, also `../../../study3/corpus/src/<Fachgebiet>/S0.java`, jeweils ohne den
  Test-Harness ab der Zeile `//---HARNESS---`. Die Stufen erklärt `../../../study3/REPORT.md`,
  Abschnitt "Leitern".
- die Java-Dateien der Variante V0 aus Studie 1 für `billing`, `claim`, `loan`, `order`,
  `reservation` und `transfer`. V0 ist dort die saubere Fassung. Das Skript liest den Code aus
  dem Feld `domain` der Einträge in `../../../corpus/manifest.json`. Das Verzeichnis
  `../../../corpus/` ist der Korpus von Studie 1, die erzeugten Dateien liegen dort unter
  `generated/<Fachgebiet>/`.

Die gemessenen Fachgebiete `warehouse` und `expense` fehlen, damit der Fülltext den gemessenen
Code nicht enthält. Geschnitten wird an Zeilengrenzen.

## Größen und Schnitt

Die Größe eines Fülltexts zählt Tokens des Kodierers `o200k_base` aus der Bibliothek `tiktoken`.
Die Modelle selbst können anders zählen, maßgeblich sind die Tokens, die die API meldet.

Für jede Zielgröße nimmt das Skript den längsten Anfang des Texts, der die Zielgröße nicht
überschreitet. Es schneidet nur an einer Absatzgrenze (`prose`, `math`) oder einer Zeilengrenze
(`code`, `foreign`). Deshalb liegt jede Datei etwas unter ihrer Zielgröße.

Die Größen sind geschachtelt: Jede Datei ist der Anfang der nächstgrößeren derselben Art. Das
Skript prüft das und bricht sonst ab. Damit unterscheiden sich zwei Größen nur in der Länge, nicht
im Inhalt des gemeinsamen Anfangs.

`foreign` reicht nur bis 7k statt der geplanten 16k, weil das Material nicht mehr hergibt. Den
Text zu wiederholen, um 16k zu erreichen, scheidet aus: Dann wüchse mit der Länge auch die
Wiederholung, und die beiden Einflüsse ließen sich nicht trennen.

Keine Datei enthält vier Backticks hintereinander. Der Prompt umschließt Mathematik und Code mit
einem Zaun aus vier Backticks, und das Skript bricht ab, wenn diese Folge im Fülltext vorkommt.
Sonst endete der Zaun mitten im Fülltext.

## Fertige Dateien

Die Werte stammen aus `../conditions.json`. Die Spalte "Tokens" zählt mit `o200k_base`, die
Spalte "Zeichen" zählt Unicode-Zeichen. Die SHA-256-Summen gelten für die Dateien in diesem
Verzeichnis. Am 20.11.2026 ergab `shasum -a 256` für alle 18 Dateien dieselbe Summe wie in
`conditions.json`.

| Bedingung | Zielgröße | Tokens | Zeichen | SHA-256 |
|---|---:|---:|---:|---|
| `prose-1k` | 1 000 | 1 000 | 3 047 | `d809ee42d4f7abd85106cdc3b66930202ed3a8611829c45914d1c5014e5e8ade` |
| `prose-4k` | 4 000 | 3 866 | 13 425 | `e1d00a6f7f25391d203f3900a98dfd628f4fa16e06a9b9c11c97bda4bf3e6e2d` |
| `prose-16k` | 16 000 | 15 936 | 60 904 | `a1074cbe8f010d8671c7f2d22f1adfc5e87aaa8a234936b1ee5df0992d7ed498` |
| `prose-64k` | 64 000 | 63 781 | 249 793 | `75b08ebdef7269ae4667d5650d4db50d8800e2507c102d2741e3e0ffbb56dca9` |
| `prose-128k` | 128 000 | 127 867 | 508 492 | `ec7f81c92f4fa6687e6d0decf32154f9ab57545d045bb47a153bbed1c16590fe` |
| `math-1k` | 1 000 | 942 | 3 466 | `1ba6e9a98645373a1125c96b1a285e11788b1115e5df178f875c5b0a61229f15` |
| `math-4k` | 4 000 | 3 946 | 12 148 | `639ff0e359d20e47e2084435e430205b7faa4f2effb760035bcefb9df69ed610` |
| `math-16k` | 16 000 | 15 994 | 48 705 | `9d2e2e2472490bafbe82adaba0f0f4d1caab60c12609b492f09d7935caa0d864` |
| `math-64k` | 64 000 | 63 999 | 177 465 | `adada9e9cad4790ce4a5fced09b9d1badee2690fa112950e0d70a8a47ebe0a3f` |
| `math-128k` | 128 000 | 127 973 | 349 067 | `c3ec08563cec37de024009c72b8b29d95f7e5a213e2f2031a4f6965c60bed65a` |
| `code-1k` | 1 000 | 985 | 4 641 | `0f91848c945d1cd9c503c05e3cff83296f19e622051dbc38d0465598572ed4f3` |
| `code-4k` | 4 000 | 3 944 | 17 986 | `980ff31673b18f7743cf999399ef05c9f42a930db7ef4749f78eac65d8d3c9a0` |
| `code-16k` | 16 000 | 15 855 | 65 614 | `984535c75af9c3d3b3e7f4317d3880435be7549b2ee2bae033e5031950108bac` |
| `code-64k` | 64 000 | 63 640 | 254 177 | `fea8ac3b7d17f3e5938528b541ea54514c3f21f1df715243969fad665420d7d5` |
| `code-128k` | 128 000 | 127 322 | 507 289 | `7d4ff6b96b0a78e526c992ddbad5e03e9d83a5d67443de8874c3a55413eb49d1` |
| `foreign-1k` | 1 000 | 969 | 3 856 | `68424cf23b76226320baa7d7bb258a0cb046bf7dbd9407bb01053c3935cda845` |
| `foreign-4k` | 4 000 | 3 961 | 16 539 | `48acf7d8ac8ce04f763fd75a2895641caa053f717299cfc6439f22140bd4223e` |
| `foreign-7k` | 7 000 | 6 877 | 29 602 | `e56070573f5fcb216a0c2aef24a368a74935ee6cab127722b1ef5a44b45e732c` |

Die Bedingung `none` (Größe 0) hat keine Datei: Der Prompt enthält dann die Anweisung, aber keinen
Abschnitt mit Fülltext.

## Neu bauen und prüfen

```zsh
cd study4
./build_corpus.py --check   # prüft den vorhandenen Korpus und schreibt nichts
./build_corpus.py           # lädt fehlende Rohdateien, schneidet neu, schreibt corpus/
```

`--check` prüft zuerst, dass `../../../study3/corpus/manifest.json` die SHA-256-Summe
`22974bb9143761cc47e00b2746e249bbb3dd5718cfbb3f03f17048bb72cb8c5f` hat, also dem eingefrorenen
Korpus von Studie 3 entspricht. Danach vergleicht es die Summen aller Fülltexte mit
`../conditions.json`. Exit-Code 0 heißt: alles gleich, 1 heißt: Abweichung, es wurde nichts
geschrieben. Die beiden Befehle in diesem Abschnitt sind beim Schreiben dieser Datei nicht
gelaufen. Die Hashes oben sind nur mit `shasum -a 256` geprüft, nicht mit `--check`.
