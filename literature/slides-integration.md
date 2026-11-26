# Slides-Integration: Live-Experiment "Kontext-Hygiene" und Material der Studien

Stand: 20.11.2026. Nur lesend erkundet, nichts verändert. Alle Aussagen stammen aus Dateien im Repo `https://github.com/geggo98/slides` (Stand: Commit `6dd378e`) und aus dem Wurzelverzeichnis dieses Experiment-Repositorys. Was geschätzt oder abgeleitet ist, steht ausdrücklich so da.

## TL;DR

- Die Folie `kontext-hygiene` (Deck `20260408-agents-details`, Folie 12) hat ein Live-Experiment. Es läuft **rein clientseitig**: Der Browser schickt die Anfragen direkt an OpenAI oder OpenRouter, der Key bleibt im Speicher der Seite. Es gibt keinen Server der Folie.
- Alle Studienwerte (720 Messstellen x 3 Modelle) sind **vorab berechnet** und stecken in `data/contexthygiene/study3.json` (757 KB). Ohne Netz und ohne Key läuft die Folie vollständig, nur "Live abfragen" geht dann nicht.
- Ein Live-Lauf ist ein **Einzel-Durchlauf** (erstes Token an einer Stelle): Das passt zum Bereich "Kontext Rot (ein Durchlauf)". Für "Erosion (mehrere Durchläufe)" gibt es noch nichts Live. Studie 9 liefert dafür das Rezept (Regelliste mehrfach umschreiben lassen), siehe Abschnitt 3.
- Empfehlung für ein zweites Live-Experiment: Der Rahmen (Key-Feld, Worker-Pool, `buildBody`, Logprob-Auswertung) lässt sich fast unverändert wiederverwenden. Die Folie ist aber ein 1 858-Zeilen-Monolith; ein neues Experiment sollte eine **eigene Komponente** werden und nur die reine Logik aus `lib/` teilen.

## 1. Das bestehende Live-Experiment

### 1.1 Fundort

| Was | Pfad |
|---|---|
| Folie in `slides.md` (`routeAlias: kontext-hygiene`, `<ContextHygiene />`) | `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/slides.md` Zeilen 206-213 |
| Komponente (1 858 Zeilen, 51 KB) | `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/components/ContextHygiene.vue` |
| Reine Logik (Messung, Färbung, Kommentare, Key-Typ, Request-Body) | `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/components/lib/contextHygiene.ts` |
| Alle sichtbaren Texte | `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/components/contextHygieneTexts.ts` |
| Daten | `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/data/contexthygiene/study3.json` |
| Generator der Daten | `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/20260408-agents-details/data/contexthygiene/build.ts` |
| Handgeschriebene Kommentare und Kopfzeilen (nie gemessen) | `.../data/contexthygiene/comments.ts` und `.../comments/*.json` |
| Unit-Test (hält die Logik gegen alle gespeicherten Messwerte, 334 Zeilen) | `.../components/lib/__tests__/contextHygiene.test.ts` |
| Playwright-QA | `.../playwright-tests/context-hygiene-qa.ts` (SLIDE = 12) |

Die Folie ist laut Kommentar im Kopf der Komponente so gebaut: Java-Code der Studie in einem Monaco-Editor, nummerierte Marken an den Messstellen, ein Klick zeigt die Top-5-Tokens und rechts, was Luna, Sol und Terra wählen. Info-Dialog und Live-Abfrage liegen hinter einem HUD-Knopf.

### 1.2 Client oder Server, API, Key

- **Clientseitig.** `queryOne()` in `ContextHygiene.vue` ruft `fetch(`${ENDPOINT[type]}/chat/completions`, ...)` direkt aus dem Browser.
- **Endpunkte** (`lib/contextHygiene.ts`): `https://api.openai.com/v1` und `https://openrouter.ai/api/v1`.
- **Key-Behandlung:** `const apiKey = ref("")` (nur Speicher der Seite). Text in `contextHygieneTexts.ts`: "Der Key bleibt im Speicher dieser Seite, der Browser schickt die Anfragen direkt an den Anbieter. Ein Key mit `sk-or-...` geht an OpenRouter, jeder andere `sk-...`-Key an OpenAI." `keyType()` erkennt das Format am Präfix. `grep` nach `localStorage` und `sessionStorage` in `ContextHygiene.vue` und `lib/contextHygiene.ts` liefert 0 Treffer: Der Key wird nicht persistiert. Der Key wird als `Authorization: Bearer` gesendet.
- **Modelle:** Voreinstellung OpenAI `gpt-6.1-terra, gpt-6-sol, gpt-5.6-luna`, OpenRouter mit Präfix `openai/`. Das Feld ist frei editierbar, auch andere Modelle sind abfragbar.
- **Request-Body** (`buildBody`): System-Prompt der Studie, User-Nachricht = Code bis zur Messstelle, `logprobs: true`, `top_logprobs: 5`. OpenAI: `max_completion_tokens: 4`, `seed: 1`, optional `reasoning_effort: "none"`, optional `service_tier: "flex"`. OpenRouter: `max_tokens: 4`, `provider.require_parameters: true`, optional `reasoning.enabled: false`.

