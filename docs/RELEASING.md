# Releasing Khata

Khata is shared only as an APK on GitHub Releases. All commands are Windows PowerShell, run from the repo root.

## Read first: choose the signing key

Android installs an update over an existing app only if it is signed with a matching key.

The APKs made so far (`Khata-v1.0.0.apk` to `Khata-v1.0.2.apk`) are signed with the **Android debug key** of the PC that built them (`CN=Android Debug`, SHA-256 starting `E4:74:6E:79`). You must pick one of these before the next release. It is the owner's decision.

| | A. New release key | B. Keep the debug key |
|---|---|---|
| Existing users | Must uninstall first. **All their Khata data on the phone is lost.** | Update normally, data stays. |
| Safety | Private key protected by your own password. | Password is the public Android default, so anyone who gets the file can sign as you. |
| Risk | Losing the key or password ends updates. | The file is `%USERPROFILE%\.android\debug.keystore`. If it is deleted, Android tools create a different one and updates end. |

Reusing the same debug keystore is the simple way to keep in-place updates. (Android 9 and later also support rotating from an old key to a new one. That needs extra signing steps, does not cover Android 8, and is not set up or tested here.)

If you pick A, tell users before they uninstall. Version 1.0.2 has a backup option in Settings, but the current app code has **no restore or import**, so a backup made there cannot be loaded into the new version.

## 1. Set up the key (once)

Option A, make a new key. `keytool` asks you for a password; type it there, not on the command line.

```powershell
New-Item -ItemType Directory -Force "$HOME\khata-keys"
& "$env:JAVA_HOME\bin\keytool.exe" -genkeypair -v -keystore "$HOME\khata-keys\khata-release.jks" -alias khata -keyalg RSA -keysize 4096 -validity 10000
```

Option B needs no new key. Your values are:

```properties
storeFile=C:/Users/YOUR_NAME/.android/debug.keystore
storePassword=android
keyAlias=androiddebugkey
keyPassword=android
```

Either way, **back up the key file in two places** outside the repo (for example a USB drive and private cloud storage), and keep the password in a password manager. Losing either means users cannot update.

## 2. Fill in keystore.properties (once)

```powershell
Copy-Item keystore.properties.example keystore.properties
notepad keystore.properties
```

- Use forward slashes in `storeFile`.
- A new key made with the command above has one password: use it for both `storePassword` and `keyPassword`.
- A backslash in a password must be written twice.
- The file is ignored by git. Never commit it or the key.

## 3. Raise the version

In `app/build.gradle.kts`, increase `versionCode` by at least 1 and set `versionName` to `X.Y.Z`.

Also update version text shown in the app: the About row in `app/src/main/java/com/example/khata/ui/settings/SettingsScreen.kt` has `v1.0.2` typed in by hand.

Commit and merge these changes before building.

## 4. Build

```powershell
.\gradlew.bat :app:assembleRelease
```

The APK is `app\build\outputs\apk\release\app-release.apk`. If the file is named `app-release-unsigned.apk`, `keystore.properties` was not found; do not publish it.

## 5. Verify the signature and name the file

```powershell
$bt = (Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\build-tools" | Sort-Object Name | Select-Object -Last 1).FullName
& "$bt\apksigner.bat" verify --verbose --print-certs app\build\outputs\apk\release\app-release.apk
Copy-Item app\build\outputs\apk\release\app-release.apk Khata-vX.Y.Z.apk
```

Expect `Verifies`, and the same certificate SHA-256 as your previous release (except the first release after switching keys).

## 6. Test the update

On a test phone or emulator, install the previous release, add a few entries, then install the new one over it:

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb install Khata-vPREVIOUS.apk
# open the app and add some entries, then:
& $adb install -r Khata-vX.Y.Z.apk
```

Check that the app opens and the entries are still there. After switching to a new key this second install is expected to fail until the old app is uninstalled.

## 7. Tag and publish

Write the notes in a file outside the repo, following [RELEASE-NOTES.md](RELEASE-NOTES.md). Then, from an up-to-date `main`:

```powershell
git tag vX.Y.Z
git push origin vX.Y.Z
gh release create vX.Y.Z Khata-vX.Y.Z.apk --title "Khata X.Y.Z" --notes-file "$env:TEMP\khata-notes.md"
```

## For users

Android asks for permission the first time: allow installs from the browser or files app used to open the download ("Install unknown apps").
