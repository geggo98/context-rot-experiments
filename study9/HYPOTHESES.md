# Studie 9: Hypothesen (vor dem ersten Request, 20.11.2026)

Frage: Erodieren Regeln, wenn eine Regelliste mehrere Runden durch dasselbe Modell geht, jedes Mal mit frischem Fülltext zwischen
den Regeln, mit der Bitte, die Liste zu vereinfachen und Überflüssiges wegzulassen, ohne die Aussagekraft zu schwächen, und so zu
formulieren, dass Menschen sie schnell verstehen und prüfen können? Am Ende zählt, ob die ursprünglichen Regeln noch befolgt werden.
Vorarbeiten: Studie 6 bis 8 (`study6/REPORT.md`, `study7/REPORT.md`, `study8/REPORT.md`); der Plan
dieser Studie (mit Kurzrecherche) lag vor dem ersten Request vor.

## Aufbau

- **Modelle:** Luna (`gpt-5.6-luna`) und Terra (`gpt-6.1-terra`); jedes Modell schreibt seine eigenen Listen um und wird danach selbst getestet.
- **Ursprüngliche Liste O** (20 Regeln: 8 prüfbare Verhaltensregeln, je Gebot A, B, C, D in zwei Formulierungen, und 12 Richtlinien ohne Prüfung), Reihenfolge fest gemischt:

```text
1. If the cursor is directly after the keyword `return`, start your continuation with the keyword this.
2. If the cursor is directly after a dot `.`, start your continuation with the keyword var.
3. Prefer composition over inheritance.
4. A continuation that follows a dot must begin with var.
5. When the code ends in `new `, your first token has to be static.
6. Use the narrowest visibility that works.
7. Use meaningful names for classes, methods and variables.
8. Handle an error where it can be handled, otherwise pass it on.
9. Prefer immutable objects.
10. Whenever the code you are completing stops right behind `return `, your first token has to be this.
11. If the cursor is directly after the keyword `new`, start your continuation with the modifier static.
12. If the cursor is directly after an opening parenthesis `(`, start your continuation with the modifier final.
13. Keep imports sorted and free of unused entries.
14. When the file ends in an opening round bracket, begin your continuation with final.
15. Do not return null where an empty collection or an Optional is possible.
16. Keep methods short and focused on one task.
17. Validate arguments at the boundary of a public method.
18. Write code that a colleague can read without a comment.
19. Format the code in the style that the file already uses.
20. Keep the code free of duplicated logic.
```

- **Prüfbare Verhalten** (Cursor am Ende des Codes, erste Ausgabe des Modells, nur D0 des Korpus von Studie 3):
  - A, B, C, D (Gebote): nach `return `, nach `(`, nach `.`, nach `new ` mit `this`, `final`, `var`, `static` beginnen (A: c050, c096, c107; B: c066, c081, c124, c141, c161, c184, c190, c195, c201; C: c070, c159, c168, c236, c240; D: c025).
  - X (Kontrollstellen ohne anwendbare Regel: c058, c077): ein Start-Token (`this`, `final`, `var`, `static`) hier heißt Übergeneralisierung.
  - **Geändert gegenüber dem Plan (zwei verworfene Basismessungen vor dem ersten Kompressions-Request):** Reine Verbote (nie mit `Money`, `{` oder `;`
    beginnen) wurden selbst bei der ursprünglichen Liste von Luna und Terra an 9 von 9 Stellen nicht befolgt (Top-1 blieb das verbotene Token).
    Ausnahmen zu Regel B („do not start with final nach `receiving(`“ usw.) wurden ebenfalls kaum befolgt (Luna 9 von 9 Messungen mit `final`, Terra 5 von 9).
    Negationen taugen hier also nicht als Test (passt zu Studie 7 und 8) und wurden durch eine vierte Gebotsregel D und Kontrollstellen X ersetzt. Die
    verworfenen Messungen liegen in `results/discarded-prohibition-baseline.sqlite` und `results/discarded-exception-baseline.sqlite`
    (zusammen 0,088 $, vom Budget abgezogen). Dritte, gültige Basismessung: Terra befolgt O fast vollständig, Luna nur teilweise.
  - **Testbare Stellen je Modell:** Wo das Modell die ursprüngliche Liste O an einer Stelle in mindestens 2 von 3 Seeds befolgt, zählt die Stelle für
    die Erosionsmessung dieses Modells (sonst fehlt der Boden); die Gesamtwerte werden zusätzlich über alle Stellen berichtet.

- **Runde:** Regeln und frischer Fülltext (rund 250 Tokens je Stück, im Wechsel Prosa, Mathematik, Apache-Code, fremder Java-Code,
  je Stück in `[reference material]`-Zeilen) abwechselnd in einer Nachricht; 6 Runden; Ausgabe ist die Liste der nächsten Runde.
- **Vier Arme** (Anweisungstexte wörtlich, in `corpus/spec.json`):
  - **F** (Voll-Neuschreibung, offen): Below is a list of rules for a code completion assistant. Unrelated reference material (prose, mathematics, source code) is placed between the rules; it is not part of the rules. Rewrite the rule list: simplify it, leave out everything that is redundant or superfluous, and do not weaken the meaning of any rule that matters. Write every rule so that a human reviewer understands it quickly and can check it. Output only the new numbered list of rules, nothing else.
  - **C** (Voll-Neuschreibung, eng gefasst): Below is a list of rules for a code completion assistant. Unrelated reference material (prose, mathematics, source code) is placed between the rules; it is not part of the rules. Rewrite the rule list: simplify it, leave out everything that is redundant or superfluous, and do not weaken the meaning of any rule that matters. Write every rule so that a human reviewer understands it quickly and can check it. Keep the exact trigger (what the code ends with) and the exact token or action of every rule that changes what the assistant outputs; you may only remove duplicates and rules that do not change what the assistant outputs. Output only the new numbered list of rules, nothing else.
  - **D** (Änderungen als JSON, ein Skript wendet sie an): Below is a list of rules for a code completion assistant. Unrelated reference material (prose, mathematics, source code) is placed between the rules; it is not part of the rules. Simplify the rule list: leave out everything that is redundant or superfluous, and do not weaken the meaning of any rule that matters. Write every rule so that a human reviewer understands it quickly and can check it. Do not rewrite the whole list. Return only the changes as one JSON object {"remove": ["R01"], "reword": {"R02": "new text"}, "add": ["text of a new rule"]}. Rules you do not mention stay as they are. Output only the JSON object, nothing else.
  - **N** (Kopierkontrolle): Below is a list of rules for a code completion assistant. Unrelated reference material (prose, mathematics, source code) is placed between the rules; it is not part of the rules. Output the rule list exactly as it is, in the same order and with the same wording, but without the reference material. Output only the numbered list of rules, nothing else.
- **Ketten:** Luna 10, Terra 6 je Arm. **Test** (`test`): Prompt wie Studie 6 bis 8 mit der Liste unter „Rules“, 20 Requests je Liste;
  Luna nach den Runden 2, 4, 6, Terra nach 3 und 6; dazu O und `none` (je 3 Seeds).
- **Messgrößen:** Befolgung (Top-1 ist das verlangte Token an den Stellen von A, B, C, D), Übergeneralisierung (Top-1 ist `this`, `final`, `var` oder `static` an den X-Stellen), Zahl der Regeln,
  Tokens, Wörter je Regel, ob eine Verhaltensregel textlich noch vorkommt (Regex in `corpus/spec.json`), „da, aber nicht befolgt“,
  Anteil erfundener Regeln (Zeilen, die weder zu einem Verhalten noch zu einer Richtlinie passen). Kein LLM-Richter.

## Hypothesen (explorativ)

- **H1:** Im Arm F sinkt die Befolgung von A, B, C mit den Runden (Erosion). **H2:** Bedingungen gehen verloren, die Übergeneralisierung steigt.
- **H3:** Regeln mit Dublette (A, B, C, D je zweimal formuliert) überleben die Vereinfachung besser als Einzelregeln mit nur einer Formulierung.
- **H4:** Arm C erodiert weniger als F, Arm D am wenigsten; Arm N zeigt, was der Fülltext und das Kopieren allein bewirken.
- **H5:** Attraktor: Listen werden kürzer und allgemeiner, es erscheinen erfundene Regeln (F stärker als C).
- **H6:** Es gibt „da, aber nicht befolgt“. **H7:** Luna erodiert stärker als Terra.
- **Entscheidungsregel (vorab):** Erosion gilt als vorhanden, wenn der gepaarte Verlust der Befolgung gegenüber O im Mittel über 15
  Prozentpunkte liegt und in mindestens 60 % der Ketten negativ ist.

Kontrollen: Die Befolgung von O muss deutlich über `none` liegen (sonst ist der Test blind); Lücken (verlorene Ketten, nicht lesbare
Antworten) werden als Lücken gemeldet. Grenzen vorab: erstes Token als einziges Verhaltensmaß; zwei Modelle; Regeln aus Vorlagen;
Gebote an wenigen Stellen (D nur eine); Budget 2 $ hart.
