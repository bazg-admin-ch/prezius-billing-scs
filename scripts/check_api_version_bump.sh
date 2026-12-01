#!/usr/bin/env bash
set -euo pipefail

# Inputs (override via env from Jenkinsfile)
PROP_NAME="${PROP_NAME:-public-api.version}"
PARENT_POM="${PARENT_POM:-pom.xml}"
SPEC_PATHS_CSV="${SPEC_PATHS_CSV:-prezius-billing-scs-public-api/src/main/resources/prezius-billing-scs-public-api.yaml}"

# Split comma-separated list into array
IFS=',' read -r -a SPEC_PATHS <<< "$SPEC_PATHS_CSV"

info(){ printf '[guardrail] %s\n' "$*"; }
warn(){ printf '[guardrail][WARN] %s\n' "$*" >&2; }
fail(){ printf '[guardrail][ERROR] %s\n' "$*" >&2; exit 1; }

# Ensure git history is available
git fetch --no-tags --prune origin "+refs/heads/*:refs/remotes/origin/*" >/dev/null 2>&1 || true
[ -f .git/shallow ] && git fetch --unshallow >/dev/null 2>&1 || true

# Diff base = origin/HEAD (default branch) vs current HEAD
if git symbolic-ref -q refs/remotes/origin/HEAD >/dev/null 2>&1; then
  BASE_REF="$(git symbolic-ref refs/remotes/origin/HEAD | sed 's@^refs/remotes/@@')"
else
  BASE_REF="origin/master"
fi
git fetch -q origin "${BASE_REF#origin/}" || true

# Detect spec changes
CHANGED=false
for SPEC in "${SPEC_PATHS[@]}"; do
  if git diff --name-only "${BASE_REF}"...HEAD | grep -Fx -- "$SPEC" >/dev/null 2>&1; then
    info "Spec changed: $SPEC"
    CHANGED=true
  fi
done

if [[ "${CHANGED}" == "false" ]]; then
  info "No OpenAPI spec changes detected."
  exit 0
fi

# Read current version from POM on disk
CURRENT="$(grep -oPm1 "(?<=<${PROP_NAME}>)[^<]+" "${PARENT_POM}" || true)"

# Resolve already-published version (Nexus → tag → origin/HEAD)
PUBLISHED="$(scripts/resolve_published_version.sh)"

info "${PROP_NAME}: published='${PUBLISHED:-<none>}' -> current='${CURRENT:-<none>}'"

# First-time publish allowed
if [[ -z "${PUBLISHED:-}" && -n "${CURRENT:-}" ]]; then
  info "OK: first publish for ${PROP_NAME}."
  exit 0
fi

# If spec changed but version equals published → fail
if [[ -n "${PUBLISHED:-}" && "${CURRENT:-}" == "${PUBLISHED:-}" ]]; then
  fail "OpenAPI changed, but <${PROP_NAME}> was NOT bumped vs the LAST PUBLISHED version (${PUBLISHED}).
Please increment <${PROP_NAME}> (SemVer: major for breaking, minor for additive, patch for docs)."
fi

info "OK: ${PROP_NAME} bumped."
