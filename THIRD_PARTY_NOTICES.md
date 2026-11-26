# Material Dritter

Alles in diesem Repository, was der Autor selbst erstellt hat, steht unter CC0 1.0 Universal
(siehe [`LICENSE`](LICENSE)). Das Material unten fällt nicht unter CC0, oder nur so weit, wie der
Autor daran Rechte hat. Jeder Abschnitt nennt das Werk, seine Lizenz, seine Herkunft und die
Dateien, in denen es steht.

## Kennzeichnung der Dateien

Die Datei `REUSE.toml` ordnet jeder Datei ihre Lizenz zu, nach der
[REUSE-Spezifikation](https://reuse.software/). Die Lizenztexte liegen in `LICENSES/`.
`reuse lint` prüft, dass jede Datei eine Lizenz hat und jeder Lizenztext vorliegt; in der
Entwicklungsumgebung des Repositorys ruft `devenv tasks run repro:lint` es auf (siehe
[`README.md`](README.md), Abschnitt „Auswertung reproduzieren“).

Die Datenbanken (`*.sqlite.gz`) enthalten in einer Datei eigenes und fremdes Material. Für sie
gelten die Abschnitte unten je nach Tabelle und Spalte.

## 1. Apache Commons Lang 3.17.0 (Apache-2.0)

Copyright 2001-2024 The Apache Software Foundation. Lizenz: Apache License 2.0, Text in
[`LICENSES/Apache-2.0.txt`](LICENSES/Apache-2.0.txt).

**Quelle:** das Archiv
<https://codeload.github.com/apache/commons-lang/tar.gz/refs/tags/rel/commons-lang-3.17.0>
(Tag `rel/commons-lang-3.17.0`), SHA-256
`ed10ddc68d04ec24eeb76a93b2f03b152d855a9ff65e8ce48967180ba3d597f4`.

**Verwendung:** Auszüge aus dem Java-Quelltext dienen als Fülltext vor dem gemessenen Code. Sie
stehen in diesen Dateien:

- `study4/corpus/fillers/code-1k.txt`, `code-4k.txt`, `code-16k.txt`, `code-64k.txt`,
  `code-128k.txt`
- `study8/corpus/fillers/code-7k.txt` und `study8/corpus/fillers/mixed-7k.txt`
- `study9/corpus/pieces/code.json`
- in den Datenbanken `study4/results/experiment.sqlite.gz` und
  `study8/results/experiment.sqlite.gz` (Tabelle `artifacts`, Spalte `text`) und
  `study9/results/experiment.sqlite.gz` (Tabelle `requests`, Spalte `body`)

**Änderungen:** `study4/build_corpus.py` nimmt aus dem Archiv alle 45 `.java`-Dateien, die direkt
in `src/main/java/org/apache/commons/lang3/` liegen, sortiert sie nach Dateinamen und hängt sie,
getrennt durch eine Leerzeile, aneinander. Dabei ersetzt es Zeilenenden CRLF durch LF und
entfernt Leerzeilen am Anfang und Ende jeder Datei. Für jede Zielgröße behält es den längsten
Anfang, der die Zielgröße nicht überschreitet, geschnitten an einer Zeilengrenze. Sonst bleibt
der Quelltext unverändert, auch die Lizenzköpfe der Dateien. Studie 8 (`study8/build_rules.py`) schneidet
daraus kürzere Anfänge und Stücke von rund 600 Tokens, die in `mixed-7k.txt` zwischen Stücken
anderer Fülltexte stehen. Studie 9 (`study9/build_corpus.py`) teilt `study4/corpus/fillers/code-128k.txt` an Zeilengrenzen in
Stücke von rund 250 Tokens. Der Lizenzkopf einer Datei steht in jedem Auszug, der den Anfang
dieser Datei enthält. Ein Stück, das mitten in einer Datei beginnt, enthält ihn nicht.

**NOTICE-Datei von Apache Commons Lang**, wörtlich:

```text
Apache Commons Lang
Copyright 2001-2024 The Apache Software Foundation

This product includes software developed at
The Apache Software Foundation (https://www.apache.org/).
```

## 2. Texte von Project Gutenberg (gemeinfrei)

- Herman Melville, *Moby-Dick* (1851), Project Gutenberg eBook #2701,
  <https://gutenberg.pglaf.org/2/7/0/2701/2701-0.txt>
- Silvanus P. Thompson, *Calculus Made Easy* (2. Auflage 1914), Project Gutenberg eBook #33283,
  LaTeX-Quelle, <https://gutenberg.pglaf.org/3/3/2/8/33283/33283-t/33283-t.tex>, übertragen vom
  Project Gutenberg Online Distributed Proofreading Team

Beide Werke sind gemeinfrei. `REUSE.toml` kennzeichnet sie mit dem Bezeichner
`LicenseRef-Public-Domain` (Text in
[`LICENSES/LicenseRef-Public-Domain.txt`](LICENSES/LicenseRef-Public-Domain.txt)).

**Verwendung:** Auszüge stehen in diesen Dateien:

- `study4/corpus/fillers/prose-*.txt` und `study4/corpus/fillers/math-*.txt`
- `study6/corpus/rules/prose-ctl.txt`
- `study8/corpus/fillers/prose-4k.txt`, `prose-7k.txt`, `math-7k.txt`, `mixed-7k.txt`
- `study9/corpus/pieces/prose.json` und `study9/corpus/pieces/math.json`
- in den Datenbanken von Studie 4, 6 und 8 (Tabelle `artifacts`, Spalte `text`) und von
  Studie 9 (Tabelle `requests`, Spalte `body`)

Wie `study4/build_corpus.py` die Auszüge schneidet, beschreibt
[`study4/corpus/fillers/SOURCES.md`](study4/corpus/fillers/SOURCES.md).

Die Auszüge aus *Calculus Made Easy* (`math`) enthalten noch Hinweise und Danksagungen von
Project Gutenberg aus dem LaTeX-Vorspann. Sie sind nicht entfernt, weil die Dateien Byte für Byte
so bleiben müssen, wie sie gemessen wurden: Ihre SHA-256-Summen stehen in
der Tabelle „Fertige Dateien“ von
[`study4/corpus/fillers/SOURCES.md`](study4/corpus/fillers/SOURCES.md) (Spalte SHA-256).

Diese Dateien sind keine offiziellen Ausgaben von Project Gutenberg. Die Lizenz von Project
Gutenberg steht unter <https://www.gutenberg.org/policy/license.html>.

## 3. Systemanweisung aus GSM-DC (Zitat)

`study5/gsmdc.py` zitiert in den Zeilen 25 bis 42 (Konstante `SYSTEM`) den Prompt aus Yang et
al., „GSM-DC“, arXiv 2505.18761, Repository <https://github.com/yminglai/GSM-DC>, Datei
`format/format.py`. Dasselbe Zitat steht in allen 180 Zeilen der Tabelle `requests` (Spalte
`body`) von `study5/results/gsmdc.sqlite.gz`.

Das Repository von GSM-DC hat am 26.11.2026 keine Lizenzdatei. Der Prompt steht hier als Zitat,
damit die Studie nachvollziehbar ist. Die Rechte bleiben bei den Autoren; CC0 gilt dafür nicht.

Studie 5 verwendet keine Daten aus den Datensätzen mit Rechenaufgaben GSM8K oder iGSM. Der Generator der Aufgaben und der Auswerter
sind eigene Arbeit des Autors.

## 4. Ausgaben der Modelle und Daten der Anbieter

Die gespeicherten Antworten und Logprobs (logarithmierte Wahrscheinlichkeiten je Token) stammen
von Modellen Dritter: über die APIs von OpenAI und OpenRouter und von den Anbietern, an die
OpenRouter weiterleitet (darunter Azure und Amazon Bedrock), sowie aus einem lokalen Lauf von
Qwen2.5-Coder über MLX, Apples Framework für maschinelles Lernen auf Apple Silicon. Das sind Maschinenausgaben. Der Autor widmet sie CC0 nur so weit, wie
daran überhaupt Rechte bestehen. Die Bedingungen der Anbieter binden den Inhaber des Kontos, mit
dem die Anfragen liefen.

Die Modellkataloge der Anbieter liegen als Momentaufnahmen in der Datenbank von Studie 1,
`results/experiment.sqlite.gz` (Tabelle `model_snapshots`, Spalte `body`), und in
`results/parquet/model_snapshots.parquet`. Sie gehören den jeweiligen
Anbietern. Sie sind nur gespeichert, um festzuhalten, welche Modelle zur Zeit der Messung
angeboten wurden.

## 5. Folien-Repository des Autors

Das öffentliche Repository <https://github.com/geggo98/slides> (CC0-1.0) ist nur verlinkt. Aus
ihm ist nichts in dieses Repository kopiert.
