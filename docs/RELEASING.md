# Releasing Mealzy

Pushing a version tag builds a signed APK and attaches it to a draft release.

## Once: the signing key

Every update must be signed with the same key. **If you lose it, people must uninstall Mealzy to get a new version.** Keep the file and its password somewhere safe, and never commit them.

1. Create the key. It asks for a password:

   ```bash
   keytool -genkeypair -v -keystore mealzy-release.jks -alias mealzy -keyalg RSA -keysize 4096 -validity 10000
   ```

2. Turn it into text for GitHub.

   Windows (PowerShell):

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("$PWD\mealzy-release.jks")) | Set-Clipboard
   ```

   macOS or Linux:

   ```bash
   base64 < mealzy-release.jks | tr -d '\n' > mealzy-release.txt
   ```

3. In the GitHub repository, open **Settings → Secrets and variables → Actions** and add:

   | Secret | Value |
   |---|---|
   | `KEYSTORE_BASE64` | the text from step 2 |
   | `KEYSTORE_PASSWORD` | the password |
   | `KEY_ALIAS` | `mealzy` |
   | `KEY_PASSWORD` | the same password |
   | `USDA_API_KEY` | a free USDA key made for this app (optional) |

   Anyone can read the USDA key out of the APK, so don't use one you need elsewhere.

## Every release

1. Raise `versionCode` by one and set `versionName` in `app/build.gradle.kts`.
2. If `firebase/firestore.rules` changed, publish the rules in the Firebase console.
3. Merge to `main`, then tag that commit:

   ```bash
   git tag v2.0.0
   git push origin v2.0.0
   ```

4. When the **Release** workflow is done, install its APK on a phone, check the draft notes and publish.
