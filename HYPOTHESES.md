# Vorab festgelegte Hypothesen und Auswertung

Festgeschrieben vor dem ersten Hauptlauf. Spätere Änderungen stehen unten im Abschnitt „Abweichungen“.

## These

Bei klarem Code liegt das beste Token deutlich vor den Alternativen. Bei unklarem oder widersprüchlichem Code liegen die Logits dicht beieinander.

## Messung

Der Code wird bis zur Messstelle gesendet, das erste erzeugte Token liefert `top_logprobs=5`.

- **Primär:** `margin = logP(top1) − logP(top2)` nach Zusammenfassung der Alternativen, die nach Entfernen von Leerraum und Kleinschreibung gleich sind.
- **Sekundär:** `P(top1)`, Entropie der Top-5 mit Restmasse, Treffer des Soll-Tokens.
- **Semantik-Stellen:** Klassen `call`, `type`, `arg`, `return`, `cond`. **Syntax-Stellen:** Klasse `syntax`.

## Hypothesen

Jeweils Differenz gegen die Vergleichsvariante an derselben Messstelle, Semantik-Stellen.

- **H1 Benennung:** margin V0 > N1 > N2.
- **H1b Synonyme:** margin V0 > N3.
- **H2 Widerspruch:** margin V0 > N4 und margin C0 > C1.
  **Konkurrenz H2':** Das Modell folgt dem Namen sicher. Dann bleibt der Abstand nahezu gleich, nur der Soll-Treffer fällt.
- **H3 Typisierung:** margin V0 > T1 > T2. Python: PY_T > PY_U, PY_T > PY_W.
- **H4 Falsifikation:** margin S1 ≥ V0 und N1 ≥ V0. Trifft das zu, misst der Abstand Konventionsnähe, nicht Qualität.
- **H5 Kontrolle:** Kein Effekt an Syntax-Stellen.
- **S2:** explorativ, God Class gegen V0.

## Auswertung

- Paarweise Differenz je Messstelle, gemittelt je Szenario, danach über die Szenarien.
- 95-%-Bootstrap-Intervall über Szenarien (10 000 Ziehungen, fester Seed).
- Prefix-Länge als Kovariate. Name schon vorgekommen gegen neu (`gold_seen`) getrennt ausgewiesen.
- Rauschen aus Wiederholungen derselben Requests wird neben dem Effekt berichtet.

**„Gestützt“** heißt: gleiches Vorzeichen in mindestens 5 von 6 Java-Szenarien, in mindestens 2 Modellfamilien, und H5 unauffällig.
**„Widerlegt“** heißt: entgegengesetztes Vorzeichen unter denselben Bedingungen. Alles andere gilt als „offen“.

## Ausschlüsse

Requests zählen als ungültig, wenn `logprobs` fehlt, Reasoning-Tokens anfallen oder ein anderes Modell antwortet. Antworten außerhalb des Formats (zum Beispiel Code-Fences) werden als Instrument-Kennzahl berichtet und aus der Primäranalyse ausgeschlossen.

## Abweichungen vom Plan

- **Metrik:** GPT-5.6 liefert nur Alternativen oberhalb einer Schwelle, oft nur das Top-1-Token. Deshalb ist `logit = log(P(top1) / (1 − P(top1)))` die modellübergreifende Primärgröße. Sie ist eine untere Schranke des Abstands, weil P(top2) höchstens 1 − P(top1) ist. Der echte Abstand wird zusätzlich ausgewiesen, wo Top-2 vorliegt. Diese Änderung erfolgte vor jedem Hauptlauf, nur auf Basis der Sonde.
- **Auswertung nach dem Pilot, Requests unverändert:** Reine Leerraum-Tokens werden verworfen und der Rest neu normiert, weil sie an Zeilenanfängen Einrückung statt Inhalt messen. P(top1) wird bei 0,999 gedeckelt, weil viele Werte auf `-0.0` runden und sonst der Deckel den Logit-Mittelwert bestimmt. P(top1) wird zusätzlich direkt ausgewertet. Grundlage war nur die Instrument-Prüfung an einem Szenario.
- **Routen:** Das OpenAI-Konto hat kein Guthaben, GPT-Modelle laufen über OpenRouter. Zweite Familie ist `qwen3.7-plus`, weil Kimi Platzhalterwerte (`-9999`) liefert, GLM 5.3 Reasoning erzwingt und DeepSeek sowie Grok keine Logprobs zurückgeben.
- **Claude:** `claude-sonnet-5.5` erzwingt Reasoning, deshalb Stichproben mit `claude-sonnet-4.6` und `claude-haiku-5.5`.
- Variante **C0** (klare Namen, wahre Kommentare) ergänzt. Sonst wäre C1 gegen V0 nicht von der bloßen Anwesenheit von Kommentaren zu trennen.
- **Nach dem ersten Blick auf die Ergebnisse:** `is_hit` korrigiert. Vorher zählte `"DRAFT` nicht als Treffer auf `"`, und `amount` zählte als Treffer auf `a`. Betrifft nur die Sekundärgröße Soll-Treffer, nicht Logit und Abstand.
- **Nach dem ersten Blick auf die Ergebnisse:** Wiederholungen auch für Sol und Qwen ergänzt (V0, N4, S1), um deren Rauschen einzuordnen. Die Wiederholungen fließen nicht in die Effektschätzung ein.
