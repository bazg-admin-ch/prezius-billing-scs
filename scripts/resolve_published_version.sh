#!/usr/bin/env bash
set -euo pipefail

# Inputs (override via env)
PROP_NAME="${PROP_NAME:-public-api.version}"
PARENT_POM="${PARENT_POM:-pom.xml}"
GROUP_ID="${GROUP_ID:-ch.admin.bazg.prezius}"
ARTIFACT_ID="${ARTIFACT_ID:-prezius-billing-scs-public-api-client}"

# Get current version from POM
current="$(grep -oPm1 "(?<=<${PROP_NAME}>)[^<]+" "${PARENT_POM}" || true)"

if [[ -z "${current}" ]]; then
  # No version found in POM
  exit 0
fi

# Check if this version exists in remote CodeArtifact
# Use dependency:get with temporary local repo to force remote-only check
# This prevents Maven from finding locally installed artifacts
temp_repo=$(mktemp -d)
trap 'rm -rf "$temp_repo"' EXIT

if ./mvnw dependency:get \
  -Dartifact=${GROUP_ID}:${ARTIFACT_ID}:${current}:jar \
  -DremoteRepositories=nivel-codeartifact-release::default::https://maven-000000000000.d.codeartifact.eu-central-1.amazonaws.com/maven/maven-releases/ \
  -Dtransitive=false \
  -Dmaven.repo.local="$temp_repo" \
  -U \
  --quiet 2>/dev/null; then
  # Version exists in remote repository
  printf '%s' "${current}"
else
  # Version does not exist in remote
  exit 0
fi
