# Glass TV 8.0 · Android TV release candidate

**Private testing only.** This branch builds 8.0.0-rc2. The published download, updater feed and TV installation scripts still point at the earlier public release. There are no changes to webOS. No paid product has been published.

## Which build to try

| | Glass TV Studio | Glass TV Home |
|---|---|---|
| Package | com.gathin.tvhome.studio | com.gathin.tvhome |
| Recommended use | Offline, paid download candidate | Full-featured sideload testing |
| Home screens | Lautan, Petak, Ufuk, Rimba | Lautan, Petak, Ufuk, Rimba, Tenang, Sorot |
| Apps | Installed TV apps exposing a Leanback launch activity | Existing app discovery, profiles and locks |
| Local services | Clock and date | Includes network weather, prayer, daily reading and device tools |
| Distribution | Standalone APK for tests and unsigned AAB for release preparation | Test APK or companion installer 1.2.0-rc2 |
| Android | TV with Android 8 or later, targets API 36 | Android 8 or later, targets API 34 |

Use Studio to try the design alongside an existing installation. Open it from Apps and leave default Home unchanged for the first test. Some manufacturers restrict launcher selection. If the TV supports it, use **Settings → Default home** to choose a launcher. Select the previous launcher again before removing Studio. Android settings names vary by device. Avoid disabling the original launcher. If the default picker is unavailable, open Studio as an app.

**Signing matters.** Local test builds have a different certificate from the public 7.0.0 APKs. An in-place upgrade of a public installation will fail. Keep the existing app and its data. Use a separate test device for the full build. The installer embeds the full launcher only.

## Getting around

1. On first launch choose English, Bahasa Melayu or Bahasa Indonesia. Move up and down to preview a layout and press OK. Choose reduced motion if desired and start. The full build offers optional town selection. Back revisits the previous step. Skip keeps current preferences.
2. Lautan uses an illustrated manta ray and an angled vertical list. Petak uses a clock and a three-column grid. Ufuk puts six shortcuts in a horizontal dock below a sunset. Press Left or Right to move across the dock and through pages in All apps. Rimba has three rows of two shortcuts beside a forest scene. Use Up and Down for rows and Left and Right for columns. Each of the four layouts remembers its own colour. There are five palettes per layout.
3. The first four apps are favourites. Open **All apps**, move right in Ufuk or down in the other layouts to reach later pages and hold OK to move an app to the front. This changes the saved order. Back returns to the home shortcuts. Studio only shows apps made available for TV launch.
4. For shortcuts press Menu or move up from the top row and press OK. Lautan also accepts left or right. With fewer than four installed apps, empty positions are skipped.
5. Select **Settings → Run setup again** in Studio. In Home open **Look & layout → Run setup again**. Existing Home installations with launch history skip first-run setup. Fixed layouts hide grid size, compact layout and wallpaper controls. Daily reading moves to the quick menu if enabled.

## Store copy for Studio

**Glass TV Studio**

*Four TV layouts, four favourite apps and a home screen that works offline.*

Choose the sweeping blue of Lautan, the quiet grid of Petak, the sunset dock of Ufuk or the forest view of Rimba. Pick a colour, pin the apps your household uses most and reach the rest from All apps. Everything works with a directional remote. Reduce motion for gentler navigation.

Studio runs offline and has no ads, subscriptions or account sign-in. It launches TV apps already installed on your device. Streaming services, content and subscriptions are separate. Some TVs allow you to choose Studio as your default home. On others, launch it from Apps.

**Suggested offer** — test one upfront price with a small group of households. Use store purchase and reinstall controls. There is no in-app billing, licence server or entitlement enforcement in this build. The source remains under its existing licences. Validate willingness to pay before setting a public price. Track setup completion, time to open a favourite and requests for help in observed tests with consent.

### Studio privacy draft

Glass TV Studio reads the names, icons and launch identifiers of installed Android TV apps to display and open them. It saves favourite identifiers, language, layout, colour, motion and setup choices locally. Studio has no Internet permission, ads, analytics or developer account system. Its code sends no app list or preferences off the device. Clearing Studio storage or uninstalling removes its saved choices. Android, the store and apps opened from Studio have their own data practices.

Before publishing, add the actual seller identity, privacy contact, effective date and support URL, host the reviewed notice and complete store declarations. This draft applies only to Studio. Home has network services and different data flows.

## Build and checks

Use JDK 17, SDK platforms 34 and 36 and build tools 34.0.0. The pinned AGP 8.5.2 warns that its tested range ends at SDK 34. Validate an AGP upgrade before submitting Studio. Run from the repository root.

```sh
CLEANYOURTV_STRICT=1 python3 -m unittest discover -s tests
cd launcher
bash gradlew --no-daemon -Pstudio testReleaseUnitTest assembleRelease :studio:bundleRelease
bash studio/verify.sh
unzip -p installer/build/outputs/apk/release/installer-release.apk assets/glass-tv-home.apk | cmp - app/build/outputs/apk/release/app-release.apk
bash gradlew -Psnapshots :app:verifyPaparazziDebug --tests '*.DeckSnapshots'
```

The Studio release bundle is generated at `launcher/studio/build/outputs/bundle/release/studio-release.aab`. Protect the upload key and sign a final bundle with Android Studio or jarsigner. Enrol the intended package in Play App Signing and use the internal track first. Studio builds separately from the Home distribution signing policy. Increment the version code for subsequent uploads. Home needs its original signing identity to upgrade existing installs. See `launcher/signing.gradle`.

## Before taking payment

- [ ] Confirm rights to the Glass TV name and artwork, retain MIT and Outfit OFL notices and complete a dependency and store policy review. The new artwork uses original geometry. Do not market it with game branding.
- [ ] Verify cold start, first-run Back and Skip, reboot, focus restoration, app launch and return, long OK, removal of pinned apps, empty app list, 1–3 apps, 7+ apps and long labels on real remotes. Include a remote without a Menu button.
- [ ] Check all three languages, 12/24-hour clocks, reduced motion, all palettes, overscan and readability at viewing distance on a low-memory 720p TV, a 1080p TV and a 4K device. Measure startup, heap and frame timing on hardware. Test sleep and wake.
- [ ] Verify optional Home assignment and recovery on each advertised model. Test purchase, reinstall, signed upgrade and refund through the intended store. Publish support terms, device limits, privacy information and authentic device screenshots. Review the proposed icon, TV banner and feature art in `launcher/studio/branding`. Native previews in this repo use sample data.
- [ ] Keep Home and the installer out of the Studio listing. Resolve the remaining network service, audio, upload server, updater and signing issues in [the Home audit](SETTINGS-AND-COMMERCIAL-AUDIT.md) before selling Home.
