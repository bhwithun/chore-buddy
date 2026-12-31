# Chore Buddy

Android home-screen widget for an LG WashTower and a dishwasher. Three donuts sit side by side: wash, dry, and dishes. A machine that is off, finished, delayed, or in an error stays gray. A running cycle fills from the top as time elapses, with the time left in the middle.

The app reads LG's official ThinQ Connect API. It does not ship an API key for your account. You create a personal access token and paste it into the app. The token stays in DataStore on the phone.

## Connect LG

1. Sign in at [connect-pat.lgthinq.com](https://connect-pat.lgthinq.com) with the same LG account as the ThinQ app.
2. Create a token that can view devices and view device status.
3. Install Chore Buddy, open **LG token**, paste the token, leave the country as `US` unless your account is somewhere else, and tap **Connect**.

WashTower washer and dryer show up as two devices on most accounts. If LG returns one WashTower device, the app uses it for both Wash and Dry. You can change the mapping before saving.

Until a token is saved, the app and the widget show sample cycles so you can place the widget.

## Widget

Home screen, long-press the wallpaper, Widgets, Chore Buddy. Or tap **Add home screen widget** in the app. The widget is a wide 4×2. Tap it to open the app.

From 8:00 a.m. to midnight, the phone asks LG every 10 minutes while Chore Buddy is open or the widget is on the home screen. Between those checks the rings count down from the last reading. When an estimated timer hits zero, it checks LG again. Outside that window, or with the app closed and the widget removed, it waits. Refresh still fetches immediately. Android can delay alarms while the phone is asleep.

## Build

```powershell
./gradlew testDebugUnitTest assembleDebug installDebug
```

Package: `com.brian.chorebuddy`. Kotlin, Jetpack Compose, Material 3, Glance, WorkManager, DataStore. Bootstrapped from the sibling `_template` project.


## Updates

Chore Buddy updates itself the same way Wayward Sun does. When you open the app or return to it, it checks the latest release at
`GET https://api.github.com/repos/bhwithun/chore-buddy/releases/latest`, at most once every 24 hours. No sign-in or token is needed because the repository is public.

If the release tag is a newer version, a dialog offers **Install** or **Later**. **Later** stops automatic prompts for that version. You can still check at any time with **Check for updates** at the bottom of the home screen.

**Install** downloads the release's APK into the app cache and checks that it is `com.brian.chorebuddy` with a higher `versionCode`. It then opens Android's install prompt. Confirm there to update; your LG token, settings, and widgets are kept. The first time, Android opens a settings screen where you allow Chore Buddy to install unknown apps. After allowing it, go back and tap **Check for updates**, then **Install** again. Over ADB, you can allow it in advance:

```sh
adb shell appops set com.brian.chorebuddy REQUEST_INSTALL_PACKAGES allow
```

## Publishing a release

1. Increase `versionCode` and set a higher `versionName` in `app/build.gradle.kts`. Commit and push to `main`.
2. Build on the machine that holds the original signing key, `~/.android/debug.keystore`:
   ```sh
   ./gradlew testDebugUnitTest assembleRelease
   ```
3. Verify `app/build/outputs/apk/release/app-release.apk` with `apksigner verify --print-certs`. The certificate SHA-256 must be
   `5e52854008a4ed6664c2302208b1b219ec30f953f147193ea9ae8408fa73805c`.
   Android refuses to update an installed app with a different key. Back up this keystore and never commit it.
4. Publish the APK, using the version from step 1:
   ```sh
   cp app/build/outputs/apk/release/app-release.apk chore-buddy-1.1.0.apk
   gh release create v1.1.0 chore-buddy-1.1.0.apk -R bhwithun/chore-buddy --title "Chore Buddy 1.1.0" --notes "..."
   ```
   Publish it as a normal (not draft or prerelease) release and mark it as the latest. Attach a single APK.
5. Check that `https://api.github.com/repos/bhwithun/chore-buddy/releases/latest` shows the new tag.