### 1.3 Bedienung

- Auswahl: Fachgebiet (6 Gebiete, 3 zurückgehaltene und 3 Entwicklungsgebiete), Leiter (Dosis D0-D4 oder Stufen S0-S6), Slider für die Stufe, Schalter "Kommentare zeigen" (nur Anzeige).
- Klick auf eine Marke zeigt Top-5 und die Modellwahl.
- HUD-Dialog "Live abfragen": API-Key-Feld mit Pille ("OpenAI-Key erkannt" usw.), Modellliste, Haken "Reasoning", Flex-Haken, Haken "Kommentare mitsenden (nur S0 und D0-D4)", Knöpfe für eine Stelle, die ganze Stufe, Stopp und Löschen.
- Live-Modelle erscheinen als zusätzliche Spalten neben Luna/Sol/Terra und werden mit derselben Metrik (`measure()`, `p_max` 0,999) ausgewertet.

### 1.4 Anfragen, Dauer, Kosten pro Lauf

- **Anzahl:** Eine Anfrage je Stelle und Modell. "Diese Stelle" = Anzahl Modelle (3 in der Voreinstellung). "Ganze Stufe" = Stellen der Stufe x Modelle. Jede Stufe hat in `study3.json` 10 Stellen, also **30 Anfragen** bei 3 Modellen. Gezählt aus der Datei; der Wert 10 gilt für jede der 12 Stufen von `ticketing`, für die anderen Gebiete nicht einzeln geprüft (720 Stellen insgesamt / 72 Stufen = 10).
- **Parallelität:** `Promise.all(Array.from({ length: 4 }, worker))`: 4 parallele Worker. Bis zu 3 Versuche je Anfrage bei HTTP 429 oder 5xx, mit 1,5 s x Versuchsnummer Wartezeit. Bei HTTP 400/401/403/404 wird das Modell für den Rest des Laufs als "dead" markiert (spätere Anfragen werden mit "übersprungen" quittiert).
- **Ausgabe:** höchstens 4 Tokens je Anfrage (Text `live.cost`: "Jede Anfrage erzeugt höchstens 4 Ausgabe-Tokens.").
- **Latenz:** in Repo und Studienberichten **nicht dokumentiert**. Das Statusfeld zeigt nur `fertig/gesamt, Fehler, Sekunden`. Plausibel ist wenige Sekunden je Anfrage (nicht gemessen). Flex-Tier verlängert die Wartezeit laut Studienberichten ("günstigere Stufe mit längeren Wartezeiten").
- **Kosten:** nicht in der Folie angegeben. **Abgeleitete Schätzung:** Der mittlere Prompt-Präfix der Stufe S0 beträgt 2 412 Zeichen (Maximum 4 978; gerechnet aus `pos` der 60 S0-Stellen), also grob 600-700 Tokens plus System-Prompt. Studie 3 kostete laut `study3/REPORT.md` 0,8716 $ für 3 811 Zeilen, also grob 0,0002 $ je Anfrage. Eine Stufe mit 30 Anfragen liegt damit im Bereich von **einigen Cent oder darunter**. Das ist eine Schätzung, keine Messung an der Folie.

### 1.5 Vorberechnet gegen live

| Vorberechnet (im Bundle) | Live (nur mit Key) |
|---|---|
| 720 Stellen x Luna/Sol/Terra mit Top-5-Logprobs, in `study3.json` | zusätzliche Modelle oder Wiederholung derselben Stellen |
| Code aller 12 Stufen je Gebiet (6 Gebiete) | `liveKey` = Gebiet, Stufe, Stelle, "mit Kommentaren" |
| `p_max`, System-Prompt, Routen (`luna: gpt-5.6-luna`, `sol: gpt-6-sol`, `terra: gpt-6.1-terra`) | Auswertung im Browser mit derselben Funktion `measure()` |
| Kommentare und Kopfzeilen (nur Anzeige) | werden nie mitgesendet, außer den Studienkommentaren auf S0 und D0-D4 per Haken |

