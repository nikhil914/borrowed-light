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
| Google libraries | Play In-App Review only (the rating sheet after a clean win); it sends nothing from the app |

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

1. Bump `versionCode` (by one) and `versionName` in `androidApp/build.gradle.kts`. Every Play upload needs a
   new `versionCode`; Play rejects a code it has seen before, even on the internal track.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (500 characters max).
   Write it for players, not for the repository: one bullet per thing they will notice, in plain words
   ("Tonight's street now keeps a streak"), never "bug fixes" or build details. It becomes the Play
   "What's new" text and the GitHub release notes.
3. Merge to `main`. The **Android release** workflow sees a `versionName` with no tag yet, builds the signed
   `.aab`, creates the tag `v<versionName>` and a GitHub release with the bundle and R8 mapping attached, then
   uploads the bundle to the Play **internal testing** track (release notes from the changelog).
   Merges that don't bump the version skip the build.
4. Promote the release from internal testing to other tracks in Play Console when ready.

To upload again without a new GitHub release (for example after a failed upload), run the workflow from
Actions > Android release > Run workflow with **Upload the signed bundle to the Play internal testing track**
ticked. The bundle must still carry a `versionCode` Play hasn't seen.

Commits that only change workflows or docs should include `[skip ci]` in the message to save Actions minutes.

### In-app updates

On launch the game asks Google Play whether a newer version is out. A normal release (priority below 4)
is offered once per version as a background download, and a "Restart" bar appears when it is ready. A
release uploaded with priority 4 or 5 opens Play's full-screen update instead, at every launch until the
player updates. Play only lets the priority be set when the release is created, so set
`PLAY_UPDATE_PRIORITY` before the push that uploads it, and clear it afterwards. Use 4 or 5 only for a
release that fixes something broken.

To try it: install a build from the internal testing link, upload a higher `versionCode` to the same track,
then reopen the installed app. Internal app sharing also works and shows the prompt without waiting.

Pushing a `v*` tag by hand also works; it must match `versionName`.

## Play upload setup

The upload signs in with Workload Identity Federation, so no JSON key is stored. It uses the shared Google
Cloud setup: project `micromind-516917` (number `874414672628`), pool `github`, service account
`play-upload@micromind-516917.iam.gserviceaccount.com`, and a provider for this repository named `borrowed-light`.

Repository variables (Settings > Secrets and variables > Actions > Variables):

| Variable | Value |
|---|---|
| `GCP_WORKLOAD_IDENTITY_PROVIDER` | `projects/874414672628/locations/global/workloadIdentityPools/github/providers/borrowed-light` |
| `PLAY_SERVICE_ACCOUNT` | `play-upload@micromind-516917.iam.gserviceaccount.com` |
| `PLAY_RELEASE_STATUS` | optional; `draft` until the app has been rolled out on any track, otherwise leave unset (`completed`) |
| `PLAY_UPDATE_PRIORITY` | optional; in-app update priority `0`-`5` for the next upload, see below |

If either of the first two is empty, the workflow skips the Play upload.

Also needed:

- Play Console > Users and permissions > the service account > App permissions: Borrowed Light, with
  "Release apps to testing tracks".
- One bundle uploaded by hand in Play Console first, signed with the same upload key as the `RELEASE_*` secrets.

### In-app updates

On launch the game asks Google Play whether a newer version is out. A normal release (priority below 4)
is offered once per version as a background download, and a "Restart" bar appears when it is ready. A
release uploaded with priority 4 or 5 opens Play's full-screen update instead, at every launch until the
player updates. Play only lets the priority be set when the release is created, so set
`PLAY_UPDATE_PRIORITY` before the push that uploads it, and clear it afterwards. Use 4 or 5 only for a
release that fixes something broken.

To try it: install a build from the internal testing link, upload a higher `versionCode` to the same track,
then reopen the installed app. Internal app sharing also works and shows the prompt without waiting.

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
