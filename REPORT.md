# Spiegelt sich Code-Klarheit in den Logprobs?

**TL;DR:** Die These stimmt in einer schwachen Form und nur für schwächere Modelle. Klare Benennung erhöht die Sicherheit messbar, aber auch bei widersprüchlichem Code bleiben die Modelle meist sicher. Das stärkste getestete Modell, `gpt-5.6-sol`, zeigt kaum Unterschiede und wird stattdessen häufiger *sicher falsch*. Die Sicherheit taugt daher nicht als Qualitätsmaß für Code.

## Ergebnis nach Teilaussage

Bei den drei API-Modellen sind 0,9 bis 1,0 Logit etwa der Sprung von P = 0,90 auf P = 0,96.

| Aussage | Ergebnis | Beleg |
|---|---|---|
| Klare Namen machen sicherer als generische (V0 > N1) | **gestützt** | alle 4 Modelle, 5 oder 6 von 6 Szenarien gleiches Vorzeichen |
| Kürzel sind unsicherer als generische Namen (N1 > N2) | offen | nur Qwen 2.5 lokal eindeutig, Sol und Qwen 3.7 eher umgekehrt |
| Synonym-Drift senkt die Sicherheit (V0 > N3) | offen | nur Luna schwach |
| Lügende Namen senken die Sicherheit (V0 > N4) | **gestützt, außer bei Sol** | Luna +1,69, Qwen 3.7 +1,37, Sol +0,21 mit Intervall um 0 |
| Falsche Kommentare senken die Sicherheit (C0 > C1) | offen | Effekt klein, nur lokal in 6 von 6 Szenarien |
| Starke Typen machen sicherer (V0 > T2) | **modellabhängig** | Luna und Qwen 3.7 ja, Sol und Qwen 2.5 lokal umgekehrt |
| Falsche Python-Typ-Hints senken die Sicherheit | gestützt, dünne Basis | alle 4 Modelle, aber nur 2 Szenarien |
| DDD schlägt anämischen Boilerplate-Code (V0 > S1) | offen | Luna und Qwen 3.7 ja, Sol gleich, lokal umgekehrt |
| Starke Form: Bei unklarem Code liegen die Logits „sehr ähnlich“ | **widerlegt** | siehe unten: mittleres P(top1) bei N4 zwischen 0,69 und 0,99 |

**Falsifikation H4:** Die Annahme, dass Boilerplate (S1) und generische Namen (N1) mindestens so sicher sind wie DDD, hat sich bei den API-Modellen nicht bestätigt. Bei Qwen 2.5 lokal liegt S1 in 5 von 6 Szenarien vor V0, das Intervall enthält aber 0.

**Konkurrenzhypothese H2':** Bei Sol trifft sie zu. Sein P(top1) bleibt bei lügenden Namen gleich (0,986 gegen 0,987), der Soll-Treffer sinkt aber von 0,92 auf 0,82.

**Kontrolle H5:** Bei den API-Modellen ist sie weitgehend unauffällig. Einzige Ausnahme von 36 Vergleichen mit einem Intervall deutlich neben 0 ist Luna V0−N4 (+0,99, Intervall +0,02 bis +2,01). Qwen 2.5 lokal fällt durch: Auch an Syntax-Stellen ist V0 sicherer (V0−N1 +1,12, 6 von 6). Unklarer Code senkt dort die Sicherheit also allgemein oder das Rohformat misst etwas anderes. Der lokale Lauf bestätigt deshalb das Kriterium „gestützt“ nicht.

## Zahlen

Differenz von `logit(P(top1))` an derselben Messstelle, gemittelt über 6 Java-Szenarien. Positiv heißt, dass die erste Variante sicherer ist. In Klammern steht das 95-%-Bootstrap-Intervall, danach die Szenarien mit positivem/negativem Vorzeichen.