Die Datei trägt `source: study3/viz/index.html`, `retrieved: 2026-11-08` und eine `source_sha256`.

### 1.6 Offline

- Die JSON-Daten werden beim Mount per `await import("../data/contexthygiene/study3.json")` geladen; Vite bündelt sie in den Build, es ist **kein Netzabruf** nötig. Bei einem Ladefehler zeigt die Komponente `loadError`.
- Ohne Netz: Alle Studienwerte, Slider, Marken, Top-5 funktionieren. Live-Anfragen scheitern mit einem Fetch-Fehler; `queryOne` fängt das, zählt es als Fehler (bei Netzfehlern mit Wiederholung, bei Abbruch ohne) und schreibt die Meldung in `liveErrors`. Im Vorab-Zustand ist kein Fallback auf Studiendaten für ein Live-Modell vorgesehen (Spalte bleibt leer/Fehler).
- Hinweis: Die Dokumentation im Quelltext sagt nirgends ausdrücklich "offline getestet". Das ist aus dem Code abgeleitet.

### 1.7 Was wiederverwendbar ist

| Baustein | Ort | Eignung |
|---|---|---|
| `keyType()`, `ENDPOINT`, `DEFAULT_LIVE_MODELS`, `buildBody()` | `lib/contextHygiene.ts` | direkt wiederverwendbar für jedes Ein-Token-Logprob-Experiment (Studien 4, 6, 7, 8) |
| `measure()`, `isHit()`, `norm()`, `BUCKETS`, `pBucket()`, `formatPercent()`, `showToken()` | `lib/contextHygiene.ts` | direkt; Metrik wie `analyze.py` (logit(P(top1)), Deckel 0,999) |
| Worker-Pool, Retry, Abbruch (`AbortController`), Fehlerliste, "dead"-Modelle | `ContextHygiene.vue`, Funktion `runLive` und `queryOne` | als Vorlage kopieren oder in `lib/liveRunner.ts` auslagern (heute nicht ausgelagert) |
| `MonacoBlock` | `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/shared/components/MonacoBlock.vue` | für Code- oder Regel-Anzeige |
| `Callout` | `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/shared/components/Callout.vue` | Hinweisboxen |
| `EChartWrapper.vue` mit `chartConfig.ts`, `palette.ts` | `.../components/` | für Verlaufsdiagramme (Erosion) |
| `PreliminaryBox.vue`, `SourcesPopover.vue`, `StatGrid.vue` | `.../components/` | Rahmen für "vorläufig" und Quellen |
| Datengenerator-Muster `build.ts` (liest Studienausgabe, prüft Invarianten, schreibt schlankes JSON) | `.../data/contexthygiene/build.ts` | als Vorlage für eigene Datendateien |

## 2. Technische Randbedingungen für ein weiteres Live-Experiment

Aus `https://github.com/geggo98/slides/blob/6dd378e4751879ee474716e6d63fa5b058c42645/AGENTS.md`, `package.json`, `vite.config.ts` und dem Deck.

