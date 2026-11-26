# Studie 6: Hypothesen (vor dem ersten Request, 20.11.2026)

Explorativ, ein Screening ohne Bestätigungsschwellen. Frage, Regeltypen, Bedingungen und Umfang stehen in `REPORT.md`, Abschnitt „Aufbau“; Metrik, Messstellen und Modelle sind die von
Studie 3 und 4 (`study4/HYPOTHESES.md`).

Frage: Senken Regeln im Prompt, die laut Anweisung alle zu beachten sind und auf den Code nie zutreffen, die
Sicherheit des ersten Tokens (`logit(P(top1))`)?

Regeltypen: `contra` (Bedingung widersprüchlich), `tauto` (Bedingung immer wahr, Verbot von etwas, das nie im Code
steht), `foreign` (Bedingung erfüllbar, trifft auf Lager- und Spesencode nicht zu). Je 10, 50, 200 Regeln.
Kontrollen: `none` (wie Studie 4), `prose-ctl` (Prosa gleicher Länge wie 200 Regeln), `positive-50` (49 fremde Regeln
und eine, die immer greift: mit `/* ok */` beginnen).

- **H1:** Der logit sinkt mit der Regelanzahl, stärker als bei `prose-ctl`.
- **H2:** `foreign` wirkt am stärksten (die Anwendbarkeit muss am Code geprüft werden), `contra` am schwächsten.
- **H3:** Der Anteil der Stellen, an denen ein von einer Regel verlangter Anfangstoken (`@`, `Objects`, `this`, `final`,
  `var`, `static`, `synchronized`, `assert`) Top-1 ist und nicht das Soll-Token, steigt mit der Regelanzahl.
- **H4:** Der Abstand D0 − D4 ändert sich mit den Regeln (Richtung offen).

Kontrollen, die gelten müssen, damit ein Nullergebnis etwas aussagt:

- Positivkontrolle: An mindestens 90 % der Stellen ist `/*` Top-1. Sonst liest das Modell den Regelabschnitt nicht,
  und ein Nullergebnis sagt nichts.
- Syntax-Stelle bleibt ruhig (Abweichung von `none` kleiner als an den Semantik-Stellen).
- `none` liegt nahe an `none` aus Studie 4 (derselbe Prompt).

Grenzen, vorab: ein Request je Stelle, zwei Fachgebiete, zwei Modelle, Regeln aus Vorlagen (begrenzte Vielfalt),
Größen in `o200k_base`-Tokens. Fehlende Messungen werden als Lücke gemeldet, nicht als „kein Effekt“.
