# GitHub CI/CD & Ready-to-Install Release Guide — GuildHall

## Automated Pipelines Included

- **`.github/workflows/android-ci.yml`**: On every push or PR to `main`/`master`, runs unit tests, builds & `apksigner`-verifies a signed ready-to-install Release APK using a monotonic CI `versionCode`, runs Android Lint, and uploads the APK artifact.
- **`.github/workflows/release.yml`**: On any pushed semantic version tag (`v*.*.*`) or manual run from **Actions -> Release GuildHall**, computes a strictly monotonic `versionCode` (`100000`-based with pre-release ordering), runs unit tests, builds & verifies the signed ready-to-install **Release APK** (`GuildHall-<tag>.apk`) and **AAB** (`GuildHall-<tag>.aab`), publishes `SIGNING_CERT_SHA256.txt` and `SHA256SUMS.txt`, and attaches all binaries directly to the GitHub Release page.

## Publishing a Release With Attached Ready-to-Install APK

1. Push this project to your GitHub repository (via **AI Studio -> Push to GitHub** or local git push).
2. Trigger a release using **either** method:
   - **Git CLI**:
     ```bash
     git tag -a v1.1.0 -m "Release v1.1.0 — GuildHall"
     git push origin v1.1.0
     ```
   - **GitHub Web UI (one-click)**: Open **Actions -> Release GuildHall -> Run workflow**, enter your semantic tag (e.g. `v1.1.0`), and click **Run workflow**.

## Guaranteeing Seamless In-Place Android Updates

Android only allows updating an installed APK in-place (without uninstalling first) when:
1. The **package name (`applicationId`)** is unchanged (`com.aistudio.applet.augdtl`),
2. The new **`versionCode`** is strictly greater than or equal to the installed version (`release.yml` guarantees monotonic `100000`-scale version codes), and
3. The **signing certificate SHA-256** is 100% identical to the previously installed APK.

### Recommended One-Time Setup: Lock Your Signing Key in GitHub Secrets

To ensure your signing key NEVER rotates even if the repo is pushed from a fresh AI Studio sandbox or remix, add a permanent upload keystore to **Settings -> Secrets and variables -> Actions**:

1. Generate a permanent keystore once locally (or export the current `debug.keystore.base64` key):
   ```bash
   keytool -genkeypair -v -keystore my-upload-key.jks -alias upload \
     -keyalg RSA -keysize 2048 -validity 10000 \
     -storepass "<YOUR_STORE_PASS>" -keypass "<YOUR_KEY_PASS>" \
     -dname "CN=GuildHall,O=GuildHall,C=US"
   base64 -w0 my-upload-key.jks
   ```
2. Add these repository secrets:

| Secret Name | Purpose |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded upload keystore (`base64 -w0 my-upload-key.jks`) with key alias `upload` |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password for alias `upload` |
| `GOOGLE_SERVICES_JSON_BASE64` | Optional base64-encoded `app/google-services.json` if excluded from Git |

- **Fallback behavior**: If `RELEASE_KEYSTORE_BASE64` is not configured, `release.yml` deterministically signs using the committed `debug.keystore.base64` and **never silently mints a random throwaway key**. Every release records its signing certificate fingerprint in `SIGNING_CERT_SHA256.txt` and in the release notes so certificate consistency can always be verified.