- **Framework:** Slidev 52 (`@slidev/cli ^52.14.1`), Vue-3-Komponenten (`<script setup lang="ts">`), Monaco aktiv (`monaco: true`), `mdc: true`. Bun als Paketmanager, Umgebung über devenv.
- **Dateiorte:** Komponenten in `<deck>/components/`, reine Logik in `<deck>/components/lib/` mit Test in `components/lib/__tests__/`, Daten in `<deck>/data/<name>/`, Texte als eigene `*Texts.ts`. Gemeinsames in `shared/` des Repos `geggo98/slides` (Alias `@shared`, über `vite.config.ts` des Decks).
- **Einbindung:** Neue Folie in `slides.md`, mit `routeAlias:` für eine stabile URL (öffentlich: `https://geggo98.github.io/slides/20260408-agents-details/kontext-hygiene`). Nach der Kontext-Hygiene-Folie folgt "Hardware vs. Preisliste"; die Sprechernotizen im HTML-Kommentar der Folie verweisen darauf.
- **Build:** `devenv tasks run slides:deploy` (install, build aller Talks, SPA-Redirect, Landing Page). `SLIDES_BASE_PATH` steuert die URL-Basis. Deploy läuft über GitHub Pages in CI (`.github/workflows/deploy.yml`). Statisches Hosting: **keine Serverlogik möglich**; ein Experiment muss clientseitig laufen oder den Key des Nutzers verwenden.
- **Prüfungen vor Commit:** `bun run test` (vitest, auch `components/lib/`), `bun run typecheck` (strenges `vue-tsc`, `noUncheckedIndexedAccess`, Fehlerzahl muss 0 sein), ESLint und Prettier als Git-Hooks, Overflow-Check der Folie gegen laufenden Dev-Server (`check-slide-overflow.sh`, Bedingung: TTY; Dev-Server über tmux starten). Texte der Folie sind deutsch.
- **Größen:** Ein hartes Limit im Repo wurde nicht gefunden. Praktische Zahlen: `study3.json` 757 KB (wird per dynamischem `import()` nachgeladen), das gesamte `dist` ist 277 MB für alle Decks. Die Quelle `study3/viz/index.html` ist 885 KB. Neue Datendateien sollten schlank sein (wie `build.ts`: nur das Nötige übernehmen) und beim Mount per `import()` geladen werden, nicht im Hauptbundle.
- **Tastatur:** Slidev reagiert auf Pfeiltasten. Die Komponente fängt Eingaben in Slider/Feldern ab (`onRootKey`, `stopPropagation`); jede neue interaktive Folie muss das ebenso tun.
- **Datenschutz-Konvention:** Der Key bleibt im Speicher, keine Persistenz, keine Weitergabe außer an den gewählten Anbieter. Ein neues Experiment sollte dieselbe Zusage in den Texten machen und einhalten.
- **Dunkelmodus:** `useDarkMode()` aus `@slidev/client`; Farben sind doppelt kodiert (Farbe, Rand, Zeichen) für Farbsehschwäche (Legendentext in `contextHygieneTexts.ts`).

## 3. Welche Studien-Daten und -Code können Folien speisen?

Verzeichnisse: Studie 1 liegt direkt im Wurzelverzeichnis (kein Unterverzeichnis `study1`), Studien 2-9 in `study2` bis `study9`. Jede Studie hat `REPORT.md`, `results/analysis.json` und gelockte `uv`-Skripte (`run.py`, `analyze.py`, `verify.py`, `*.py.lock`). Die SQLite-Datenbanken (`results/experiment.sqlite`) halten Requests, Antworten und Logprobs.

| Studie | Gegenstand | Bereich | Daten für Folien | Live-tauglich? |
|---|---|---|---|---|
| 1 (Wurzelverzeichnis) | Spiegelt sich Code-Klarheit in den Logprobs? (Namen, Typen, Kommentare, Synonym-Drift) | Kontext Rot, ein Durchlauf | `corpus/` (111 Dateien, `manifest.json`, `generated`, `renames`, `src`), `results/analysis.json` (180 KB), `results/figures/effects.png` (72 KB), `results/measures.parquet` | als Ein-Token-Experiment ja (wie Studie 3) |
| 2 `study2` | Logprobs bei gut lesbarem Code (alle Mängel zusammen) | Kontext Rot | `corpus/` (165 Dateien), `results/analysis.json`, `aligned.json`, `aligned.md`, `super_tables.md`; keine PNG-Abbildung | ja, Vorläufer von 3 |
| 3 `study3` | Logprob-Leitern (Dosis D0-D4, Stufen S0-S6) | Kontext Rot | **bereits in der Folie** (`viz/index.html`, `viz/commented/*.json`, `corpus/` 39 Dateien, `results/analysis.json`) | existiert |
| 4 `study4` | Fremdtext vor dem Code bis 128k Tokens, 19 Bedingungen | Kontext Rot (Länge und Art des Füllkontexts) | `corpus/fillers/`, `corpus/conditions.json`, `results/analysis.json`, `results/figures/size.png` (235 KB) | eingeschränkt: Prompts bis 128k Tokens kosten je Anfrage spürbar (Bericht: jede Messstelle zahlt den vollen Eingabepreis, Cache hilft nicht); Nullergebnis, gut als "Gegenbeispiel" |
| 5 `study5` | GSM-DC-Replikation: Ablenkungssätze in Rechenaufgaben | Kontext Rot | `gsmdc.py`, `results/analysis.json`, `results/gsmdc.sqlite`, `verification/` (`ours.json`, `scores.json`, `replication-design.json`); kein Korpus-Ordner, keine PNG-Abbildung | ja: 60 Anfragen je Modell kosteten 0,11 $ (Terra) und 0,02 $ (Luna) laut Bericht; Antwort ist eine ganze Rechnung, keine 4 Tokens |
| 6 `study6` | Regeln, die nie greifen (Screening) | Kontext Rot (Regeln im Prompt) | `corpus/rules/`, `conditions.json`, `results/analysis.json`, `figures/rules.png` (178 KB) | ja, Ein-Token-Messung; Bericht nennt Luna-Rauschen von rund 0,76 logit je Lauf, einzelne Zellen sind unsicher |
| 7 `study7` | Anzahl oder Inhalt der Regeln | Kontext Rot | `corpus/rules/`, `conditions.json`, `results/analysis.json`, `figures/content.png` (111 KB) | ja |
| 8 `study8` | Kippt ein Verbot bei langen Listen oder weit vom Code? | Kontext Rot | `corpus/fillers`, `rules`, `results/analysis.json`, `figures/far.png` (99 KB), `recompute.py`, `verification/` | ja; Hauptaussage "kein Verbot kippt" |
| 9 `study9` | Erodieren Regeln, wenn ein Modell die Liste immer wieder umschreibt? | **Erosion, mehrere Durchläufe** | `corpus/spec.json` (59 KB, Originalliste, Anweisungen der Arme), `corpus/pieces/` (Fülltext-Stücke), `results/analysis.json`, `figures/erosion.png` (57 KB), `recompute.py`, `verification/recompute.py`, Archive `discarded-*-baseline.sqlite` | möglich als eine Kette (siehe unten) |

