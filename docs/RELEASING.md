# Releasing Khata

Khata is shared only as an APK on GitHub Releases. **Pushing a version tag publishes a release.** The workflow `.github/workflows/release.yml` then tests, builds, signs and publishes the app. Never push a `v` tag to try something out.

Commands are Windows PowerShell, run from the repo root.

## The signing key

Android installs an update over an existing app only if both are signed with the same key. Khata's release key is a file only the owner has, `khata-release.jks`, with the alias `khata`.

| Where | What |
|---|---|
| Owner's PC, outside the repo | `khata-keys\khata-release.jks` in the owner's user folder |
| Two backups | For example a USB drive and private cloud storage |
| Password manager | The key's password |
| GitHub Actions secrets | `KEYSTORE_BASE64` (the key file as text) and `KEYSTORE_PASSWORD` |

- If the key file or its password is lost, existing users can never update again. GitHub does not let anyone download a secret, so it is not a backup.
- Never commit the key, the password or `keystore.properties`. Never paste them into a chat, an issue or an AI tool.
- Agents must not create, replace, read or ask for the key or the password.

If the secrets ever need setting again, the owner runs these. The second one asks for the password.

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\khata-keys\khata-release.jks")) | gh secret set KEYSTORE_BASE64
```

```powershell
gh secret set KEYSTORE_PASSWORD
```

## The first release with this key

Everything up to 1.0.2 was signed with other, temporary keys, so the first release with this key **cannot install over them**. People must uninstall the old app first, which deletes their Khata data. The current code cannot load backups made in 1.0.2. Say this under "Before you update" in that release's notes. Later releases update normally.

## Steps for every release

1. **Raise the version.** In `app/build.gradle.kts`, increase `versionCode` by at least 1 and set `versionName` to `X.Y.Z`. If the About row in Settings has the version typed in by hand, change it too.
2. **Write the notes** in `docs/releases/vX.Y.Z.md`, following [RELEASE-NOTES.md](RELEASE-NOTES.md). This file becomes the text of the release.
3. **Merge both into `main`** and wait for the owner to say the release can go out.
4. **Push the tag** from an up-to-date `main`:

   ```powershell
   git switch main
   git pull
   git tag vX.Y.Z
   git push origin vX.Y.Z
   ```

5. **Watch the build** on the Actions page. When it finishes, open the release and check the title, the notes and the file `Khata-vX.Y.Z.apk`.
6. **Test the update** on a phone: install the previous release, add a few entries, install the new one over it, and check the entries are still there. For the first release with this key, test a fresh install instead.

Do not create the release by hand and do not use GitHub's "Generate release notes". The workflow does the publishing.

## What the workflow checks

It stops without publishing when:

- the tag does not match `versionName`
- `docs/releases/vX.Y.Z.md` is missing or empty, or contains "Full Changelog"
- a signing secret is missing or the password is wrong
- a test fails
- the APK is not signed, or is signed with a debug key

To retry after fixing a problem, delete the tag, merge the fix, then tag again. Only do this if nothing was published:

```powershell
git push origin --delete vX.Y.Z
git tag -d vX.Y.Z
```

**Build check without publishing:** on the Actions page choose "Release APK", then "Run workflow". It builds, signs and checks the app, and publishes nothing.

The "Check the signature" step prints the certificate's SHA-256. It must be the same for every release made with this key.

## Optional: a signed build on the owner's PC

```powershell
Copy-Item keystore.properties.example keystore.properties
notepad keystore.properties
.\gradlew.bat :app:assembleRelease
```

- Use forward slashes in `storeFile`, `khata` as `keyAlias`, and the same password twice. Write a backslash in the password as two.
- The result is `app\build\outputs\apk\release\app-release.apk`. If it is called `app-release-unsigned.apk`, `keystore.properties` was not found.

## For users

Android asks for permission the first time: allow installs from the browser or files app used to open the download ("Install unknown apps").
