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

if ! [[ "$TAG" =~ ^v([1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(-(alpha|beta|rc)\.?([1-9][0-9]*))?$ ]]; then
  echo "Invalid release tag '${TAG}'. Use strict semantic versioning vMAJOR.MINOR.PATCH (major >= 1, no leading zeros, optional -(alpha|beta|rc)N, e.g. v1.8.0 or v1.8.0-rc1)." >&2
  exit 1
fi

CLEAN_VER="${TAG#v}"
V_MAJ_INT=$(( 10#${BASH_REMATCH[1]} ))
V_MIN_INT=$(( 10#${BASH_REMATCH[2]} ))
V_PAT_INT=$(( 10#${BASH_REMATCH[3]} ))
PRE_KIND="${BASH_REMATCH[5]:-}"
PRE_NUM="${BASH_REMATCH[6]:-}"

if [ "$V_MAJ_INT" -lt 1 ] || [ "$V_MAJ_INT" -gt 2000 ]; then
  echo "Invalid major version '${V_MAJ_INT}' in '${TAG}'. Major version must be 1..2000." >&2
  exit 1
fi
if [ "$V_MIN_INT" -gt 99 ] || [ "$V_PAT_INT" -gt 99 ]; then
  echo "Invalid minor/patch version '${V_MIN_INT}.${V_PAT_INT}' in '${TAG}'. Minor and patch must be 0..99 so versionCodes never collide." >&2
  exit 1
fi

PRE_RANK=99
if [ -n "$PRE_KIND" ]; then
  PRE_NUM_INT=$(( 10#$PRE_NUM ))
  PRE_OFF=$(( PRE_NUM_INT - 1 ))
  case "$PRE_KIND" in
    rc)
      if [ "$PRE_NUM_INT" -lt 1 ] || [ "$PRE_NUM_INT" -gt 39 ]; then
        echo "Invalid RC number '${PRE_NUM_INT}' in '${TAG}'. Supported RC range is 1..39." >&2
        exit 1
      fi
      PRE_RANK=$(( 60 + PRE_OFF ))
      ;;
    beta)
      if [ "$PRE_NUM_INT" -lt 1 ] || [ "$PRE_NUM_INT" -gt 30 ]; then
        echo "Invalid beta number '${PRE_NUM_INT}' in '${TAG}'. Supported beta range is 1..30." >&2
        exit 1
      fi
      PRE_RANK=$(( 30 + PRE_OFF ))
      ;;
    alpha)
      if [ "$PRE_NUM_INT" -lt 1 ] || [ "$PRE_NUM_INT" -gt 30 ]; then
        echo "Invalid alpha number '${PRE_NUM_INT}' in '${TAG}'. Supported alpha range is 1..30." >&2
        exit 1
      fi
      PRE_RANK=$(( PRE_OFF ))
      ;;
    *)
      echo "Unsupported prerelease channel '${PRE_KIND}' in '${TAG}'." >&2
      exit 1
      ;;
  esac
fi

VERSION_CODE=$(( V_MAJ_INT * 1000000 + V_MIN_INT * 10000 + V_PAT_INT * 100 + PRE_RANK ))

printf 'APP_VERSION_NAME=%s\n' "$CLEAN_VER"
printf 'APP_VERSION_CODE=%s\n' "$VERSION_CODE"
