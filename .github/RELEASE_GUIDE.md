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

### One-Time Setup: Lock Your Signing Key in GitHub Secrets

Because AI Studio's Push to GitHub does not push `debug.keystore.base64` to GitHub, add a persistent signing key once in **GitHub Repo -> Settings -> Secrets and variables -> Actions**:

- **Fastest option (10 seconds, no tools needed):** Copy the entire contents of `debug.keystore.base64` from the AI Studio file explorer and save it as a single repository secret named **`RELEASE_KEYSTORE_BASE64`** (passwords default automatically to `android`).
- **Custom upload keystore option (recommended for Play Store):** Generate a dedicated keystore once locally:
  ```bash
  keytool -genkeypair -v -keystore my-upload-key.jks -alias upload \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "<YOUR_STORE_PASS>" -keypass "<YOUR_KEY_PASS>" \
    -dname "CN=GuildHall,O=GuildHall,C=US"
  base64 -w0 my-upload-key.jks
  ```
  Then add `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` to GitHub Secrets.

| Secret Name | Purpose |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded keystore (custom upload keystore or contents of `debug.keystore.base64`) |
| `STORE_PASSWORD` | Keystore password (optional if using `debug.keystore.base64`; defaults to `android`) |
| `KEY_PASSWORD` | Key password (optional; defaults to `STORE_PASSWORD` / `android`) |
| `GOOGLE_SERVICES_JSON_BASE64` | Optional base64-encoded `app/google-services.json` if excluded from Git |

- **CI vs. Release behavior**: `android-ci.yml` runs cleanly even before secrets are added (with a warning), while `release.yml` requires a persistent keystore (`RELEASE_KEYSTORE_BASE64` or committed `debug.keystore.base64`) so GitHub Releases never silently publish APKs with random throwaway certificates that break Android in-place updates. Every release records its certificate fingerprint in `SIGNING_CERT_SHA256.txt`.