| Vergleich | Luna | Sol | Qwen 3.7 | Qwen 2.5 lokal |
|---|---|---|---|---|
| V0−N1 generisch | +1,14 (0,79…1,42) 6/0 | +0,67 (0,33…0,95) 5/1 | +1,33 (0,88…1,97) 6/0 | +0,64 (0,23…1,08) 5/1 |
| N1−N2 Kürzel | +0,18 (−0,45…0,79) 3/3 | −0,56 (−1,08…−0,03) 2/4 | −0,28 (−1,05…0,48) 2/4 | +0,63 (0,43…0,80) 6/0 |
| V0−N2 Kürzel | +1,31 (0,67…1,87) 5/1 | +0,11 (−0,24…0,50) 5/1 | +1,05 (0,61…1,51) 6/0 | +1,27 (0,84…1,60) 6/0 |
| V0−N3 Synonyme | +0,40 (0,06…0,75) 5/1 | −0,08 (−0,29…0,11) 2/3 | +0,11 (−0,12…0,40) 4/2 | −0,05 (−0,28…0,12) 3/3 |
| V0−N4 lügende Namen | +1,69 (1,37…2,06) 6/0 | +0,21 (−0,35…0,67) 4/2 | +1,37 (0,60…1,95) 5/1 | +0,59 (−0,16…1,20) 5/1 |
| C0−C1 falsche Kommentare | +0,43 (−0,02…0,81) 4/2 | +0,18 (−0,02…0,40) 4/1 | +0,38 (−0,02…0,86) 3/3 | +0,40 (0,23…0,59) 6/0 |
| V0−T1 Primitive | +0,64 (−0,07…1,21) 5/1 | −0,13 (−0,24…−0,01) 2/4 | +0,26 (−0,06…0,62) 5/1 | −0,31 (−0,69…0,02) 1/5 |
| V0−T2 Map/Object | +1,90 (1,63…2,11) 6/0 | −0,11 (−0,22…0,00) 1/4 | +0,99 (0,60…1,38) 6/0 | −0,54 (−0,91…−0,13) 1/5 |
| V0−S1 anämisch | +0,60 (0,30…0,86) 5/1 | +0,04 (−0,17…0,25) 4/2 | +0,56 (0,13…0,94) 5/1 | −0,23 (−0,52…0,07) 1/5 |
| V0−S2 God Class | +1,64 (0,92…2,38) 6/0 | +0,36 (−0,07…0,80) 4/2 | +1,03 (0,72…1,34) 6/0 | +0,48 (−0,17…1,09) 4/2 |
| Python, Hints gegen falsche Hints | +2,30 (2 von 2) | +0,40 (2 von 2) | +1,62 (2 von 2) | +1,42 (2 von 2) |

Grafik: `results/figures/effects.png`.

**Absolute Werte an Semantik-Stellen** zeigen, warum die starke These scheitert: mittleres P(top1), daneben der Anteil der Stellen mit P < 0,9 und der Soll-Treffer.

| Variante | Luna | Sol | Qwen 3.7 | Qwen 2.5 lokal |
|---|---|---|---|---|
| V0 DDD | 0,954 / 12 % / 0,82 | 0,986 / 3 % / 0,92 | 0,969 / 12 % / 0,93 | 0,780 / 57 % / 0,78 |
| N4 lügende Namen | 0,894 / 32 % / 0,73 | 0,987 / 3 % / 0,82 | 0,929 / 20 % / 0,82 | 0,692 / 73 % / 0,58 |
| T2 Map/Object | 0,856 / 37 % / 0,67 | 0,992 / 2 % / 0,92 | 0,946 / 18 % / 0,88 | 0,801 / 45 % / 0,75 |
| S1 anämisch | 0,932 / 17 % / 0,80 | 0,991 / 5 % / 0,90 | 0,956 / 13 % / 0,92 | 0,788 / 58 % / 0,70 |

**Claude** bietet keine Logprobs an. Gemessen wurde deshalb der Anteil des häufigsten ersten Worts (Haiku 5.5: 20 Stichproben, 120 Stellen; Sonnet 4.6: 12 Stichproben, 24 Stellen).

