# Building & Publishing Ares Client From an Android Phone (Termux + GitHub Actions)

You do **not** need a Windows/Linux PC, Android Studio, or local Android SDK/NDK to build and publish signed release APKs.

## Step 1: Prepare Termux on Your Android Phone
```bash
pkg update && pkg upgrade -y
pkg install -y git gh openjdk-17
```

## Step 2: Generate a Release Signing Keystore on Your Phone
Run the included helper script in Termux:
```bash
bash scripts/generate-keystore.sh
```
This creates `ares-release.keystore` and prints the Base64 string you will paste into GitHub Secrets. **Never commit `ares-release.keystore` to Git.**

## Step 3: Create the GitHub Repository & Upload Secrets
```bash
gh auth login
gh repo create ares-client --public --source=. --remote=origin --push
```
Then add these 4 Repository Secrets in **GitHub -> Settings -> Secrets and variables -> Actions**:
- `KEYSTORE_BASE64`: Output from `generate-keystore.sh`
- `KEYSTORE_PASSWORD`: Your keystore password
- `KEY_ALIAS`: `ares_release`
- `KEY_PASSWORD`: Your key password

## Step 4: Trigger Automated Release Build & Public APK Page
Tag a release from Termux:
```bash
git tag v1.0.0
git push origin v1.0.0
```
GitHub Actions (`.github/workflows/build-release.yml`) will automatically:
1. Set up JDK 17, Android SDK 35, and Android NDK.
2. Fetch the upstream Amethyst/PojavLauncher prebuilt ARM64 native runtime libraries (`libpojavexec.so`, `libgl4es_114.so`, `liblwjgl3.so`) if not vendored.
3. Compile `:app:assembleRelease` via Gradle.
4. Sign the APK with `apksigner` using your GitHub Secrets.
5. Generate `ares-client-v1.0.0-release.apk.sha256`.
6. Publish the APK and checksum on **GitHub Releases** with a direct download link.
