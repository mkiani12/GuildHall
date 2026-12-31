# GitHub CI/CD & Ready-to-Install Release Guide — GuildHall

## Automated Pipelines Included

- **`.github/workflows/android-ci.yml`**: On every push or PR to `main`/`master`, runs the Firestore security rules emulator suite (`firestore.test.js`), runs the GuildHall compliance gate (`ContributingGuideComplianceTest`) and full unit/Robolectric suite across all 12 games, builds & `apksigner`-verifies a signed ready-to-install Release APK using a monotonic CI `versionCode` in the **`200,000`–`999,999` band** (`200000 + run_number`), runs blocking Android Lint on the release variant, and uploads the APK artifact.
- **`.github/workflows/release.yml`**: On any pushed semantic version tag (`v*.*.*`) or manual run from **Actions -> Release GuildHall**, runs the **Firestore security rules emulator job** (`firestore-rules`, blocking release builds on any rules regression), verifies that the tagged commit is an ancestor of `origin/main` (`git merge-base --is-ancestor`), computes a strictly monotonic `versionCode` in the **`1,000,000+` band** via `.github/scripts/compute_release_version.sh`, enforces cryptographic tag signature verification (`git verify-tag`) when signer secrets or `REQUIRE_SIGNED_TAGS=true` are configured, runs the full unit/Robolectric test gate, materializes Firebase config, builds & verifies the signed ready-to-install **Release APK** (`GuildHall-<tag>.apk`) and **AAB** (`GuildHall-<tag>.aab`), runs blocking release-variant Android Lint, publishes `SIGNING_CERT_SHA256.txt` and `SHA256SUMS.txt`, and attaches all binaries directly to the GitHub Release page with automatic release notes (`generate_release_notes: true`).

## Pre-Release Checklist (Mandatory Before Tagging)

Before cutting an owner-approved release tag (`vX.Y.Z`):

1. **Tag Ancestry (`origin/main`)**: Confirm the target commit is already merged and pushed on `origin/main` (`release.yml` rejects any tag whose commit is not an ancestor of `origin/main`).
2. **Strict SemVer Bounds (`.github/scripts/compute_release_version.sh`)**: Verify the tag matches `v<major>.<minor>.<patch>` (optional `-alpha.<n>`, `-beta.<n>`, `-rc.<n>`) within the script's hard bounds:
   - `major`: `1..2000`
   - `minor`: `0..99`
   - `patch`: `0..99`
   - `alpha.<n>` / `beta.<n>`: `1..30`
   - `rc.<n>`: `1..39`
   - Resulting monotonic `versionCode = major * 1,000,000 + minor * 10,000 + patch * 100 + preReleaseRank` (`alpha=0..29`, `beta=30..59`, `rc=60..98`, `final=99`).
3. **Local & CI Gates Green**: Ensure `ContributingGuideComplianceTest`, full `:app:testDebugUnitTest`, `:app:lintRelease`, and the Firestore Rules Emulator suite (`firestore.test.js`) all pass cleanly on `main`.
4. **Signed Tag Required**: Create the release tag with a GPG or SSH cryptographic signature (`git tag -s`), never a lightweight or unsigned tag.
5. **Repository-Admin Enforcement Status (Pending Owner Action)**:
   - Enroll `RELEASE_TAG_GPG_PUBLIC_KEY` (or `RELEASE_TAG_ALLOWED_SIGNERS`) in Actions Secrets and set the Actions Repository Variable `REQUIRE_SIGNED_TAGS=true` so `release.yml` fails closed on any unsigned tag.
   - Enable GitHub branch protection on `main` and tag protection / rulesets on `v*` requiring signed commits/tags and green CI checks.
   - *Historical note*: Signed tags `v1.8.0` and `v1.8.2` verify cleanly; legacy tag `v1.8.1` predates mandatory signing and is intentionally preserved rather than rewritten.

## Publishing a Release With Attached Ready-to-Install APK

1. Ensure the target commit is pushed to `origin/main` and CI is green.
2. Trigger a release using **either** method:
   - **Git CLI (cryptographically signed tag — required production path)**:
     ```bash
     git tag -s v1.9.0 -m "Release v1.9.0 — GuildHall"
     git push origin v1.9.0
     ```
   - **GitHub Web UI (rebuild/republish an existing signed tag)**: Open **Actions -> Release GuildHall -> Run workflow**, enter an existing signed semantic tag on `origin` (e.g. `v1.9.0`), and click **Run workflow** (the workflow never mints unsigned bot tags; it checks out that exact tag ref).

