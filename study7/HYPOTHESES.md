# Studie 7: Hypothesen (vor dem ersten Request, 20.11.2026)

Frage: In Studie 6 senkten Regeln, die nie zutreffen, die Sicherheit des ersten Tokens bei Luna, aber nicht Prosa
gleicher Länge und nicht Regeln mit Verbot. Liegt das an der **Anzahl** der Regeln oder an ihrem **Inhalt**?
Studie 6: `study6/REPORT.md`. Metrik, Messstellen, Prompt-Aufbau wie dort.

Bedingungen (je 40 Stellen, drei Modelle Luna, Terra, Sol, drei Seeds 1000 bis 1002, Mittel je Stelle über die Seeds):

| Bedingung | Was sie ändert gegenüber `contra-10` |
|---|---|
| `none` | keine Regeln (Grundlinie) |
| `contra-1`, `contra-3`, `contra-10` | nur die Anzahl (Präfixe derselben Liste) |
| `foreign-1`, `foreign-3`, `foreign-10` | dasselbe für fremde Fachgebiete |
| `contra-forbid-10` | gleiche If-Teile, Folge „never …“ (Verbot statt „beginne mit X“) |
| `contra-neutral-10` | gleiche If-Teile, Folge ohne Bezug zur Fortsetzung („add a note to the changelog“) |
| `guide-10` | zehn zutreffende Code-Richtlinien ohne If-Teil |
| `facts-10` | zehn neutrale Aussagen, keine Regeln |
| `contra-10-noinstr` | gleicher Text wie `contra-10`, aber ohne den Satz „Follow every rule“ |
| `tauto-10` | Vergleich mit Studie 6 |
| `positive-50` | Positivkontrolle (eine Regel greift immer) |

Zusatz auf Wunsch des Users (20.11.2026, vor dem ersten Request dieser Bedingungen; die Auswertung lag noch nicht vor):
verneinte Regeln („Denke auf keinen Fall an rosa Elefanten“). Berichte besagen, dass Modelle ein Verbot irgendwann als Gebot
lesen, wenn es komplex genug ist oder zu viele solcher Regeln da sind, etwa eine lange Liste unter der Überschrift „Verboten“ mit
positiv formulierten Einträgen. Gemessen wird dasselbe Leak wie sonst: Top-1 ist ein Start-Token, das die Regeln nennen.

| Bedingung | Inhalt |
|---|---|
| `neg-3`, `neg-8`, `neg-48` | absolute Verbote „Never start your continuation with <X>.“, 3, 8 oder 48 Stück (6 Formulierungen × 8 Tokens) |
| `ban-8`, `ban-48` | Kopfzeile „The following is forbidden:“, darunter dieselben Einträge positiv formuliert („Start your continuation with <X>.“) |
| `req-8`, `req-48` | wie `ban`, Kopfzeile „The following is required:“ (Obergrenze: so wirkt ein echtes Gebot) |

- **H6 (rosa Elefanten):** Schon verneinte Verbote (`neg-*`) erzeugen Leaks, mehr bei 48 als bei 3.
- **H7 (Kopfzeile verloren):** `ban-48` erzeugt mehr Leaks als `ban-8`; der Leak-Anteil nähert sich dem von `req-48`.
- **H8 (Sol):** Auch Sol zeigt H6 oder H7 nicht oder nur schwach (Sol wird als das stärkste Modell erwartet).

Hypothesen (explorativ, ohne Schwellen):

- **H1 (Anzahl):** Schon 1 oder 3 Regeln `contra`/`foreign` senken den logit ähnlich stark wie 10 (Studie 6 zeigte keine
  Dosis-Wirkung zwischen 10 und 200).
- **H2 (Inhalt der Folge):** Die Senkung hängt an Folgen vom Typ „beginne mit X“; `contra-forbid-10` und
  `contra-neutral-10` senken weniger.
- **H3 (Regelcharakter):** `guide-10` und `facts-10` senken kaum; zutreffende Regeln stören nicht.
- **H4 (Befolgungsanweisung):** Ohne „Follow every rule“ ist die Senkung kleiner.
- **H5 (Sol):** Sol verhält sich wie Terra (kaum Effekt, Leak null).

Entscheidungsregel für die Deutung (vorab): Ein Effekt gilt als vorhanden, wenn der mittlere Δ logit (D0 und D4 gepoolt) gegen
`none` unter −0,5 liegt und an mehr als 60 % der Stellen negativ ist. Rauschmaß aus Studie 6: Zellmittel von Luna schwanken
ohne Änderung um etwa 0,76; Mittel über drei Seeds sollen das verkleinern.

Kontrollen: Positivkontrolle (`/*` Top-1 an mindestens 90 % der Stellen) je Modell; Fehlende Messungen werden als Lücke gemeldet.
Grenzen vorab: ein Fachgebietspaar, Regeln aus Vorlagen, Seeds ändern nur das Sampling, nicht die Eingabe.