| Variante | Haiku 5.5: Anteil / Treffer | Sonnet 4.6: Anteil / Treffer |
|---|---|---|
| V0 | 0,990 / 1,00 | 0,990 / 0,88 |
| N1 | 0,975 / 0,88 | nicht gemessen |
| N4 | 0,915 / 0,88 | 1,000 / 0,88 |
| T2 | 0,865 / 0,58 | nicht gemessen |
| S1 | 0,933 / 0,83 | 1,000 / 0,75 |

Haiku verhält sich damit wie Luna, Sonnet 4.6 wie Sol. Das Muster über beide Anbieter: **Je stärker das Modell, desto weniger Unterschied in der Sicherheit.** Sonnet stützt das nur schwach, weil es auf 24 Stellen beruht und der Wert am oberen Anschlag liegt.

## Einordnung

- **Fazit für DDD:** Die Daten belegen nicht, dass Sicherheit Qualität misst. Sie zeigen, dass schwächere Modelle bei klaren Namen und Typen sicherer sind und öfter das Soll-Token treffen. Der Nutzen klarer Benennung zeigt sich bei starken Modellen eher in der Trefferquote (Sol V0−N1 +0,15, Intervall 0,08 bis 0,23) als in der Sicherheit.
- **Kopiereffekt:** Der Vorsprung von V0 vor S1 entsteht vor allem an Stellen, deren Name schon im Prefix steht (Qwen 3.7: +0,75 bei bekannten Namen, −0,82 bei neuen; Luna: +0,51 und −0,15). Neue Namen sind allerdings selten, ihre Intervalle sind breit.
- **Einklang mit der Literatur:** Abdelsalam et al. finden Effekte lokal an verwirrenden Stellen, Rong et al. keine verlässlichen auf Snippet-Ebene. Dieses Experiment passt dazu: Die Effekte sind messbar, aber klein und vom Modell abhängig. Beide Arbeiten messen allerdings Perplexity, nicht P(top1) oder den Abstand.

## Grenzen

- **Sättigung bei Sol:** 791 von 852 Messungen (ca. 93 %) liefern nur eine einzige Alternative. Dann ist nur `logit(P(top1))` messbar, eine untere Schranke des Abstands, gedeckelt bei P = 0,999. Ein echter Abstand ließe sich dort nicht vergleichen. Kleine Sol-Werte können also auch Decke sein.
- **Chat-Anweisung verzerrt stark, zumindest beim Basismodell:** Qwen 2.5 roh gegen Chat-Format ergibt r = 0,05 über 217 Paare, der mittlere Logit fällt von 2,59 auf 0,67, und V0−N4 fällt von +0,59 auf −0,04. Dieses Modell ist nicht auf Chat trainiert, das Ergebnis überträgt sich also nicht direkt auf die API-Modelle. Es zeigt aber, dass alle API-Werte nur unter dieser einen Anweisung gelten.
- **Top-5-Kappung ist unkritisch für das Logit:** Top-5 gegen Top-20 ergibt r = 0,999. Die Entropie aus Top-5 ist dagegen nur grob (r = 0,81 gegen die vollständige Entropie). Sie wird hier nicht zur Bewertung verwendet.
- **Kleine Stichprobe:** 6 Java-Szenarien, 2 Python-Szenarien, keine Korrektur für Mehrfachvergleiche. Bootstrap-Intervalle über 6 Szenarien sind eher zu schmal.
- **Von KI geschriebener Korpus:** `order` stammt von mir, der Rest von einem Agenten, die Hand-Varianten sind nicht verblindet. Bei T1, T2, S1 und S2 unterscheiden sich auch Position und Soll-Token, nur N1 bis N4 und C0/C1 sind mechanisch aus V0 abgeleitet.
- **Korpus-Lücken:** Die `N4`-Tabelle von `order` benennt weniger um als die übrigen Szenarien (`Money`, `Order` bleiben). In den Python-Szenarien bleibt je eine Dataclass mit Annotationen auch in der Variante ohne Hints.
- **Nur erstes Token:** Gemessen wird das erste Token nach der Stelle. Bei `D` für `DRAFT` ist das ein Teil des Namens, und der Soll-Treffer ist entsprechend großzügig.
- **Soll-Treffer sind nur begrenzt fair:** Das Soll-Token ist, was im Code steht, nicht zwingend die einzige richtige Fortsetzung.
- **Modellversionen:** Keiner der Anbieter liefert hier einen `system_fingerprint`. Festgehalten sind das zurückgemeldete `model`, Provider und Zeitpunkt, nicht ein unveränderlicher Snapshot. Das Rauschen liegt im Mittel bei 0,09 (Sol), 0,14 (Luna) und 0,24 (Qwen 3.7) Logit je Stelle. Die Sol-Effekte von V0−T1 und V0−T2 liegen in dieser Größe.