## Guaranteeing Seamless In-Place Android Updates

Android only allows updating an installed APK in-place (without uninstalling first) when:
1. The **package name (`applicationId`)** is unchanged (`com.aistudio.applet.augdtl`),
2. The new **`versionCode`** is strictly greater than or equal to the installed version (`release.yml` uses the `1,000,000+` band while `android-ci.yml` uses the `200,000`–`999,999` band, so tagged release version codes never collide with CI build numbers; because `android-ci.yml` intentionally isolates production signing secrets and always signs with an ephemeral `ci_ephemeral` key, CI APKs always require uninstalling before installing a production-signed Release APK from `release.yml`, whereas consecutive tagged Release APKs signed with `RELEASE_KEYSTORE_BASE64` upgrade cleanly in place), and
3. The **signing certificate SHA-256** is 100% identical to the previously installed APK.

### One-Time Setup: Configure Required GitHub Secrets & Variables

Add your signing keystore, Firebase config, and tag-verification keys once in **GitHub Repo -> Settings -> Secrets and variables -> Actions**:

- **Dedicated upload keystore (required for all releases & Play Store):** Generate a dedicated private keystore once locally with strong unique passwords (do **not** reuse a publicly committed debug key for production distribution):
  ```bash
  keytool -genkeypair -v -keystore my-upload-key.jks -alias upload \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "<YOUR_STRONG_STORE_PASS>" -keypass "<YOUR_STRONG_KEY_PASS>" \
    -dname "CN=GuildHall,O=GuildHall,C=US"
  base64 -w0 my-upload-key.jks
  ```
  Save the base64 output as `RELEASE_KEYSTORE_BASE64` alongside `STORE_PASSWORD` and `KEY_PASSWORD`. Keep a secure offline backup of `my-upload-key.jks`—losing it breaks in-place updates for existing installs.
- **Firebase config (`GOOGLE_SERVICES_JSON_BASE64`, required for releases):** Base64-encode your project's `app/google-services.json` (`base64 -w0 app/google-services.json`) so `release.yml` embeds live Firebase configuration after the unit test gate completes.

| Secret / Variable Name | Required For | Purpose |
| --- | --- | --- |
| `RELEASE_KEYSTORE_BASE64` | **Required (Releases only)** | Base64-encoded dedicated upload keystore (`my-upload-key.jks`) |
| `STORE_PASSWORD` | **Required (Releases)** | Strong keystore password for `RELEASE_KEYSTORE_BASE64` |
| `KEY_PASSWORD` | **Required (Releases)** | Strong private key password for the `upload` alias |
| `GOOGLE_SERVICES_JSON_BASE64` | **Required (Releases)** | Base64-encoded `app/google-services.json` materialized after unit tests |
| `RELEASE_TAG_GPG_PUBLIC_KEY` | **Required (Signed Releases)** | ASCII-armored GPG public key; enables strict `git verify-tag` enforcement |
| `RELEASE_TAG_ALLOWED_SIGNERS` | **Alternative to GPG (Signed Releases)** | SSH `allowed_signers` content; enables SSH `git verify-tag` when GPG key is unset |
| `REQUIRE_SIGNED_TAGS` (repo variable) | **Required (`true`) for Fail-Closed Signing** | Set to `true` under **Settings -> Secrets and variables -> Actions -> Variables** so `release.yml` fails closed if neither GPG nor SSH tag verification key is configured |

- **CI vs. Release behavior**: `android-ci.yml` never reads production keystore secrets—it always generates an ephemeral non-production key (`SIGNING_MODE=ci_ephemeral`) and logs its certificate SHA-256 so PR/push builds remain isolated and require uninstalling before installing a signed release. `release.yml` enforces both a persistent signing keystore (`RELEASE_KEYSTORE_BASE64`) and Firebase configuration (`GOOGLE_SERVICES_JSON_BASE64`) so GitHub Releases never ship broken online features or throwaway certificates that break Android in-place updates. Every release records its certificate fingerprint in `SIGNING_CERT_SHA256.txt`.
- **Fail-closed tag signature enforcement**: Once `RELEASE_TAG_GPG_PUBLIC_KEY` (or `RELEASE_TAG_ALLOWED_SIGNERS`) and `REQUIRE_SIGNED_TAGS=true` are configured by the repository owner, `release.yml` unconditionally verifies cryptographic tag signatures via `git verify-tag` and aborts if verification keys are missing or signatures fail.
