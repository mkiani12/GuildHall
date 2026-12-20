#!/usr/bin/env bash
set -euo pipefail

# Single source of truth for GuildHall release tag validation and monotonic versionCode derivation.
# Used by .github/workflows/release.yml and verified directly by VerifiedReviewFixesTest.
#
# Scale: 1,000,000-based (strictly above legacy 100,000-band CI builds):
#   versionCode = major * 1_000_000 + minor * 10_000 + patch * 100 + preRank
#   preRank: alpha/other = 0..29, beta = 30..59, rc = 60..98, final = 99
#
# Usage: bash .github/scripts/compute_release_version.sh <tag>
# Prints two lines on stdout:
#   APP_VERSION_NAME=<clean_version>
#   APP_VERSION_CODE=<monotonic_int>

if [ "$#" -ne 1 ]; then
  echo "Usage: $0 <release-tag>" >&2
  exit 2
fi

TAG="$1"

if ! [[ "$TAG" =~ ^v[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.-]+)?$ ]]; then
  echo "Invalid release tag '${TAG}'. Use full semantic versioning vMAJOR.MINOR.PATCH (e.g. v1.8.0 or v1.8.0-rc1) so versionCodes never collide." >&2
  exit 1
fi

CLEAN_VER="${TAG#v}"
CLEAN_VER="${CLEAN_VER#V}"
CORE_VER="${CLEAN_VER%%-*}"
CORE_VER="${CORE_VER%%+*}"
PRE_RAW=""
if [[ "$CLEAN_VER" == *"-"* ]]; then
  PRE_RAW="${CLEAN_VER#*-}"
  PRE_RAW="${PRE_RAW%%+*}"
fi

IFS='.' read -r V_MAJ V_MIN V_PAT _ <<< "$CORE_VER"
V_MAJ="${V_MAJ//[^0-9]/}"; V_MAJ="${V_MAJ:-1}"
V_MIN="${V_MIN//[^0-9]/}"; V_MIN="${V_MIN:-0}"
V_PAT="${V_PAT//[^0-9]/}"; V_PAT="${V_PAT:-0}"

PRE_RANK=99
if [ -n "$PRE_RAW" ]; then
  PRE_NUM="$(printf '%s' "$PRE_RAW" | grep -oE '[0-9]+' | tail -n 1 || true)"
  PRE_NUM="${PRE_NUM:-1}"
  PRE_OFF=$(( 10#$PRE_NUM - 1 ))
  if [ "$PRE_OFF" -lt 0 ]; then PRE_OFF=0; fi
  case "$(printf '%s' "$PRE_RAW" | tr '[:upper:]' '[:lower:]')" in
    rc*)
      if [ "$PRE_OFF" -gt 38 ]; then PRE_OFF=38; fi
      PRE_RANK=$(( 60 + PRE_OFF ))
      ;;
    beta*)
      if [ "$PRE_OFF" -gt 29 ]; then PRE_OFF=29; fi
      PRE_RANK=$(( 30 + PRE_OFF ))
      ;;
    *)
      if [ "$PRE_OFF" -gt 29 ]; then PRE_OFF=29; fi
      PRE_RANK=$(( PRE_OFF ))
      ;;
  esac
fi

VERSION_CODE=$(( 10#$V_MAJ * 1000000 + 10#$V_MIN * 10000 + 10#$V_PAT * 100 + PRE_RANK ))
if [ "$VERSION_CODE" -lt 1000000 ]; then
  VERSION_CODE=1000000
fi

printf 'APP_VERSION_NAME=%s\n' "$CLEAN_VER"
printf 'APP_VERSION_CODE=%s\n' "$VERSION_CODE"
