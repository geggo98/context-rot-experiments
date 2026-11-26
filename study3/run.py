#!/usr/bin/env -S uv --quiet run --frozen --script
# /// script
# requires-python = ">=3.12"
# dependencies = []
# [tool.uv]
# exclude-newer = "2026-10-01T00:00:00Z"
# ///
"""Study 3 runner: the machinery of ../run.py with its own database, corpus, budget and stages.

  run.py run --stage NAME      run a stage; repeat after any abort, finished requests are skipped
  run.py run --stage NAME --dry-run
  run.py --status              is a run active, since when, how much was spent

Exit codes: 0 done or nothing to do, 1 errors, 2 budget stop, 75 already running, 130/143 aborted.
"""
import importlib.util
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
_spec = importlib.util.spec_from_file_location("study1_run", HERE.parent / "run.py")
R = importlib.util.module_from_spec(_spec)
_spec.loader.exec_module(R)

R.RESULTS = HERE / "results"
R.DB = R.RESULTS / "experiment.sqlite"
R.LOCK = R.RESULTS / ".run.lock"
R.STATUS = R.RESULTS / ".run.status"
R.MANIFEST = HERE / "corpus/manifest.json"
R.BUDGET_USD = 1.00  # hard limit of this study, deliberately not taken from the environment
R.ROUTES["gpt-6.1-terra"] = dict(api="openai", model="gpt-6.1-terra", price=(1.00, 0.05, 5.00))


def main():
    path = HERE / "corpus/stages.json"
    stages = json.loads(path.read_text()) if path.exists() else {}
    R.STAGES.clear()
    R.STAGES.update({name: dict(stage, scenarios=tuple(stage["scenarios"]), variants=tuple(stage["variants"])) for name, stage in stages.items()})
    db = R.connect()
    R.artifact(db, "script", Path(__file__).read_text())
    if sys.argv[1:2] == ["run"]:
        db.execute("DELETE FROM sites")  # derived from the manifest; rows of an older corpus state would block current ones
    db.commit()
    db.close()
    return R.main()


if __name__ == "__main__":
    sys.exit(main())
