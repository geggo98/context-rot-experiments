# Context rot experiments

This repository holds nine small studies on how code-completion models react to changes in
their context. Every study except Study 5 measures one thing: how confident a model is about the
first token it writes when it continues a Java file. The studies vary the code (good or bad
names), add unrelated filler text, add rule lists, and let a model rewrite its own rule list
several times. Most measurements ran on OpenAI models (GPT-5.6 Luna, GPT-6.1 Terra, GPT-5.6 Sol
and GPT-6 Sol); Study 1 also covers Qwen and Claude models. The reports are in German. The
summary is [`GESAMTBERICHT.md`](GESAMTBERICHT.md). The material made by the author (GitHub user
[geggo98](https://github.com/geggo98)) is dedicated to the public domain under CC0 1.0. The repository is published for full disclosure and is not
maintained.

## Worum es geht

„Context rot“ (Kontextverschlechterung) heißt in der Literatur: Die Leistung eines Sprachmodells
sinkt mit wachsender Eingabe, auch bei einfachen Aufgaben (Glossar in
[`GESAMTBERICHT.md`](GESAMTBERICHT.md)). Neun Studien messen, wie Modelle zur Code-Vervollständigung reagieren, wenn sich ihr Kontext
ändert. Studien 1 bis 4 und 6 bis 9 messen die **Sicherheit am ersten Token**: Der Prompt endet
mitten in einer Java-Datei, und gemessen wird die Wahrscheinlichkeit des wahrscheinlichsten
ersten Tokens, das das Modell als Fortsetzung schreibt. Die Wahrscheinlichkeiten kommen als
Logprobs (logarithmierte Wahrscheinlichkeiten der fünf wahrscheinlichsten Tokens) aus der API.
Studie 5 misst stattdessen ganze Lösungen von Rechenaufgaben.

Die Studien ändern den Kontext auf vier Arten:

- Namen und Qualität des Codes (Studien 1 bis 3),
- fremder Fülltext vor dem Code (Studie 4) und Ablenkungssätze in Rechenaufgaben (Studie 5),
- Regellisten im Prompt (Studien 6 bis 8),
- eine Regelliste, die ein Modell sechsmal umschreibt (Studie 9).

Gemessen wurden vor allem OpenAI-Modelle: Luna (`gpt-5.6-luna`), Terra (`gpt-6.1-terra`) und
Sol (`gpt-5.6-sol` in Studie 1, `gpt-6-sol` ab Studie 2). Studie 1 misst zusätzlich Modelle von
Qwen und Anthropic (Claude), Studie 5 zusätzlich `gpt-4o-mini`.

Den Gesamtbericht mit Glossar, Abgleich mit der Literatur und allen Begriffen enthält
[`GESAMTBERICHT.md`](GESAMTBERICHT.md). Ein Satz aus seiner Zusammenfassung: „Die verbreitete
Behauptung, ein Verbot kippe bei langen Listen zum Gebot („rosa Elefant“), trat in unserem
Aufbau nicht auf.“ „Rosa Elefant“ steht für das „pink elephant problem“: Ein genanntes Verbot
kann das Verbotene wahrscheinlicher machen (Glossar in `GESAMTBERICHT.md`, Abschnitt „Begriffe
der Literatur“, Eintrag „pink elephant problem, ironic rebound, priming failure“). Die übrigen
Befunde stehen im Abschnitt „TL;DR“ des Gesamtberichts und in den
Berichten der einzelnen Studien.

## Die Studien

| Studie | Verzeichnis | Frage | Bericht |
|---|---|---|---|
| 1 | Wurzelverzeichnis | Spiegelt sich Code-Klarheit in den Logprobs? | [`REPORT.md`](REPORT.md) |
| 2 | `study2/` | Liegen die Logprobs bei gut lesbarem Code weiter auseinander? | [`study2/REPORT.md`](study2/REPORT.md) |
| 3 | `study3/` | Verstärkt sich der Effekt, wenn der Code schrittweise schlechter wird? | [`study3/REPORT.md`](study3/REPORT.md) |
| 4 | `study4/` | Wird das Modell unsicherer, wenn fremder Text vor dem Code steht? (Screening) | [`study4/REPORT.md`](study4/REPORT.md) |
| 5 | `study5/` | Senken eingestreute Ablenkungen die Rechengenauigkeit? (Replikation im Kleinen, im Stil des Benchmarks GSM-DC, [arXiv 2505.18761](https://arxiv.org/abs/2505.18761)) | [`study5/REPORT.md`](study5/REPORT.md) |
| 6 | `study6/` | Senken Regeln, die nie greifen, die Sicherheit? (Screening) | [`study6/REPORT.md`](study6/REPORT.md) |
| 7 | `study7/` | Liegt der Effekt an der Anzahl oder am Inhalt der Regeln? | [`study7/REPORT.md`](study7/REPORT.md) |
| 8 | `study8/` | Kippt ein Verbot bei sehr langen Listen oder weit vom Code? | [`study8/REPORT.md`](study8/REPORT.md) |
| 9 | `study9/` | Erodieren Regeln, wenn ein Modell die Regelliste immer wieder umschreibt? | [`study9/REPORT.md`](study9/REPORT.md) |

„Screening“ heißt: eine kleine, explorative Studie mit einem Request je Messstelle und
Bedingung, also ohne Maß für das Rauschen. Eine Messstelle ist eine Position in einer Java-Datei,
an der der Prompt endet; gemessen wird das erste Token, das das Modell dort erzeugt. Eine
Bedingung ist eine Variante des Kontexts, etwa eine bestimmte Regelliste oder ein Fülltext einer
bestimmten Größe. Das Rauschen ist die Schwankung zwischen wiederholten Anfragen mit derselben
Eingabe. Die übrigen Begriffe erklärt das Glossar in [`GESAMTBERICHT.md`](GESAMTBERICHT.md).

## Aufbau des Repositorys

- **Wurzelverzeichnis:** Studie 1. `run.py` schickt die Anfragen und speichert sie (der
  „Runner“), `analyze.py` wertet aus, `verify.py` prüft die Datenbank, `build_corpus.py` erzeugt
  den Code-Korpus in `corpus/`, `local_run.py` misst Qwen2.5-Coder lokal. Die Ergebnisse liegen
  in `results/`.
- **`study2/` bis `study9/`:** je eine Studie mit derselben Aufteilung: `HYPOTHESES.md`
  (Hypothesen, vor dem ersten Lauf festgelegt; Studie 5 hat keine solche Datei), `REPORT.md`,
  Runner, Auswertung, Korpus und `results/`.
- **`literature/`:** die Recherchenotizen, auf die sich `GESAMTBERICHT.md` stützt.
  [`literature/README.md`](literature/README.md) beschreibt, wie sie rekonstruiert wurden und
  welche Dateien nur unvollständig erhalten sind.
- **`tools/`:** drei Werkzeuge für die Veröffentlichung, siehe „Werkzeuge“ unten.
- **`LICENSES/`:** die Lizenztexte, siehe „Lizenz“ unten.

Die Rohdaten jeder Studie liegen als SQLite-Datenbank in `results/`, gepackt als
`*.sqlite.gz`. Die Tabellen enthalten unter anderem jede Anfrage (`requests`), jede Antwort
(`responses`) und die Umgebung jedes Laufs (`runs`). Die Skripte sind
[uv](https://docs.astral.sh/uv/)-Skripte: Abhängigkeiten stehen im Kopf der Datei, die genauen
Versionen in der Datei `<skript>.py.lock` daneben.

## Status

Das Repository ist zur vollständigen Offenlegung veröffentlicht. Der Code wird nicht gepflegt.
Beiträge sind nicht erwünscht: Issues sind abgeschaltet, Pull Requests werden nicht bearbeitet.

Der Autor kann später weitere Studien hinzufügen. Eine neue Studie folgt dieser Konvention:

1. Ein Verzeichnis `studyN/` anlegen.
2. `HYPOTHESES.md` schreiben, **bevor** der erste Lauf startet. So lässt sich später
   unterscheiden, was vorab vorhergesagt und was erst nach Sicht auf die Daten gefunden wurde.
3. Nach den Läufen `REPORT.md` schreiben.
4. Eine Zeile in die Tabelle „Die Studien“ dieser Datei eintragen.

## Auswertung reproduzieren

Reproduzierbar ist die Auswertung ohne Netz zu den Modellen, nicht die Antworten der Modelle.
Die Werkzeuge stellt [devenv](https://devenv.sh/) bereit (Version 2.x, setzt Nix voraus).

```console
devenv shell
devenv tasks run repro
```

`devenv tasks run repro` führt drei Aufgaben (Tasks) nacheinander aus:

1. **`repro:unpack`** entpackt die 12 SQLite-Datenbanken aus den Dateien `*.sqlite.gz` und prüft
   sie gegen die Prüfsummen in `SHA256SUMS`.
2. **`repro:verify`** führt `verify.py` im Wurzelverzeichnis und in `study2`, `study3`, `study4`,
   `study6`, `study7`, `study8` und `study9` aus. Jedes Skript berechnet die Messwerte neu aus
   den gespeicherten Rohantworten, vergleicht sie mit den gespeicherten Werten und durchsucht die
   Datenbank nach API-Schlüsseln. Die Skripte der Studien 4 und 6 bis 9 führen außerdem
   `analyze.py` zweimal aus; beide Läufe müssen dasselbe Ergebnis liefern. Studie 5 hat kein
   `verify.py`.
3. **`repro:lint`** führt `reuse lint` aus, siehe „Lizenz“.

Vier Einschränkungen:

- **Netz beim ersten Lauf:** Der erste Lauf jedes uv-Skripts lädt Python-Pakete (Wheels) von
  PyPI. Die Versionen legen die Dateien `*.py.lock` fest, dazu `exclude-newer = 2026-10-01` im
  Kopf jedes Skripts: uv nimmt keine Paketversion, die nach diesem Datum erschienen ist.
- **Schlüsselsuche ohne Schlüssel:** Die Skripte `verify.py` suchen in der Datenbank nach den
  Werten zweier Schlüsseldateien, deren Pfade die Umgebungsvariablen `OPENAI_API_KEY_PATH` und
  `OPENROUTER_API_KEY_PATH` nennen. Leser haben diese Dateien nicht. Ist eine Variable nicht
  gesetzt, setzt `repro:verify` eine Platzhalterdatei ein und meldet das. Die Suche nach diesem
  Schlüssel ist dann ohne Aussage; die übrigen Prüfungen gelten.
- **Ergebnisdateien werden überschrieben:** `analyze.py` schreibt die Dateien in `results/` neu
  (`analysis.json`, Abbildungen, Parquet-Dateien), auch wenn ein `verify.py` es aufruft. Ein
  `git diff` danach zeigt, ob die Reproduktion von den veröffentlichten Dateien abweicht.
- **Neue Messläufe** brauchen API-Schlüssel und kosten Geld. Die Runner lesen die Schlüssel aus
  Dateien, deren Pfade in `OPENAI_API_KEY_PATH` und `OPENROUTER_API_KEY_PATH` stehen. Neue Läufe
  liefern nicht die gespeicherten Antworten. `local_run.py` braucht zusätzlich `mlx-lm` (ein
  Python-Paket, das Sprachmodelle mit Apples Framework MLX lokal ausführt) und einen Mac mit
  Apple Silicon.

Gemessen am 26.11.2026 in einem frischen `git clone` auf aarch64-darwin, ohne Schlüsseldateien:
`devenv tasks run repro` endete mit Exit-Code 0. `repro:verify` meldete „8 ok, 0 failed“
(Wurzelverzeichnis, `study2`, `study3`, `study4`, `study6`, `study7`, `study8`, `study9`), und
`repro:lint` meldete das Repository als konform zu REUSE 3.3. Danach zeigte `git status` keine
geänderte Datei: Die veröffentlichten Ergebnisdateien wurden unverändert reproduziert. Der erste
Lauf brauchte Netzzugang, um die Wheels von PyPI zu laden.

### Festgelegte Werkzeugversionen

`devenv.yaml` nennt vier Inputs (Paketquellen), jeden mit einem festen Commit in seiner URL.
Drei davon sind Commits von nixpkgs, der Paketsammlung von Nix: `nixpkgs`, `nixpkgs-python` und
`nixpkgs-jdk`. Warum es drei sind, erklärt der Kommentar am Anfang von `devenv.yaml`. Der vierte,
`git-hooks`, ist ein Commit von `github:cachix/git-hooks.nix`. devenv selbst und `flake-compat`
legt nur `devenv.lock` fest. Damit stehen bereit:

| Werkzeug | Version |
|---|---|
| Python | 3.12.12 |
| `javac` und `java` (Temurin) | 23.0.2 |
| uv | 0.11.22 |
| sqlite | 3.51.2 |
| gitleaks | 8.30.1 |
| trufflehog | 3.95.6 |
| reuse | 6.2.0 |

Die Messungen liefen mit Python 3.12.12, uv 0.11.21 und `javac` 23.0.2. Das steht in der Tabelle
`runs` jeder Datenbank. uv 0.11.21 gibt es in keinem nixpkgs-Commit; 0.11.22 ist die nächste
Version. Das ist die einzige bekannte Abweichung.

## Was gegenüber dem Messstand geändert wurde

Die Messungen liefen vom 05.11.2026 bis 20.11.2026. Vor der Veröffentlichung änderte der Autor
fünf Dinge:

1. **Pfade:** Absolute Pfade vom Rechner des Autors sind in den Berichten und in den
   Spezifikationen (`study2/corpus/SPEC.md`, `study3/corpus/SPEC.md`, `study9/corpus/spec.json`,
   `study5/verification/replication-design.json`) durch Pfade relativ zum Repository ersetzt. Sieben Skripte bauen ihre Pfade jetzt aus `__file__`:
   `study5/verification/dump.py`, `study5/verification/cmp.py`,
   `study5/verification/score_indep.py`, `study5/verification/selftest_indep.py`,
   `study6/compare_none_study4.py`, `study8/verification/recompute.py` und
   `study9/verification/recompute.py`. Die Studien gehören zu einem Vortrag des Autors;
   `GESAMTBERICHT.md` prüft im Abschnitt „Eignung für Live-Experimente in den Slides“, welche
   sich als Live-Experiment für dessen Folien eignen. Links in
   das öffentliche Folien-Repository (<https://github.com/geggo98/slides>) zeigen auf den Commit
   [`6dd378e`](https://github.com/geggo98/slides/tree/6dd378e4751879ee474716e6d63fa5b058c42645),
   den Stand vom 19.11.2026. Auf ihn beziehen sich die Zeilenangaben in den Berichten.
2. **Kontokennung entfernt:** Vier gespeicherte Fehlerantworten von Studie 1 (Tabelle
   `responses`, Spalte `body`) enthielten die Kennung des OpenRouter-Kontos im JSON-Feld
   `user_id`. Sie ist durch den Platzhalter `user_REDACTED` ersetzt, in der Datenbank und in
   `results/parquet/responses.parquet`. Wie, zeigt `tools/scrub_user_id.py`. Die Zeilenzahlen
   aller Tabellen sind unverändert. Die Parquet-Dateien in `results/parquet/` lassen sich aus
   der Datenbank neu erzeugen, eine je Tabelle; vor dem Ersetzen der Kennung stimmten alle 9 mit den neu
   erzeugten Dateien überein. Keine Auswertung liest dieses Feld.
3. **Datenbanken gepackt:** Die Datenbanken liegen als `*.sqlite.gz` vor (`gzip -9 -n`). Vorher
   wurde ihr Journal-Modus von WAL auf DELETE umgestellt. Im WAL-Modus gehören zu einer
   Datenbank die Nebendateien `-wal` und `-shm`; ohne sie scheitert das Lesen eines
   schreibgeschützten Klons mit dem SQLite-Fehler 14. Mit DELETE ist jede Datenbank eine einzige
   Datei. `VACUUM` entfernte danach den freien Platz in den Dateien.
   `SHA256SUMS` nennt die Prüfsummen der entpackten Dateien; alle 12 sind geprüft.
4. **Quelltexte von Studie 4 fehlen:** Das Verzeichnis `study4/corpus/fillers/raw/` mit den
   heruntergeladenen Quellen ist nicht enthalten. `study4/build_corpus.py` lädt sie erneut;
   [`study4/corpus/fillers/SOURCES.md`](study4/corpus/fillers/SOURCES.md) nennt ihre
   SHA-256-Summen.
5. **Literatur rekonstruiert:** `literature/` enthält die Recherchenotizen, die
   `GESAMTBERICHT.md` zitiert. Sie sind aus Sitzungsprotokollen wiederhergestellt, also aus den
   Transkripten der Sitzungen des Autors mit einem KI-Coding-Agenten (Claude Code), siehe
   [`literature/README.md`](literature/README.md).

## Werkzeuge

- **`tools/scrub_user_id.py`** ersetzt die OpenRouter-Kontokennung in gespeicherten
  Fehlerantworten durch `user_REDACTED` und schreibt `results/parquet/responses.parquet` neu
  (Punkt 2 in „Was gegenüber dem Messstand geändert wurde“).
- **`tools/check-publish.py`** ist die letzte Prüfung vor einem Push. Es durchsucht alle
  Dateien unter Versionskontrolle, auch den Inhalt der `*.gz`-Dateien, nach den genauen Werten
  lokaler Schlüsseldateien (der Dateien, deren Pfade `OPENAI_API_KEY_PATH` und
  `OPENROUTER_API_KEY_PATH` nennen, siehe „Auswertung reproduzieren“), nach lokalen Pfaden eines Benutzerkontos, nach OpenRouter-Kennungen
  und nach bekannten Schlüsselformaten. Vorher legt es jede Art von Fund in ein temporäres
  Verzeichnis und verlangt, dass die Suche alle findet. Ohne diesen Selbsttest sähe eine Suche,
  die nichts sehen kann, aus wie ein sauberes Ergebnis.
- **`tools/scan-databases.py`** lässt die Geheimnis-Scanner
  [gitleaks](https://github.com/gitleaks/gitleaks) und
  [trufflehog](https://github.com/trufflesecurity/trufflehog) über den Text in den Datenbanken
  laufen. Beide Scanner lesen Dateien, aber keine SQLite-Datenbanken. Das Skript entpackt deshalb
  jede `*.sqlite.gz` unter Versionskontrolle, schreibt den Inhalt jeder Textspalte in eine
  Textdatei je Tabelle (rund 193 MB Text für die 12 Datenbanken) und prüft diese Dateien mit
  `trufflehog filesystem` und `gitleaks dir`. Ein Lauf dauert etwa 15 Sekunden. Vorher legt das
  Skript ein GitHub-Token in eine temporäre Datenbank und verlangt, dass beide Scanner es melden
  (Selbsttest wie bei `tools/check-publish.py`). Zwei Fehlalarme sind unterdrückt, beide mit
  Begründung im Docstring des Skripts und in `tools/gitleaks-databases.toml`:
  - der trufflehog-Detektor `Circle`: Er meldet einen Hash aus 40 Zeichen neben der
    Java-Variablen `circle` im erzeugten Code der Studien;
  - ein Treffer der gitleaks-Regel `generic-api-key` auf `password = ` in Studie 2: Auf die
    erzeugte Java-Variable `password` folgt im Export die SHA-256-Zeile der nächsten Zeile der
    Datenbank.

  Auf den veröffentlichten Datenbanken meldet das Skript 0 Funde.

## Suche nach Geheimnissen als Git-Hooks

`devenv shell` installiert vier Git-Hooks, festgelegt in [`devenv.nix`](devenv.nix) unter
`git-hooks.hooks`:

| Hook | Werkzeug | Was es prüft |
|---|---|---|
| pre-commit | gitleaks | die vorgemerkten Änderungen (`git add`) |
| pre-push | trufflehog | die ganze Historie: Textdateien und `.gz`-Dateien, die Text enthalten, aber keine SQLite-Datenbanken; mit `--no-verification`, damit trufflehog keinen gefundenen Schlüssel zum Test an den Anbieter schickt |
| pre-push | `tools/check-publish.py` | siehe „Werkzeuge“ |
| pre-push | `tools/scan-databases.py` | siehe „Werkzeuge“ |

Es sind vier, weil jedes findet, was die anderen übersehen. Gemessen am 26.11.2026 mit
eingepflanzten Schlüsseln:

- gitleaks und trufflehog erkennen Schlüssel an ihrem Format. Die genauen Werte in den
  Schlüsseldateien einer Person kennen sie nicht, ebenso wenig eine Kontokennung, die ihrem
  Format nach kein Geheimnis ist. Für das Format der OpenRouter-Schlüssel (`sk-or-v1-` und 64
  Hexadezimalziffern) hat trufflehog keinen Detektor.
- gitleaks findet Schlüssel in Textdateien, aber nicht in Archiven. trufflehog findet sie auch in
  einer `.gz`-Datei mit Text, aber nicht in einer SQLite-Datenbank, auch nicht in einer
  gepackten. Die Datenbanken liegen hier als `*.sqlite.gz` vor, also sieht keiner der beiden
  Scanner hinein.
- `tools/check-publish.py` kennt die genauen Werte der lokalen Schlüsseldateien, die
  Kontokennung und das OpenRouter-Format. `tools/scan-databases.py` exportiert den Text der
  Datenbanken, damit gitleaks und trufflehog ihn lesen können.

Vor der Veröffentlichung liefen die Hooks in einem Wegwerf-Repository mit eingepflanzten Werten:

| Fall | Ergebnis |
|---|---|
| sauberer Commit | geht durch |
| Schlüssel im OpenAI-Format in einer Textdatei | beim Commit abgelehnt (gitleaks) |
| GitHub-Token in einer SQLite-Datenbank in einer `.sqlite.gz` | beim Push abgelehnt (`tools/scan-databases.py`) |
| Wert aus einer lokalen Schlüsseldatei in einer `.sqlite.gz` | beim Push abgelehnt (`tools/check-publish.py`) |
| OpenRouter-Kontokennung in einer `.sqlite.gz` | beim Push abgelehnt (`tools/check-publish.py`) |

**Grenze:** Keines der Werkzeuge findet einen Schlüssel, dessen Format keines kennt (kein
Detektor, nicht das Format von OpenRouter, OpenAI oder eines `Authorization: Bearer`-Kopfs) und
dessen Wert in keiner lokalen Schlüsseldatei steht. Die Hooks ersetzen nicht, das Veröffentlichte
selbst zu lesen.

Beiträge von außen sind nicht vorgesehen; eine spätere Studie des Autors läuft aber durch
dieselben Hooks.

## Lizenz

Alles, was der Autor selbst erstellt hat, steht unter
[CC0 1.0 Universal](LICENSE) (Widmung an die Gemeinfreiheit). Fremdes Material behält seine
eigene Lizenz: Auszüge aus Apache Commons Lang (Apache-2.0), gemeinfreie Texte von Project
Gutenberg, ein zitierter Prompt aus der Arbeit zu GSM-DC sowie Ausgaben und Daten der
Modellanbieter. Einzelheiten stehen in
[`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).

Die Lizenzangaben folgen der [REUSE-Spezifikation](https://reuse.software/): `REUSE.toml` ordnet
jeder Datei eine Lizenz zu, die Lizenztexte liegen in `LICENSES/`. `devenv tasks run repro:lint`
prüft das mit `reuse lint`.
