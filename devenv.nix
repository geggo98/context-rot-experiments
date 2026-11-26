{ pkgs, inputs, ... }:
let
  system = pkgs.stdenv.system;
  python = (import inputs.nixpkgs-python { inherit system; }).python312;
  jdk = (import inputs.nixpkgs-jdk { inherit system; }).temurin-bin-23;
  # Hooks also run when a push starts outside `devenv shell`: give them the pinned tools.
  uvRun = "${pkgs.coreutils}/bin/env UV_PYTHON=${python}/bin/python3.12 UV_PYTHON_DOWNLOADS=never "
    + "TRUFFLEHOG=${pkgs.trufflehog}/bin/trufflehog GITLEAKS=${pkgs.gitleaks}/bin/gitleaks "
    + "${pkgs.uv}/bin/uv run --frozen --script";
in
{
  languages.python = {
    enable = true;
    package = python;
    uv.enable = true;
  };

  packages = [
    jdk # build_corpus.py compiles and runs the generated Java (javac, java)
    pkgs.coreutils # sha256sum
    pkgs.gzip
    pkgs.sqlite # sqlite3 CLI; the Python scripts use the sqlite3 module of the interpreter
    pkgs.procps # ps, called by run.py
    pkgs.reuse
    pkgs.gitleaks
    pkgs.trufflehog
  ];

  # The scripts start with `uv run --script`. Without these two variables uv fetches its own
  # interpreter, and the pinned one above would not be used.
  env.UV_PYTHON_DOWNLOADS = "never";
  env.UV_PYTHON = "${python}/bin/python3.12";

  # Reproduction. `devenv tasks run repro` runs all three in this order.
  tasks."repro:unpack" = {
    exec = ''
      set -eu
      cd "$DEVENV_ROOT"
      count=0
      while read -r sum rel; do
        count=$((count + 1))
        [ -f "$rel" ] && continue
        tmp="$rel.tmp.$$"
        gunzip -c "$rel.gz" > "$tmp"
        mv "$tmp" "$rel"
      done < SHA256SUMS
      sha256sum -c --quiet SHA256SUMS
      echo "repro:unpack: $count databases present and checked against SHA256SUMS"
    '';
  };

  tasks."repro:verify" = {
    after = [ "repro:unpack" ];
    exec = ''
      set -u
      cd "$DEVENV_ROOT"
      tmp=$(mktemp -d)
      trap 'rm -rf "$tmp"' EXIT
      # The verify scripts search the databases for the values of two key files. Readers
      # have no such files: use placeholders, so that only the key-independent checks count.
      for var in OPENAI_API_KEY_PATH OPENROUTER_API_KEY_PATH; do
        if [ -z "$(printenv "$var" || true)" ]; then
          printf 'placeholder-for-%s\n' "$var" > "$tmp/$var"
          export "$var=$tmp/$var"
          echo "repro:verify: $var is not set, using a placeholder; the secret scan of that key is void" >&2
        fi
      done
      ok=0; failed=0
      for study in . study2 study3 study4 study6 study7 study8 study9; do
        echo "== $study/verify.py"
        if ( cd "$study" && uv run --frozen --script verify.py ); then
          ok=$((ok + 1))
        else
          failed=$((failed + 1)); echo "FAILED: $study/verify.py" >&2
        fi
      done
      echo "repro:verify: $ok ok, $failed failed"
      [ "$failed" -eq 0 ]
    '';
  };

  tasks."repro:lint" = {
    # After the unpacking: reuse would otherwise read the temporary file that repro:unpack writes.
    after = [ "repro:unpack" ];
    exec = ''
      cd "$DEVENV_ROOT" && reuse lint
    '';
  };

  # Keep a key or an account identifier out of the repository: four hooks, because each
  # scanner sees something the others miss (see tools/check-publish.py and
  # tools/scan-databases.py).
  git-hooks.hooks = {
    # Built-in hook: `gitleaks git --pre-commit --redact --staged --verbose`.
    gitleaks.enable = true;
    trufflehog = {
      enable = true;
      name = "trufflehog (history; reads text and .gz of text, not SQLite)";
      # --no-verification: do not send a suspected key to the provider to test it.
      # No --no-update: the nixpkgs wrapper sets it, and a second one is an error.
      entry = "${pkgs.trufflehog}/bin/trufflehog git file://. --no-verification --fail --results=verified,unknown,unverified";
      language = "system";
      pass_filenames = false;
      always_run = true;
      stages = [ "pre-push" ];
    };
    check-publish = {
      enable = true;
      name = "check-publish (exact key values, paths, identifiers, inside .gz)";
      entry = "${uvRun} tools/check-publish.py";
      language = "system";
      pass_filenames = false;
      always_run = true;
      stages = [ "pre-push" ];
    };
    scan-databases = {
      enable = true;
      name = "scan-databases (gitleaks and trufflehog over the text inside *.sqlite.gz)";
      entry = "${uvRun} tools/scan-databases.py";
      language = "system";
      pass_filenames = false;
      always_run = true;
      stages = [ "pre-push" ];
    };
  };
}
