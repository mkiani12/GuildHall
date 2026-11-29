# GitHub CI/CD & Ready-to-Install Release (`v1.0.0`) Guide

## Automated Pipelines Included

- **`.github/workflows/android-ci.yml`**: On every push or PR to `main`/`master`, runs unit tests, builds & `apksigner`-verifies a signed ready-to-install Release APK, runs Android Lint, and uploads the APK artifact.
- **`.github/workflows/release.yml`**: On any pushed semantic version tag (`v*.*.*`) or manual run from **Actions -> Release Chinatown 1965**, runs unit tests, builds & verifies the signed ready-to-install **Release APK** (`Chinatown1965-<tag>.apk`) and **AAB** (`Chinatown1965-<tag>.aab`), generates `SHA256SUMS.txt`, and attaches all binaries directly to the GitHub Release page.

## Publishing `v1.0.0` With Attached Ready-to-Install APK

1. Push this project to your GitHub repository (via **AI Studio -> Push to GitHub** or local git push).
2. Trigger the `v1.0.0` release using **either** method:
   - **Git CLI**:
     ```bash
     git tag -a v1.0.0 -m "Release v1.0.0 — Chinatown 1965"
     git push origin v1.0.0
     ```
   - **GitHub Web UI (one-click)**: Open **Actions -> Release Chinatown 1965 -> Run workflow**, keep `tag_name = v1.0.0`, and click **Run workflow** (it automatically creates and pushes the `v1.0.0` tag and publishes the release).

## Signing Behavior & Optional Play Store Secrets

- **Out-of-the-box (zero setup)**: If no release keystore secrets are set yet, the pipeline signs the Release APK & AAB using a consistent key derived from `debug.keystore.base64`, verifies the APK with `apksigner verify`, and attaches `Chinatown1965-v1.0.0.apk` ready for immediate installation on Android phones (and clean in-place upgrades across future releases).
- **Play Store Production Signing (optional)**: Add these repository secrets under **Settings -> Secrets and variables -> Actions** to sign releases with your own Google Play upload keystore:

| Secret Name | Purpose |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded upload keystore (`base64 -w0 my-upload-key.jks`) with key alias `upload` |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password for alias `upload` |
| `GOOGLE_SERVICES_JSON_BASE64` | Optional base64-encoded `app/google-services.json` if excluded from Git |