### 3.1 Kandidaten für Live-Experimente

**A. Kontext Rot (ein Durchlauf), Variante auf dem vorhandenen Gerüst.** Studien 6-8 benutzen dieselbe Messung wie Folie 12 (erstes Token, Top-5, logit), nur mit einem Regelblock vor dem Code. Ein Live-Regler "Regeln (nie zutreffend) hinzufügen: 0 / 10 / 50 / 200" mit Luna, Sol, Terra wäre dicht am bestehenden Code: `buildBody`, `measure()`, Worker-Pool, Datei-Format. Einschränkung aus den Berichten: Der Effekt zeigt sich bei Luna (-1,5 bis -2,3 logit), kaum bei Terra und gar nicht bei Sol (Studie 7), und Luna schwankt je Lauf um rund 0,76 logit (Studie 6). Eine Live-Wiederholung kann also die Richtung zeigen, aber nicht jede einzelne Zelle. Pro Anfrage steigt die Prompt-Größe (Studie 8: bis rund 11 300 Tokens, Studie 7: 48 Regeln rund 1 400 Tokens), also steigen die Kosten gegenüber Folie 12 deutlich.

**B. Erosion (mehrere Durchläufe), Live-Kette aus Studie 9.** Eine Kette: Originalliste mit 20 Regeln (4 Gebote A-D, davon vier testbar) plus Fülltext-Stücke wird vom Modell umgeschrieben (Arm F offen, C eng, D als JSON-Delta, N als Abschreibkontrolle), nach jeder Runde testet man die Befolgung der Gebote an 20 Stellen mit je 4 Ausgabe-Tokens. Aus den Berichtszahlen **abgeleitet** (nicht gemessen): Studie 9 kostete 1,183 $ für 384 Umschreib- und 4 400 Test-Requests, also im Mittel rund 0,0016 $ je Umschreibung und 0,00013 $ je Test. Eine Kette mit 6 Runden und Tests nach Runde 0, 1, 2, 4, 6 wäre dann rund 6 Umschreibungen und rund 100 Tests, in der Größenordnung **1-3 Cent** mit Luna. Dauer: 6 sequenzielle Umschreibungen mit bis zu 1 500 Ausgabe-Tokens; nicht gemessen, vermutlich eine bis mehrere Minuten, ohne Flex weniger. Die Ketten müssen nacheinander laufen (jede Runde braucht die Vorrunde), nur die Tests dazwischen lassen sich parallelisieren. Wichtig: Die Studienergebnisse stehen mit 10 Ketten je Arm (Luna) und 6 (Terra); **eine Live-Kette ist ein Einzelfall** und darf nur neben den vorberechneten Verläufen (Mittel und Intervall aus `analysis.json`) gezeigt werden.

