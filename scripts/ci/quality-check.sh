#!/usr/bin/env bash
# Static quality checks for a change, relative to a base ref. Run from the repo checkout.
# The "Native SDK update (agent)" workflow runs them as a gate after the agents, and the
# native-sdk-update skill runs them before committing.
#
#   bash scripts/ci/quality-check.sh [BASE_REF]   # default: $NATIVE_SDK_BASE_REF, else origin/develop
#
# - dart format: the Dart files changed since BASE_REF, committed or not, that are new or were
#   formatted on the base. A few older files aren't formatted, and reformatting them in an
#   update would bury its real changes, so they are listed and skipped.
# - dart analyze in every package: errors and warnings fail, infos don't (the example has
#   known deprecation infos).
# - flutter test in every package that has a test/ folder.
set -o pipefail
cd "$(git rev-parse --show-toplevel)" || exit 1
BASE_REF="${1:-${NATIVE_SDK_BASE_REF:-origin/develop}}"
base="$(git merge-base HEAD "$BASE_REF")" || { echo "::error::No merge base with $BASE_REF"; exit 1; }
fail=0
step() { printf '\n==> %s\n' "$*"; }

step "dart format (Dart files changed since $BASE_REF)"
changed=() skipped=()
while IFS= read -r f; do
  [ -f "$f" ] || continue
  if git cat-file -e "$base:$f" 2>/dev/null &&
    ! git show "$base:$f" | dart format --output=none --set-exit-if-changed --stdin-name="$f" >/dev/null 2>&1; then
    skipped+=("$f")
  else
    changed+=("$f")
  fi
done < <( { git diff --name-only --diff-filter=AMR "$base" -- '*.dart'; git ls-files --others --exclude-standard -- '*.dart'; } | sort -u)
[ "${#skipped[@]}" -eq 0 ] || printf 'Skipped, not formatted on the base: %s\n' "${skipped[@]}"
if [ "${#changed[@]}" -eq 0 ]; then
  echo "No changed Dart files to check."
elif ! dart format --output=none --set-exit-if-changed "${changed[@]}"; then
  echo "::error::Run dart format on the files listed as changed above"
  fail=1
fi

packages=(. interface modules/* example example/packages/*)
step "dart pub get"
# Two pub workspaces: the root (with interface and the modules) and the example (with its
# packages). Plain dart pub and dart analyze, because the flutter commands also copy the plugin
# into a build folder for SwiftPM, which nests the repo into itself and fills the disk.
for p in . example; do
  (cd "$p" && dart pub get >/dev/null 2>&1) || { echo "::error::dart pub get failed in $p"; fail=1; }
done

step "dart analyze (errors and warnings fail)"
for p in "${packages[@]}"; do
  [ -f "$p/pubspec.yaml" ] || continue
  out="$(cd "$p" && dart analyze 2>&1)"
  rc=$?
  printf '%-40s %s\n' "$p" "$(tail -1 <<<"$out")"
  if [ "$rc" -ne 0 ]; then
    grep -E '^[[:space:]]*(error|warning) - ' <<<"$out"
    echo "::error::dart analyze found errors or warnings in $p"
    fail=1
  fi
done

step "flutter test (packages with tests)"
tested=0
for p in "${packages[@]}"; do
  [ -d "$p/test" ] || continue
  tested=1
  (cd "$p" && flutter test --no-pub) || { echo "::error::flutter test failed in $p"; fail=1; }
done
[ "$tested" -eq 1 ] || echo "No package has tests."

echo
[ "$fail" -eq 0 ] && echo "Quality check passed." || echo "Quality check failed."
exit "$fail"
