# Literaturnotizen zum Gesamtbericht (rekonstruiert)

Dieses Verzeichnis enthält Recherchenotizen, die KI-Agenten am 20.11.2026 in einem Workflow geschrieben haben. Sie dienten als Grundlage für `GESAMTBERICHT.md` im Wurzelverzeichnis. Der Bericht zitiert die drei Literatur-Notizen, `slides-integration.md` und `findings.md` und nennt die Rohausgaben der Such-Werkzeuge (Abschnitt „Wie dieser Bericht entstand“). Das ursprüngliche Verzeichnis `gesamt/` lag im Scratchpad, dem temporären Arbeitsverzeichnis der Sitzung, und ist gelöscht. Die Dateien hier sind aus den Sitzungsprotokollen (JSONL-Transkripten) von Claude Code wiederhergestellt: aus den Schreib- und Änderungsaufrufen der Agenten, aus Shell-Heredocs, aus Ausgaben von `cat` und `tail` und aus einem Python-Skript, das die Befunde erzeugte.

Das Gerüst der Rekonstruktion: Die vier Notizen `single-pass-context-degradation.md`, `erosion-multipass.md`, `negation-prohibitions.md` und `slides-integration.md` ergeben aneinandergehängt, in dieser Reihenfolge, genau den Text der Ausgabe eines `cat` im Transkript (31 576 Zeichen vor der Bereinigung unten; danach 32 029 Zeichen). Ihre SHA-256-Summen stimmen mit den erwarteten Werten überein. Das gilt auch für `findings.md`, `ppx1.txt`, `pplx1.txt`, `gem1-negation.txt` und `gem1-single-pass.txt`.

## Bereinigung

Absolute lokale Pfade sind ersetzt (die SHA-256-Summen oben gelten vor dieser Ersetzung):

- Pfade im öffentlichen Repository `geggo98/slides` unter `20260408-agents-details/` zeigen auf `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/…`. Der Commit `6dd378e` ist der Stand vom 19.11.2026, auf den sich die Zeilenangaben beziehen (nachgeprüft: `ContextHygiene.vue` hat dort 1 858 Zeilen, `buildBody` steht in `contextHygiene.ts` in Zeile 316).
- Pfade im Experiment-Repository stehen repo-relativ (zum Beispiel `study3/REPORT.md`).
- Pfade aus dem Scratchpad `gesamt/` stehen als `literature/…`.
- Pfade im öffentlichen Repository `geggo98/slides` außerhalb von `20260408-agents-details/` (`shared/…`, `AGENTS.md`) zeigen auf denselben Commit.
- Pfade zum Wurzelverzeichnis des Experiment-Repositorys stehen als „Wurzelverzeichnis“.

## Dateien und Status

| Datei | Status | Quelle im Transkript |
|---|---|---|
| `single-pass-context-degradation.md` | vollständig | Shell-Heredoc |
| `erosion-multipass.md` | vollständig | Schreibaufruf |
| `negation-prohibitions.md` | vollständig | Schreibaufruf |
| `slides-integration.md` | vollständig | Schreibaufruf plus eine Änderung |
| `findings.md` | vollständig (41 Befunde), neu erzeugt | Python-Skript aus dem Hauptprotokoll, erneut auf das Workflow-Journal angewendet |
| `ppx1.txt` | vollständig, soweit prüfbar | Ausgabe von `tail -c 9000` |
| `pplx1.txt` | vollständig | Ausgabe von `cat` |
| `gem1-negation.txt` | nur der Lauf zu Negation | Ausgabe von `cat` |
| `gem1-single-pass.txt` | nur der Lauf zu Single-Pass-Degradation | Ausgabe von `tail -c 12000` |
| `raw/gem1.tail5000.txt` | Fragment: nur die letzten 5000 Byte | Ausgabe von `tail -c 5000` |
| `raw/arxiv-abstracts.md` | Teilrekonstruktion: nur Titel und Abstracts von 9 arXiv-Einträgen | Ausgabe einer Shell-Schleife über die arXiv-API |

Zu den Ausgaben von `tail` und `cat`: Das Transkript speichert sie ohne den abschließenden Zeilenumbruch. Die Dateien tragen ihn wieder, weil nur so die erwarteten Prüfsummen und Größen passen.

## Die ursprüngliche Datei `gem1.txt` wurde überschrieben

Zwei Agenten schrieben parallel in dieselbe Datei `gesamt/gem1.txt`. Im Transkript des Agenten, der die Negation recherchierte, zeigt `cat gem1.txt` den Lauf zu Negation. Der Lauf zu Single-Pass-Degradation hatte dieselbe Datei zuvor beschrieben und ging verloren, bis auf die Ausgabe seines `tail -c 12000`. Beide Läufe liegen deshalb als getrennte Dateien vor: `gem1-negation.txt` und `gem1-single-pass.txt`. Die Ausgabe von `tail -c 12000` beginnt mit den Kopfzeilen des Werkzeugs und ist kürzer als 12 000 Byte. Deshalb ist `gem1-single-pass.txt` vermutlich der ganze Lauf; belegen lässt sich das nicht.

## Rohmaterial nicht byte-genau erhalten

- `raw/gem1.tail5000.txt` beginnt mit der Zeile `[FRAGMENT: only the last 5000 bytes survive]`. Alles danach sind die letzten 5000 Byte der Ausgabe eines weiteren Gemini-Laufs; der Anfang fehlt.
- Die neun XML-Dateien `raw/<arXiv-ID>.xml` (Antworten von `export.arxiv.org`) sind verloren. `raw/arxiv-abstracts.md` gibt nur Titel und Abstract wieder, so wie die Shell-Ausgabe sie zeigte.
- Die Entwürfe von `GESAMTBERICHT.md` sind nicht rekonstruiert.