**C. Vorab aufgezeichnete Erosion statt live.** Wer die Folie robust halten will (Demo vor Publikum, kein Key, keine Wartezeit), speist eine **aufgezeichnete Kette** ein: Listenstände je Runde aus der Tabelle `s9_state` in `study9/results/experiment.sqlite` plus Befolgung je Runde. Das braucht keine Live-Anfrage und ist offlinefähig. Eine Wiederholung live bleibt optional ("Kette selbst ausprobieren").

### 3.2 Was die Studiendaten für Folien hergeben (nach Berichten, nicht neu berechnet)

- Studie 1 TL;DR: Klare Benennung erhöht die Sicherheit messbar, bei Sol kaum; "die Sicherheit taugt nicht als Qualitätsmaß für Code". Die starke Form ("Logits sehr ähnlich bei unklarem Code") ist widerlegt (mittleres P(top1) bei N4 zwischen 0,69 und 0,99).
- Studie 3: Je Stufe der Dosis-Leiter sinkt logit(P(top1)) bei Terra um 0,30 und bei Sol um 0,24; der Effekt sitzt an Fachstellen. Das steht schon auf der Folie.
- Studie 4: Fülltext bis 128k Tokens senkt die Sicherheit am ersten Token nicht (Screening, 1 Request je Zelle).
- Studie 5: Terra löst alle 30 Aufgaben mit 1 und 15 Ablenkungen (30 von 30), Luna 29 von 30; gpt-4o-mini fällt von 90 % auf 50 % Pfadgenauigkeit.
- Studie 6/7: Nie zutreffende Regeln mit "If ..., then start with X" senken bei Luna die Sicherheit um 1,0-1,7 logit; Terra und Sol zeigen ohne Gebots-Kopfzeile keinen Effekt.
- Studie 8: Kein Verbot kippt zum Gebot, auch nicht bei 400 Einträgen; unter "The following is required:" folgt Luna 51-97 % der Messungen.
- Studie 9: Bei Terra erodiert keine Regel (Verlust höchstens 0,01). Bei Luna fällt die Befolgung von 0,92 auf 0,38 (Arm F) und 0,47 (Arm C); in Arm D (JSON-Änderungen) auf 0,00; Kontrolle N bleibt bei 0,97.

(Quellen: jeweilige `REPORT.md`. Diese Zusammenfassungen sind aus den TL;DR-Absätzen der Berichte übernommen; die Zahlen wurden hier nicht aus den Rohdaten neu berechnet. Das ist Aufgabe des Faktenchecks in den Teilberichten.)

## 4. Empfehlungen

1. **Zweites Live-Experiment:** Studie 9 ("Erosion") ist das inhaltlich stärkste Gegenstück zu Folie 12, weil sie den Bereich "mehrere Durchläufe" abdeckt. Kosten und Technik sind tragbar. Risiken: lange sequenzielle Ketten (Wartezeit vor Publikum), Streuung zwischen Ketten, Modell-Nichtdeterminismus. Daher: aufgezeichnete Kette als Hauptdarstellung (C), Live-Kette als optionaler Zusatz (B).
2. **Billige Variante auf bestehendem Code:** Ein Regelmengen-Regler aus Studie 6/7 (A) benötigt kaum neue Logik. Vorsicht wegen des Rauschens bei Luna; Terra und Sol zeigen kaum Effekt, das ist selbst ein sendefähiger Befund.
3. **Struktur:** Neue Komponente `ErosionLive.vue` (oder Ähnliches) mit eigener `lib/erosion.ts` samt Test; den Runner (Worker-Pool, Retry, Key-Typ, Body-Bau) aus `ContextHygiene.vue` nach `lib/` ziehen und in beiden Komponenten benutzen, statt zu kopieren. Neue Daten per `build.ts`-Muster aus `study9/results/analysis.json` und `experiment.sqlite` erzeugen und beim Mount per `import()` laden.
4. **Vor dem Bau klären:** Latenz je Anfrage mit einem echten Probelauf messen (steht nirgends im Repo); entscheiden, ob die Live-Kette Flex nutzt (günstiger, aber langsamer); Fallback-Text, wenn die Anfrage scheitert.

## 5. Nicht geprüft

- Keine Anfragen an Anbieter geschickt, kein Key gelesen, Dev-Server nicht gestartet, die öffentliche Seite nicht geöffnet. Alles stammt aus Quelltext und Berichten.
- Latenz und Kosten einer Live-Stufe sind Schätzungen aus Berichtsgesamtkosten, nicht Messungen an der Folie.
- Die Studienzahlen in Abschnitt 3.2 sind aus den Berichten zitiert, nicht neu berechnet.