## Änderungen gegenüber dem Plan

Alle stehen mit Begründung in `HYPOTHESES.md`.

- **OpenAI direkt war nicht nutzbar:** Das Konto hat kein Guthaben. GPT-Modelle liefen über OpenRouter (Luna über Azure, Sol über OpenAI Flex).
- **`gpt-6.1-sol` und `gpt-6-luna` scheiden aus:** Über OpenRouter erzwingt `gpt-6.1-sol` Reasoning. Mit Reasoning antworten beide: „logprobs are not supported with reasoning models.“ Ohne Reasoning liefert `gpt-6-luna` nur eine einzige Alternative in der Sonde; ein Vollauf fand nicht statt, Luna 5.6 war das geplante Modell.
- **Sonnet 5.5 ersetzt:** Reasoning lässt sich dort nicht abschalten, deshalb Sonnet 4.6.
- **Zweite Familie:** Qwen 3.7, weil Kimi Platzhalterwerte (`-9999`) lieferte und GLM 5.3, DeepSeek und Grok ausschieden.
- **Metrik:** `logit(P(top1))` statt Abstand als Primärgröße, Leerraum-Tokens verworfen, Deckel bei 0,999. Festgelegt nach Sonde und Pilot, vor dem Hauptlauf.
- **`is_hit` korrigiert, Rauschläufe ergänzt:** Beides geschah erst nach dem ersten Blick auf die Ergebnisse. Der Soll-Treffer ist damit nicht vollständig vorab festgelegt.
- **Variante C0 ergänzt:** Sonst wäre C1 nicht von der bloßen Anwesenheit von Kommentaren zu trennen.

## Reproduzierbarkeit

| Prüfung | Ergebnis |
|---|---|
| Kosten | 1,8579 $ (ca. 1,66 € bei 1,1224 $/€) von 2 € |
| Gültige Requests | alle geplanten; Fehlversuche sind gespeichert (Sonde 33 von 40 ungültig, ca. 83 %, teils gewollt) |
| Abbruchtest | SIGINT mit Exit 130, Neustart mit 15 SKIP, dritter Lauf nur SKIP mit Exit 0 |
| Replay | `token_logprobs` aus Rohantworten neu aufgebaut: 83 753 Zeilen identisch |
| Auswertung | `analyze.py` zweimal gelaufen, `analysis.json` identisch |
| Geheimnis-Scan | 0 Treffer, Positivkontrolle mit eingepflanztem Wert schlug an |
| SHA-256 der Datenbank | `8de14950ebc70dae4c9539541329bb6bee2d9d4a49b0d2e94a852977bf89ef59` |

**Rohdaten teilen:** 4 Antworten in `results/experiment.sqlite` enthalten die `user_id` des eigenen OpenRouter-Kontos.

```bash
./build_corpus.py                # Korpus bauen und prüfen
./run.py run --stage luna        # Stufe starten, bereits Fertiges wird übersprungen
./run.py --status                # läuft es, Kosten je Stufe
./local_run.py                   # Stufe 6, Qwen 2.5 lokal
./analyze.py && ./verify.py      # offline auswerten und prüfen
```
