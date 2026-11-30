# Building a signed release APK

The public release package is `com.ratskey.keyboard`. Debug builds use the separate `.debug` package. Public updates must keep the same signing key and increment `versionCode` in `app/build.gradle`.

## One-time signing key creation

Run privately in your own terminal; do not paste the password into chat, shell arguments, source files or GitHub.

```bash
umask 077
mkdir -p "$HOME/.local/share/ratskey-signing"
keytool -genkeypair -v \
  -keystore "$HOME/.local/share/ratskey-signing/ratskey-release.jks" \
  -alias ratskey -keyalg RSA -keysize 4096 -validity 10000
```

Back up the keystore and its password securely and separately. Reuse this key for every public release. The repository ignores `*.jks` and `*.keystore`, but the key should remain outside the repository.

## Build and sign

From the release branch or exact merged release commit, with Android SDK Build Tools 35.0.0 and Java 17 installed:

```bash
./tools/release-apk.sh build
./tools/release-apk.sh sign "$HOME/.local/share/ratskey-signing/ratskey-release.jks"
```

The first command builds the release, runs release unit tests and aligns the unsigned APK. The second prompts privately for the keystore password, signs, checks the signature and alignment, and creates a SHA-256 checksum. It requires an interactive terminal.

The versioned signed APK and checksum are in `app/build/outputs/apk/release/`. For 2.30.0, they are `RatsKey-v2.30.0.apk` and `RatsKey-v2.30.0.apk.sha256`.

## Publish

After installing and testing the signed APK on an Android device and merging the version/script changes onto main, create a GitHub draft release from the exact merged commit, using the corresponding version tag and notes. Upload only the signed APK (not the aligned unsigned APK) and checksum. Review the draft, then publish. The signing key must never be uploaded.
