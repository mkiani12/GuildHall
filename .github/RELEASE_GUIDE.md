# GitHub CI/CD & Ready-to-Install Release Guide — GuildHall

## Automated Pipelines Included

- **`.github/workflows/android-ci.yml`**: On every push or PR to `main`/`master`, runs the Firestore security rules emulator suite (`firestore.test.js`), runs the GuildHall compliance gate (`ContributingGuideComplianceTest`) and full unit/Robolectric suite across all 12 games, builds & `apksigner`-verifies a signed ready-to-install Release APK using a monotonic CI `versionCode` in the **`200,000`–`999,999` band** (`200000 + run_number`), runs blocking Android Lint on the release variant, and uploads the APK artifact.
- **`.github/workflows/release.yml`**: On any pushed semantic version tag (`v*.*.*`) or manual run from **Actions -> Release GuildHall**, validates the tag and computes a strictly monotonic `versionCode` in the **`1,000,000+` band** via `.github/scripts/compute_release_version.sh` (`major * 1,000,000 + minor * 10,000 + patch * 100 + preReleaseRank`, where `alpha=0..29`, `beta=30..59`, `rc=60..98`, `final=99`), optionally verifies the tag signature when `RELEASE_TAG_GPG_PUBLIC_KEY` or `RELEASE_TAG_ALLOWED_SIGNERS` is configured, runs the unit test gate, materializes Firebase config, builds & verifies the signed ready-to-install **Release APK** (`GuildHall-<tag>.apk`) and **AAB** (`GuildHall-<tag>.aab`), runs blocking release-variant Android Lint, publishes `SIGNING_CERT_SHA256.txt` and `SHA256SUMS.txt`, and attaches all binaries directly to the GitHub Release page.

## Publishing a Release With Attached Ready-to-Install APK

1. Push this project to your GitHub repository (via **AI Studio -> Push to GitHub** or local git push).
2. Trigger a release using **either** method:
   - **Git CLI (signed tag recommended)**:
     ```bash
     git tag -s v1.1.0 -m "Release v1.1.0 — GuildHall"
     git push origin v1.1.0
     ```
   - **GitHub Web UI (rebuild/republish an existing tag)**: Open **Actions -> Release GuildHall -> Run workflow**, enter an existing semantic tag on `origin` (e.g. `v1.1.0`), and click **Run workflow** (the workflow never mints unsigned bot tags; it checks out that exact tag ref).

## Guaranteeing Seamless In-Place Android Updates

Android only allows updating an installed APK in-place (without uninstalling first) when:
1. The **package name (`applicationId`)** is unchanged (`com.aistudio.applet.augdtl`),
2. The new **`versionCode`** is strictly greater than or equal to the installed version (`release.yml` uses the `1,000,000+` band while `android-ci.yml` uses the `200,000`–`999,999` band, so tagged release version codes never collide with CI build numbers; because `android-ci.yml` intentionally isolates production signing secrets and always signs with an ephemeral `ci_ephemeral` key, CI APKs always require uninstalling before installing a production-signed Release APK from `release.yml`, whereas consecutive tagged Release APKs signed with `RELEASE_KEYSTORE_BASE64` upgrade cleanly in place), and
3. The **signing certificate SHA-256** is 100% identical to the previously installed APK.

### One-Time Setup: Configure Required GitHub Secrets

Add your signing keystore and Firebase config once in **GitHub Repo -> Settings -> Secrets and variables -> Actions**:

- **Dedicated upload keystore (strongly recommended for all releases & Play Store):** Generate a dedicated private keystore once locally with strong unique passwords (do **not** reuse a publicly committed debug key for production distribution):
  ```bash
  keytool -genkeypair -v -keystore my-upload-key.jks -alias upload \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "<YOUR_STRONG_STORE_PASS>" -keypass "<YOUR_STRONG_KEY_PASS>" \
    -dname "CN=GuildHall,O=GuildHall,C=US"
  base64 -w0 my-upload-key.jks
  ```
  Save the base64 output as `RELEASE_KEYSTORE_BASE64` alongside `STORE_PASSWORD` and `KEY_PASSWORD`. Keep a secure offline backup of `my-upload-key.jks`—losing it breaks in-place updates for existing installs.
- **Firebase config (`GOOGLE_SERVICES_JSON_BASE64`, required for releases):** Base64-encode your project's `app/google-services.json` (`base64 -w0 app/google-services.json`) so `release.yml` embeds live Firebase configuration after the unit test gate completes.

| Secret Name | Required For | Purpose |
| --- | --- | --- |
| `RELEASE_KEYSTORE_BASE64` | **Releases only** (isolated from CI) | Base64-encoded dedicated upload keystore (`my-upload-key.jks`) |
| `STORE_PASSWORD` | Releases (with custom keystore) | Strong keystore password for `RELEASE_KEYSTORE_BASE64` |
| `KEY_PASSWORD` | Releases (with custom keystore) | Strong private key password for the `upload` alias |
| `GOOGLE_SERVICES_JSON_BASE64` | **Required for Releases** (optional for CI) | Base64-encoded `app/google-services.json` materialized after unit tests |
| `RELEASE_TAG_GPG_PUBLIC_KEY` | Optional (Releases) | ASCII-armored GPG public key; when set, `release.yml` enforces `git verify-tag` |
| `RELEASE_TAG_ALLOWED_SIGNERS` | Optional (Releases) | SSH `allowed_signers` content; when set (and GPG key unset), `release.yml` enforces SSH `git verify-tag` |
| `REQUIRE_SIGNED_TAGS` (repo variable) | Optional (Releases) | Set to `true` under **Settings -> Secrets and variables -> Actions -> Variables** to fail closed if neither GPG nor SSH tag verification key is configured |

- **CI vs. Release behavior**: `android-ci.yml` never reads production keystore secrets—it always generates an ephemeral non-production key (`SIGNING_MODE=ci_ephemeral`) and logs its certificate SHA-256 so PR/push builds remain isolated and require uninstalling before installing a signed release. `release.yml` enforces both a persistent signing keystore (`RELEASE_KEYSTORE_BASE64`) and Firebase configuration (`GOOGLE_SERVICES_JSON_BASE64`) so GitHub Releases never ship broken online features or throwaway certificates that break Android in-place updates. Every release records its certificate fingerprint in `SIGNING_CERT_SHA256.txt`.
- **Tag signature enforcement**: When `RELEASE_TAG_GPG_PUBLIC_KEY` or `RELEASE_TAG_ALLOWED_SIGNERS` is configured, `release.yml` verifies cryptographic tag signatures via `git verify-tag`. Set the `REQUIRE_SIGNED_TAGS=true` repository variable to fail closed whenever no verification key is present; otherwise `release.yml` checks tag existence and semantic format only and logs a notice that signature verification was skipped.
