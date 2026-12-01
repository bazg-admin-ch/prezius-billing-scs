#!/usr/bin/env bash
set -euo pipefail

# Inputs (override via env from Jenkinsfile)
PROP_NAME="${PROP_NAME:-public-api.version}"
PARENT_POM="${PARENT_POM:-pom.xml}"
PROFILE_NAME="${PROFILE_NAME:-publish-fixed}"

# Reuse the resolver
published="$(scripts/resolve_published_version.sh || true)"
current="$(grep -oPm1 "(?<=<${PROP_NAME}>)[^<]+" "${PARENT_POM}" || true)"

printf '[guardrail] decide %s: published=%s current=%s\n' "$PROFILE_NAME" "${published:-<none>}" "${current:-<none>}" >&2

# First publish ever → allow (prints the Maven arg)
if [[ -z "${published:-}" && -n "${current:-}" ]]; then
  printf -- '-P%s' "$PROFILE_NAME"
  exit 0
fi

# Publish only if the version changed vs published
if [[ -n "${current:-}" && -n "${published:-}" && "${current}" != "${published}" ]]; then
  printf -- '-P%s' "$PROFILE_NAME"
  exit 0
fi

# Else: print nothing (no profile)
exit 0
