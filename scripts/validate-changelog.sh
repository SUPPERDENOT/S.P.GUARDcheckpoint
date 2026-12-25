#!/usr/bin/env bash
set -euo pipefail

event_name="${EVENT_NAME:-}"
before_sha="${EVENT_BEFORE:-}"
event_sha="${EVENT_SHA:-}"
base_sha="${PR_BASE_SHA:-}"
head_sha="${PR_HEAD_SHA:-}"
range_args=()
changelog_diff=""

if [[ "$event_name" == "pull_request" ]]; then
  [[ -n "$base_sha" && -n "$head_sha" ]] || { echo "PR base/head SHA is missing" >&2; exit 1; }
  git cat-file -e "$head_sha^{commit}" 2>/dev/null || git fetch --no-tags origin "$head_sha"
  range_args=("$base_sha...$head_sha")
elif [[ "$event_name" == "push" && "${GITHUB_REF_NAME:-}" == "main" && -n "$before_sha" && ! "$before_sha" =~ ^0+$ ]]; then
  range_args=("$before_sha" "$event_sha")
elif [[ "$event_name" == "push" || "$event_name" == "workflow_dispatch" ]]; then
  git fetch --no-tags origin main
  base="$(git merge-base origin/main HEAD)"
  range_args=("$base" "HEAD")
elif git rev-parse HEAD^ >/dev/null 2>&1; then
  range_args=("HEAD^" "HEAD")
fi

if [[ ${#range_args[@]} -gt 0 ]]; then
  changed_files="$(git diff --name-only --diff-filter=ACMR "${range_args[@]}")"
  changelog_diff="$(git diff --unified=0 "${range_args[@]}" -- CHANGELOG.md)"
else
  changed_files="$(git ls-files)"
  changelog_diff="$(git show --format= HEAD -- CHANGELOG.md)"
fi

if [[ -z "${changed_files//[[:space:]]/}" ]]; then
  echo "No changed tracked files; changelog validation not required."
  exit 0
fi

if ! grep -Fxq "CHANGELOG.md" <<< "$changed_files"; then
  echo "CHANGELOG.md must be updated when tracked project files change." >&2
  printf 'Changed files:\n%s\n' "$changed_files" >&2
  exit 1
fi

if ! grep -Eq '^\+##[[:space:]]+[0-9]{4}-[0-9]{2}-[0-9]{2}' <<< "$changelog_diff"; then
  echo "CHANGELOG.md must add a dated heading: ## YYYY-MM-DD — ..." >&2
  exit 1
fi

echo "Changelog validation passed."
