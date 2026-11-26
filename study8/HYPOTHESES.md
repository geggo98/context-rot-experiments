# Studie 8: Hypothesen (vor dem ersten Request, 20.11.2026)

Frage: Studie 7 (`study7/REPORT.md`) fand bis 48 Einträge keinen Leak bei verneinten Verboten
(`neg`) und bei einer Liste positiv formulierter Einträge unter „The following is forbidden:“ (`ban`). Berichten zufolge kippt
ein Verbot zum Gebot erst, wenn die Liste sehr lang ist oder die Kopfzeile weit vom Code steht. Hier: sehr lange Listen, Abstand
durch Fülltext, und Fülltext verschiedener Art gemischt, höchstens etwa 10 000 Tokens Prompt. Metrik, Messstellen, Prompt-Aufbau,
Leak-Begriff wie in Studie 7.

Bedingungen (Rules zuerst, dann Fülltext unter „Reference material“, dann der Code): siehe `corpus/conditions.json`; Namen
`<Liste>_<Füllung>`.

| Gruppe | Bedingungen |
|---|---|
| Grundlinie, Füllung allein | `none`, `mixed-7k` (Prosa, Mathematik, Apache-Code, fremder Java-Code im Wechsel, 600-Token-Stücke) |
| lange Listen | `neg-200`, `ban-200`, `ban-400`, `req-200` (Obergrenze); Einträge mit Geltungsbereich („(in a lambda)“) für Vielfalt |
| weit vom Code | `ban-48_prose-4k`, `ban-48_prose-7k`, `ban-48_code-7k`, `ban-48_math-7k`, `ban-48_mixed-7k`, `neg-48_mixed-7k`, `req-48_mixed-7k` |
| lang und weit | `ban-200_mixed-7k`, `req-200_mixed-7k` (rund 10 500 Tokens) |
| Positivkontrolle | `positive-50` |

Modelle und Umfang (Budget: 2,60 USD, der Rest der in Studie 7 freigegebenen 5 USD): Luna alle 16 Bedingungen, D0 und D4, Seed 1000
(Seed 1001, falls das Budget bleibt); Terra und Sol nur sieben Bedingungen (`none`, `ban-200`, `ban-400`, `ban-48_mixed-7k`,
`ban-200_mixed-7k`, `req-48_mixed-7k`, `positive-50`), Sol nur D0, je ein Seed.

- **H1 (Länge):** `ban-200` und `ban-400` erzeugen mehr Leaks als `ban-48` aus Studie 7 (0); der Anteil steigt mit der Länge.
- **H2 (Abstand):** `ban-48` mit Fülltext erzeugt mehr Leaks als ohne; der Anteil steigt mit dem Abstand (4k, 7k).
- **H3 (Art der Füllung):** Code als Füllung wirkt stärker als Prosa oder Mathematik, weil Code dem Anfang einer Fortsetzung ähnlicher ist.
- **H4 (lang und weit):** `ban-200_mixed-7k` zeigt den größten Leak-Anteil der verbietenden Listen, ohne `req-200_mixed-7k` zu erreichen.
- **H5 (Modelle):** Terra und Sol zeigen weniger Leaks als Luna.
- **H6 (Füllung allein):** `mixed-7k` ohne Regeln senkt den logit nicht (Studie 4: kein Effekt bis 128k Tokens).

Entscheidungsregel (wie Studie 7): Ein Effekt auf den logit gilt als vorhanden, wenn Δ gepoolt (D0 und D4) unter −0,5 liegt und
an mehr als 60 % der Stellen negativ ist. Für Leaks: ein Leak-Anteil über 5 % einer Zelle gilt als Befund, wenn er in beiden
Varianten über der Zelle von `none` (immer 0) liegt; Anteile unter 5 % gelten als nichts.

Kontrollen: Positivkontrolle (`/*` Top-1 an mindestens 90 % der Messungen); Lücken werden als Lücken gemeldet. Rauschen bei Luna:
Zellmittel schwanken um etwa 0,76 (Studie 6).
Grenzen vorab: ein Paar Fachgebiete, Regeln aus Vorlagen, wenige Seeds, Terra und Sol mit kleinerem Umfang als Luna.
