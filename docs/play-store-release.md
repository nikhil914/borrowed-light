# Releasing on Google Play

## App facts

| | |
|---|---|
| Package name | `app.borrowedlight` (permanent once uploaded) |
| Version | `versionCode` / `versionName` in `androidApp/build.gradle.kts` |
| Target SDK | 37 (Play needs 36 or higher for new apps from August 2026) |
| Min SDK | 24 (Android 7.0) |
| Permissions | none |
| Shrinking | R8 with resource shrinking; the mapping file travels inside the bundle |
| Privacy policy URL | https://nikhil914.github.io/borrowed-light/privacy/ (source: the nikhil914.github.io repository) |
| Store listing | `fastlane/metadata/android/en-US/` (text, icon, feature graphic, phone screenshots) |

## Upload key

Create the upload key in Android Studio (Build > Generate Signed App Bundle or APK > Create new) or with:

```
keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

Keep `upload.jks` and both passwords out of the repository, and back them up. With Play App Signing,
Google holds the app signing key; if the upload key is lost, it can be reset from Play Console.

Add four repository secrets (Settings > Secrets and variables > Actions):

| Secret | Value |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | `base64 -w0 upload.jks` (macOS: `base64 -i upload.jks`) |
| `RELEASE_KEYSTORE_PASSWORD` | keystore password |
| `RELEASE_KEY_ALIAS` | key alias, e.g. `upload` |
| `RELEASE_KEY_PASSWORD` | key password |

To sign locally instead, put the same values in `~/.gradle/gradle.properties`:

```
borrowedlight.keystore=/absolute/path/to/upload.jks
borrowedlight.keystore_password=...
borrowedlight.key_alias=upload
borrowedlight.key_password=...
```

and run `./gradlew :androidApp:bundleRelease`.

## Building a release

1. Bump `versionCode` (by one) and `versionName` in `androidApp/build.gradle.kts`.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (500 characters max).
3. Merge to `main`. The **Android release** workflow sees a `versionName` with no tag yet, builds the signed
   `.aab`, uploads it to the Play **internal testing** track (release notes from the changelog), then creates
   the tag `v<versionName>` and a GitHub release with the bundle and R8 mapping attached.
   Merges that don't bump the version skip the build.
4. Promote the release from internal testing to other tracks in Play Console when ready.

The Play upload signs in with Workload Identity Federation (no key file): provider
`projects/874414672628/locations/global/workloadIdentityPools/github/providers/borrowed-light`, service
account `play-upload@micromind-516917.iam.gserviceaccount.com`. The service account needs release access to the
app in Play Console (Users and permissions), and the provider must accept tokens from this repository.
If the upload fails, nothing is tagged, so re-running the workflow retries it.

Pushing a `v*` tag by hand also works; it must match `versionName`.

Pull requests that touch the Android build also run this workflow, unsigned, to catch R8 problems early.

## Play Console answers

### Data safety

- Does your app collect or share any of the required user data types? **No**
- Is all user data encrypted in transit? Not applicable (no data leaves the device)
- Do you provide a way for users to request that their data is deleted? Not applicable (no data collected)

Progress lives only in the app's local storage, which does not count as collection.

### Content rating (IARC questionnaire)

- Category: **Game**, puzzle
- Violence, blood, fear, sexuality, language, crude humour: **No**
- Controlled substances (drugs, alcohol, tobacco): **No**
- Gambling or simulated gambling: **No**
- Users can interact or exchange content: **No** (the daily share card is copied to the clipboard; the app has no chat or online features)
- Shares the user's location: **No**
- Digital purchases: **No**
- Unrestricted internet access: **No**

Expected result: rated for everyone (IARC 3+ / PEGI 3 / ESRB Everyone).

### Other declarations

- Ads: **No ads**
- App access: all functionality is available without special access
- Target audience: 13 and older is the simplest choice. Including under-13 brings the Families policy
  into play; the app would pass it (no ads, no data), but it adds review steps
- News app: No. Government app: No. Financial features: None. Health: None
- Category: **Game > Puzzle**. Tags: Logic, Brain games, Puzzle
- Contact email: required, shown publicly on the listing

### Store listing assets

| Asset | File | Size |
|---|---|---|
| App icon | `images/icon.png` | 512 x 512 |
| Feature graphic | `images/featureGraphic.png` | 1024 x 500 |
| Phone screenshots | `images/phoneScreenshots/1-8.png` | 1080 x 1920 |
| Short description | `short_description.txt` | 79 of 80 characters |
| Full description | `full_description.txt` | under 4000 characters |

The screenshots come from the web build in a phone-sized window; the game looks the same on Android.

## Before the first upload

- [ ] Play on a real phone: sound, vibration, frame rate in big streets, back button, rotation, dark and light system themes
- [ ] Check the launcher icon on the phone, including themed icons on Android 13+
- [ ] Install the release build once (internal testing track) to confirm R8 broke nothing
- [ ] New personal developer accounts must run a closed test with at least 12 testers for 14 days before production access
